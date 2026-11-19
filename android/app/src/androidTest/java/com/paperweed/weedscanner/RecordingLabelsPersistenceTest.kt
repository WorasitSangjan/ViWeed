package com.paperweed.weedscanner

import com.paperweed.weedscanner.data.encodeLegacyRecordText
import com.paperweed.weedscanner.data.encodeLegacyVideos
import org.junit.Assert.assertEquals
import org.junit.Test

class RecordingLabelsPersistenceTest {
    private val result = AnalysisResult(0, 0, 0, framesScanned = 1, videoDurationSeconds = 1,
        avgDetectionsPerFrame = 0f, countingMethod = "test", scanQuality = "Fast", samplingRate = "3 fps",
        annotatedVideoPath = null, confidenceThreshold = 0.1f, modelInput = "", modelOutput = "")

    @Test fun labelsAndPastedSeparatorsSurviveStorage() {
        for (label in listOf("", "North vineyard", "Near \"gate\"\nEast\u001FWest\u001ESouth\u001D")) {
            val storage = testStorage()
            val metadata = RowMetadata(locationLabel = label, cameraHeightMeters = "0.82", tiltDegrees = "60",
                fovSource = "Manual input")
            val video = SavedRowVideo(100, "original.mp4", metadata, 1)
            val record = SavedAnalysisRecord(200_000_000, 100, "original.mp4", 1, metadata, result)
            storage.saveVideo(video)
            storage.saveDrive(record)
            assertEquals(video, storage.blocking { loadVideos() }.single())
            assertEquals(record, storage.blocking { loadDrives() }.single())
            assertEquals(video.title, storage.blocking { loadDrives() }.single().title)
        }
    }

    @Test fun oldHistoriesRetainBlockRowAndResultsWithoutInventingALabel() {
        val metadata = RowMetadata(block = "Block A", row = "4", fovSource = "Legacy/unknown")
        val video = encodeLegacyVideos(listOf(SavedRowVideo(100, "old.mp4", metadata, 1)))
        val drive = encodeLegacyRecordText(SavedAnalysisRecord(200, 100, "old.mp4", 1, metadata, result))
        // Saves from before the location label existed: 19 video slots, 62 drive slots.
        val storage = importedOldSaves(
            videosText = video.split('\u001F').take(19).joinToString("\u001F"),
            drivesText = drive.split('\u001F').take(62).joinToString("\u001F"),
        )
        val loadedVideo = storage.blocking { loadVideos() }.single()
        assertEquals(metadata, loadedVideo.metadata)
        assertEquals("Block A · Row 4", loadedVideo.title)
        val loadedDrive = storage.blocking { loadDrives() }.single()
        assertEquals(metadata, loadedDrive.metadata)
        assertEquals(result, loadedDrive.result)
    }
}
