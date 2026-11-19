package com.paperweed.weedscanner

import com.paperweed.weedscanner.guidance.*
import com.paperweed.weedscanner.measure.*
import org.junit.Assert.*
import org.junit.Test

class CoverTargetTest {
    private fun result(area: Double? = 12.0, ground: Double? = 100.0) = AnalysisResult(10, 6, 4,
        areaM2 = area, volumeCm3 = 600_000, framesScanned = 20, videoDurationSeconds = 10,
        avgDetectionsPerFrame = 1f, countingMethod = "unchanged", scanQuality = "Standard", samplingRate = "5 fps",
        annotatedVideoPath = null, confidenceThreshold = 0.1f, modelInput = "input", modelOutput = "output",
        treatment = TreatmentRecommendation("mixed", weedCanopyAreaM2 = area,
            surveyedGroundAreaM2 = ground, category = "Saved", outputWording = "Saved", activeIngredients = emptyList(),
            safetyGate = "Saved"))

    @Test fun targetIsOptionalAndNeverDefaultsToTenOrZero() {
        for (target in listOf(null, -1.0, 100.1, Double.NaN, Double.POSITIVE_INFINITY)) {
            assertEquals(CoverTargetState.NotSet, result().assessCoverTarget(target).state)
        }
        assertEquals(CoverTargetState.Above, result().assessCoverTarget(0.0).state)
        assertEquals(CoverTargetState.Below, result().assessCoverTarget(100.0).state)
    }

    @Test fun comparesCoverNotCountsAndReportsPercentagePointsNotRelativePercent() {
        val above = result().assessCoverTarget(10.0)
        assertEquals(CoverTargetState.Above, above.state)
        assertEquals(12.0, above.coverPercent!!, 0.0)
        assertEquals(2.0, above.differencePercentagePoints!!, 0.0)
        assertEquals(10.0, above.targetAreaM2!!, 0.0)
        assertEquals(2.0, above.differenceAreaM2!!, 0.0)
        assertEquals(20.0, above.differenceRelativeToTargetPercent!!, 0.0)
        val below = result(8.0).assessCoverTarget(10.0)
        assertEquals(CoverTargetState.Below, below.state)
        assertEquals(-2.0, below.differencePercentagePoints!!, 0.0)
        assertEquals(CoverTargetState.At, result(10.0).assessCoverTarget(10.0).state)
        assertEquals(CoverTargetState.At, result(0.03, 0.3).assessCoverTarget(10.0).state)
        assertEquals(CoverTargetState.Above, result(10.0001).assessCoverTarget(10.0).state)
        assertEquals(CoverTargetState.Below, result(9.9999).assessCoverTarget(10.0).state)
    }

    @Test fun missingInvalidOrStaleInputsCannotBecomeBelowTarget() {
        val original = result()
        for (value in listOf(result(null), result(12.0, null), result(Double.NaN), result(-1.0), result(101.0),
            result(12.0, 0.0), original.copy(weedCount = 11), original.copy(weedCount = -1),
            original.copy(treatment = original.treatment!!.copy(weedProfile = "dicot")))) {
            val comparison = value.assessCoverTarget(10.0)
            assertEquals(CoverTargetState.Unavailable, comparison.state)
            assertNull(comparison.differencePercentagePoints)
        }
        for (cause in AreaUnavailableCause.entries) assertEquals(CoverTargetState.Unavailable,
            original.copy(areaUnavailableCauses = setOf(cause)).assessCoverTarget(10.0).state)
    }

    @Test fun resultAndAssumedVolumeDoNotChangeWhenTargetChanges() {
        val original = result()
        assertEquals(original.assessCoverTarget(10.0), original.copy(volumeCm3 = Long.MAX_VALUE).assessCoverTarget(10.0))
        assertEquals(original.assessCoverTarget(10.0), original.copy(volumeCm3 = null).assessCoverTarget(10.0))
        original.assessCoverTarget(20.0)
        assertEquals(12.0, original.areaM2!!, 0.0)
        assertEquals(600_000L, original.volumeCm3)
        assertEquals(10, original.weedCount)
    }

    @Test fun zeroCoverIsARealValueAndContradictoryZeroResultsAreRejected() {
        val original = result(0.0)
        val zero = original.copy(weedCount = 0, monocotCount = 0, dicotCount = 0, volumeCm3 = 0,
            treatment = original.treatment!!.copy(weedProfile = "no_weeds_detected"))
        assertEquals(CoverTargetState.Below, zero.assessCoverTarget(10.0).state)
        assertEquals(CoverTargetState.At, zero.assessCoverTarget(0.0).state)
        assertEquals(CoverTargetState.Unavailable, zero.copy(volumeCm3 = 1).assessCoverTarget(10.0).state)
        assertEquals(CoverTargetState.Unavailable, zero.copy(areaM2 = 1.0).assessCoverTarget(10.0).state)
    }

    @Test fun smallPositiveDifferencesAndUnitsAreNotRoundedIntoEquality() {
        assertEquals("<0.001", formatCoverTargetNumber(0.00001))
        assertEquals("10", formatCoverTargetNumber(10.0))
        assertEquals("10.125", formatCoverTargetNumber(10.125))
        assertEquals("0", formatCoverTargetNumber(0.0))
        val small = result().assessCoverTarget(10.0)
        val large = result(120.0, 1000.0).assessCoverTarget(10.0)
        assertEquals(small.state, large.state)
        assertEquals(small.differenceRelativeToTargetPercent, large.differenceRelativeToTargetPercent)
        assertEquals(small.differenceAreaM2!! * 10, large.differenceAreaM2!!, 1e-9)
    }

    @Test fun areaComparisonUsesTheTargetAreaAsItsPercentageDenominator() {
        val below = result(6.5).assessCoverTarget(10.0)
        assertEquals(10.0, below.targetAreaM2!!, 0.0)
        assertEquals(-3.5, below.differenceAreaM2!!, 0.0)
        assertEquals(35.0, below.differenceRelativeToTargetPercent!!, 0.0)
        val zeroTarget = result().assessCoverTarget(0.0)
        assertEquals(0.0, zeroTarget.targetAreaM2!!, 0.0)
        assertEquals(12.0, zeroTarget.differenceAreaM2!!, 0.0)
        assertNull(zeroTarget.differenceRelativeToTargetPercent)
        assertEquals(0.0, result(10.0).assessCoverTarget(10.0).differenceAreaM2!!, 0.0)
    }
}
