package com.paperweed.weedscanner.ml

import com.paperweed.weedscanner.RowMetadata
import com.paperweed.weedscanner.measure.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeedSizeEstimatorTest {
    private val metadata = RowMetadata(
        cameraHeightMeters = "1",
        tiltDegrees = "90",
        horizontalFovDegrees = "90",
        verticalFovDegrees = "90",
        fovSource = "Manual input",
    )
    private val detection = ModelDetection(
        classIndex = 0,
        confidence = 0.8f,
        centerX = 500f,
        centerY = 500f,
        width = 100f,
        height = 100f,
    )

    @Test
    fun areaIsIndependentOfClassAndVolumeUsesThatSameArea() {
        val estimator = WeedSizeEstimator(metadata)

        val vegetation = samples(500.0, 3_500.0)
        val dicot = estimator.estimate(detection, 1000, 1000, 0, vegetation)
        val monocot = estimator.estimate(detection, 1000, 1000, 1, vegetation)

        assertEquals(0.014, dicot.areaM2!!, 0.000001)
        assertEquals(dicot.areaM2!!, monocot.areaM2!!, 0.000001)
        // Volume needs a measured height (MotionHeight, added by the tracker); no assumed class heights since 2026-11.
        assertNull(dicot.volumeCm3)
        assertNull(monocot.volumeCm3)
    }

    @Test
    fun cameraHeightScalesProjectedAreaByHeightSquared() {
        val vegetation = samples(500.0, 3_500.0)
        val oneMeter = WeedSizeEstimator(metadata).estimate(detection, 1000, 1000, 0, vegetation)
        val twoMeters = WeedSizeEstimator(metadata.copy(cameraHeightMeters = "2"))
            .estimate(detection, 1000, 1000, 0, vegetation)
        assertEquals(oneMeter.areaM2!! * 4, twoMeters.areaM2!!, 0.000001)
    }

    @Test
    fun invalidFrameCannotProduceAreaOrVolume() {
        val estimate = WeedSizeEstimator(metadata).estimate(detection, 0, 1000, 0, samples(500.0, 3_500.0))

        assertNull(estimate.areaM2)
        assertNull(estimate.volumeCm3)
        assertEquals(com.paperweed.weedscanner.measure.AreaUnavailableCause.InvalidFrame, estimate.areaUnavailableCause)
    }

    @Test
    fun greenCoverageScalesArea() {
        val estimator = WeedSizeEstimator(metadata)

        val sparse = estimator.estimate(detection, 1000, 1000, 0, samples(500.0, 2_500.0))
        val dense = estimator.estimate(detection, 1000, 1000, 0, samples(500.0, 5_000.0))

        assertEquals(sparse.areaM2!! * 2, dense.areaM2!!, 0.000001)
    }

    @Test
    fun lowerPixelsCoverLessGroundForTiltedCamera() {
        val tilted = WeedSizeEstimator(metadata.copy(tiltDegrees = "45", horizontalFovDegrees = "60", verticalFovDegrees = "60"))
        val upper = tilted.estimate(detection, 1000, 1000, 0, samples(350.0, 1_000.0))
        val lower = tilted.estimate(detection, 1000, 1000, 0, samples(750.0, 1_000.0))

        assertTrue(upper.areaM2!! > lower.areaM2!!)
    }

    @Test
    fun pixelsNearHorizonAreNotGivenAnArea() {
        val shallow = WeedSizeEstimator(metadata.copy(tiltDegrees = "12", horizontalFovDegrees = "60", verticalFovDegrees = "60"))
        val estimate = shallow.estimate(detection, 1000, 1000, 0, samples(100.0, 1_000.0))

        assertNull(estimate.areaM2)
        assertNull(estimate.volumeCm3)
        assertEquals(com.paperweed.weedscanner.measure.AreaUnavailableCause.NearHorizon, estimate.areaUnavailableCause)
    }

    @Test
    fun portraitVideoRotatesTheLensLongAxis() {
        val (horizontal, vertical) = frameFovDegrees(75.0, 60.0, 1080, 1920)

        assertEquals(75.0, vertical, 0.000001)
        assertTrue(horizontal < vertical)
        assertEquals(1080.0 / 1920.0,
            kotlin.math.tan(Math.toRadians(horizontal / 2.0)) /
                kotlin.math.tan(Math.toRadians(vertical / 2.0)), 0.000001)
    }

    @Test
    fun invalidMountingDataDoesNotUseSilentDefaults() {
        val invalid = WeedSizeEstimator(metadata.copy(cameraHeightMeters = "", tiltDegrees = "unknown"))

        assertNull(invalid.estimate(detection, 1000, 1000, 0, samples(500.0, 1_000.0)).areaM2)
    }

    private fun samples(pixelY: Double, greenPixelArea: Double) = GreenVegetationSamples(
        pixelAreaPerSample = greenPixelArea,
        rows = listOf(GreenSampleRow(pixelY, 1)),
    )
}
