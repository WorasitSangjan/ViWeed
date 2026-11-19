package com.paperweed.weedscanner.ml

import android.media.MediaMetadataRetriever
import androidx.test.platform.app.InstrumentationRegistry
import com.paperweed.weedscanner.ScanQuality
import com.paperweed.weedscanner.testOutput
import java.io.File
import kotlin.math.abs
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.opencv.android.OpenCVLoader
import org.opencv.core.Core
import org.opencv.core.Mat

class SharedDecoderTest {
    @Test(timeout = 600_000)
    fun compareCountsAndTrackIdsAtEveryQuality() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val source = File(InstrumentationRegistry.getArguments().getString("sourceVideoPath")!!)
        val clip = testOutput("shared_decoder_pipeline.mp4")
        copyVideoSection(source, clip, 24_000_000L, 28_000_000L)
        val report = JSONArray()
        try {
            for (quality in ScanQuality.entries) {
                val records = mutableListOf<List<JSONObject>>()
                for (shared in listOf(false, true)) {
                    val started = System.nanoTime()
                    val result = VideoFrameAnalyzer(context, useSharedDecoder = shared, useGpu = false)
                        .analyzeVideo(clip.absolutePath, quality)
                    val output = File(checkNotNull(result.annotatedVideoPath))
                    val diagnostics = File(output.parentFile, output.nameWithoutExtension + "_tracking.jsonl")
                    try {
                        val lines = diagnostics.readLines().map { JSONObject(it) }
                        assertTrue(lines.all { it.getString("decoder") == if (shared) "shared_sequential" else "frame_extraction" })
                        records += lines
                        val item = JSONObject().put("quality", quality.label).put("shared", shared)
                            .put("elapsedMs", (System.nanoTime() - started) / 1_000_000.0)
                            .put("frames", result.framesScanned).put("weedCount", result.weedCount)
                            .put("monocotCount", result.monocotCount).put("dicotCount", result.dicotCount)
                            .put("records", JSONArray(lines))
                            .put("stageMs", JSONObject().apply {
                                for (stage in listOf("decode", "tracking", "inference", "counting", "export")) {
                                    put(stage, lines.sumOf { it.getJSONObject("timingMs").getDouble(stage) })
                                }
                            })
                        report.put(item)
                        testOutput("shared_decoder_pipeline.json").writeText(report.toString(2))
                        val video = MediaMetadataRetriever()
                        try {
                            video.setDataSource(output.absolutePath)
                            val frame = video.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST)
                            assertTrue("Annotated video is unreadable", frame != null)
                            frame?.recycle()
                        } finally { video.release() }
                    } finally {
                        output.delete()
                        diagnostics.delete()
                    }
                }
                assertEquals(records[0].size, records[1].size)
                val mappedIds = mutableMapOf<Int, Int>()
                records[0].zip(records[1]).forEach { (original, shared) ->
                    assertEquals(original.getLong("timeUs"), shared.getLong("timeUs"))
                    assertEquals("Running count changed for ${quality.label}", original.getInt("count"), shared.getInt("count"))
                    val before = original.getJSONArray("detections")
                    val after = shared.getJSONArray("detections")
                    assertEquals("Detected box count changed", before.length(), after.length())
                    val remaining = (0 until after.length()).map { after.getJSONObject(it) }.toMutableList()
                    for (index in 0 until before.length()) {
                        val box = before.getJSONObject(index)
                        val match = remaining.maxByOrNull { other ->
                            if (box.getInt("class") != other.getInt("class")) -1.0 else box.overlap(other)
                        }!!
                        assertTrue("Detection changed for ${quality.label}", box.overlap(match) >= 0.98)
                        assertEquals(box.getInt("class"), match.getInt("class"))
                        assertEquals("New/continuing weed changed", box.getBoolean("new"), match.getBoolean("new"))
                        val id = box.getInt("id")
                        val mapped = mappedIds.getOrPut(id) { match.getInt("id") }
                        assertEquals("Weed identity changed across frames", mapped, match.getInt("id"))
                        assertEquals("Two original weeds were merged", mappedIds.size, mappedIds.values.toSet().size)
                        remaining.remove(match)
                    }
                }
            }
        } finally { clip.delete() }
    }

    @Test(timeout = 600_000)
    fun compareRealFramesAndMotionWithoutChangingTheModel() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val source = InstrumentationRegistry.getArguments().getString("sourceVideoPath")!!
        assertTrue(File(source).isFile)
        assertTrue(OpenCVLoader.initLocal())
        val retriever = MediaMetadataRetriever()
        val report = JSONArray()
        try {
            retriever.setDataSource(source)
            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            WeedModel(context, preferGpu = false).use { model ->
                TrackingFrameReader(source, rotation).use { shared ->
                    TrackingFrameReader(source, rotation).use { tracking ->
                        for (time in listOf(0L, 972_000L, 9_728_000L, 24_322_000L, 48_644_000L, 72_966_000L)) {
                            val legacyStarted = System.nanoTime()
                            val expected = checkNotNull(retriever.getFrameAtTime(time, MediaMetadataRetriever.OPTION_CLOSEST))
                            val expectedGray = checkNotNull(tracking.frameAt(time))
                            val legacyMs = (System.nanoTime() - legacyStarted) / 1_000_000.0
                            val sharedStarted = System.nanoTime()
                            val actual = checkNotNull(shared.detectionFrameAt(time))
                            val sharedMs = (System.nanoTime() - sharedStarted) / 1_000_000.0
                            val difference = Mat()
                            try {
                                assertEquals(expected.width, actual.bitmap.width)
                                assertEquals(expected.height, actual.bitmap.height)
                                Core.absdiff(expectedGray, actual.gray, difference)
                                assertEquals("Tracking pixels changed", 0.0, Core.norm(difference), 0.0)
                                val original = model.run(expected.toModelInput(model.inputShape).buffer).toDetections(0.1f)
                                val revised = model.run(actual.bitmap.toModelInput(model.inputShape).buffer).toDetections(0.1f)
                                val colorsExpected = IntArray(expected.width * expected.height)
                                val colorsActual = IntArray(colorsExpected.size)
                                expected.getPixels(colorsExpected, 0, expected.width, 0, 0, expected.width, expected.height)
                                actual.bitmap.getPixels(colorsActual, 0, expected.width, 0, 0, expected.width, expected.height)
                                val pixelError = colorsExpected.indices.sumOf { index ->
                                    (0..2).sumOf { channel ->
                                        abs((colorsExpected[index] ushr (channel * 8) and 255) -
                                            (colorsActual[index] ushr (channel * 8) and 255)).toLong()
                                    }
                                }.toDouble() / (colorsExpected.size * 3.0)
                                val entry = JSONObject().put("requestedUs", time).put("actualUs", actual.presentationTimeUs)
                                    .put("legacyDecodeMs", legacyMs).put("sharedDecodeMs", sharedMs)
                                    .put("rgbMeanAbsoluteError", pixelError).put("legacyConfig", expected.config.toString())
                                    .put("originalDetections", JSONArray(original.map { it.asJson() }))
                                    .put("sharedDetections", JSONArray(revised.map { it.asJson() }))
                                report.put(entry)
                                testOutput("shared_decoder_frames.json").writeText(report.toString(2))
                                assertEquals("Decoded RGB pixels changed", 0.0, pixelError, 0.0)
                                assertEquals("Detection output changed", original, revised)
                                assertEquals("Detection count changed at $time", original.size, revised.size)
                                assertEquals(original.groupingBy { it.classIndex }.eachCount(), revised.groupingBy { it.classIndex }.eachCount())
                            } finally {
                                expected.recycle()
                                actual.bitmap.recycle()
                                expectedGray.release()
                                actual.gray.release()
                                difference.release()
                            }
                        }
                    }
                }
            }
        } finally { retriever.release() }
    }
}

private fun ModelDetection.asJson(): JSONObject = JSONObject()
    .put("class", classIndex).put("confidence", confidence)
    .put("x", centerX).put("y", centerY).put("width", width).put("height", height)

private fun JSONObject.overlap(other: JSONObject): Double {
    val left = maxOf(getDouble("x") - getDouble("width") / 2, other.getDouble("x") - other.getDouble("width") / 2)
    val right = minOf(getDouble("x") + getDouble("width") / 2, other.getDouble("x") + other.getDouble("width") / 2)
    val top = maxOf(getDouble("y") - getDouble("height") / 2, other.getDouble("y") - other.getDouble("height") / 2)
    val bottom = minOf(getDouble("y") + getDouble("height") / 2, other.getDouble("y") + other.getDouble("height") / 2)
    val intersection = (right - left).coerceAtLeast(0.0) * (bottom - top).coerceAtLeast(0.0)
    val union = getDouble("width") * getDouble("height") + other.getDouble("width") * other.getDouble("height") - intersection
    return if (union > 0) intersection / union else 0.0
}
