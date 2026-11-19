package com.paperweed.weedscanner

import com.paperweed.weedscanner.guidance.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GroundCoverageSafetyTest {
    @Test fun invalidInputsStayUnavailableRatherThanBecomingZero() {
        for (canopy in listOf(null, -1.0, Double.NaN, Double.POSITIVE_INFINITY)) {
            assertNull(assessGroundCoverage(canopy, 100.0, null).percentGroundCover)
        }
        for (ground in listOf(null, -1.0, 0.0, Double.NaN, Double.POSITIVE_INFINITY)) {
            assertNull(assessGroundCoverage(1.0, ground, null).percentGroundCover)
        }
    }

    @Test fun inconsistentInputsAreRejectedEvenWithHypotheticalThresholds() {
        val result = assessGroundCoverage(3.0, 2.0, WeedCoverageThresholds(0.5, 1.5))
        assertNull(result.percentGroundCover)
        assertEquals("inconsistent_area", result.tier)
    }

    @Test fun zeroAndFullCoverageAreValidAndExtremeRatiosStayFinite() {
        assertEquals(0.0, assessGroundCoverage(0.0, 100.0, null).percentGroundCover!!, 0.0)
        for (area in listOf(100.0, Double.MAX_VALUE, Double.MIN_VALUE)) {
            val percent = assessGroundCoverage(area, area, null).percentGroundCover!!
            assertTrue(percent.isFinite())
            assertEquals(100.0, percent, 0.0)
        }
    }

    @Test fun invalidThresholdConfigurationsCannotBeCreated() {
        for ((low, high) in listOf(Double.NaN to 10.0, 1.0 to Double.POSITIVE_INFINITY,
            -1.0 to 10.0, 10.0 to 5.0, 1.0 to 101.0)) {
            assertTrue(runCatching { WeedCoverageThresholds(low, high) }.isFailure)
        }
    }
}
