package com.paperweed.weedscanner

import com.paperweed.weedscanner.guidance.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PreliminaryRecommendationEngineTest {
    @Test
    fun rawCountDoesNotProducePressureWithoutSurveyedGroundArea() {
        val result = PreliminaryRecommendationEngine().assess(
            monocotCount = 20,
            dicotCount = 0,
            totalCount = 20,
        )

        assertEquals("monocot", result.weedProfile)
        assertEquals("Not calculated", result.pressure)
        assertNull(result.weedDensityPerM2)
    }

    @Test
    fun densityUsesSurveyedGroundAreaRatherThanWeedCoveredArea() {
        val result = PreliminaryRecommendationEngine().assess(
            monocotCount = 8,
            dicotCount = 2,
            totalCount = 10,
            surveyedGroundAreaM2 = 4.0,
        )

        assertEquals("mixed", result.weedProfile)
        assertEquals("Not classified", result.pressure)
        assertEquals(2.5, result.weedDensityPerM2!!, 0.000001)
    }

    @Test
    fun validatedDensityThresholdsClassifyPressure() {
        val engine = PreliminaryRecommendationEngine(
            WeedDensityThresholds(
                lowMaximumWeedsPerM2 = 1.0,
                mediumMaximumWeedsPerM2 = 4.0,
            ),
        )

        assertEquals("Low", engine.assess(1, 0, 1, 2.0).pressure)
        assertEquals("Medium", engine.assess(4, 0, 4, 2.0).pressure)
        assertEquals("High", engine.assess(10, 0, 10, 2.0).pressure)
    }

    @Test
    fun zeroCountIsNotReportedAsLowPressure() {
        val result = PreliminaryRecommendationEngine().assess(
            monocotCount = 0,
            dicotCount = 0,
            totalCount = 0,
            surveyedGroundAreaM2 = 10.0,
        )

        assertEquals("no_weeds_detected", result.weedProfile)
        assertEquals("None detected", result.pressure)
        assertEquals(0.0, result.weedDensityPerM2!!, 0.0)
    }

    @Test
    fun invalidCountsAndAreaCannotCreateNegativeDensity() {
        val result = PreliminaryRecommendationEngine().assess(
            monocotCount = -2,
            dicotCount = -1,
            totalCount = -3,
            surveyedGroundAreaM2 = -5.0,
        )

        assertEquals("no_weeds_detected", result.weedProfile)
        assertEquals("None detected", result.pressure)
        assertNull(result.weedDensityPerM2)
    }
}
