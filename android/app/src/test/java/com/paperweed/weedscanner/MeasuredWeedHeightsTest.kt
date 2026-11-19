package com.paperweed.weedscanner

import com.paperweed.weedscanner.guidance.*
import com.paperweed.weedscanner.reference.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Measured plant heights grouped like the label height answers (2026-11-13). */
class MeasuredWeedHeightsTest {
    private fun weed(id: Int, topCm: Double?, source: HeightSource? = HeightSource.Measured) =
        WeedRecord(id, 0, null, null, 0.01, topCm?.let { it / 2 }, source, topCm)

    @Test fun tooFewMeasuredWeedsGiveNoHeightGroup() {
        assertNull(MeasuredWeedHeights.from(List(9) { weed(it, 5.0) }))
    }

    @Test fun filledInHeightsDoNotCount() {
        val weeds = List(10) { weed(it, 5.0) } + List(20) { weed(100 + it, 30.0, HeightSource.Filled) }
        assertEquals(WeedHeight.Under3, MeasuredWeedHeights.from(weeds)!!.heightClass)
    }

    @Test fun tallestGroupWithTenPercentOfWeedsIsUsed() {
        // 3 in = 7.62 cm, 6 in = 15.24 cm. 1 of 20 over 6 in (5%) is not enough; 2 of 20 is.
        val one = List(17) { weed(it, 4.0) } + weed(17, 10.0) + weed(18, 10.0) + weed(19, 20.0)
        assertEquals(WeedHeight.ThreeToSix, MeasuredWeedHeights.from(one)!!.heightClass)
        val two = List(18) { weed(it, 4.0) } + weed(18, 20.0) + weed(19, 20.0)
        val heights = MeasuredWeedHeights.from(two)!!
        assertEquals(WeedHeight.Over6, heights.heightClass)
        assertEquals(18, heights.under3)
        assertEquals(2, heights.over6)
    }
}
