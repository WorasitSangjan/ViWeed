package com.paperweed.weedscanner.ml

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VegetationCoverageTest {
    @Test
    fun thinGreenPixelsAreMeasuredRatherThanMissedBySamplingGrid() {
        val pixels = IntArray(100 * 100) { if (it % 100 == 49) 0xff398339.toInt() else 0xff887057.toInt() }
        val result = measure(100, 100, pixels, listOf(box(50f, 50f, 100f, 100f)))
        assertEquals(1.0, result.single().pixelAreaPerSample, 0.0)
        assertEquals(100, result.single().rows.sumOf { it.greenCount })
        assertEquals(0.5, result.single().rows.first().pixelY, 0.0)
        assertEquals(0.02, result.single().rows.first().maxAbsNormalizedX!!, 1e-10)
    }

    @Test
    fun overlappingBoxesOwnEachGreenPixelOnlyOnce() {
        val result = measure(10, 10, IntArray(100) { 0xff398339.toInt() }, listOf(
            box(3f, 5f, 6f, 10f, 0.6f), box(7f, 5f, 6f, 10f, 0.9f),
        ))
        assertEquals(40, result[0].rows.sumOf { it.greenCount })
        assertEquals(60, result[1].rows.sumOf { it.greenCount })
        assertEquals(100, result.sumOf { samples -> samples.rows.sumOf { it.greenCount } })
    }

    @Test
    fun overlappingMasksConvertToUnionAreaInSquareMeters() {
        val boxes = listOf(box(3f, 5f, 6f, 10f), box(7f, 5f, 6f, 10f))
        val result = measure(10, 10, IntArray(100) { 0xff398339.toInt() }, boxes)
        val estimator = WeedSizeEstimator(com.paperweed.weedscanner.RowMetadata(
            cameraHeightMeters = "1", tiltDegrees = "90", horizontalFovDegrees = "90", verticalFovDegrees = "90",
            fovSource = "Manual input",
        ))
        val area = boxes.indices.sumOf { estimator.estimate(boxes[it], 10, 10, 0, result[it]).areaM2!! }
        assertEquals(4.0, area, 0.000001)
    }

    @Test
    fun pixelsOutsideFrameAndInvalidBoxesAreIgnored() {
        val result = measure(10, 10, IntArray(100) { 0xff398339.toInt() }, listOf(
            box(-1f, -1f, 4f, 4f), box(Float.NaN, 5f, 4f, 4f), box(20f, 20f, 4f, 4f),
        ))
        assertEquals(1, result[0].rows.sumOf { it.greenCount })
        assertEquals(0, result[1].rows.size)
        assertEquals(0, result[2].rows.size)
    }

    @Test
    fun greenLeafIsIncluded() {
        assertTrue(isLikelyGreenVegetation(0xff398339.toInt()))
    }

    @Test
    fun drySoilAndRedOverlayAreExcluded() {
        assertFalse(isLikelyGreenVegetation(0xff887057.toInt()))
        assertFalse(isLikelyGreenVegetation(0xffff3333.toInt()))
    }

    @Test
    fun neutralDarkPixelIsExcluded() {
        assertFalse(isLikelyGreenVegetation(0xff222222.toInt()))
    }

    private fun box(x: Float, y: Float, width: Float, height: Float, confidence: Float = 0.8f) =
        ModelDetection(0, confidence, x, y, width, height)

    private fun measure(width: Int, height: Int, pixels: IntArray, boxes: List<ModelDetection>) =
        greenVegetationSamples(width, height, boxes) { x, y, count, row ->
            pixels.copyInto(row, 0, y * width + x, y * width + x + count)
        }
}
