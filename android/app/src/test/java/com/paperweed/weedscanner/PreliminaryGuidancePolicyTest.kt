package com.paperweed.weedscanner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PreliminaryGuidancePolicyTest {
    private val legacy = TreatmentRecommendation(
        weedProfile = "mixed", pressure = "High", weedDensityPerM2 = 2.0,
        weedCanopyAreaM2 = 2.0, surveyedGroundAreaM2 = 100.0, percentGroundCover = 150.0,
        coverageTier = "Above the usual treatment range", coverageBasis = "Treatment is likely warranted",
        estimatedCarrierVolumeLiters = 5.61, carrierVolumeBasis = "60 gallons per acre",
        category = "Mixed category", outputWording = "A product may be appropriate",
        activeIngredients = listOf("Reference A", "tank mixes based on label"),
        requiredInputsBeforeProductOrRate = listOf("Specific label", "Species"),
        safetyGate = "Keep off green tissue", globalSafetyNote = "Check current label and registration",
        vineAgeCaveat = "Unverified young-vine figures", multiTypeTreatmentNote = "Mix when above threshold",
        databaseVersion = 18,
    )

    @Test fun savedThresholdsAndCarrierVolumesCannotBecomeCurrentAdvice() {
        val snapshot = legacy.copy()
        val safe = legacy.asReferenceGuidance()
        assertEquals(2.0, safe.percentGroundCover!!, 0.0)
        assertEquals("Not classified", safe.coverageTier)
        assertEquals("Not classified", safe.pressure)
        assertNull(safe.estimatedCarrierVolumeLiters)
        assertEquals("", safe.carrierVolumeBasis)
        assertEquals("", safe.multiTypeTreatmentNote)
        assertEquals(listOf("Reference A"), safe.activeIngredients)
        assertFalse(safe.outputWording.contains("may be appropriate"))
        assertFalse(safe.vineAgeCaveat.contains("Unverified young-vine figures"))
        assertEquals(snapshot, legacy)
        assertEquals(legacy.safetyGate, safe.safetyGate)
        assertEquals(legacy.globalSafetyNote, safe.globalSafetyNote)
        assertEquals(legacy.requiredInputsBeforeProductOrRate, safe.requiredInputsBeforeProductOrRate)
        assertEquals(18, safe.databaseVersion)
        assertEquals(safe, safe.asReferenceGuidance())
    }

    @Test fun coverNeverTriggersTreatmentAcrossTheFullValidRange() {
        for (area in listOf(0.0, 0.1, 0.49, 0.5, 1.5, 2.0, 10.0, 50.0, 100.0)) {
            val safe = legacy.copy(weedCanopyAreaM2 = area).asReferenceGuidance()
            assertEquals(area, safe.percentGroundCover!!, 0.000001)
            assertEquals("Not classified", safe.coverageTier)
            assertNull(safe.estimatedCarrierVolumeLiters)
            assertTrue(safe.coverageBasis.contains("No validated vineyard cutoff"))
        }
    }

    @Test fun impossibleAreaIsFlaggedNotClampedOrTurnedIntoHighPressure() {
        val safe = legacy.copy(weedCanopyAreaM2 = 3.0, surveyedGroundAreaM2 = 2.0).asReferenceGuidance()
        assertNull(safe.percentGroundCover)
        assertEquals("Check area inputs", safe.coverageTier)
        assertTrue(safe.coverageBasis.contains("exceeds"))
        assertNull(safe.estimatedCarrierVolumeLiters)
    }

    @Test fun missingRawAreasDoNotReuseAnUnverifiableHistoricalPercentage() {
        val safe = legacy.copy(weedCanopyAreaM2 = null, surveyedGroundAreaM2 = null).asReferenceGuidance()
        assertNull(safe.percentGroundCover)
        assertEquals("Unavailable", safe.coverageTier)
        assertTrue(safe.coverageBasis.contains("valid weed area"))
    }

    @Test fun eachWeedTypeGetsTheSameGuardsWithoutLosingPrecautions() {
        val type = TypeRecommendation(typeLabel = "Monocot", weedCanopyAreaM2 = 3.0,
            surveyedGroundAreaM2 = 2.0, percentGroundCover = 150.0,
            category = "Grass category", outputWording = "Treat now", activeIngredients = listOf("Reference B"),
            requiredInputsBeforeProductOrRate = listOf("Bearing status"), safetyGate = "Nonbearing restriction",
            estimatedCarrierVolumeLiters = 9.0)
        val safe = legacy.copy(typeBreakdown = listOf(type)).asReferenceGuidance().typeBreakdown.single()
        assertNull(safe.percentGroundCover)
        assertNull(safe.estimatedCarrierVolumeLiters)
        assertEquals("Check area inputs", safe.coverageTier)
        assertEquals(type.safetyGate, safe.safetyGate)
        assertEquals(type.requiredInputsBeforeProductOrRate, safe.requiredInputsBeforeProductOrRate)
        assertEquals(type.activeIngredients, safe.activeIngredients)
        assertTrue(safe.outputWording.contains("has not been verified"))
    }

    @Test fun noDetectionsDoesNotClaimTheVineyardIsWeedFree() {
        val safe = legacy.copy(weedProfile = "no_weeds_detected").asReferenceGuidance()
        assertEquals("None detected", safe.pressure)
        assertTrue(safe.outputWording.contains("Review video quality"))
    }

    @Test fun grassAndBroadleafDescriptionsDoNotRepeatAGenericParagraph() {
        val type = TypeRecommendation(typeLabel = "Monocot (grass) weeds", category = "Grass category",
            outputWording = "Old advice", activeIngredients = listOf("Reference A"), safetyGate = "Keep warning")
        val safe = legacy.copy(typeBreakdown = listOf(type, type.copy(typeLabel = "Dicot (broadleaf) weeds")))
            .asReferenceGuidance()
        assertEquals(2, safe.typeBreakdown.map { it.outputWording }.distinct().size)
        assertTrue(safe.typeBreakdown.first().outputWording.contains("grass species"))
        assertTrue(safe.typeBreakdown.last().outputWording.contains("broadleaf species"))
    }
}
