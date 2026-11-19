package com.paperweed.weedscanner.ml

import com.paperweed.weedscanner.measure.*
import com.paperweed.weedscanner.measure.AreaUnavailableCause
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TrackAreaMeasurementsTest {
    @Test fun clippedViewsOnEveryEdgeAreUnavailable() {
        for (box in listOf(box(x = 50f), box(x = 950f), box(y = 50f), box(y = 950f))) {
            val selected = TrackAreaMeasurements()
            selected.consider(box, 1000, 1000, WeedSizeEstimate(0.01))
            assertNull(selected.areaM2)
            assertEquals(AreaUnavailableCause.IncompleteView, selected.lastFailure)
        }
    }

    @Test fun nearEdgeMarginScalesWithResolution() {
        for (scale in listOf(0.5f, 1f, 2f)) {
            val selected = TrackAreaMeasurements()
            selected.consider(box(x = 65f).copy(centerX = 65f * scale, centerY = 500f * scale,
                width = 120f * scale, height = 120f * scale),
                (1000 * scale).toInt(), (1000 * scale).toInt(), WeedSizeEstimate(0.01))
            assertNull(selected.areaM2)
            assertEquals(AreaUnavailableCause.IncompleteView, selected.lastFailure)
        }
    }

    @Test fun validViewsReplaceUnavailableEdgeOnlyMeasurements() {
        val selected = TrackAreaMeasurements()
        selected.consider(box(x = 50f), 1000, 1000, WeedSizeEstimate(0.001))
        selected.consider(box(x = 90f), 1000, 1000, WeedSizeEstimate(0.03))
        assertEquals(0.03, selected.areaM2!!, 1e-9)
    }

    @Test fun laterClippedViewsCannotReplaceGoodArea() {
        val selected = TrackAreaMeasurements()
        selected.consider(box(), 1000, 1000, WeedSizeEstimate(0.03))
        repeat(10) { selected.consider(box(x = 50f, confidence = 0.99f), 1000, 1000, WeedSizeEstimate(0.001)) }
        assertEquals(0.03, selected.areaM2!!, 1e-9)
    }

    @Test fun confidenceSelectionDoesNotChooseLargestArea() {
        val selected = TrackAreaMeasurements()
        for (index in 1..5) selected.consider(box(confidence = 0.9f), 1000, 1000, WeedSizeEstimate(index * 0.01))
        repeat(8) { selected.consider(box(confidence = 0.1f), 1000, 1000, WeedSizeEstimate(10.0)) }
        assertEquals(0.03, selected.areaM2!!, 1e-9)
    }

    @Test fun laterHigherConfidenceViewsCanImproveSelection() {
        val selected = TrackAreaMeasurements()
        repeat(5) { selected.consider(box(confidence = 0.2f), 1000, 1000, WeedSizeEstimate(0.001)) }
        for (index in 1..5) selected.consider(box(confidence = 0.9f), 1000, 1000, WeedSizeEstimate(index * 0.01))
        assertEquals(0.03, selected.areaM2!!, 1e-9)
    }

    @Test fun medianRejectsSingleLargeOutlier() {
        val selected = TrackAreaMeasurements()
        for (area in listOf(0.01, 10.0, 0.03)) selected.consider(box(), 1000, 1000, WeedSizeEstimate(area))
        assertEquals(0.03, selected.areaM2!!, 1e-9)
    }

    @Test fun equalConfidenceKeepsLatestFiveEligibleViews() {
        val selected = TrackAreaMeasurements()
        for (index in 1..8) selected.consider(box(), 1000, 1000, WeedSizeEstimate(index.toDouble()))
        assertEquals(6.0, selected.areaM2!!, 1e-9)
    }

    @Test fun measuredZeroIsNotMissingAndEvenMedianDoesNotOverflow() {
        val selected = TrackAreaMeasurements()
        selected.consider(box(), 1000, 1000, WeedSizeEstimate(0.0))
        assertEquals(0.0, selected.areaM2!!, 0.0)
        val large = TrackAreaMeasurements()
        repeat(2) { large.consider(box(), 1000, 1000, WeedSizeEstimate(Double.MAX_VALUE)) }
        assertEquals(Double.MAX_VALUE, large.areaM2!!, 0.0)
    }

    @Test fun missingCalibrationIsNotMisreportedAsClipping() {
        val selected = TrackAreaMeasurements()
        selected.consider(box(x = 50f), 1000, 1000,
            WeedSizeEstimate(areaUnavailableCause = AreaUnavailableCause.FieldOfView))
        assertNull(selected.areaM2)
        assertEquals(AreaUnavailableCause.FieldOfView, selected.lastFailure)
    }

    @Test fun unusableSamplesDoNotEraseGoodMeasurements() {
        val selected = TrackAreaMeasurements()
        selected.consider(box(), 1000, 1000, WeedSizeEstimate(0.03))
        for (area in listOf(Double.NaN, Double.POSITIVE_INFINITY, -1.0)) {
            selected.consider(box(), 1000, 1000, WeedSizeEstimate(area))
        }
        selected.consider(box(), 1000, 1000, WeedSizeEstimate(areaUnavailableCause = AreaUnavailableCause.NearHorizon))
        assertEquals(0.03, selected.areaM2!!, 1e-9)
    }

    @Test fun invalidGeometryAndConfidenceAreUnavailable() {
        for (box in listOf(box().copy(centerX = Float.NaN), box().copy(width = -1f),
            box(confidence = Float.NaN), box(confidence = 1.1f))) {
            val selected = TrackAreaMeasurements()
            selected.consider(box, 1000, 1000, WeedSizeEstimate(0.01))
            assertNull(selected.areaM2)
            assertEquals(AreaUnavailableCause.InvalidFrame, selected.lastFailure)
        }
        val selected = TrackAreaMeasurements()
        selected.consider(box(), 0, 1000, WeedSizeEstimate(0.01))
        assertNull(selected.areaM2)
        assertEquals(AreaUnavailableCause.InvalidFrame, selected.lastFailure)
    }

    private fun box(x: Float = 500f, y: Float = 500f, confidence: Float = 0.8f) =
        ModelDetection(0, confidence, x, y, 120f, 120f)
}
