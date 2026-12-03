package com.ejemplos.bars.ui.components

import com.ejemplos.bars.BuildConfig
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.provider.MediaStore
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ejemplos.bars.database.Actividad
import com.ejemplos.bars.database.ActividadDao
import com.ejemplos.bars.database.Contenido
import com.ejemplos.bars.database.ContenidoDao
import com.ejemplos.bars.database.Punto
import com.ejemplos.bars.database.PuntoDao
import com.ejemplos.bars.database.Usuario
import com.ejemplos.bars.database.UsuarioDao
import com.ejemplos.bars.domain.GameRules
import com.ejemplos.bars.domain.BackendReadiness
import com.ejemplos.bars.network.*
import retrofit2.HttpException
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID

/** Roles disponibles; los perfiles de jugador se guardan en SQLite. */
enum class Rol { JUGADOR, ADMINISTRADOR, GENERADOR }

/** Resultado que guía la pantalla después de leer un código. */
data class ResultadoEscaneo(
    val punto: Punto? = null,
    val esNuevo: Boolean = false,
    val mensaje: String? = null,
    val puntosGanados: Int = 0,
)

/** Métricas calculadas a partir del historial persistente del jugador. */
data class ResumenJugador(
    val puntos: Int = 0,
    val qr: Int = 0,
    val videos: Int = 0,
    val selfies: Int = 0,
    val lugares: Int = 0,
)

/**
 * Coordina autenticación y acciones contra el backend.
 * Room conserva una caché visible solo después de comprobar los servicios.
 */
class AppViewModel(
    private val context: Context,
    private val usuarios: UsuarioDao,
    private val puntosDao: PuntoDao,
    private val contenidosDao: ContenidoDao,
    private val actividadesDao: ActividadDao,
) : ViewModel() {

    val jugadores: StateFlow<List<Usuario>> = usuarios.observarJugadores()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val puntos: StateFlow<List<Punto>> = puntosDao.observarPuntos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val contenidos: StateFlow<List<Contenido>> = contenidosDao.observarContenidos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val todasLasActividades: StateFlow<List<Actividad>> = actividadesDao.observarTodas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    var jugadorActivo by mutableStateOf<Usuario?>(null)
        private set
    var rolActivo by mutableStateOf<Rol?>(null)
        private set
    var mensaje by mutableStateOf("")
        private set
    var resultadoEscaneo by mutableStateOf<ResultadoEscaneo?>(null)
        private set

    /** Startup is blocked until all three backend APIs answer health probes. */
    var backendDisponible by mutableStateOf(false)
        private set
    var comprobandoBackend by mutableStateOf(true)
        private set
    var estadoBackend by mutableStateOf("Conectando con los servicios…")
        private set
    var clima by mutableStateOf("Consultando el clima de Santiago…")
        private set
    var temasDisponibles by mutableStateOf(emptyList<String>())
        private set
    private var idsTemaPorNombre: Map<String, String> = emptyMap()
    init {
        comprobarBackend()
        consultarClima()
        iniciarMonitorBackend()
    }

    /** Valida y crea un perfil de cliente con correo normalizado. */
    /** Registers with the backend first; Room keeps only a local profile cache. */
    fun registrar(
        nombre: String, correo: String, telefono: String, contrasena: String,
        direccion: String, avatar: Int, alTerminar: () -> Unit,
    ) {
        val correoLimpio = correo.trim().lowercase(Locale.ROOT)
        if (nombre.isBlank() || !correoLimpio.matches(Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) ||
            telefono.isBlank() || contrasena.length < 8
        ) {
            mensaje = "Completa nombre, correo válido, teléfono y una contraseña de 8 caracteres o más."
            return
        }
        viewModelScope.launch {
            if (!backendDisponible) {
                mensaje = "El backend no está disponible. Inicia los servicios para continuar."
                return@launch
            }
            try {
                val auth = ApiClient.identityApi.register(
                    RegisterRequest(nombre.trim(), correoLimpio, contrasena, telefono.trim(), direccion.trim()),
                )
                val usuario = Usuario(
                    nombre = auth.user.name, correo = auth.user.email, contrasena = "",
                    telefono = telefono.trim(), direccion = direccion.trim(), avatar = avatar,
                    backendId = auth.user.id,
                )
                usuarios.insertarJugador(usuario)
                mensaje = "Perfil creado en el backend. Selecciónalo para iniciar sesión."
                alTerminar()
            } catch (error: Exception) {
                mensaje = mensajeDeRed(error, "No se pudo crear el perfil en el backend.")
            }
        }
    }

    /** Authenticates by email with Identity, then updates the optional local profile cache. */
    fun iniciarSesionJugador(correo: String, contrasena: String, alEntrar: () -> Unit) {
        viewModelScope.launch {
            if (!backendDisponible) {
                mensaje = "El backend no está disponible. Inicia los servicios para continuar."
                return@launch
            }
            try {
                val email = correo.trim().lowercase(Locale.ROOT)
                val auth = ApiClient.identityApi.login(LoginRequest(email, contrasena))
                if (auth.user.role != "STUDENT") {
                    mensaje = "Esta cuenta no tiene rol de estudiante."
                    return@launch
                }
                SessionToken.value = auth.accessToken
                val local = usuarios.obtenerPorCorreo(auth.user.email)
                val perfil = Usuario(
                    id = local?.id ?: 0,
                    nombre = auth.user.name,
                    correo = auth.user.email,
                    contrasena = "",
                    telefono = auth.user.phone ?: local?.telefono.orEmpty(),
                    direccion = auth.user.address ?: local?.direccion.orEmpty(),
                    avatar = local?.avatar ?: 0,
                    temaUno = local?.temaUno.orEmpty(),
                    temaDos = local?.temaDos.orEmpty(),
                    notificaciones = local?.notificaciones ?: true,
                    backendId = auth.user.id,
                )
                val jugador = if (local == null) {
                    perfil.copy(id = usuarios.insertarJugador(perfil))
                } else {
                    usuarios.actualizarJugador(perfil)
                    perfil
                }
                jugadorActivo = jugador
                rolActivo = Rol.JUGADOR
                mensaje = ""
                sincronizarDatosBackend(jugador)
                alEntrar()
            } catch (error: Exception) {
                mensaje = mensajeDeRed(error, "No se pudo iniciar sesión con el backend.")
            }
        }
    }

    /** Acceso de demostración para las dos cuentas fijas descritas en el caso. */
    /** Staff credentials are always validated by the secured Identity service. */
    fun iniciarSesionStaff(rol: Rol, alias: String, contrasena: String, alEntrar: () -> Unit) {
        viewModelScope.launch {
            if (!backendDisponible) {
                mensaje = "El backend no está disponible. Inicia los servicios para continuar."
                return@launch
            }
            try {
                val auth = ApiClient.identityApi.login(LoginRequest(alias.trim(), contrasena))
                val rolEsperado = if (rol == Rol.ADMINISTRADOR) "ADMIN" else "CONTENT_CREATOR"
                if (auth.user.role != rolEsperado) {
                    mensaje = "Esta cuenta no tiene permisos para ese panel."
                    return@launch
                }
                SessionToken.value = auth.accessToken
                jugadorActivo = null
                rolActivo = rol
                mensaje = ""
                sincronizarDatosBackend(null)
                alEntrar()
            } catch (error: Exception) {
                mensaje = mensajeDeRed(error, "No se pudo iniciar sesión con el backend.")
            }
        }
    }

    fun cerrarSesion() {
        SessionToken.value = null
        jugadorActivo = null
        rolActivo = null
        mensaje = ""
        resultadoEscaneo = null
    }

    fun limpiarMensaje() { mensaje = "" }

    /** Busca el QR y acredita los 10 puntos solo la primera vez. */
    /** Resolves every scanned code against Exploration before recording it locally. */
    fun escanearCodigo(codigo: String, alResolver: () -> Unit) {
        val jugadorId = jugadorActivo?.id ?: return
        viewModelScope.launch {
            if (SessionToken.value == null) {
                mensaje = "Inicia sesión en el backend antes de escanear."
                return@launch
            }
            try {
                val normalizado = GameRules.normalizeQr(codigo)
                val remoto = ApiClient.explorationApi.scan(ScanRequest(normalizado))
                var punto = puntosDao.buscarPorCodigo(normalizado)
                if (punto == null) {
                    punto = remoto.location.toPunto()
                    puntosDao.guardarTodos(listOf(punto))
                }
                val yaEstabaLocal = actividadesDao.contar(jugadorId, punto.id, "QR") > 0
                if (!yaEstabaLocal) {
                    actividadesDao.insertar(
                        Actividad(
                            usuarioId = jugadorId, puntoId = punto.id, tipo = "QR",
                            titulo = "QR escaneado", detalle = punto.nombre,
                            puntos = remoto.pointsAwarded, fecha = System.currentTimeMillis(),
                        ),
                    )
                }
                resultadoEscaneo = ResultadoEscaneo(
                    punto = punto, esNuevo = remoto.firstVisit,
                    mensaje = remoto.message.takeIf { remoto.pointsAwarded == 0 },
                    puntosGanados = remoto.pointsAwarded,
                )
                remoto.capsules.map { it.toContenido() }.takeIf { it.isNotEmpty() }?.let { contenidosDao.guardarTodos(it) }
                alResolver()
            } catch (error: Exception) {
                mensaje = mensajeDeRed(error, "El backend no pudo validar el código QR.")
                resultadoEscaneo = ResultadoEscaneo(mensaje = mensaje)
                alResolver()
            }
        }
    }

    /** Guarda la reproducción en el historial, sin acreditar puntos repetibles. */
    /** Persists the video event locally only after the backend accepts it. */
    fun registrarVideo(punto: Punto) {
        val jugadorId = jugadorActivo?.id ?: return
        viewModelScope.launch {
            try {
                if (SessionToken.value == null) throw IllegalStateException("La sesión del backend expiró.")
                ApiClient.explorationApi.video(punto.id)
                if (actividadesDao.contar(jugadorId, punto.id, "VIDEO") == 0) actividadesDao.insertar(
                    Actividad(
                        usuarioId = jugadorId, puntoId = punto.id, tipo = "VIDEO",
                        titulo = "Video visto", detalle = punto.videoTitulo, puntos = 0,
                        fecha = System.currentTimeMillis(),
                    ),
                )
            } catch (error: Exception) {
                mensaje = mensajeDeRed(error, "No se pudo registrar el video en el backend.")
            }
        }
    }

    /** Guarda la selfie en la galería cuando es posible y registra el bono una sola vez. */
    /** Saves the selfie to the device and asks Exploration to award its first-time bonus. */
    fun registrarSelfie(punto: Punto, foto: Bitmap, alGuardar: (String, Int) -> Unit) {
        val jugadorId = jugadorActivo?.id ?: return
        viewModelScope.launch {
            try {
                if (SessionToken.value == null) throw IllegalStateException("La sesión del backend expiró.")
                val reward = ApiClient.explorationApi.selfie(SelfieRequest(punto.id))
                val uri = withContext(Dispatchers.IO) { guardarFoto(foto) }
                val yaGuardada = actividadesDao.contar(jugadorId, punto.id, "SELFIE") > 0
                if (!yaGuardada) actividadesDao.insertar(
                    Actividad(
                        usuarioId = jugadorId, puntoId = punto.id, tipo = "SELFIE",
                        titulo = "Selfie turística", detalle = punto.nombre,
                        puntos = reward.pointsAwarded, fecha = System.currentTimeMillis(), fotoUri = uri,
                    ),
                )
                alGuardar(uri, reward.pointsAwarded)
            } catch (error: Exception) {
                mensaje = mensajeDeRed(error, "No se pudo registrar la selfie en el backend.")
            }
        }
    }

    /** Resumen del usuario activo a partir de los eventos de SQLite. */
    fun resumen(todas: List<Actividad> = todasLasActividades.value): ResumenJugador {
        val jugadorId = jugadorActivo?.id ?: return ResumenJugador()
        val eventos = todas.filter { it.usuarioId == jugadorId }
        val qrs = eventos.filter { it.tipo == "QR" }
        return ResumenJugador(
            puntos = eventos.sumOf { it.puntos },
            qr = qrs.size,
            videos = eventos.count { it.tipo == "VIDEO" },
            selfies = eventos.count { it.tipo == "SELFIE" },
            lugares = qrs.mapNotNull { evento -> puntos.value.find { it.id == evento.puntoId }?.id }.distinct().size,
        )
    }

    fun historial(todas: List<Actividad> = todasLasActividades.value): List<Actividad> {
        val jugadorId = jugadorActivo?.id ?: return emptyList()
        return todas.filter { it.usuarioId == jugadorId }.sortedByDescending { it.fecha }
    }

    /** Completa los dos temas obligatorios evitando que se repitan. */
    /** Assigns topics on Learning and mirrors the accepted names in the local profile. */
    fun asignarTemas(usuarioId: Long, primero: String, segundo: String) {
        if (!GameRules.validTopicPair(primero, segundo)) {
            mensaje = "Cada jugador debe recibir dos temas distintos."
            return
        }
        viewModelScope.launch {
            val usuario = usuarios.obtenerJugador(usuarioId) ?: return@launch
            val serverId = usuario.backendId
            if (serverId == null || SessionToken.value == null) {
                mensaje = "El perfil no tiene una cuenta autenticada en el backend."
                return@launch
            }
            try {
                val firstId = idsTemaPorNombre[primero] ?: primero
                val secondId = idsTemaPorNombre[segundo] ?: segundo
                val answer = ApiClient.learningApi.assign(serverId, AssignTopicsRequest(firstId, secondId))
                val names = answer.map { it.topicName }
                usuarios.actualizarJugador(usuario.copy(
                    temaUno = names.getOrNull(0) ?: primero,
                    temaDos = names.getOrNull(1) ?: segundo,
                ))
                mensaje = "Temas asignados a " + usuario.nombre + " en el backend."
            } catch (error: Exception) {
                mensaje = mensajeDeRed(error, "No se pudieron asignar los temas en el backend.")
            }
        }
    }

    /** Crea un punto local con identificador único para imprimir o asociar a un QR. */
    /** Creates a QR location in Exploration and mirrors it into the local map cache. */
    fun crearPunto(
        nombre: String, barrio: String, descripcion: String, categoria: String,
        latitudTexto: String, longitudTexto: String, turistico: Boolean,
        videoTitulo: String, videoUrl: String,
    ) {
        val latitude = latitudTexto.toDoubleOrNull()
        val longitude = longitudTexto.toDoubleOrNull()
        if (nombre.isBlank() || barrio.isBlank() || latitude == null || longitude == null ||
            latitude !in -90.0..90.0 || longitude !in -180.0..180.0
        ) {
            mensaje = "Ingresa nombre, barrio y coordenadas válidas (latitud -90 a 90; longitud -180 a 180)."
            return
        }
        viewModelScope.launch {
            if (SessionToken.value == null) {
                mensaje = "Inicia sesión en el panel de administración del backend."
                return@launch
            }
            val generatedId = UUID.randomUUID().toString()
            val generatedQr = "SCL-" + UUID.randomUUID().toString().take(8).uppercase(Locale.ROOT)
            val request = CreateLocationRequest(
                generatedId, generatedQr, nombre.trim(), barrio.trim(), descripcion.trim(),
                categoria.trim().ifBlank { "Cultural" }, latitude, longitude, turistico,
                videoTitulo.trim().ifBlank { "Cápsula de Inteligencia Artificial" }, videoUrl.trim(),
            )
            try {
                val point = ApiClient.explorationApi.createLocation(request).toPunto()
                puntosDao.guardarTodos(listOf(point))
                mensaje = "Punto creado en el backend. Código para asociar al QR: " + point.codigoQr
            } catch (error: Exception) {
                mensaje = mensajeDeRed(error, "El backend rechazó la creación del punto.")
            }
        }
    }

    /** Publica una cápsula vinculada a un punto y conserva la introducción de marca. */
    /** Publishes a capsule through Learning and then caches the accepted record in Room. */
    fun crearContenido(
        jugadorId: Long, punto: Punto, tema: String, titulo: String,
        descripcion: String, url: String, autorizaPublicacion: Boolean,
    ) {
        if (titulo.isBlank() || tema.isBlank()) {
            mensaje = "El título y el tema de la cápsula son obligatorios."
            return
        }
        viewModelScope.launch {
            val jugador = usuarios.obtenerJugador(jugadorId)
            val backendId = jugador?.backendId
            if (jugador == null || backendId == null || SessionToken.value == null) {
                mensaje = "El estudiante debe existir en el backend y tener sesión autenticada."
                return@launch
            }
            if (tema !in listOf(jugador.temaUno, jugador.temaDos)) {
                mensaje = "Asigna dos temas a este jugador y elige uno de ellos para su cápsula."
                return@launch
            }
            try {
                val request = CapsuleRequest(
                    punto.id, idsTemaPorNombre[tema] ?: tema, titulo.trim(),
                    jugador.nombre, descripcion.trim().ifBlank { titulo.trim() },
                    url.trim().ifBlank { punto.videoUrl }, autorizaPublicacion, true,
                )
                val remote = ApiClient.learningApi.createCapsule(request)
                val local = remote.toContenido(jugador.id)
                contenidosDao.guardarTodos(listOf(local))
                mensaje = "Cápsula publicada en el backend para " + punto.nombre + "."
            } catch (error: Exception) {
                mensaje = mensajeDeRed(error, "El backend rechazó la cápsula.")
            }
        }
    }

    /** Actualiza los datos editables del perfil activo. */
    fun actualizarPerfil(nombre: String, telefono: String, direccion: String, avatar: Int) {
        val actual = jugadorActivo ?: return
        if (nombre.isBlank() || telefono.isBlank()) {
            mensaje = "El nombre y el teléfono no pueden quedar vacíos."
            return
        }
        viewModelScope.launch {
            val actualizado = actual.copy(
                nombre = nombre.trim(), telefono = telefono.trim(), direccion = direccion.trim(), avatar = avatar,
            )
            usuarios.actualizarJugador(actualizado)
            jugadorActivo = actualizado
            mensaje = "Perfil actualizado."
        }
    }

    /** Guarda la preferencia para que los avisos sigan como el jugador los dejó. */
    fun guardarPreferenciaNotificaciones(activadas: Boolean) {
        val actual = jugadorActivo ?: return
        viewModelScope.launch {
            val actualizado = actual.copy(notificaciones = activadas)
            usuarios.actualizarJugador(actualizado)
            jugadorActivo = actualizado
        }
    }

    /** Probes all three services before enabling any application flow. */
    fun comprobarBackend() {
        val yaEstabaDisponible = backendDisponible
        comprobandoBackend = true
        estadoBackend = "Comprobando Eureka, Identidad, Aprendizaje y Exploración…"
        viewModelScope.launch {
            try {
                // Give all concurrent health probes 20 seconds on a congested Wi-Fi.
                val probes = withTimeout(20_000L) {
                    coroutineScope {
                        val eureka = async {
                            ApiClient.healthEurekaApi.health().let { HealthResponse("Eureka", it.status) }
                        }
                        val identity = async { ApiClient.healthIdentityApi.health() }
                        val learning = async { ApiClient.healthLearningApi.health() }
                        val exploration = async { ApiClient.healthExplorationApi.health() }
                        listOf(eureka.await(), identity.await(), learning.await(), exploration.await())
                    }
                }
                val healthy = BackendReadiness.allRequiredServicesAreUp(probes.map { it.status })
                if (healthy && !yaEstabaDisponible && SessionToken.value != null) {
                    estadoBackend = "Servicios activos. Sincronizando datos antes de continuar…"
                    sincronizarDatosBackend(jugadorActivo)
                } else {
                    backendDisponible = healthy
                }
                if (backendDisponible) {
                    estadoBackend = "Backend listo: " + probes.joinToString { it.service }
                } else if (!healthy) {
                    estadoBackend = "Uno o más microservicios no están listos."
                }
            } catch (_: Exception) {
                backendDisponible = false
                estadoBackend = "No se pudo conectar con ${BuildConfig.BACKEND_HOST}:8761 ni con los servicios 8081–8083. En un teléfono real usa la IPv4 Wi-Fi del computador (no 10.0.2.2), conecta ambos a la misma red y permite esos puertos en el firewall."
            } finally {
                comprobandoBackend = false
            }
        }
    }

    /** Rechecks server availability so an open app cannot keep serving cached data offline. */
    private fun iniciarMonitorBackend() {
        viewModelScope.launch {
            while (true) {
                delay(15_000L)
                if (backendDisponible && !comprobandoBackend) comprobarBackend()
            }
        }
    }

    /** Open-Meteo is isolated from Room and the first-party API clients. */
    private fun consultarClima() {
        viewModelScope.launch {
            clima = try {
                WeatherRepository().summary()
            } catch (_: Exception) {
                "Clima de Santiago no disponible ahora."
            }
        }
    }

    /** Refreshes shared catalogs and the signed-in player's server history. */
    private suspend fun sincronizarDatosBackend(jugador: Usuario?) {
        var cargaCompleta = true
        try {
            val locations = ApiClient.explorationApi.locations().map { it.toPunto() }
            puntosDao.reemplazarTodos(locations)
        } catch (error: Exception) {
            cargaCompleta = false
            bloquearPorErrorDeCarga(error, "No se pudo cargar el mapa desde el backend.")
        }
        try {
            val remoteTopics = ApiClient.learningApi.topics()
            temasDisponibles = remoteTopics.map { it.name }
            idsTemaPorNombre = remoteTopics.associate { it.name to it.id }
        } catch (error: Exception) {
            cargaCompleta = false
            temasDisponibles = emptyList()
            bloquearPorErrorDeCarga(error, "No se pudieron cargar los temas del backend.")
        }
        try {
            val capsules = ApiClient.learningApi.capsules().map { capsule ->
                capsule.toContenido(jugador?.id)
            }
            contenidosDao.reemplazarTodos(capsules)
        } catch (error: Exception) {
            cargaCompleta = false
            bloquearPorErrorDeCarga(error, "No se pudieron cargar las cápsulas del backend.")
        }
        if (jugador?.backendId != null) {
            try {
                val assignments = ApiClient.learningApi.assignments()
                val updated = jugador.copy(
                    temaUno = assignments.getOrNull(0)?.topicName ?: "",
                    temaDos = assignments.getOrNull(1)?.topicName ?: "",
                )
                usuarios.actualizarJugador(updated)
                jugadorActivo = updated
            } catch (error: Exception) {
                cargaCompleta = false
                bloquearPorErrorDeCarga(error, "No se pudo cargar la asignación desde el backend.")
            }
            try {
                val remoteHistory = ApiClient.explorationApi.history().map { event ->
                    Actividad(
                        usuarioId = jugador.id, puntoId = event.locationId, tipo = event.type,
                        titulo = event.title, detalle = event.detail, puntos = event.points,
                        fecha = runCatching { Instant.parse(event.occurredAt).toEpochMilli() }
                            .getOrDefault(System.currentTimeMillis()),
                    )
                }
                actividadesDao.reemplazarDelUsuario(jugador.id, remoteHistory)
            } catch (error: Exception) {
                cargaCompleta = false
                bloquearPorErrorDeCarga(error, "El historial remoto no se pudo actualizar.")
            }
        }
        backendDisponible = cargaCompleta
    }

    private fun LocationDto.toPunto() = Punto(
        id, codigoQr, nombre, barrio, descripcion, categoria, latitud, longitud,
        turistico, videoTitulo, videoUrl,
    )

    private fun CapsuleDto.toContenido(localStudentId: Long? = null): Contenido = Contenido(
        id = "backend-" + id, puntoId = locationId,
        tema = idsTemaPorNombre.entries.firstOrNull { it.value == topicId }?.key ?: topicId,
        titulo = title, autor = author, duracion = "2 min", descripcion = description,
        videoUrl = videoUrl, introEstandar = standardIntro,
        publicacionAutorizada = publicAllowed, jugadorId = localStudentId,
    )

    private fun mensajeDeRed(error: Exception, fallback: String): String = when (error) {
        is IOException -> {
            backendDisponible = false
            estadoBackend = "Conexión perdida: inicia Eureka y los tres microservicios para continuar."
            "No hay conexión con el backend. Revisa Eureka y los tres microservicios."
        }
        is HttpException -> when (error.code()) {
            401, 403 -> "El backend rechazó la sesión o los permisos."
            404 -> "El backend no encontró el recurso solicitado."
            else -> fallback + " (HTTP " + error.code() + ")"
        }
        is IllegalStateException -> error.message ?: fallback
        else -> fallback
    }

    /** Hides cached views if any required backend dataset cannot be loaded after login. */
    private fun bloquearPorErrorDeCarga(error: Exception, fallback: String) {
        mensaje = mensajeDeRed(error, fallback)
        backendDisponible = false
        comprobandoBackend = false
        estadoBackend = "No se pudieron sincronizar los datos del backend. Revisa los servicios e inténtalo de nuevo."
    }
    /** Conserva la foto en MediaStore (Android 10+) o en archivos privados como respaldo. */
    private fun guardarFoto(bitmap: Bitmap): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "AprendoIA-${System.currentTimeMillis()}.jpg")
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Aprendo IA Jugando")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                try {
                    val output = resolver.openOutputStream(uri)
                    if (output != null) {
                        output.use { stream -> bitmap.compress(Bitmap.CompressFormat.JPEG, 92, stream) }
                        resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
                        return uri.toString()
                    }
                } catch (_: Exception) {
                    // Sigue con el respaldo privado si MediaStore no acepta la foto.
                }
                runCatching { resolver.delete(uri, null, null) }
            }
        }
        val directory = File(context.filesDir, "selfies").apply { mkdirs() }
        val photo = File(directory, "selfie-${System.currentTimeMillis()}.jpg")
        FileOutputStream(photo).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        return photo.absolutePath
    }

    companion object {
        val temas = listOf(
            "Fundamentos de IA", "IA en la vida diaria", "Robótica e IA",
            "IA y medio ambiente", "Futuro de la IA", "Ética y sesgos en IA",
            "Datos y aprendizaje automático", "Visión por computador", "Lenguaje natural",
            "IA en la educación", "IA y creatividad", "Privacidad digital",
            "Algoritmos de recomendación", "Automatización responsable", "IA y salud",
        )

        /** Datos fijos que solo alimentan las previsualizaciones del editor de Android Studio. */
        val puntosDeMuestra = listOf(
            Punto("plaza-armas", "SCL-PLAZA-001", "Plaza de Armas", "Centro Histórico", "Centro histórico y cultural de Santiago. Aquí aprenderás sobre IA y la historia de este lugar.", "Hito histórico", -33.4372, -70.6506, true, "Introducción a la Inteligencia Artificial", "https://www.youtube.com/results?search_query=introduccion+a+la+inteligencia+artificial"),
            Punto("santa-lucia", "SCL-SANTALUCIA-002", "Cerro Santa Lucía", "Lastarria", "Un mirador histórico del centro de Santiago.", "Parque", -33.4378, -70.6417, true, "IA en la vida diaria", "https://www.youtube.com/results?search_query=inteligencia+artificial+vida+diaria"),
            Punto("parque-forestal", "SCL-FORESTAL-003", "Parque Forestal", "Bellavista", "Un recorrido verde junto al río Mapocho.", "Parque", -33.4348, -70.6425, true, "Robótica e IA", "https://www.youtube.com/results?search_query=robotica+inteligencia+artificial"),
            Punto("la-moneda", "SCL-MONEDA-004", "Palacio de La Moneda", "Centro Histórico", "Edificio cívico emblemático de Chile.", "Arquitectura", -33.4429, -70.6536, true, "IA y el medio ambiente", "https://www.youtube.com/results?search_query=inteligencia+artificial+medio+ambiente"),
            Punto("museo-bellas-artes", "SCL-MUSEO-005", "Museo de Bellas Artes", "Parque Forestal", "Museo nacional de arte ubicado en el Parque Forestal.", "Museo", -33.4350, -70.6434, true, "El futuro de la IA", "https://www.youtube.com/results?search_query=futuro+de+la+inteligencia+artificial"),
            Punto("gam", "SCL-GAM-006", "Centro Cultural GAM", "Lastarria", "Espacio cultural dedicado a las artes y la ciudadanía.", "Cultura", -33.4381, -70.6390, false, "Fundamentos de IA", "https://www.youtube.com/results?search_query=fundamentos+de+ia"),
        )

    }
}





