package com.paperweed.weedscanner.ml

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Unmeasured weeds get the middle height of similar measured weeds of the same type (2026-11-12). */
class FillVolumeTest {
    private fun measured(classIndex: Int, areaM2: Double, heightCm: Double) = CountedWeedSize(classIndex, areaM2, heightCm)

    @Test fun tooFewMeasuredWeedsFillsNothing() {
        val weeds = List(MinMeasuredForFill - 1) { measured(0, 0.01, 5.0) } + CountedWeedSize(0, 0.01, null)
        assertNull(fillVolume(weeds))
    }

    @Test fun unmeasuredWeedUsesSameTypeWeedsClosestInArea() {
        // 7 small dicots at 4 cm, 7 large dicots at 12 cm, 7 monocots at 30 cm; the unmeasured large dicot gets 12 cm.
        val weeds = List(7) { measured(0, 0.001, 4.0) } + List(7) { measured(0, 0.05, 12.0) } +
            List(7) { measured(1, 0.05, 30.0) } + CountedWeedSize(0, 0.05, null)
        val filled = fillVolume(weeds)!!
        val measuredCm3 = 7 * 0.001 * 10_000 * 4.0 + 7 * 0.05 * 10_000 * 12.0 + 7 * 0.05 * 10_000 * 30.0
        assertEquals((measuredCm3 + 0.05 * 10_000 * 12.0).toLong(), filled.volumeCm3)
        assertEquals(21, filled.measuredWeeds)
        assertEquals(1, filled.estimatedWeeds)
    }

    @Test fun weedsWithoutAreaAreLeftOut() {
        val weeds = List(10) { measured(0, 0.01, 5.0) } + CountedWeedSize(0, null, null)
        val filled = fillVolume(weeds)!!
        assertEquals(10 * 0.01 * 10_000 * 5.0, filled.volumeCm3.toDouble(), 0.5)
        assertEquals(0, filled.estimatedWeeds)
    }
}
