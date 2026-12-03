package com.ejemplos.bars.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackendReadinessTest {
    @Test
    fun permitsEntryOnlyWhenEurekaAndAllThreeServicesAreUp() {
        assertTrue(BackendReadiness.allRequiredServicesAreUp(listOf("UP", "UP", "UP", "UP")))
        assertTrue(BackendReadiness.allRequiredServicesAreUp(listOf("up", "Up", "UP", "up")))
    }

    @Test
    fun keepsTheStartupGateClosedForMissingOrUnavailableServices() {
        assertFalse(BackendReadiness.allRequiredServicesAreUp(emptyList()))
        assertFalse(BackendReadiness.allRequiredServicesAreUp(listOf("UP", "UP", "UP")))
        assertFalse(BackendReadiness.allRequiredServicesAreUp(listOf("UP", "DOWN", "UP", "UP")))
        assertFalse(BackendReadiness.allRequiredServicesAreUp(listOf("UP", "UP", "UP", "UNKNOWN")))
    }
}
