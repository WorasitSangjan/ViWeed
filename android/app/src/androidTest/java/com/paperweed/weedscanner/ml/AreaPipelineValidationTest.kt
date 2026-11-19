package com.paperweed.weedscanner.ml

import android.media.MediaMetadataRetriever
import androidx.test.platform.app.InstrumentationRegistry
import com.paperweed.weedscanner.RowMetadata
import com.paperweed.weedscanner.ScanQuality
import com.paperweed.weedscanner.measure.*
import com.paperweed.weedscanner.measure.AreaUnavailableCause
import com.paperweed.weedscanner.testOutput
import java.io.File
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AreaPipelineValidationTest {
    @Test
    fun calibrationFailuresDoNotChangeDetectionOrCounting() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val args = InstrumentationRegistry.getArguments()
        val source = File(checkNotNull(args.getString("sourceVideoPath")))
        val clip = testOutput("area_validation_clip.mp4")
        val startUs = args.getString("clipStartUs")?.toLong() ?: 24_000_000L
        val endUs = args.getString("clipEndUs")?.toLong() ?: 26_000_000L
        require(startUs >= 0 && endUs > startUs)
        copyVideoSection(source, clip, startUs, endUs)
        val valid = RowMetadata(cameraHeightMeters = "1.2", tiltDegrees = "55",
            horizontalFovDegrees = "53", verticalFovDegrees = "41", rowLengthMeters = "30", fovSource = "Manual input")
        val cases = listOf(
            Triple("valid_synthetic_calibration", valid, null),
            Triple("negative_tilt", valid.copy(tiltDegrees = "-55"), AreaUnavailableCause.CameraTilt),
            Triple("missing_tilt", valid.copy(tiltDegrees = ""), AreaUnavailableCause.CameraTilt),
            Triple("missing_fov", valid.copy(horizontalFovDegrees = ""), AreaUnavailableCause.FieldOfView),
            Triple("missing_height", valid.copy(cameraHeightMeters = ""), AreaUnavailableCause.CameraHeight),
            Triple("unconfirmed_fov", valid.copy(fovSource = "Camera default estimate"), AreaUnavailableCause.FieldOfView),
        )
        val reports = JSONArray()
        var expectedCounts: List<Int>? = null
        var expectedIdentities: List<String>? = null
        try {
            for ((name, metadata, failure) in cases) {
                val started = System.nanoTime()
                val result = VideoFrameAnalyzer(context).analyzeVideo(clip.absolutePath, ScanQuality.Standard, metadata)
                val output = File(checkNotNull(result.annotatedVideoPath))
                val diagnostics = File(output.parentFile, output.nameWithoutExtension + "_tracking.jsonl")
                try {
                    assertEquals("feature_motion_tracks_v19", result.countingMethod)
                    assertTrue(result.areaMethod.contains("v3"))
                    val counts = listOf(result.weedCount, result.monocotCount, result.dicotCount)
                    val records = diagnostics.readLines().map { JSONObject(it) }
                    val identities = records.map { frame ->
                        frame.getLong("timeUs").toString() + frame.getJSONArray("detections").toString()
                    }
                    assertTrue(records.all { it.getString("inferenceBackend") == "LiteRT GPU FP32" &&
                        it.getString("inputPreparation") == "pooled" })
                    if (failure == null) {
                        assertTrue("Use a fixture section containing detections", result.weedCount > 0)
                        if (result.areaM2 == null) {
                            assertEquals(setOf(AreaUnavailableCause.IncompleteView), result.areaUnavailableCauses)
                            assertNull(result.volumeCm3)
                        } else {
                            assertTrue(result.areaM2 > 0 && result.areaM2.isFinite())
                            assertTrue(result.areaUnavailableCauses.isEmpty())
                        }
                        expectedCounts = counts
                        expectedIdentities = identities
                    } else {
                        assertNull(result.areaM2)
                        assertEquals(setOf(failure), result.areaUnavailableCauses)
                        assertEquals(expectedCounts, counts)
                        assertEquals(expectedIdentities, identities)
                    }
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(output.absolutePath)
                        val frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST)
                        assertNotNull(frame)
                        frame?.recycle()
                    } finally { retriever.release() }
                    reports.put(JSONObject().put("name", name).put("frames", result.framesScanned)
                        .put("counts", JSONArray(counts)).put("areaM2", result.areaM2 ?: JSONObject.NULL)
                        .put("failures", JSONArray(result.areaUnavailableCauses.map { it.name }.sorted()))
                        .put("elapsedMs", (System.nanoTime() - started) / 1_000_000.0)
                        .put("stageMs", JSONObject().apply {
                            for (stage in listOf("decode", "tracking", "preprocess", "modelExecution", "postprocess", "counting", "export")) {
                                put(stage, records.sumOf { it.getJSONObject("timingMs").getDouble(stage) })
                            }
                        }))
                } finally { output.delete(); diagnostics.delete() }
            }
            testOutput("area_pipeline_validation.json").writeText(JSONObject()
                .put("sourceVideo", source.name).put("clipStartUs", startUs).put("clipEndUs", endUs)
                .put("cases", reports).put("passed", true)
                .put("note", "Synthetic calibration exercises implementation; not physical field accuracy.")
                .toString(2))
        } finally { clip.delete() }
    }
}
