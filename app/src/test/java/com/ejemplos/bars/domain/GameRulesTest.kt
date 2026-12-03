package com.ejemplos.bars.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Covers the decision rules independently of Android UI and storage. */
class GameRulesTest {
    @Test fun qrCodesAreTrimmedAndNormalized() {
        assertEquals("SCL-PLAZA-001", GameRules.normalizeQr("  scl-plaza-001  "))
    }

    @Test fun qrRewardOnlyPaysFirstVisit() {
        assertEquals(10, GameRules.qrReward(true))
        assertEquals(0, GameRules.qrReward(false))
    }

    @Test fun selfieRewardRequiresTouristPlaceAndFirstSelfie() {
        assertEquals(100, GameRules.selfieReward(true, true))
        assertEquals(0, GameRules.selfieReward(false, true))
        assertEquals(0, GameRules.selfieReward(true, false))
    }

    @Test fun topicPairMustContainTwoDifferentNames() {
        assertTrue(GameRules.validTopicPair("Ética", "Robótica"))
        assertFalse(GameRules.validTopicPair("Ética", "Ética"))
        assertFalse(GameRules.validTopicPair("", "Robótica"))
    }

    @Test fun progressIsBoundedAndHandlesInvalidTarget() {
        assertEquals(0f, GameRules.progressFraction(-8), 0f)
        assertEquals(0.5f, GameRules.progressFraction(5, 10), 0f)
        assertEquals(1f, GameRules.progressFraction(20, 10), 0f)
        assertEquals(0f, GameRules.progressFraction(8, 0), 0f)
    }

    @Test fun qrGateRejectsEmptyDuplicatesAndCanReset() {
        val gate = QrDetectionGate()
        assertNull(gate.accept(null))
        assertNull(gate.accept("  "))
        assertEquals("SCL-001", gate.accept(" SCL-001 "))
        assertNull(gate.accept("SCL-002"))
        gate.reset()
        assertEquals("SCL-002", gate.accept("SCL-002"))
    }

    @Test fun weatherCodesHaveUsefulSpanishLabelsAndFallback() {
        assertEquals("Despejado", WeatherPresentation.description(0))
        assertEquals("Parcialmente nublado", WeatherPresentation.description(2))
        assertEquals("Nublado", WeatherPresentation.description(3))
        assertEquals("Neblina", WeatherPresentation.description(45))
        assertEquals("Lluvia ligera", WeatherPresentation.description(61))
        assertEquals("Nieve", WeatherPresentation.description(73))
        assertEquals("Chubascos", WeatherPresentation.description(81))
        assertEquals("Tormenta", WeatherPresentation.description(95))
        assertEquals("Clima de Santiago", WeatherPresentation.description(-1))
    }
}
