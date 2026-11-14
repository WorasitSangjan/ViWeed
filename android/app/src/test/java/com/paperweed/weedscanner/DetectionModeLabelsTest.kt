package com.paperweed.weedscanner

import org.junit.Assert.assertEquals
import org.junit.Test

class DetectionModeLabelsTest {
    @Test fun friendlyNamesKeepExistingStorageAndSamplingSettings() {
        val expected = listOf(
            Triple(ScanQuality.Fast, "Quick check", 333L to 900),
            Triple(ScanQuality.Standard, "Standard check", 200L to 1500),
            Triple(ScanQuality.High, "Thorough check", 125L to 2400),
        )
        expected.forEach { (mode, name, settings) ->
            assertEquals(name, mode.displayLabel)
            assertEquals(settings.first, mode.sampleIntervalMillis)
            assertEquals(settings.second, mode.maxFrames)
        }
        assertEquals(listOf("Fast", "Standard", "High"), ScanQuality.entries.map { it.label })
    }

    @Test fun savedAndNewNamesDisplayConsistentlyWithoutGuessingUnknownValues() {
        ScanQuality.entries.forEach {
            assertEquals(it.displayLabel, it.label.toDetectionModeLabel())
            assertEquals(it.displayLabel, it.displayLabel.toDetectionModeLabel())
        }
        assertEquals("Custom mode", "Custom mode".toDetectionModeLabel())
    }
}
