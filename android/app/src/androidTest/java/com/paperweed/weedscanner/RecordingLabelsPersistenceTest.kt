package com.paperweed.weedscanner

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test

class RecordingLabelsPersistenceTest {
    // These preferences belong to the test package, not the user's app.
    private val context = InstrumentationRegistry.getInstrumentation().context
    private val videoPrefs = context.getSharedPreferences("weedscanner_history", 0)
    private val analysisPrefs = context.getSharedPreferences("weedscanner_analysis_history", 0)
    private val result = AnalysisResult(0, 0, 0, framesScanned = 1, videoDurationSeconds = 1,
        avgDetectionsPerFrame = 0f, countingMethod = "test", scanQuality = "Fast", samplingRate = "3 fps",
        annotatedVideoPath = null, confidenceThreshold = 0.1f, modelInput = "", modelOutput = "")

    @Test fun labelsAndPastedSeparatorsSurviveBothStores() {
        try {
            for (label in listOf("", "North vineyard", "Near \"gate\"\nEast\u001FWest\u001ESouth\u001D")) {
                val metadata = RowMetadata(locationLabel = label, cameraHeightMeters = "0.82", tiltDegrees = "60",
                    fovSource = "Manual input")
                val video = SavedRowVideo(100, "original.mp4", metadata, 1)
                val record = SavedAnalysisRecord(200_000_000, 100, "original.mp4", 1, metadata, result)
                VideoHistoryStore(context).save(listOf(video))
                AnalysisHistoryStore(context).save(listOf(record))
                assertEquals(video, VideoHistoryStore(context).load().single())
                assertEquals(record, AnalysisHistoryStore(context).load().single())
                assertEquals(video.title, AnalysisHistoryStore(context).load().single().title)
            }
        } finally { clear() }
    }

    @Test fun oldHistoriesRetainBlockRowAndResultsWithoutInventingALabel() {
        try {
            val metadata = RowMetadata(block = "Block A", row = "4", fovSource = "Legacy/unknown")
            VideoHistoryStore(context).save(listOf(SavedRowVideo(100, "old.mp4", metadata, 1)))
            AnalysisHistoryStore(context).save(listOf(SavedAnalysisRecord(200, 100, "old.mp4", 1, metadata, result)))
            val rawVideo = videoPrefs.getString("saved_videos", "")!!
            val rawAnalysis = analysisPrefs.getString("saved_analysis_records", "")!!
            videoPrefs.edit().putString("saved_videos", rawVideo.split('\u001F').take(19).joinToString("\u001F")).commit()
            analysisPrefs.edit().putString("saved_analysis_records", rawAnalysis.split('\u001F').take(62).joinToString("\u001F")).commit()
            assertEquals(metadata, VideoHistoryStore(context).load().single().metadata)
            assertEquals("Block A · Row 4", VideoHistoryStore(context).load().single().title)
            assertEquals(metadata, AnalysisHistoryStore(context).load().single().metadata)
            assertEquals(result, AnalysisHistoryStore(context).load().single().result)
        } finally { clear() }
    }

    private fun clear() {
        videoPrefs.edit().clear().commit()
        analysisPrefs.edit().clear().commit()
    }
}
