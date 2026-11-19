package com.paperweed.weedscanner.ml

import android.media.MediaMetadataRetriever
import android.os.Build
import android.os.PowerManager
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import com.paperweed.weedscanner.testOutput
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Test

class InferenceBenchmarkTest {
    @Test
    fun compareCompiledRuntimeOutputs() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val root = File(context.filesDir, "runtime_benchmark_inputs")
        val baseline = JSONObject(File(root, "baseline.json").readText())
        val referenceJson = baseline.getJSONArray("referenceDetections")
        val references = (0 until referenceJson.length()).map { index ->
            val boxes = referenceJson.getJSONArray(index)
            (0 until boxes.length()).map { boxIndex ->
                val box = boxes.getJSONArray(boxIndex)
                ModelDetection.fromCorners(box.getInt(5), box.getDouble(4).toFloat(),
                    box.getDouble(0).toFloat(), box.getDouble(1).toFloat(),
                    box.getDouble(2).toFloat(), box.getDouble(3).toFloat())
            }
        }
        val reports = JSONArray()
        val directories = checkNotNull(File(root, "compiled_results").listFiles())
            .filter { it.isDirectory && File(it, "report.json").isFile }.sortedBy { it.name }
        check(directories.isNotEmpty())
        for (directory in directories) {
            val report = JSONObject(File(directory, "report.json").readText())
            report.put("configuration", directory.name)
            if (report.optString("status") == "ok") {
                val counts = JSONArray()
                var mismatches = 0
                repeat(2) { round ->
                    references.forEachIndexed { index, reference ->
                        val bytes = File(directory, "output_${round}_$index.bin").readBytes()
                        val floats = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
                        check(floats.capacity() == 1800 || floats.capacity() == 113400)
                        val rows = Array(floats.capacity() / 6) { FloatArray(6).apply { floats.get(this) } }
                        val detections = arrayOf(rows).toDetections(0.10f, rows.size == 18900)
                        if (round == 0) counts.put(detections.size)
                        if (!sameDetections(reference, detections)) mismatches++
                    }
                }
                report.put("detectionsPerFrame", counts).put("mismatchedFrames", mismatches)
                    .put("comparison", "Production Kotlin decoder: same counts/classes, IoU >= 0.99, confidence delta <= 0.005")
            }
            reports.put(report)
        }
        File(root, "compiled_comparison.json").writeText(JSONObject()
            .put("baseline", baseline).put("runs", reports).toString(2))
    }

    @Test(timeout = 600_000)
    fun compareSameRealVideoFrames() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val sourcePath = InstrumentationRegistry.getArguments().getString("sourceVideoPath")
            ?: error("Pass sourceVideoPath for a video already on the test phone")
        check(File(sourcePath).isFile) { "Benchmark source video is missing" }
        val power = context.getSystemService(PowerManager::class.java)
        fun thermalStatus(): Int? = if (Build.VERSION.SDK_INT >= 29) power.currentThermalStatus else null
        val reportFile = testOutput("inference_benchmark.json")
        val runs = JSONArray()
        val report = JSONObject()
            .put("device", "${Build.MANUFACTURER} ${Build.MODEL}")
            .put("sdk", Build.VERSION.SDK_INT)
            .put("sourceVideo", sourcePath)
            .put("confidenceThreshold", 0.10)
            .put("timedRounds", 2)
            .put("warmupRuns", 2)
            .put("runs", runs)
            .put("modelSha256", context.assets.open("models/weed_yolo26s_960.tflite").use {
                MessageDigest.getInstance("SHA-256").digest(it.readBytes())
                    .joinToString("") { byte -> "%02x".format(byte.toInt() and 0xff) }
            })
        fun save() { reportFile.writeText(report.toString(2)) }

        val inputs = mutableListOf<ModelInput>()
        val preparationMs = JSONArray()
        val frameTimes = JSONArray()
        WeedModel(context, preferGpu = false).use { model ->
            report.put("inputShape", JSONArray(model.inputShape.toList()))
                .put("outputShape", JSONArray(model.outputShape.toList()))
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(sourcePath)
                val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toLong()
                report.put("sourceDurationMs", durationMs)
                for (fraction in listOf(0.01, 0.10, 0.25, 0.50, 0.75)) {
                    val timeUs = (durationMs * fraction).toLong() * 1000L
                    val started = System.nanoTime()
                    val bitmap = checkNotNull(retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST))
                    try {
                        inputs += bitmap.toModelInput(model.inputShape)
                        preparationMs.put((System.nanoTime() - started) / 1_000_000.0)
                        frameTimes.put(timeUs)
                        report.put("sourceFrameWidth", bitmap.width).put("sourceFrameHeight", bitmap.height)
                    } finally { bitmap.recycle() }
                }
            } finally { retriever.release() }
        }
        report.put("frameTimesUs", frameTimes).put("decodeAndPreprocessMs", preparationMs)
        save()
        val references = mutableListOf<List<ModelDetection>>()

        fun run(name: String, threads: Int? = null, xnnpack: Boolean? = null,
            candidate: File? = null) {
            val result = JSONObject().put("name", name).put("thermalBefore", thermalStatus())
            runs.put(result)
            save()
            val initializationStarted = System.nanoTime()
            try {
                WeedModel(context, numThreads = threads, useXnnpack = xnnpack,
                    modelFile = candidate, preferGpu = false).use { model ->
                    val modelInputs = if (model.inputShape[1] == 3) inputs else inputs.map { input ->
                        val source = input.buffer.asFloatBuffer()
                        val pixels = source.capacity() / 3
                        val buffer = ByteBuffer.allocateDirect(input.buffer.capacity()).order(ByteOrder.nativeOrder())
                        for (index in 0 until pixels) {
                            buffer.putFloat(source[index]).putFloat(source[pixels + index]).putFloat(source[2 * pixels + index])
                        }
                        buffer.rewind()
                        input.copy(buffer = buffer)
                    }
                    result.put("initializationMs", (System.nanoTime() - initializationStarted) / 1_000_000.0)
                    repeat(2) {
                        modelInputs.first().buffer.rewind()
                        model.run(modelInputs.first().buffer)
                    }
                    val times = mutableListOf<Double>()
                    val detectionsPerFrame = JSONArray()
                    var mismatchedFrames = 0
                    repeat(2) { round ->
                        modelInputs.forEachIndexed { index, input ->
                            input.buffer.rewind()
                            val started = System.nanoTime()
                            val output = model.run(input.buffer)
                            times += (System.nanoTime() - started) / 1_000_000.0
                            val boxes = output.toDetections(0.10f, model.hasRawOneToOneOutput)
                            if (round == 0) {
                                detectionsPerFrame.put(boxes.size)
                                if (name == "current") references += boxes
                            }
                            if (!sameDetections(references[index], boxes)) mismatchedFrames += 1
                        }
                    }
                    val sorted = times.sorted()
                    result.put("status", "ok")
                        .put("inferenceMs", JSONArray(times))
                        .put("meanMs", times.average())
                        .put("medianMs", (sorted[4] + sorted[5]) / 2.0)
                        .put("p90Ms", sorted[8])
                        .put("detectionsPerFrame", detectionsPerFrame)
                        .put("mismatchedFrames", mismatchedFrames)
                        .put("comparison", "Same count and classes; matched box IoU >= 0.99; confidence difference <= 0.005")
                }
            } catch (error: Exception) {
                result.put("status", "failed").put("error", "${error.javaClass.simpleName}: ${error.message}")
                if (name == "current") throw error
            } finally {
                result.put("thermalAfter", thermalStatus())
                save()
                Log.i("WeedBenchmark", result.toString())
            }
        }

        run("current")
        if (InstrumentationRegistry.getArguments().getString("exportInputs") == "true") {
            val directory = File(context.getExternalFilesDir(null), "runtime_benchmark_inputs").apply { mkdirs() }
            inputs.forEachIndexed { index, input ->
                val bytes = ByteArray(input.buffer.capacity())
                input.buffer.rewind()
                input.buffer.get(bytes)
                input.buffer.rewind()
                File(directory, "frame_$index.bin").writeBytes(bytes)
            }
            report.put("referenceDetections", JSONArray(references.map { boxes ->
                JSONArray(boxes.map { box ->
                    JSONArray(listOf(box.left, box.top, box.right, box.bottom, box.confidence, box.classIndex))
                })
            }))
            File(directory, "baseline.json").writeText(report.toString(2))
        }
        if (InstrumentationRegistry.getArguments().getString("profileOnly") == "true") {
            save()
            return
        }
        val candidatePath = InstrumentationRegistry.getArguments().getString("candidateModelPath")
        if (candidatePath != null) {
            val candidate = File(candidatePath)
            check(candidate.isFile)
            report.put("candidateSha256", MessageDigest.getInstance("SHA-256").digest(candidate.readBytes())
                .joinToString("") { byte -> "%02x".format(byte.toInt() and 0xff) })
            run("mobile_cpu_1", threads = 1, candidate = candidate)
            run("mobile_cpu_4", threads = 4, candidate = candidate)
            run("current_repeat")
            save()
            return
        }
        run("cpu_2_threads", threads = 2)
        run("cpu_4_threads", threads = 4)
        run("xnnpack_1_thread", threads = 1, xnnpack = true)
        run("xnnpack_2_threads", threads = 2, xnnpack = true)
        run("xnnpack_4_threads", threads = 4, xnnpack = true)
        run("current_repeat")
        save()
        assertTrue("Baseline comparisons must cover all five source frames", references.size == inputs.size)
    }
}

private fun sameDetections(reference: List<ModelDetection>, candidate: List<ModelDetection>): Boolean {
    if (reference.size != candidate.size) return false
    val remaining = candidate.toMutableList()
    return reference.all { original ->
        val match = remaining.indices.maxByOrNull { index ->
            if (remaining[index].classIndex == original.classIndex) original.overlap(remaining[index]) else -1f
        } ?: return@all false
        val found = remaining[match]
        if (found.classIndex != original.classIndex || original.overlap(found) < 0.99f ||
            abs(found.confidence - original.confidence) > 0.005f
        ) false else { remaining.removeAt(match); true }
    }
}

private fun ModelDetection.overlap(other: ModelDetection): Float {
    val intersection = max(0f, min(right, other.right) - max(left, other.left)) *
        max(0f, min(bottom, other.bottom) - max(top, other.top))
    val union = area + other.area - intersection
    return if (union > 0f) intersection / union else 0f
}
