package com.paperweed.weedscanner.ml

import com.paperweed.weedscanner.RowMetadata
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

class ExperimentalWeedHeightEstimatorTest {
    private val metadata = RowMetadata(cameraHeightMeters = "1.2", tiltDegrees = "45",
        horizontalFovDegrees = "60", verticalFovDegrees = "60", fovSource = "Manual input")
    private val estimator = ExperimentalWeedHeightEstimator(metadata)

    private fun project(x: Double, y: Double, z: Double, height: Double = 1.2,
        tilt: Double = 45.0, width: Int = 1000, imageHeight: Int = 1000,
        horizontalFov: Double = 60.0, verticalFov: Double = 60.0): WeedImagePoint {
        val radians = Math.toRadians(tilt)
        val depth = y * cos(radians) + (height - z) * sin(radians)
        val imageDown = (height - z) * cos(radians) - y * sin(radians)
        return WeedImagePoint(width * (1 + x / depth / tan(Math.toRadians(horizontalFov / 2))) / 2,
            imageHeight * (1 + imageDown / depth / tan(Math.toRadians(verticalFov / 2))) / 2)
    }

    @Test fun calibratedMarkedPointsRecoverSyntheticHeightAtDifferentPositions() {
        for (x in listOf(-0.2, 0.0, 0.2)) for (distance in listOf(1.0, 1.5, 2.0)) {
            val result = estimator.estimateFromMarkedPoints(project(x, distance, 0.25),
                project(x, distance, 0.0), 1000, 1000)
            assertNull(result.failure)
            assertEquals(0.25, result.heightMeters!!, 1e-9)
            assertEquals(0.0, result.reprojectionErrorPixels!!, 1e-8)
            assertEquals(WeedHeightSource.MarkedTopAndBase, result.source)
        }
    }

    @Test fun portraitUsesFrameSpecificFov() {
        val hfov = Math.toDegrees(2 * kotlin.math.atan(tan(Math.toRadians(30.0)) * 2 / 3))
        val top = project(0.1, 1.5, 0.3, width = 800, imageHeight = 1200, horizontalFov = hfov)
        val base = project(0.1, 1.5, 0.0, width = 800, imageHeight = 1200, horizontalFov = hfov)
        assertEquals(0.3, estimator.estimateFromMarkedPoints(top, base, 800, 1200).heightMeters!!, 1e-9)
    }

    @Test fun cameraHeightDefinesScaleNotPlantHeight() {
        val top = project(0.0, 1.5, 0.3)
        val base = project(0.0, 1.5, 0.0)
        val doubled = ExperimentalWeedHeightEstimator(metadata.copy(cameraHeightMeters = "2.4"))
        assertEquals(0.3, estimator.estimateFromMarkedPoints(top, base, 1000, 1000).heightMeters!!, 1e-9)
        assertEquals(0.6, doubled.estimateFromMarkedPoints(top, base, 1000, 1000).heightMeters!!, 1e-9)
    }

    @Test fun boxEdgesAreExplicitlyAssumedAndCannotSupplyDefaultVolume() {
        val top = project(0.0, 1.5, 0.3)
        val base = project(0.0, 1.5, 0.0)
        val box = ModelDetection.fromCorners(0, 0.9f, 450f, top.y.toFloat(), 550f, base.y.toFloat())
        val result = estimator.estimateFromBox(box, 1000, 1000)
        assertEquals(WeedHeightSource.AssumedBoxEdges, result.source)
        assertEquals(0.3, result.heightMeters!!, 1e-6)
        assertNull(experimentalCanopyVolumeM3(2.0, result))
        assertEquals(0.6, experimentalCanopyVolumeM3(2.0, result, allowAssumedBoxHeight = true)!!, 1e-6)
    }

    @Test fun clippedBoxIsUnavailableInsteadOfClampedIntoAHeight() {
        val box = ModelDetection(0, 0.8f, 500f, 400f, 1000f, 100f)
        assertEquals(WeedHeightFailure.ClippedBox, estimator.estimateFromBox(box, 1000, 1000).failure)
    }

    @Test fun missingOrUnconfirmedCalibrationIsUnavailable() {
        for (meta in listOf(null, metadata.copy(cameraHeightMeters = ""), metadata.copy(tiltDegrees = "-2"),
            metadata.copy(fovSource = "Default estimate"), metadata.copy(horizontalFovDegrees = "NaN"))) {
            assertEquals(WeedHeightFailure.CalibrationMissing,
                ExperimentalWeedHeightEstimator(meta).estimateFromMarkedPoints(
                    WeedImagePoint(500.0, 350.0), WeedImagePoint(500.0, 500.0), 1000, 1000).failure)
        }
    }

    @Test fun invalidDimensionsPointsAndTinySpansAreUnavailable() {
        val base = WeedImagePoint(500.0, 500.0)
        assertEquals(WeedHeightFailure.InvalidFrame,
            estimator.estimateFromMarkedPoints(base, base, 0, 1000).failure)
        for (point in listOf(base, WeedImagePoint(500.0, 499.0), WeedImagePoint(Double.NaN, 200.0),
            WeedImagePoint(-1.0, 200.0), WeedImagePoint(1001.0, 200.0))) {
            assertEquals(WeedHeightFailure.InvalidPoints,
                estimator.estimateFromMarkedPoints(point, base, 1000, 1000).failure)
        }
    }

    @Test fun groundNearHorizonAndAxialOverheadViewAreRejected() {
        val shallow = ExperimentalWeedHeightEstimator(metadata.copy(tiltDegrees = "5"))
        assertEquals(WeedHeightFailure.GroundNearHorizon, shallow.estimateFromMarkedPoints(
            WeedImagePoint(500.0, 100.0), WeedImagePoint(500.0, 200.0), 1000, 1000).failure)
        val overhead = ExperimentalWeedHeightEstimator(metadata.copy(tiltDegrees = "90"))
        assertEquals(WeedHeightFailure.DegenerateView, overhead.estimateFromMarkedPoints(
            WeedImagePoint(500.0, 500.0), WeedImagePoint(500.0, 600.0), 1000, 1000).failure)
    }

    @Test fun horizontallyDisplacedTopDoesNotGetForcedOntoTheBase() {
        val top = project(0.0, 1.5, 0.3).copy(x = 750.0)
        val result = estimator.estimateFromMarkedPoints(top, project(0.0, 1.5, 0.0), 1000, 1000)
        assertEquals(WeedHeightFailure.InconsistentVerticalGeometry, result.failure)
        assertNull(result.heightMeters)
    }

    @Test fun negativeHeightIsNotReturnedAsAWeedMeasurement() {
        val result = estimator.estimateFromMarkedPoints(WeedImagePoint(500.0, 600.0),
            WeedImagePoint(500.0, 500.0), 1000, 1000)
        assertEquals(WeedHeightFailure.NonPositiveHeight, result.failure)
        assertNull(result.heightMeters)
    }

    @Test fun trackSamplesUseOneRepresentativeHeightNotASum() {
        val tracks = ExperimentalTrackHeights(WeedHeightSource.MarkedTopAndBase)
        listOf(0.1, 0.2, 0.8, 0.3, 0.4).forEachIndexed { i, value ->
            assertTrue(tracks.add(7, i * 200L, marked(value)))
        }
        assertEquals(0.3, tracks.representativeHeight(7).heightMeters!!, 1e-9)
        assertTrue(tracks.add(8, 0, marked(0.7)))
        assertEquals(0.7, tracks.representativeHeight(8).heightMeters!!, 1e-9)
        assertEquals(0.3, tracks.representativeHeight(7).heightMeters!!, 1e-9)
    }

    @Test fun duplicateOutOfOrderWrongSourceAndInvalidTrackSamplesAreRejected() {
        val tracks = ExperimentalTrackHeights(WeedHeightSource.MarkedTopAndBase)
        assertTrue(tracks.add(1, 100, marked(0.3)))
        assertFalse(tracks.add(1, 100, marked(1.0)))
        assertFalse(tracks.add(1, 90, marked(1.0)))
        assertFalse(tracks.add(1, 200, marked(1.0).copy(source = WeedHeightSource.AssumedBoxEdges)))
        assertFalse(tracks.add(0, 200, marked(1.0)))
        assertFalse(tracks.add(1, -1, marked(1.0)))
        assertFalse(tracks.add(1, 300, marked(Double.NaN)))
        assertEquals(0.3, tracks.representativeHeight(1).heightMeters!!, 1e-9)
        assertEquals(WeedHeightFailure.NoValidObservations, tracks.representativeHeight(99).failure)
    }

    @Test fun trackMedianUsesOnlyLatestFiveUsableSamples() {
        val tracks = ExperimentalTrackHeights(WeedHeightSource.MarkedTopAndBase)
        listOf(9.0, 9.0, 0.1, 0.2, 0.3, 0.4, 0.5).forEachIndexed { i, value -> tracks.add(1, i.toLong(), marked(value)) }
        assertEquals(0.3, tracks.representativeHeight(1).heightMeters!!, 1e-9)
    }

    @Test fun volumeKeepsMissingInvalidAndTrueZeroAreaDistinct() {
        assertEquals(0.6, experimentalCanopyVolumeM3(2.0, marked(0.3))!!, 1e-9)
        assertNull(experimentalCanopyVolumeM3(null, marked(0.3)))
        assertNull(experimentalCanopyVolumeM3(-1.0, marked(0.3)))
        assertNull(experimentalCanopyVolumeM3(Double.NaN, marked(0.3)))
        assertNull(experimentalCanopyVolumeM3(2.0, marked(-0.3)))
        assertNull(experimentalCanopyVolumeM3(2.0, marked(0.3).copy(failure = WeedHeightFailure.ClippedBox)))
        assertNull(experimentalCanopyVolumeM3(Double.MAX_VALUE, marked(2.0)))
        assertEquals(0.0, experimentalCanopyVolumeM3(0.0, marked(0.0))!!, 0.0)
    }

    private fun marked(height: Double) = ExperimentalWeedHeight(WeedHeightSource.MarkedTopAndBase, heightMeters = height)
}
