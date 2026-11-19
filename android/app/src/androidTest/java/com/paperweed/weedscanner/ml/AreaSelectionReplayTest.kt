package com.paperweed.weedscanner.ml

import android.media.MediaMetadataRetriever
import androidx.test.platform.app.InstrumentationRegistry
import com.paperweed.weedscanner.data.ViWeedStorage
import com.paperweed.weedscanner.testOutput
import java.io.File
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.opencv.android.OpenCVLoader

/** Read-only, frozen-ID comparison: no model execution, tracking updates or history writes. */
class AreaSelectionReplayTest {
    @Test fun compareSelectionOnSavedDetections() {
        val args = InstrumentationRegistry.getArguments()
        val id = args.getString("analysisId")?.toLongOrNull()
        assumeTrue("Supply a saved analysis ID", id != null)
        val outputName = requireNotNull(args.getString("reportName"))
        require(outputName.matches(Regex("area_selection_replay_[a-z0-9]+\\.json")))
        assertTrue(OpenCVLoader.initLocal())
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val record = runBlocking { ViWeedStorage.get(context).loadDrives() }.single { it.id == id }
        val detected = File(requireNotNull(record.result.annotatedVideoPath))
        val diagnostics = File(detected.parentFile, detected.nameWithoutExtension + "_tracking.jsonl")
            .useLines { lines -> lines.filter(String::isNotBlank).map(::JSONObject).toList() }
        val oldSamples = mutableMapOf<Int, MutableList<Double>>()
        val selected = mutableMapOf<Int, TrackAreaMeasurements>()
        val estimator = WeedSizeEstimator(record.metadata)
        var oldSelectionNs = 0L
        var newSelectionNs = 0L
        var observations = 0
        var decodedFrames = 0
        val retriever = MediaMetadataRetriever()
        val rotation = try {
            retriever.setDataSource(record.sourceVideoPath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
        } finally { retriever.release() }
        TrackingFrameReader(record.sourceVideoPath, rotation).use { reader ->
            for (frame in diagnostics) {
                val data = frame.getJSONArray("detections")
                if (data.length() == 0) continue
                val boxes = (0 until data.length()).map { index ->
                    val box = data.getJSONObject(index)
                    ModelDetection(box.getInt("class"), box.getDouble("confidence").toFloat(),
                        box.getDouble("x").toFloat(), box.getDouble("y").toFloat(),
                        box.getDouble("width").toFloat(), box.getDouble("height").toFloat())
                }
                val decoded = requireNotNull(reader.detectionFrameAt(frame.getLong("timeUs")))
                try {
                    val bitmap = decoded.bitmap
                    val vegetation = bitmap.greenVegetationSamples(boxes)
                    decodedFrames++
                    boxes.forEachIndexed { index, box ->
                        val trackId = data.getJSONObject(index).getInt("id")
                        val estimate = estimator.estimate(box, bitmap.width, bitmap.height, box.classIndex, vegetation[index])
                        val previous = oldSamples.getOrPut(trackId) { mutableListOf() }
                        val current = selected.getOrPut(trackId) { TrackAreaMeasurements() }
                        var started = System.nanoTime()
                        estimate.areaM2?.takeIf { it.isFinite() && it >= 0.0 }?.let {
                            previous += it
                            if (previous.size > 5) previous.removeAt(0)
                        }
                        oldSelectionNs += System.nanoTime() - started
                        started = System.nanoTime()
                        current.consider(box, bitmap.width, bitmap.height, estimate)
                        newSelectionNs += System.nanoTime() - started
                        observations++
                    }
                } finally { decoded.bitmap.recycle(); decoded.gray.release() }
            }
        }
        assertEquals(oldSamples.keys, selected.keys)
        assertEquals(record.result.weedCount, selected.size)
        val tracks = JSONArray()
        var oldTotal = 0.0
        var newMeasuredSubtotal = 0.0
        var oldMissing = 0
        var newMissing = 0
        selected.forEach { (trackId, current) ->
            val values = oldSamples.getValue(trackId).sorted()
            val old = if (values.isEmpty()) null else if (values.size % 2 == 1) values[values.size / 2]
            else values[values.size / 2 - 1] / 2.0 + values[values.size / 2] / 2.0
            val next = current.areaM2
            if (old == null) oldMissing++ else oldTotal += old
            if (next == null) newMissing++ else newMeasuredSubtotal += next
            tracks.put(JSONObject().put("trackId", trackId).put("oldAreaM2", old ?: JSONObject.NULL)
                .put("selectedAreaM2", next ?: JSONObject.NULL)
                .put("failure", if (next == null) current.lastFailure.name else JSONObject.NULL))
        }
        val report = JSONObject().put("analysisId", record.id).put("trackCount", selected.size)
            .put("observations", observations).put("decodedFrames", decodedFrames)
            .put("savedAreaM2", record.result.areaM2 ?: JSONObject.NULL)
            .put("oldReplayedAreaM2", if (oldMissing == 0) oldTotal else JSONObject.NULL)
            .put("selectedAreaM2", if (newMissing == 0) newMeasuredSubtotal else JSONObject.NULL)
            .put("selectedMeasuredSubtotalM2", newMeasuredSubtotal).put("selectedUnmeasuredTracks", newMissing)
            .put("oldSelectionMs", oldSelectionNs / 1e6).put("newSelectionMs", newSelectionNs / 1e6)
            .put("tracks", tracks)
            .put("scope", "Frozen saved IDs and metadata; shared colour decoder. No inference or tracking rerun. " +
                "Measured subtotal is not a complete result when tracks are unmeasured. Timing covers selection only, " +
                "not end-to-end inference. This is not physical-area validation. No saved records changed.")
        testOutput(outputName).writeText(report.toString(2))
    }
}
