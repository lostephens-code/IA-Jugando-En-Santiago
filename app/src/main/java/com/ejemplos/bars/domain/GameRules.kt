package com.ejemplos.bars.domain

/** Pure rules are isolated from Android so they are easy to review and test. */
object GameRules {
    fun normalizeQr(value: String): String = value.trim().uppercase()
    fun qrReward(firstVisit: Boolean): Int = if (firstVisit) 10 else 0
    fun selfieReward(firstSelfie: Boolean, touristLocation: Boolean): Int =
        if (firstSelfie && touristLocation) 100 else 0
    fun validTopicPair(first: String, second: String): Boolean =
        first.isNotBlank() && second.isNotBlank() && first.trim() != second.trim()
    fun progressFraction(points: Int, target: Int = 10_000): Float =
        if (target <= 0) 0f else (points.toFloat() / target).coerceIn(0f, 1f)
}

/** A tiny state gate prevents camera callbacks from reporting duplicate frames. */
class QrDetectionGate {
    private var completed = false
    @Synchronized fun accept(value: String?): String? {
        val cleaned = value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (completed) return null
        completed = true
        return cleaned
    }
    @Synchronized fun isCompleted(): Boolean = completed
    @Synchronized fun reset() { completed = false }
}

/** Translates Open-Meteo weather codes into short Spanish labels. */
object WeatherPresentation {
    fun description(code: Int): String = when (code) {
        0 -> "Despejado"
        1, 2 -> "Parcialmente nublado"
        3 -> "Nublado"
        45, 48 -> "Neblina"
        in 51..67 -> "Lluvia ligera"
        in 71..77 -> "Nieve"
        in 80..82 -> "Chubascos"
        in 95..99 -> "Tormenta"
        else -> "Clima de Santiago"
    }
}


