package com.paperweed.weedscanner.ml

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.media.MediaMetadataRetriever
import androidx.test.platform.app.InstrumentationRegistry
import com.paperweed.weedscanner.RowMetadata
import com.paperweed.weedscanner.data.ViWeedStorage
import com.paperweed.weedscanner.testOutput
import com.paperweed.weedscanner.testOutputDir
import java.io.File
import kotlin.math.ceil
import kotlin.math.floor
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Small read-only measurement audit: no inference, tracking updates or history writes. */
class AreaResultAuditTest {
    @Test fun inspectSelectedSavedResult() {
        val args = InstrumentationRegistry.getArguments()
        val id = args.getString("analysisId")?.toLongOrNull()
        assumeTrue("Supply the saved analysis ID to audit", id != null)
        val prefix = requireNotNull(args.getString("auditPrefix"))
        require(prefix.matches(Regex("area_audit_[a-z0-9]+")))
        val exportMasks = args.getString("exportGreenMasks") == "true"
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val record = runBlocking { ViWeedStorage.get(context).loadDrives() }.single { it.id == id }
        val detected = File(requireNotNull(record.result.annotatedVideoPath))
        val diagnostics = File(detected.parentFile, detected.nameWithoutExtension + "_tracking.jsonl")
            .useLines { lines -> lines.filter(String::isNotBlank).map(::JSONObject).toList() }
        require(diagnostics.isNotEmpty())
        val selected = listOf(0, diagnostics.lastIndex / 4, diagnostics.lastIndex / 2,
            diagnostics.lastIndex * 3 / 4, diagnostics.lastIndex).distinct()
        val frames = JSONArray()
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(record.sourceVideoPath)
            for (index in selected) {
                val diagnostic = diagnostics[index]
                val frame = requireNotNull(retriever.getFrameAtTime(diagnostic.getLong("timeUs"),
                    MediaMetadataRetriever.OPTION_CLOSEST))
                try {
                    val data = diagnostic.getJSONArray("detections")
                    val boxes = (0 until data.length()).map { n -> box(data.getJSONObject(n)) }
                    val samples = frame.greenVegetationSamples(boxes)
                    val measurements = JSONArray()
                    boxes.forEachIndexed { n, box ->
                        val left = floor(box.left.toDouble()).toInt().coerceIn(0, frame.width)
                        val right = ceil(box.right.toDouble()).toInt().coerceIn(0, frame.width)
                        val top = floor(box.top.toDouble()).toInt().coerceIn(0, frame.height)
                        val bottom = ceil(box.bottom.toDouble()).toInt().coerceIn(0, frame.height)
                        val boxPixels = (right - left).coerceAtLeast(0).toLong() * (bottom - top).coerceAtLeast(0)
                        val assignedGreen = samples[n].rows.sumOf { it.greenCount }
                        val standaloneGreen = frame.greenVegetationSamples(box).rows.sumOf { it.greenCount }
                        val estimate = WeedSizeEstimator(record.metadata).estimate(box, frame.width, frame.height,
                            box.classIndex, samples[n])
                        measurements.put(JSONObject().put("trackId", data.getJSONObject(n).getInt("id"))
                            .put("box", data.getJSONObject(n)).put("boxPixels", boxPixels)
                            .put("assignedGreenPixels", assignedGreen).put("standaloneGreenPixels", standaloneGreen)
                            .put("assignedGreenFraction", if (boxPixels == 0L) JSONObject.NULL else assignedGreen.toDouble() / boxPixels)
                            .put("sampleAreaM2", estimate.areaM2 ?: JSONObject.NULL)
                            .put("areaFailure", estimate.areaUnavailableCause?.name ?: JSONObject.NULL))
                    }
                    val imageName = "${prefix}_${diagnostic.getInt("frame")}.jpg"
                    testOutput(imageName).outputStream().use { frame.compress(Bitmap.CompressFormat.JPEG, 90, it) }
                    val frameReport = JSONObject().put("frame", diagnostic.getInt("frame")).put("timeUs", diagnostic.getLong("timeUs"))
                        .put("width", frame.width).put("height", frame.height).put("image", imageName)
                        .put("measurements", measurements)
                    if (exportMasks) {
                        val maskPrefix = "${prefix}_${diagnostic.getInt("frame")}"
                        exportGreenMasks(frame, boxes, samples, data, testOutputDir(), maskPrefix)
                        frameReport.put("greenMask", "${maskPrefix}_mask.png")
                            .put("greenOverlay", "${maskPrefix}_overlay.png")
                    }
                    frames.put(frameReport)
                } finally { frame.recycle() }
            }
        } finally { retriever.release() }
        val meta = record.metadata
        val report = JSONObject().put("analysisId", record.id).put("sourceVideo", File(record.sourceVideoPath).name)
            .put("weedCount", record.result.weedCount).put("areaM2", record.result.areaM2 ?: JSONObject.NULL)
            .put("cameraHeightMeters", meta.cameraHeightMeters).put("downwardTiltDegrees", meta.tiltDegrees)
            .put("horizontalFovDegrees", meta.horizontalFovDegrees).put("verticalFovDegrees", meta.verticalFovDegrees)
            .put("fovSource", meta.fovSource).put("frames", frames)
            .put("fullBoxComparison", fullBoxComparison(diagnostics, meta,
                frames.getJSONObject(0).getInt("width"), frames.getJSONObject(0).getInt("height")))
            .put("scope", "Five sampled source frames using frame-extraction decoder plus full recorded-box projection comparison. " +
                "Not full green-area accumulation replay or ground-truth area validation. No records changed.")
        testOutput("$prefix.json").writeText(report.toString(2))
    }

    private fun box(item: JSONObject) = ModelDetection(item.getInt("class"), item.getDouble("confidence").toFloat(),
        item.getDouble("x").toFloat(), item.getDouble("y").toFloat(),
        item.getDouble("width").toFloat(), item.getDouble("height").toFloat())

    private fun exportGreenMasks(frame: Bitmap, boxes: List<ModelDetection>, expected: List<GreenVegetationSamples>,
        detections: JSONArray, directory: File, prefix: String) {
        val pixels = IntArray(frame.width * frame.height) { Color.BLACK }
        val replayed = greenVegetationSamples(frame.width, frame.height, boxes) { x, y, count, row ->
            frame.getPixels(row, 0, count, x, y, count, 1)
            for (offset in 0 until count) {
                if (isLikelyGreenVegetation(row[offset])) pixels[y * frame.width + x + offset] = Color.WHITE
            }
        }
        check(replayed == expected) { "Diagnostic sampling differs from production sampling" }
        check(pixels.count { it == Color.WHITE } == expected.sumOf { it.rows.sumOf { row -> row.greenCount } })
        val mask = Bitmap.createBitmap(pixels, frame.width, frame.height, Bitmap.Config.ARGB_8888)
        try {
            File(directory, "${prefix}_mask.png").outputStream().use { check(mask.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        } finally { mask.recycle() }
        // Magenta marks exactly the measured green-pixel union; cyan outlines are detection boxes.
        pixels.indices.forEach { pixels[it] = if (pixels[it] == Color.WHITE) 0xbfff00ff.toInt() else Color.TRANSPARENT }
        val tint = Bitmap.createBitmap(pixels, frame.width, frame.height, Bitmap.Config.ARGB_8888)
        val overlay = frame.copy(Bitmap.Config.ARGB_8888, true)
        try {
            val canvas = Canvas(overlay)
            canvas.drawBitmap(tint, 0f, 0f, null)
            val outline = Paint().apply { color = Color.CYAN; style = Paint.Style.STROKE; strokeWidth = 4f }
            val label = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.CYAN; textSize = 32f }
            boxes.forEachIndexed { index, box ->
                canvas.drawRect(box.left, box.top, box.right, box.bottom, outline)
                canvas.drawText("#${detections.getJSONObject(index).getInt("id")}", box.left.coerceAtLeast(0f),
                    (box.top - 8f).coerceAtLeast(36f), label)
            }
            File(directory, "${prefix}_overlay.png").outputStream().use { check(overlay.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        } finally { tint.recycle(); overlay.recycle() }
    }

    private fun fullBoxComparison(diagnostics: List<JSONObject>, metadata: RowMetadata, width: Int, height: Int): JSONObject {
        val estimator = WeedSizeEstimator(metadata)
        val latest = mutableMapOf<Int, MutableList<Double>>()
        val failures = mutableMapOf<String, Int>()
        diagnostics.forEach { frame ->
            val data = frame.getJSONArray("detections")
            val boxes = (0 until data.length()).map { box(data.getJSONObject(it)) }
            // All box pixels are deliberately treated as green ONLY for this diagnostic comparison.
            // Reuse the same overlap ownership, projection and last-five representative rule.
            val samples = greenVegetationSamples(width, height, boxes) { _, _, count, pixels ->
                pixels.fill(0xff00ff00.toInt(), 0, count)
            }
            boxes.forEachIndexed { n, box ->
                val id = data.getJSONObject(n).getInt("id")
                val history = latest.getOrPut(id) { mutableListOf() }
                val estimate = estimator.estimate(box, width, height, box.classIndex, samples[n])
                if (estimate.areaM2 != null) {
                    history += estimate.areaM2
                    if (history.size > 5) history.removeAt(0)
                } else {
                    val reason = estimate.areaUnavailableCause?.name ?: "NoMeasurement"
                    failures[reason] = failures.getOrDefault(reason, 0) + 1
                }
            }
        }
        val tracks = JSONArray()
        var total = 0.0
        var missing = 0
        latest.forEach { (id, values) ->
            val sorted = values.sorted()
            val median = if (sorted.isEmpty()) null else if (sorted.size % 2 == 1) sorted[sorted.size / 2]
            else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
            if (median == null) missing++ else total += median
            tracks.put(JSONObject().put("trackId", id).put("boxProjectionM2", median ?: JSONObject.NULL))
        }
        return JSONObject().put("diagnosticOnly", true).put("trackCount", latest.size)
            .put("tracksWithoutBoxArea", missing).put("sumOfPerTrackBoxProjectionsM2", if (missing == 0) total else JSONObject.NULL)
            .put("sampleFailures", JSONObject(failures.toMap())).put("tracks", tracks)
            .put("warning", "Includes soil, gaps and non-weed material inside boxes. Not a corrected weed-area result, " +
                "a physical upper bound, or independent calibration validation. Do not substitute it into recommendations or volume.")
    }
}
