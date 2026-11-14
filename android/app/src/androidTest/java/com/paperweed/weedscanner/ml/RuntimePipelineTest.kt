package com.paperweed.weedscanner.ml

import android.media.MediaMetadataRetriever
import android.os.PowerManager
import android.os.Debug
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import com.paperweed.weedscanner.RowMetadata
import com.paperweed.weedscanner.ScanQuality
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import kotlin.math.abs

class RuntimePipelineTest {
    @Test(timeout = 1_200_000)
    fun captureOriginalPipeline() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val report = runCases(preferGpu = false)
        File(context.filesDir, "runtime_pipeline_baseline.json").writeText(report.toString(2))
    }

    @Test(timeout = 600_000)
    fun validateGpuAgainstOriginalPipeline() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val baseline = JSONObject(File(context.filesDir, "runtime_pipeline_baseline.json").readText())
        val pooled = InstrumentationRegistry.getArguments().getString("pooledInput") == "true"
        val revised = runCases(preferGpu = true, pooledInput = pooled)
        val comparison = JSONObject().put("baseline", baseline).put("gpu", revised)
        File(context.filesDir, "runtime_pipeline_comparison.json").writeText(comparison.toString(2))
        val originalCases = baseline.getJSONArray("cases")
        val gpuCases = revised.getJSONArray("cases")
        assertEquals(originalCases.length(), gpuCases.length())
        for (caseIndex in 0 until originalCases.length()) {
            val before = originalCases.getJSONObject(caseIndex)
            val after = gpuCases.getJSONObject(caseIndex)
            assertEquals(before.getString("name"), after.getString("name"))
            for (key in listOf("frames", "weedCount", "monocotCount", "dicotCount")) {
                assertEquals("$key changed for ${before.getString("name")}", before.getInt(key), after.getInt(key))
            }
            assertEquals(before.getJSONArray("areaUnavailableCauses").toString(), after.getJSONArray("areaUnavailableCauses").toString())
            for (key in listOf("areaM2", "volumeCm3")) {
                assertEquals("Availability changed for $key", before.isNull(key), after.isNull(key))
                if (!before.isNull(key)) {
                    val value = before.getDouble(key)
                    assertEquals("$key changed", value, after.getDouble(key), maxOf(1e-5, abs(value) * 0.01))
                }
            }
            val originalFrames = before.getJSONArray("records")
            val gpuFrames = after.getJSONArray("records")
            assertEquals(originalFrames.length(), gpuFrames.length())
            val mappedIds = mutableMapOf<Int, Int>()
            for (frameIndex in 0 until originalFrames.length()) {
                val original = originalFrames.getJSONObject(frameIndex)
                val gpu = gpuFrames.getJSONObject(frameIndex)
                assertEquals("GPU must actually run", "LiteRT GPU FP32", gpu.getString("inferenceBackend"))
                assertEquals("No silent fallback in parity test", "", gpu.getString("gpuFallbackReason"))
                if (pooled) assertEquals("Input cache must actually run", "pooled", gpu.getString("inputPreparation"))
                assertEquals(original.getLong("timeUs"), gpu.getLong("timeUs"))
                assertEquals("Running count changed", original.getInt("count"), gpu.getInt("count"))
                val originalBoxes = original.getJSONArray("detections")
                val gpuBoxes = gpu.getJSONArray("detections")
                assertEquals("Detection count changed", originalBoxes.length(), gpuBoxes.length())
                val remaining = (0 until gpuBoxes.length()).map { gpuBoxes.getJSONObject(it) }.toMutableList()
                for (boxIndex in 0 until originalBoxes.length()) {
                    val box = originalBoxes.getJSONObject(boxIndex)
                    val match = checkNotNull(remaining.maxByOrNull { candidate ->
                        if (candidate.getInt("class") == box.getInt("class")) box.runtimeOverlap(candidate) else -1.0
                    })
                    assertEquals(box.getInt("class"), match.getInt("class"))
                    assertTrue("Detection box changed", box.runtimeOverlap(match) >= 0.99)
                    assertEquals(box.getDouble("confidence"), match.getDouble("confidence"), 0.005)
                    assertEquals("New/continuing weed changed", box.getBoolean("new"), match.getBoolean("new"))
                    val mapped = mappedIds.getOrPut(box.getInt("id")) { match.getInt("id") }
                    assertEquals("Weed identity changed across frames", mapped, match.getInt("id"))
                    assertEquals("Two original weeds were merged", mappedIds.size, mappedIds.values.toSet().size)
                    remaining.remove(match)
                }
            }
        }
        comparison.put("parityPassed", true)
        File(context.filesDir, "runtime_pipeline_comparison.json").writeText(comparison.toString(2))
    }

    @Test
    fun runtimeFailureRetriesSameFrameOnCpu() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val source = checkNotNull(InstrumentationRegistry.getArguments().getString("sourceVideoPath"))
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(source)
            val bitmap = checkNotNull(retriever.getFrameAtTime(24_322_000L, MediaMetadataRetriever.OPTION_CLOSEST))
            try {
                WeedModel(context, preferGpu = false).use { cpu ->
                    WeedModel(context).use { model ->
                        val input = bitmap.toModelInput(cpu.inputShape)
                        val expected = cpu.run(input.buffer).toDetections(0.10f, cpu.hasRawOneToOneOutput)
                        input.buffer.rewind()
                        model.run(input.buffer)
                        assertEquals("LiteRT GPU FP32", model.backendName)
                        // Trigger a safe Java failure after a real GPU run, leaving native handles intact.
                        val backendField = WeedModel::class.java.getDeclaredField("backend").apply { isAccessible = true }
                        val backend = backendField.get(model)
                        backend.javaClass.getDeclaredField("nhwc").apply { isAccessible = true }
                            .set(backend, FloatArray(1))
                        input.buffer.rewind()
                        val actual = model.run(input.buffer).toDetections(0.10f, model.hasRawOneToOneOutput)
                        assertEquals("LiteRT CPU", model.backendName)
                        assertTrue(model.fallbackReason.contains("IndexOutOfBounds"))
                        assertEquals(expected, actual)
                        input.buffer.rewind()
                        assertEquals(expected, model.run(input.buffer).toDetections(0.10f, model.hasRawOneToOneOutput))
                    }
                }
            } finally { bitmap.recycle() }
        } finally { retriever.release() }
    }

    @Test
    fun recordActiveGpuMemory() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val source = checkNotNull(InstrumentationRegistry.getArguments().getString("sourceVideoPath"))
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(source)
            val bitmap = checkNotNull(retriever.getFrameAtTime(24_322_000L, MediaMetadataRetriever.OPTION_CLOSEST))
            try {
                WeedModel(context).use { model ->
                    val input = bitmap.toModelInput(model.inputShape)
                    val boxes = model.run(input.buffer).toDetections(0.10f, model.hasRawOneToOneOutput)
                    assertEquals("LiteRT GPU FP32", model.backendName)
                    val memory = Debug.MemoryInfo()
                    Debug.getMemoryInfo(memory)
                    File(context.filesDir, "runtime_gpu_memory.json").writeText(JSONObject()
                        .put("backend", model.backendName).put("detections", boxes.size)
                        .put("processPssKb", memory.totalPss).put("memoryStatsKb", JSONObject(memory.memoryStats))
                        .put("nativeHeapAllocatedBytes", Debug.getNativeHeapAllocatedSize())
                        .put("note", "Active-model process snapshot, not a peak or complete GPU-memory measurement")
                        .toString(2))
                }
            } finally { bitmap.recycle() }
        } finally { retriever.release() }
    }

    @Test
    fun defaultPipelineUsesGpu() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val source = File(checkNotNull(InstrumentationRegistry.getArguments().getString("sourceVideoPath")))
        val clip = File(context.cacheDir, "runtime_default_smoke.mp4")
        copyVideoSection(source, clip, 24_000_000L, 26_000_000L)
        try {
            val result = VideoFrameAnalyzer(context).analyzeVideo(clip.absolutePath)
            val output = File(checkNotNull(result.annotatedVideoPath))
            val diagnostics = File(output.parentFile, output.nameWithoutExtension + "_tracking.jsonl")
            try {
                assertTrue(result.framesScanned > 0)
                assertEquals(ScanQuality.Standard.label, result.scanQuality)
                assertEquals(0.10f, result.confidenceThreshold, 0f)
                val records = diagnostics.readLines().map { JSONObject(it) }
                assertTrue(records.all { it.getString("inferenceBackend") == "LiteRT GPU FP32" })
                assertTrue(records.all { it.getString("inputPreparation") == "pooled" })
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(output.absolutePath)
                    val frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST)
                    assertTrue(frame != null)
                    frame?.recycle()
                } finally { retriever.release() }
            } finally {
                output.delete()
                diagnostics.delete()
            }
        } finally { clip.delete() }
    }

    @Test
    fun missingGpuAssetFallsBackToOriginalCpu() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val source = checkNotNull(InstrumentationRegistry.getArguments().getString("sourceVideoPath"))
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(source)
            val bitmap = checkNotNull(retriever.getFrameAtTime(24_322_000L, MediaMetadataRetriever.OPTION_CLOSEST))
            try {
                WeedModel(context, preferGpu = false).use { cpu ->
                    WeedModel(context, preferGpu = true, gpuAssetPath = "models/missing_gpu_test.tflite").use { fallback ->
                        assertEquals("LiteRT CPU", fallback.backendName)
                        assertTrue(fallback.fallbackReason.isNotBlank())
                        val input = bitmap.toModelInput(cpu.inputShape)
                        val expected = cpu.run(input.buffer).toDetections(0.10f, cpu.hasRawOneToOneOutput)
                        input.buffer.rewind()
                        val actual = fallback.run(input.buffer).toDetections(0.10f, fallback.hasRawOneToOneOutput)
                        assertEquals(expected, actual)
                    }
                }
            } finally { bitmap.recycle() }
        } finally { retriever.release() }
    }

    private fun runCases(preferGpu: Boolean, pooledInput: Boolean = false): JSONObject {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val source = File(checkNotNull(InstrumentationRegistry.getArguments().getString("sourceVideoPath")))
        check(source.isFile)
        val power = context.getSystemService(PowerManager::class.java)
        val cases = JSONArray()
        val report = JSONObject().put("source", source.name).put("cases", cases)
            .put("thermalBefore", power.currentThermalStatus)
            .put("pooledInput", pooledInput)
        // Synthetic calibration is shared by both runs; this validates parity, not real-world accuracy.
        val metadata = RowMetadata(cameraHeightMeters = "1.2", tiltDegrees = "55",
            rowLengthMeters = "30", horizontalFovDegrees = "53", verticalFovDegrees = "41", fovSource = "Manual input")
        for (startUs in listOf(24_000_000L, 48_000_000L, -1L)) {
            val clip = if (startUs < 0) source else File(context.cacheDir, "runtime_pipeline_$startUs.mp4")
            if (startUs >= 0) copyVideoSection(source, clip, startUs, startUs + 4_000_000L)
            try {
                val qualities = if (startUs < 0) listOf(ScanQuality.Fast) else ScanQuality.entries
                for (quality in qualities) {
                    val started = System.nanoTime()
                    val result = VideoFrameAnalyzer(context, useGpu = preferGpu, usePooledInput = pooledInput)
                        .analyzeVideo(clip.absolutePath, quality, metadata)
                    val output = File(checkNotNull(result.annotatedVideoPath))
                    val diagnostics = File(output.parentFile, output.nameWithoutExtension + "_tracking.jsonl")
                    try {
                        val lines = diagnostics.readLines().map { JSONObject(it) }
                        val entry = JSONObject().put("name", "$startUs/${quality.label}")
                            .put("elapsedMs", (System.nanoTime() - started) / 1_000_000.0)
                            .put("frames", result.framesScanned).put("weedCount", result.weedCount)
                            .put("monocotCount", result.monocotCount).put("dicotCount", result.dicotCount)
                            .put("areaM2", result.areaM2 ?: JSONObject.NULL)
                            .put("volumeCm3", result.volumeCm3 ?: JSONObject.NULL)
                            .put("areaUnavailableCauses", JSONArray(result.areaUnavailableCauses.map { it.name }.sorted()))
                            .put("records", JSONArray(lines))
                            .put("stageMs", JSONObject().apply {
                                for (stage in listOf("decode", "tracking", "inference", "counting", "export")) {
                                    put(stage, lines.sumOf { it.getJSONObject("timingMs").getDouble(stage) })
                                }
                                for (stage in listOf("preprocess", "modelExecution", "postprocess")) {
                                    if (lines.all { it.getJSONObject("timingMs").has(stage) }) {
                                        put(stage, lines.sumOf { it.getJSONObject("timingMs").getDouble(stage) })
                                    }
                                }
                            })
                        cases.put(entry)
                        File(context.filesDir, "runtime_pipeline_progress.json").writeText(report.toString(2))
                        val video = MediaMetadataRetriever()
                        try {
                            video.setDataSource(output.absolutePath)
                            val first = video.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST)
                            val last = video.getFrameAtTime((result.videoDurationSeconds * 1_000_000L - 500_000L).coerceAtLeast(0),
                                MediaMetadataRetriever.OPTION_CLOSEST)
                            assertTrue("Annotated video must remain readable", first != null && last != null)
                            first?.recycle()
                            last?.recycle()
                        } finally { video.release() }
                        Log.i("RuntimePipeline", "${entry.getString("name")}: ${result.framesScanned} frames, ${result.weedCount} weeds")
                    } finally {
                        output.delete()
                        diagnostics.delete()
                    }
                }
            } finally { if (startUs >= 0) clip.delete() }
        }
        report.put("thermalAfter", power.currentThermalStatus)
        return report
    }
}

private fun JSONObject.runtimeOverlap(other: JSONObject): Double {
    val left = maxOf(getDouble("x") - getDouble("width") / 2, other.getDouble("x") - other.getDouble("width") / 2)
    val right = minOf(getDouble("x") + getDouble("width") / 2, other.getDouble("x") + other.getDouble("width") / 2)
    val top = maxOf(getDouble("y") - getDouble("height") / 2, other.getDouble("y") - other.getDouble("height") / 2)
    val bottom = minOf(getDouble("y") + getDouble("height") / 2, other.getDouble("y") + other.getDouble("height") / 2)
    val intersection = (right - left).coerceAtLeast(0.0) * (bottom - top).coerceAtLeast(0.0)
    val union = getDouble("width") * getDouble("height") + other.getDouble("width") * other.getDouble("height") - intersection
    return if (union > 0) intersection / union else 0.0
}
