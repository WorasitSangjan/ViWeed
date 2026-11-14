package com.paperweed.weedscanner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanQualityTest {
    @Test
    fun qualitiesUseThreeFiveAndEightFramesPerSecond() {
        for ((quality, fps) in listOf(ScanQuality.Fast to 3, ScanQuality.Standard to 5, ScanQuality.High to 8)) {
            assertEquals(fps, quality.fps)
            assertEquals("$fps frames per second", quality.framesPerSecond)
            assertEquals((1000.0 / fps).toLong(), quality.sampleIntervalMillis)
            assertEquals(fps * 300, quality.maxFrames)
            assertTrue(quality.samplingRate.contains("$fps frames per sec"))
        }
        assertTrue(ScanQuality.Fast.maxFrames < ScanQuality.Standard.maxFrames)
        assertTrue(ScanQuality.Standard.maxFrames < ScanQuality.High.maxFrames)
    }
}
