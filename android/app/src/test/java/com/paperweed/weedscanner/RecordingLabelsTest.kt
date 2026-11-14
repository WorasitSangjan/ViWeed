package com.paperweed.weedscanner

import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

class RecordingLabelsTest {
    @Test fun newSetupHasNoInventedLocation() {
        val metadata = RowMetadata()
        assertEquals("", metadata.locationLabel)
        assertEquals("", metadata.block)
        assertEquals("", metadata.row)
        assertEquals("New video", metadata.title)
    }

    @Test fun labelWinsWithoutChangingStoredText() {
        val metadata = RowMetadata(block = "Block A", row = "4", locationLabel = "  Near the gate  ")
        assertEquals("Near the gate", metadata.title)
        assertEquals("  Near the gate  ", metadata.locationLabel)
        assertEquals("Block A", metadata.block)
    }

    @Test fun legacyAndPartiallyFilledLocationsHaveCleanTitles() {
        assertEquals("Block A · Row 4", RowMetadata(block = "Block A", row = "4").title)
        assertEquals("West", RowMetadata(block = "West", row = " ", locationLabel = " ").title)
        assertEquals("Row 12", RowMetadata(row = "12").title)
        assertEquals("New video", RowMetadata(block = " ", row = " ").title)
    }

    @Test fun automaticNameUsesSaveTimeAndDoesNotChangeFileIdentity() {
        val originalZone = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
            val video = SavedRowVideo(0L, "/videos/import_original.mp4", RowMetadata(), 10)
            assertEquals("Video Jan 1, 1970 12:00 AM", video.title)
            assertEquals(video.title, video.metadata.displayTitle(video.id))
            assertEquals("/videos/import_original.mp4", video.filePath)
            assertEquals("", video.metadata.locationLabel)
        } finally {
            TimeZone.setDefault(originalZone)
        }
    }
}
