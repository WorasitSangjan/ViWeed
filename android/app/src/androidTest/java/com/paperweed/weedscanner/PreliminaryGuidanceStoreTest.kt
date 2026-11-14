package com.paperweed.weedscanner

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class PreliminaryGuidanceStoreTest {
    private val store = HerbicideRecommendationStore(InstrumentationRegistry.getInstrumentation().targetContext)

    @Test fun bundledReferenceThresholdsNeverEnableTreatmentTiersOrSprayPlanning() {
        for ((mono, dicot) in listOf(2 to 0, 0 to 3, 2 to 3)) {
            for (area in listOf(0.0, 0.5, 1.0, 1.5, 2.0, 20.0, 100.0)) {
                val value = store.recommend(mono, dicot, mono + dicot, 100.0, area, area / 2, area / 2)
                assertEquals("Not classified", value.coverageTier)
                assertEquals(area, value.percentGroundCover!!, 0.000001)
                assertNull(value.estimatedCarrierVolumeLiters)
                assertEquals("", value.multiTypeTreatmentNote)
                assertFalse("tank mixes based on label" in value.activeIngredients)
                value.typeBreakdown.forEach { type ->
                    assertEquals("Not classified", type.coverageTier)
                    assertNull(type.estimatedCarrierVolumeLiters)
                }
            }
        }
    }

    @Test fun missingAndInconsistentAreaCannotGenerateSprayVolumes() {
        val missing = store.recommend(2, 0, 2)
        assertNull(missing.percentGroundCover)
        assertEquals("Unavailable", missing.coverageTier)
        assertNull(missing.estimatedCarrierVolumeLiters)
        val inconsistent = store.recommend(2, 0, 2, 2.0, 3.0)
        assertNull(inconsistent.percentGroundCover)
        assertEquals("Check area inputs", inconsistent.coverageTier)
        assertNull(inconsistent.estimatedCarrierVolumeLiters)
    }
}
