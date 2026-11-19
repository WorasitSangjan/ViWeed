package com.paperweed.weedscanner.ml

import android.media.MediaMetadataRetriever
import androidx.test.platform.app.InstrumentationRegistry
import com.paperweed.weedscanner.RowMetadata
import com.paperweed.weedscanner.ScanQuality
import com.paperweed.weedscanner.testOutput
import java.io.File
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DetectionQualityValidationTest {
    @Test
    fun allNewRatesProduceIncreasingCoverageAndPlayableVideos() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val source = File(checkNotNull(InstrumentationRegistry.getArguments().getString("sourceVideoPath")))
        val clip = testOutput("quality_validation_clip.mp4")
        copyVideoSection(source, clip, 51_000_000L, 54_000_000L)
        val metadata = RowMetadata(cameraHeightMeters = "1.2", tiltDegrees = "55",
            horizontalFovDegrees = "53", verticalFovDegrees = "41", fovSource = "Manual input")
        val report = JSONArray()
        var previousFrames = 0
        val metadataReader = MediaMetadataRetriever()
        val durationMillis = try {
            metadataReader.setDataSource(clip.absolutePath)
            metadataReader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toLong()
        } finally { metadataReader.release() }
        try {
            for (quality in ScanQuality.entries) {
                val started = System.nanoTime()
                val result = VideoFrameAnalyzer(context).analyzeVideo(clip.absolutePath, quality, metadata)
                val output = File(checkNotNull(result.annotatedVideoPath))
                val diagnostics = File(output.parentFile, output.nameWithoutExtension + "_tracking.jsonl")
                try {
                    assertEquals("feature_motion_tracks_v19", result.countingMethod)
                    assertEquals(quality.label, result.scanQuality)
                    assertEquals(minOf(quality.maxFrames, (durationMillis / quality.sampleIntervalMillis).toInt() + 1),
                        result.framesScanned)
                    assertEquals(String.format(Locale.US, "%.1f frames per sec, %d frames",
                        result.framesScanned / (durationMillis / 1000.0), result.framesScanned), result.samplingRate)
                    assertEquals(0.10f, result.confidenceThreshold)
                    assertTrue(result.framesScanned > previousFrames)
                    previousFrames = result.framesScanned
                    val records = diagnostics.readLines().map { JSONObject(it) }
                    assertEquals(result.framesScanned, records.size)
                    assertTrue(records.zipWithNext().all { (a, b) -> a.getLong("timeUs") < b.getLong("timeUs") })
                    assertTrue(records.all { it.getString("inferenceBackend") == "LiteRT GPU FP32" &&
                        it.getString("inputPreparation") == "pooled" })
                    assertEquals(result.weedCount, records.last().getInt("count"))
                    assertTrue("Fixture must exercise actual weeds", result.weedCount > 0)
                    assertNotNull(result.areaM2)
                    assertTrue("Fixture must exercise green-area projection", result.areaM2!! > 0.0)
                    val reader = MediaMetadataRetriever()
                    try {
                        reader.setDataSource(output.absolutePath)
                        val frame = reader.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST)
                        assertNotNull(frame)
                        frame?.recycle()
                    } finally { reader.release() }
                    report.put(JSONObject().put("quality", quality.label).put("fps", quality.fps)
                        .put("frames", result.framesScanned).put("maxFrames", quality.maxFrames)
                        .put("actualSamplingRate", result.samplingRate)
                        .put("count", result.weedCount).put("areaM2", result.areaM2)
                        .put("elapsedMs", (System.nanoTime() - started) / 1_000_000.0))
                } finally { output.delete(); diagnostics.delete() }
            }
            testOutput("quality_units_validation.json").writeText(JSONObject()
                .put("source", source.name).put("sectionSeconds", JSONArray(listOf(51, 54)))
                .put("clipDurationMillis", durationMillis)
                .put("passed", true).put("cases", report).toString(2))
        } finally { clip.delete() }
    }
}
