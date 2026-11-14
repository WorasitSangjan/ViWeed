package com.paperweed.weedscanner

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class DetectionGuidanceEvidenceTest {
    private fun result(mono: Int, dicot: Int, total: Int = mono + dicot) = AnalysisResult(
        total, mono, dicot, framesScanned = 100, videoDurationSeconds = 20,
        avgDetectionsPerFrame = 1f, countingMethod = "unchanged", scanQuality = "Standard",
        samplingRate = "5 fps", annotatedVideoPath = null, confidenceThreshold = 0.1f,
        modelInput = "input", modelOutput = "output")
    private val treatment = TreatmentRecommendation("mixed", "High", category = "Mixed reference",
        outputWording = "Historical wording", activeIngredients = emptyList(), safetyGate = "Check label",
        globalSafetyNote = "Not permission to apply", weedCanopyAreaM2 = 2.0, surveyedGroundAreaM2 = 100.0)

    @Test fun mixedCountsRetainTheMinorityAndDoNotClaimCoverageOrPressure() {
        for ((mono, dicot) in listOf(90 to 10, 10 to 90, 50 to 50)) {
            val evidence = result(mono, dicot).detectionGuidanceEvidence()
            assertEquals(DetectedWeedProfile.Mixed, evidence.profile)
            assertTrue(evidence.summary.contains("Monocot (grass-type): $mono"))
            assertTrue(evidence.summary.contains("Dicot (broadleaf-type): $dicot"))
            assertTrue(evidence.summary.contains("not ground cover"))
            assertFalse(evidence.interpretation.contains("pressure"))
            assertTrue(evidence.nextStep.contains("both groups"))
        }
        assertTrue(result(90, 10).detectionGuidanceEvidence().interpretation.contains("More grass-type"))
        assertTrue(result(10, 90).detectionGuidanceEvidence().interpretation.contains("More broadleaf-type"))
        assertTrue(result(50, 50).detectionGuidanceEvidence().interpretation.contains("same estimated count"))
    }

    @Test fun aVerySmallMinorityIsNotRoundedToZero() {
        assertTrue(result(1, 1_000_000).detectionGuidanceEvidence().summary.contains("1 (<0.1%)"))
    }

    @Test fun singleClassAndNoCountsHaveDistinctUsefulInterpretations() {
        val grass = result(4, 0).detectionGuidanceEvidence()
        val broadleaf = result(0, 4).detectionGuidanceEvidence()
        val none = result(0, 0).detectionGuidanceEvidence()
        assertEquals(DetectedWeedProfile.Grass, grass.profile)
        assertEquals(DetectedWeedProfile.Broadleaf, broadleaf.profile)
        assertEquals(DetectedWeedProfile.None, none.profile)
        assertTrue(grass.interpretation.contains("broadleaf absence is not confirmed"))
        assertTrue(broadleaf.interpretation.contains("grass absence is not confirmed"))
        assertFalse(none.summary.contains("%"))
        assertTrue(none.summary.contains("does not confirm"))
    }

    @Test fun invalidCountsCannotProduceCategoryGuidanceOrOverflow() {
        for (value in listOf(result(-1, 2), result(1, 2, 10), result(Int.MAX_VALUE, Int.MAX_VALUE, -2))) {
            val evidence = value.copy(treatment = treatment).detectionGuidanceEvidence()
            assertFalse(evidence.countsConsistent)
            assertFalse(evidence.savedCategoryMatches)
            assertEquals(DetectedWeedProfile.Unconfirmed, evidence.profile)
            assertFalse(evidence.summary.contains("%"))
        }
    }

    @Test fun staleCategoryIsNotSilentlyPairedWithNewCounts() {
        assertTrue(result(3, 2).copy(treatment = treatment).detectionGuidanceEvidence().savedCategoryMatches)
        assertFalse(result(3, 0).copy(treatment = treatment).detectionGuidanceEvidence().savedCategoryMatches)
    }

    @Test fun onlyConsistentFiniteAreasAreInterpretedAndNoHistoryIsModified() {
        val original = result(3, 2).copy(areaM2 = 2.0, treatment = treatment)
        val snapshot = original.copy()
        val evidence = original.detectionGuidanceEvidence()
        assertEquals(2.0, evidence.estimatedWeedAreaM2!!, 0.0)
        assertEquals(100.0, evidence.surveyedGroundAreaM2!!, 0.0)
        assertFalse(evidence.measurementsInconsistent)
        assertEquals(snapshot, original)
        for (area in listOf(-1.0, Double.NaN, Double.POSITIVE_INFINITY, 101.0, 3.0)) {
            val invalid = original.copy(areaM2 = area).detectionGuidanceEvidence()
            assertTrue(invalid.measurementsInconsistent)
            assertNull(invalid.estimatedWeedAreaM2)
            assertNull(invalid.surveyedGroundAreaM2)
        }
        assertNull(result(3, 2).detectionGuidanceEvidence().estimatedWeedAreaM2)
        assertNull(original.copy(areaUnavailableCauses = setOf(AreaUnavailableCause.NearHorizon))
            .detectionGuidanceEvidence().estimatedWeedAreaM2)
        assertFalse(original.copy(areaM2 = 2.0000001).detectionGuidanceEvidence().measurementsInconsistent)
        assertEquals(0.0, original.copy(areaM2 = 0.0, treatment = treatment.copy(weedCanopyAreaM2 = 0.0))
            .detectionGuidanceEvidence().estimatedWeedAreaM2!!, 0.0)
    }

    @Test fun referenceRelevanceDistinguishesPartialCoverageFromPrevention() {
        val date = LocalDate.of(2026, 10, 20)
        val use = ProductUseReference(ReferenceUse.GrapeGrassControl, "Reference", "Section", null, null, emptySet())
        val product = ProductReference("id", "Source", "1-2", "Ingredient", "Formulation", ReferenceWeedGroup.Grass,
            date, "https://example.org/label", "https://example.org", LabelCurrency.ReferenceSnapshot, listOf(use))
        val assessment = ProductUseAssessment(product, use, ProductCheckStatus.NeedsChecks, emptyList())
        assertTrue(assessment.detectionRelevance(90, 10).contains("does not cover the 10"))
        assertTrue(assessment.copy(product = product.copy(weedGroup = ReferenceWeedGroup.Broadleaf))
            .detectionRelevance(90, 10).contains("does not cover the 90"))
        assertTrue(assessment.copy(product = product.copy(weedGroup = ReferenceWeedGroup.GrassAndBroadleaf))
            .detectionRelevance(90, 10).contains("90 monocot and 10 dicot"))
        val prevention = assessment.copy(use = use.copy(purpose = ReferencePurpose.BeforeEmergence))
            .detectionRelevance(90, 10)
        assertTrue(prevention.contains("not control of the weeds counted"))
        assertTrue(prevention.contains("Future weed emergence was not measured"))
    }
}
