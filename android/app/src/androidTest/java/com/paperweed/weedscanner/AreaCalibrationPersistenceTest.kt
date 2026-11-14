package com.paperweed.weedscanner

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test

class AreaCalibrationPersistenceTest {
    private val context = InstrumentationRegistry.getInstrumentation().context
    private val videoPrefs = context.getSharedPreferences("weedscanner_history", 0)
    private val analysisPrefs = context.getSharedPreferences("weedscanner_analysis_history", 0)
    private val valid = RowMetadata(cameraHeightMeters = "1", tiltDegrees = "58",
        horizontalFovDegrees = "60", verticalFovDegrees = "40", fovSource = "Manual input")

    @Test
    fun explicitMissingFovSurvivesBothHistoryStores() {
        try {
            for (metadata in listOf(valid.copy(horizontalFovDegrees = ""),
                valid.copy(verticalFovDegrees = ""), valid.copy(horizontalFovDegrees = "", verticalFovDegrees = ""))) {
                val loaded = roundTrip(metadata)
                loaded.forEach {
                    assertEquals(metadata.horizontalFovDegrees, it.horizontalFovDegrees)
                    assertEquals(metadata.verticalFovDegrees, it.verticalFovDegrees)
                    assertEquals(setOf(AreaUnavailableCause.FieldOfView), areaCalibrationIssues(it))
                }
            }
        } finally { clear() }
    }

    @Test
    fun legacyRecordsWithoutFovDoNotInventSeventyByFiftyFiveDegrees() {
        try {
            roundTrip(valid)
            val video = videoPrefs.getString("saved_videos", "")!!
            val analysis = analysisPrefs.getString("saved_analysis_records", "")!!
            videoPrefs.edit().putString("saved_videos", video.split('\u001F').take(8).joinToString("\u001F")).commit()
            analysisPrefs.edit().putString("saved_analysis_records", analysis.split('\u001F').take(35).joinToString("\u001F")).commit()
            for (metadata in listOf(VideoHistoryStore(context).load().single().metadata,
                AnalysisHistoryStore(context).load().single().metadata)) {
                assertEquals("", metadata.horizontalFovDegrees)
                assertEquals("", metadata.verticalFovDegrees)
                assertEquals(setOf(AreaUnavailableCause.FieldOfView), areaCalibrationIssues(metadata))
            }
        } finally { clear() }
    }

    @Test
    fun validDataIsPreservedAndSignedTiltIsNotSilentlyRewritten() {
        try {
            assertEquals(listOf(valid, valid), roundTrip(valid))
            roundTrip(valid.copy(tiltDegrees = "-58")).forEach {
                assertEquals("-58", it.tiltDegrees)
                assertEquals(setOf(AreaUnavailableCause.CameraTilt), areaCalibrationIssues(it))
            }
        } finally { clear() }
    }

    private fun roundTrip(metadata: RowMetadata): List<RowMetadata> {
        VideoHistoryStore(context).save(listOf(SavedRowVideo(1, "fixture.mp4", metadata, 1)))
        val result = AnalysisResult(weedCount = 0, monocotCount = 0, dicotCount = 0,
            framesScanned = 1, videoDurationSeconds = 1, avgDetectionsPerFrame = 0f,
            countingMethod = "test", scanQuality = "Standard", samplingRate = "3 fps",
            annotatedVideoPath = null, confidenceThreshold = 0.1f, modelInput = "", modelOutput = "")
        AnalysisHistoryStore(context).save(listOf(SavedAnalysisRecord(1, 1, "fixture.mp4", 1, metadata, result)))
        return listOf(VideoHistoryStore(context).load().single().metadata,
            AnalysisHistoryStore(context).load().single().metadata)
    }

    private fun clear() {
        videoPrefs.edit().clear().commit()
        analysisPrefs.edit().clear().commit()
    }
}
