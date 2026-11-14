package com.paperweed.weedscanner.ml

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FrameMotionTest {
    private val box = ModelDetection(0, 0.8f, 500f, 500f, 100f, 100f)

    @Test
    fun normalizedTranslationWorksAtDifferentVideoResolutions() {
        val motion = FrameMotion(1f, 0f, 0.1f, 0f, 1f, -0.05f)
        val first = motion.predict(box, 1000, 1000)!!.detection
        val second = motion.predict(box.copy(centerX = 1000f, centerY = 1000f), 2000, 2000)!!.detection
        assertEquals(600f, first.centerX, 0.001f)
        assertEquals(450f, first.centerY, 0.001f)
        assertEquals(1200f, second.centerX, 0.001f)
        assertEquals(900f, second.centerY, 0.001f)
    }

    @Test
    fun localFeaturesOverrideBackgroundParallax() {
        val points = listOf(
            MotionPoint(0.48f, 0.48f, 0.58f, 0.49f),
            MotionPoint(0.51f, 0.49f, 0.61f, 0.50f),
            MotionPoint(0.52f, 0.52f, 0.62f, 0.53f),
        )
        val motion = FrameMotion(1f, 0f, 0.2f, 0f, 1f, 0f, points, globalReliable = false)
        val predicted = motion.predict(box, 1000, 1000)!!.detection
        assertEquals(600f, predicted.centerX, 0.001f)
        assertEquals(510f, predicted.centerY, 0.001f)
    }

    @Test
    fun unreliableBackgroundCannotPropagateBoxWithoutLocalEvidence() {
        val motion = FrameMotion(1f, 0f, 0.2f, 0f, 1f, 0f, globalReliable = false)
        assertNull(motion.predict(box, 1000, 1000))
    }

    @Test
    fun trackingTimesKeepIntervalsWithinOneHundredMilliseconds() {
        for (interval in listOf(200_000L, 333_000L, 500_000L)) {
            val times = listOf(0L) + intermediateMotionTimes(0L, interval) + interval
            assertEquals(true, times.zipWithNext().all { (a, b) -> b > a && b - a <= 100_000L })
        }
    }
}
