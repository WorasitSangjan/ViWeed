package com.paperweed.weedscanner.ml

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The optional outline model replaces the colour rule per box; without it nothing changes (2026-11-12). */
class WeedMaskTest {
    private val box = ModelDetection(0, 0.9f, 500f, 500f, 200f, 100f)

    @Test fun cropAddsTheTrainingBorderAndStaysInsideTheFrame() {
        // 15% of 200 x 100 = 30 x 15 px on each side, as in tools/export_weed_crops.py.
        assertArrayEquals(intArrayOf(370, 435, 630, 565), segmentationCrop(box, 1080, 1920))
        // Box 0..100 x 0..50: + 15 x 7.5 px, clipped at the frame's top-left corner.
        assertArrayEquals(intArrayOf(0, 0, 115, 58), segmentationCrop(ModelDetection(0, 0.9f, 50f, 25f, 100f, 50f), 1080, 1920))
        assertNull(segmentationCrop(box.copy(centerX = Float.NaN), 1080, 1920))
    }

    @Test fun maskLooksUpTheModelPixelAndIsFalseOutsideTheCrop() {
        // 2 x 2 model: only the top-left quarter is weed.
        val mask = WeedMask(0, 0, 100, 100, 2, floatArrayOf(0.9f, 0.1f, 0.2f, 0.3f))
        assertTrue(mask.isWeed(10, 10))
        assertFalse(mask.isWeed(90, 10))
        assertFalse(mask.isWeed(10, 90))
        assertFalse(mask.isWeed(150, 10))
    }

    @Test fun withoutAnOutlineTheColourRuleCountsAsBefore() {
        val green = 0xFF208020.toInt()
        val soil = 0xFF806040.toInt()
        val row = IntArray(4) { if (it < 2) green else soil }
        val read: (Int, Int, Int, IntArray) -> Unit = { _, _, count, pixels -> row.copyInto(pixels, 0, 0, count) }
        val detection = ModelDetection(0, 0.9f, 2f, 0.5f, 4f, 1f)
        val colour = greenVegetationSamples(4, 1, listOf(detection), readRow = read).single()
        assertEquals(2, colour.rows.single().greenCount)
        // An outline that says every pixel is weed replaces the rule for that box.
        val outline = greenVegetationSamples(4, 1, listOf(detection), weedPixel = { _, _, _, _ -> true }, readRow = read).single()
        assertEquals(4, outline.rows.single().greenCount)
    }
}
