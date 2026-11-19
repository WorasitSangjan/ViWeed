package com.paperweed.weedscanner.ml

import com.paperweed.weedscanner.RowMetadata
import com.paperweed.weedscanner.measure.*
import com.paperweed.weedscanner.measure.AreaUnavailableCause
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class GroundAreaGeometryTest {
    private val box = ModelDetection(0, 0.9f, 500f, 500f, 1000f, 1000f)
    private fun metadata(tilt: String = "90", height: String = "1", fov: String = "60") =
        RowMetadata(cameraHeightMeters = height, tiltDegrees = tilt,
            horizontalFovDegrees = fov, verticalFovDegrees = fov, fovSource = "Manual input")

    @Test
    fun pixelRowsMatchIndependentCornerProjectionAtMultipleTiltsAndResolutions() {
        for (size in listOf(10, 100, 1000)) for (tilt in listOf(35.0, 45.0, 58.0, 90.0)) {
            val left = size * 3 / 10
            val right = size * 7 / 10
            val top = size * 4 / 10
            val bottom = size * 7 / 10
            val samples = GreenVegetationSamples(1.0, (top until bottom).map {
                GreenSampleRow(it + 0.5, right - left, 0.4)
            })
            val actual = WeedSizeEstimator(metadata(tilt.toString(), "0.82"))
                .estimate(box, size, size, 0, samples).areaM2!!
            val points = listOf(left to top, right to top, right to bottom, left to bottom).map { (x, y) ->
                cornerGroundPoint(x, y, size, 0.82, tilt, 60.0)
            }
            val expected = polygonArea(points)
            assertEquals("$size pixels, $tilt degrees", expected, actual, 1e-10)
        }
    }

    @Test
    fun sameGroundPatchIsIndependentOfRasterResolution() {
        val areas = listOf(10, 100, 1000).map { size ->
            val samples = GreenVegetationSamples(1.0, (size * 4 / 10 until size * 7 / 10).map {
                GreenSampleRow(it + 0.5, size * 4 / 10, 0.4)
            })
            WeedSizeEstimator(metadata("58", "1.2")).estimate(box, size, size, 1, samples).areaM2!!
        }
        areas.forEach { assertEquals(areas.first(), it, 1e-10) }
    }

    @Test
    fun horizonGuardUsesActualGreenPixelRayAngleNotUnnormalizedDownComponent() {
        val estimator = WeedSizeEstimator(metadata("6", fov = "120"))
        val center = GreenVegetationSamples(1.0, listOf(GreenSampleRow(500.5, 1, 0.02)))
        val edge = GreenVegetationSamples(1.0, listOf(GreenSampleRow(500.5, 1, 0.99)))
        assertNotNull(estimator.estimate(box, 1000, 1000, 0, center).areaM2)
        assertEquals(AreaUnavailableCause.NearHorizon,
            estimator.estimate(box, 1000, 1000, 0, edge).areaUnavailableCause)
    }

    @Test
    fun negativeTiltAndOverflowHeightCannotGenerateAreaOrSurveyedArea() {
        val rows = GreenVegetationSamples(1.0, listOf(GreenSampleRow(500.5, 1)))
        for (bad in listOf(metadata("-58"), metadata(height = "1e200"))) {
            assertNull(WeedSizeEstimator(bad).estimate(box, 1000, 1000, 0, rows).areaM2)
            assertNull(estimateSurveyedGroundAreaM2(bad.copy(rowLengthMeters = "30"), 1000, 1000))
        }
    }

    @Test
    fun invalidPixelPositionsAreNotProjectedOutsideTheFrame() {
        for (row in listOf(GreenSampleRow(-1.0, 1), GreenSampleRow(1000.5, 1),
            GreenSampleRow(500.0, 1, Double.NaN), GreenSampleRow(500.0, 1, 1.1))) {
            assertEquals(AreaUnavailableCause.InvalidPixels,
                WeedSizeEstimator(metadata()).estimate(box, 1000, 1000, 0,
                    GreenVegetationSamples(1.0, listOf(row))).areaUnavailableCause)
        }
    }

    @Test
    fun zeroGreenPixelsRemainARealZeroEvenNearTheHorizon() {
        val result = WeedSizeEstimator(metadata("0")).estimate(box, 1000, 1000, 0,
            GreenVegetationSamples(1.0, listOf(GreenSampleRow(0.5, 0))))
        assertEquals(0.0, result.areaM2!!, 0.0)
        assertNull(result.volumeCm3) // volume needs a measured height (added by the tracker)
        assertNull(result.areaUnavailableCause)
    }

    @Test
    fun portraitAndLandscapeCenteredCropsHaveMatchingFootprintArea() {
        for ((width, height) in listOf(100 to 200, 200 to 100)) {
            val samples = GreenVegetationSamples(1.0, (0 until height).map { GreenSampleRow(it + 0.5, width, 1.0) })
            assertEquals(2.0, WeedSizeEstimator(metadata(fov = "90"))
                .estimate(box, width, height, 0, samples).areaM2!!, 1e-10)
        }
    }

    // Reference method intersects four pinhole rays with the ground, then uses polygon area.
    private fun cornerGroundPoint(x: Int, y: Int, size: Int, height: Double, tilt: Double, fov: Double): Pair<Double, Double> {
        val half = tan(Math.toRadians(fov / 2))
        val u = (2.0 * x / size - 1.0) * half
        val v = (2.0 * y / size - 1.0) * half
        val theta = Math.toRadians(tilt)
        val down = sin(theta) + v * cos(theta)
        return height * u / down to height * (cos(theta) - v * sin(theta)) / down
    }

    private fun polygonArea(points: List<Pair<Double, Double>>): Double =
        abs(points.indices.sumOf { i ->
            val next = points[(i + 1) % points.size]
            points[i].first * next.second - next.first * points[i].second
        }) / 2
}
