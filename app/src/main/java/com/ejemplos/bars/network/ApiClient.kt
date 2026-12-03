package com.ejemplos.bars.network
import com.ejemplos.bars.BuildConfig
import com.google.gson.annotations.SerializedName
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Keeps the current JWT in memory so it is never written to the local database. */
object SessionToken { @Volatile var value: String? = null }

/** Adds the current bearer token to first-party service calls only. */
private class BearerTokenInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): okhttp3.Response {
        val request = chain.request().newBuilder().apply {
            SessionToken.value?.let { header("Authorization", "Bearer " + it) }
        }.build()
        return chain.proceed(request)
    }
}

private fun service(baseUrl: String): Retrofit = Retrofit.Builder().baseUrl(baseUrl)
    .client(OkHttpClient.Builder().addInterceptor(BearerTokenInterceptor()).build())
    .addConverterFactory(GsonConverterFactory.create()).build()

/** Identity service contract. */
data class LoginRequest(val identifier: String, val password: String)
data class RegisterRequest(val name: String, val email: String, val password: String, val phone: String, val address: String)
data class ApiUser(val id: Long, val name: String, val email: String, val role: String, val phone: String?, val address: String?)
data class AuthResponse(val accessToken: String, val tokenType: String, val expiresInSeconds: Long, val user: ApiUser)

/** Exploration service location, scan and progress contracts. */
data class LocationDto(
    val id: String, val codigoQr: String, val nombre: String, val barrio: String,
    val descripcion: String, val categoria: String, val latitud: Double, val longitud: Double,
    val turistico: Boolean, val videoTitulo: String, val videoUrl: String,
)
data class ScanRequest(val qrCode: String)
data class CapsuleDto(
    val id: Long, val locationId: String, val topicId: String, val title: String,
    val author: String, val description: String, val videoUrl: String,
    val publicAllowed: Boolean, val standardIntro: Boolean, val introTemplate: String,
)
data class ScanResponse(
    val location: LocationDto, val firstVisit: Boolean, val pointsAwarded: Int,
    val totalPoints: Int, val capsules: List<CapsuleDto>, val message: String,
)
data class SelfieRequest(val locationId: String)
data class RewardResponse(val locationId: String, val action: String, val firstTime: Boolean, val pointsAwarded: Int, val totalPoints: Int, val message: String)
data class ProgressDto(val userId: Long, val totalPoints: Int, val qrCount: Int, val videoCount: Int, val selfieCount: Int, val discoveredLocations: Int)
data class GameEventDto(val id: Long, val userId: Long, val locationId: String, val type: String, val title: String, val detail: String, val points: Int, val occurredAt: String)

/** Learning service contracts. */
data class TopicDto(val id: String, val name: String, val description: String)
data class AssignmentDto(val studentId: Long, val topicId: String, val topicName: String)
data class AssignTopicsRequest(val firstTopicId: String, val secondTopicId: String)
data class CapsuleRequest(
    val locationId: String, val topicId: String, val title: String, val author: String,
    val description: String, val videoUrl: String, val publicAllowed: Boolean, val standardIntro: Boolean,
)

data class HealthResponse(val service: String, val status: String)
data class CreateLocationRequest(val id: String, val codigoQr: String, val nombre: String, val barrio: String, val descripcion: String, val categoria: String, val latitud: Double, val longitud: Double, val turistico: Boolean, val videoTitulo: String, val videoUrl: String)
interface HealthApi { @GET("api/health") suspend fun health(): HealthResponse }
data class EurekaHealthResponse(val status: String)
interface EurekaHealthApi { @GET("actuator/health") suspend fun health(): EurekaHealthResponse }

interface IdentityApi {
    @POST("api/auth/register") suspend fun register(@Body body: RegisterRequest): AuthResponse
    @POST("api/auth/login") suspend fun login(@Body body: LoginRequest): AuthResponse
}
interface ExplorationApi {
    @GET("api/locations") suspend fun locations(): List<LocationDto>
    @POST("api/locations") suspend fun createLocation(@Body request: CreateLocationRequest): LocationDto
    @POST("api/adventures/scans") suspend fun scan(@Body body: ScanRequest): ScanResponse
    @POST("api/adventures/selfies") suspend fun selfie(@Body body: SelfieRequest): RewardResponse
    @POST("api/adventures/videos/{locationId}") suspend fun video(@Path("locationId") locationId: String): RewardResponse
    @GET("api/adventures/progress/me") suspend fun progress(): ProgressDto
    @GET("api/adventures/history/me") suspend fun history(): List<GameEventDto>
}
interface LearningApi {
    @GET("api/learning/topics") suspend fun topics(): List<TopicDto>
    @GET("api/learning/assignments/me") suspend fun assignments(): List<AssignmentDto>
    @PUT("api/learning/assignments/{studentId}") suspend fun assign(@Path("studentId") studentId: Long, @Body request: AssignTopicsRequest): List<AssignmentDto>
    @POST("api/learning/capsules") suspend fun createCapsule(@Body request: CapsuleRequest): CapsuleDto
    @GET("api/learning/capsules") suspend fun capsules(@Query("locationId") locationId: String? = null): List<CapsuleDto>
}

/** Public weather contract with its own no-auth client. */
data class WeatherNow(
    @SerializedName("temperature_2m") val temperature: Double,
    @SerializedName("apparent_temperature") val feelsLike: Double,
    @SerializedName("relative_humidity_2m") val humidity: Int,
    @SerializedName("weather_code") val code: Int,
)
data class WeatherResponse(val current: WeatherNow)
interface WeatherApi {
    @GET("v1/forecast")
    suspend fun current(
        @Query("latitude") latitude: Double = -33.4489,
        @Query("longitude") longitude: Double = -70.6693,
        @Query("current") fields: String = "temperature_2m,apparent_temperature,relative_humidity_2m,weather_code",
        @Query("timezone") timezone: String = "America/Santiago",
    ): WeatherResponse
}

/** Creates clients for the three backend services and independent weather API. */
object ApiClient {
    private val identity = service("http://" + BuildConfig.BACKEND_HOST + ":8081/")
    private val learning = service("http://" + BuildConfig.BACKEND_HOST + ":8082/")
    private val exploration = service("http://" + BuildConfig.BACKEND_HOST + ":8083/")
    private val eureka = Retrofit.Builder().baseUrl("http://" + BuildConfig.BACKEND_HOST + ":8761/")
        .client(OkHttpClient.Builder().build()).addConverterFactory(GsonConverterFactory.create()).build()
    private val weather = Retrofit.Builder().baseUrl("https://api.open-meteo.com/")
        .client(OkHttpClient.Builder().build()).addConverterFactory(GsonConverterFactory.create())
        .build().create(WeatherApi::class.java)

    val healthEurekaApi: EurekaHealthApi = eureka.create(EurekaHealthApi::class.java)
    val healthIdentityApi: HealthApi = identity.create(HealthApi::class.java)
    val healthLearningApi: HealthApi = learning.create(HealthApi::class.java)
    val healthExplorationApi: HealthApi = exploration.create(HealthApi::class.java)
    val identityApi: IdentityApi = identity.create(IdentityApi::class.java)
    val learningApi: LearningApi = learning.create(LearningApi::class.java)
    val explorationApi: ExplorationApi = exploration.create(ExplorationApi::class.java)
    val weatherApi: WeatherApi = weather
}



