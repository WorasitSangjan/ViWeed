package com.paperweed.weedscanner

import com.paperweed.weedscanner.ui.recommendationOptions
import org.junit.Assert.assertEquals
import org.junit.Test

class RecommendationPresentationTest {
    private val base = TreatmentRecommendation(weedProfile = "monocot", pressure = "Not classified",
        category = "Grass category", outputWording = "Original wording", activeIngredients = listOf("Candidate A"),
        safetyGate = "Original caution", globalSafetyNote = "Original disclaimer",
        requiredInputsBeforeProductOrRate = listOf("Crop and site", "Product label"),
        weedCanopyAreaM2 = 2.0, surveyedGroundAreaM2 = 100.0, percentGroundCover = 2.0,
        coverageTier = "Original tier", coverageBasis = "Original basis", estimatedCarrierVolumeLiters = 5.61,
        carrierVolumeBasis = "Original carrier basis")

    @Test fun singleOptionRetainsGuidanceAndAllCaveats() {
        val option = recommendationOptions(base).single()
        assertEquals("Monocot (grass) weeds", option.typeLabel)
        assertEquals(base.category, option.category)
        assertEquals(base.outputWording, option.outputWording)
        assertEquals(base.activeIngredients, option.activeIngredients)
        assertEquals(base.safetyGate, option.safetyGate)
        assertEquals(base.coverageBasis, option.coverageBasis)
        assertEquals(base.estimatedCarrierVolumeLiters, option.estimatedCarrierVolumeLiters)
        assertEquals(base.carrierVolumeBasis, option.carrierVolumeBasis)
        assertEquals(base.weedCanopyAreaM2, option.weedCanopyAreaM2)
    }

    @Test fun calculationLabelsDescribeTheWeedTypeInsteadOfAPreliminaryCategory() {
        assertEquals("Dicot (broadleaf) weeds", recommendationOptions(base.copy(weedProfile = "dicot")).single().typeLabel)
        assertEquals("Mixed weeds", recommendationOptions(base.copy(weedProfile = "mixed")).single().typeLabel)
        assertEquals("Detection review", recommendationOptions(base.copy(weedProfile = "no_weeds_detected")).single().typeLabel)
    }

    @Test fun mixedOptionsPreserveTypesAndExplicitCombinedAlternative() {
        val grass = recommendationOptions(base).single().copy(typeLabel = "Grass")
        val broadleaf = grass.copy(typeLabel = "Broadleaf", safetyGate = "Broadleaf caution")
        val mixed = base.copy(typeBreakdown = listOf(grass, broadleaf), category = "Mixed category")
        val options = recommendationOptions(mixed)
        assertEquals(listOf(grass, broadleaf), options.take(2))
        assertEquals("Combined alternative", options.last().typeLabel)
        assertEquals("Mixed category", options.last().category)
        assertEquals(mixed.safetyGate, options.last().safetyGate)
    }
}
