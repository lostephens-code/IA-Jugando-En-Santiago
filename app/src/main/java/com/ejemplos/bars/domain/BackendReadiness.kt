package com.ejemplos.bars.domain

/** Defines when the app may enter its screens: Eureka and every required API must be up. */
object BackendReadiness {
    private const val REQUIRED_SERVICE_COUNT = 4

    /** A partial response, unknown status or failed service keeps the app behind the gate. */
    fun allRequiredServicesAreUp(statuses: List<String>): Boolean =
        statuses.size == REQUIRED_SERVICE_COUNT && statuses.all { it.equals("UP", ignoreCase = true) }
}
