package com.ejemplos.bars.network
import com.ejemplos.bars.domain.WeatherPresentation

/** Reads weather independently: this repository has no Room or backend dependency. */
class WeatherRepository(private val api: WeatherApi = ApiClient.weatherApi) {
    suspend fun summary(): String {
        val now = api.current().current
        return WeatherPresentation.description(now.code) + " · " + now.temperature.toInt() +
            "°C · sensación " + now.feelsLike.toInt() + "°C · humedad " + now.humidity + "%"
    }
}
