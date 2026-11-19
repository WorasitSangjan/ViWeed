package com.paperweed.weedscanner

import com.paperweed.weedscanner.guidance.*
import com.paperweed.weedscanner.measure.*
import com.paperweed.weedscanner.ml.ModelDetection
import com.paperweed.weedscanner.ml.WeedSizeEstimate
import com.paperweed.weedscanner.ml.WeedTrackCounter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Edge-only or unmeasured weeds give "At least X" (added 2026-11-12); setup problems never do. */
class AreaLowerBoundTest {
    private fun result(lowerBound: Double?, unmeasured: Int, causes: Set<AreaUnavailableCause>) = AnalysisResult(
        97, 2, 95, areaM2 = null, framesScanned = 416, videoDurationSeconds = 83, avgDetectionsPerFrame = 1f,
        countingMethod = "feature_motion_tracks_v19", scanQuality = "Standard", samplingRate = "5 fps",
        annotatedVideoPath = null, confidenceThreshold = 0.1f, modelInput = "input", modelOutput = "output",
        treatment = TreatmentRecommendation("dicot", surveyedGroundAreaM2 = 50.0,
            category = "c", outputWording = "w", activeIngredients = emptyList(), safetyGate = "s"),
        areaUnavailableCauses = causes, areaLowerBoundM2 = lowerBound, unmeasuredWeedCount = unmeasured)

    @Test fun edgeOnlyWeedsShowALowerLimitAndKeepCoverUnavailable() {
        val sentences = result(0.47, 17, setOf(AreaUnavailableCause.IncompleteView)).measurementSentences(MeasurementUnits.Metric)
        val area = sentences.values.single { it.label == "Estimated weed area" }.value
        assertEquals("At least ${MeasurementUnits.Metric.area(0.47)}", area)
        assertNull(sentences.coverPercent)
        assertTrue(sentences.areaWarning!!.startsWith("17 weeds touched the picture edge in every frame"))
        assertTrue(sentences.areaWarning!!.contains("a minimum"))
    }

    @Test fun noLowerLimitWithoutAValueOrWhenEveryWeedIsUnmeasured() {
        assertNull(result(null, 17, setOf(AreaUnavailableCause.CameraHeight)).areaLowerBound())
        assertNull(result(0.0, 97, setOf(AreaUnavailableCause.IncompleteView)).areaLowerBound())
        assertNull(result(0.47, 0, setOf(AreaUnavailableCause.IncompleteView)).areaLowerBound())
        assertTrue(result(null, 17, setOf(AreaUnavailableCause.CameraHeight)).measurementSentences(MeasurementUnits.Metric)
            .values.none { it.label == "Estimated weed area" })
    }

    @Test fun trackerReportsTheMeasuredPartAndTheUnmeasuredCount() {
        val tracker = WeedTrackCounter()
        val counts = tracker.update(
            listOf(ModelDetection(0, 0.8f, 200f, 300f, 120f, 120f), ModelDetection(0, 0.8f, 700f, 300f, 120f, 120f)),
            1, 1000, 1000, 0L,
            estimateSize = { box, _ -> if (box.centerX < 500f) WeedSizeEstimate(0.02)
            else WeedSizeEstimate(areaUnavailableCause = AreaUnavailableCause.IncompleteView) })
        assertNull(counts.areaM2)
        assertEquals(0.02, counts.measuredAreaM2, 1e-9)
        assertEquals(1, counts.unmeasuredWeeds)
    }
}
