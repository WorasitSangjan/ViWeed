package com.paperweed.weedscanner

import com.paperweed.weedscanner.data.encodeLegacyRecordText
import com.paperweed.weedscanner.data.encodeLegacyVideos
import com.paperweed.weedscanner.measure.*
import org.junit.Assert.assertEquals
import org.junit.Test

class AreaCalibrationPersistenceTest {
    private val valid = RowMetadata(cameraHeightMeters = "1", tiltDegrees = "58",
        horizontalFovDegrees = "60", verticalFovDegrees = "40", fovSource = "Manual input")
    private val result = AnalysisResult(weedCount = 0, monocotCount = 0, dicotCount = 0,
        framesScanned = 1, videoDurationSeconds = 1, avgDetectionsPerFrame = 0f,
        countingMethod = "test", scanQuality = "Standard", samplingRate = "3 fps",
        annotatedVideoPath = null, confidenceThreshold = 0.1f, modelInput = "", modelOutput = "")

    @Test
    fun explicitMissingFovSurvivesVideosAndDrives() {
        for (metadata in listOf(valid.copy(horizontalFovDegrees = ""),
            valid.copy(verticalFovDegrees = ""), valid.copy(horizontalFovDegrees = "", verticalFovDegrees = ""))) {
            roundTrip(metadata).forEach {
                assertEquals(metadata.horizontalFovDegrees, it.horizontalFovDegrees)
                assertEquals(metadata.verticalFovDegrees, it.verticalFovDegrees)
                assertEquals(setOf(AreaUnavailableCause.FieldOfView), areaCalibrationIssues(it))
            }
        }
    }

    @Test
    fun legacyRecordsWithoutFovDoNotInventSeventyByFiftyFiveDegrees() {
        // Saves from before the field of view was stored: 8 video slots, 35 drive slots.
        val video = encodeLegacyVideos(listOf(SavedRowVideo(1, "fixture.mp4", valid, 1)))
        val drive = encodeLegacyRecordText(SavedAnalysisRecord(1, 1, "fixture.mp4", 1, valid, result))
        val storage = importedOldSaves(
            videosText = video.split('\u001F').take(8).joinToString("\u001F"),
            drivesText = drive.split('\u001F').take(35).joinToString("\u001F"),
        )
        for (metadata in listOf(storage.blocking { loadVideos() }.single().metadata,
            storage.blocking { loadDrives() }.single().metadata)) {
            assertEquals("", metadata.horizontalFovDegrees)
            assertEquals("", metadata.verticalFovDegrees)
            assertEquals(setOf(AreaUnavailableCause.FieldOfView), areaCalibrationIssues(metadata))
        }
    }

    @Test
    fun validDataIsPreservedAndSignedTiltIsNotSilentlyRewritten() {
        assertEquals(listOf(valid, valid), roundTrip(valid))
        roundTrip(valid.copy(tiltDegrees = "-58")).forEach {
            assertEquals("-58", it.tiltDegrees)
            assertEquals(setOf(AreaUnavailableCause.CameraTilt), areaCalibrationIssues(it))
        }
    }

    private fun roundTrip(metadata: RowMetadata): List<RowMetadata> {
        val storage = testStorage()
        storage.saveVideo(SavedRowVideo(1, "fixture.mp4", metadata, 1))
        storage.saveDrive(SavedAnalysisRecord(1, 1, "fixture.mp4", 1, metadata, result))
        return listOf(storage.blocking { loadVideos() }.single().metadata, storage.blocking { loadDrives() }.single().metadata)
    }
}
