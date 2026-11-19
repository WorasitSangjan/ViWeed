package com.paperweed.weedscanner.ml

import android.media.MediaMetadataRetriever
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import com.paperweed.weedscanner.testOutput
import java.io.File
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Replays the user-reviewed duplicate check of the 97-weed run (2026-11-12) through the current
 * tracker: saved detector boxes, camera motion measured again from the source video.
 * Run with -e sourceVideoPath <row_videos/import_20260831_231130.mp4>.
 * "Same-frame split" relations (two boxes on one plant in one frame) and relations marked
 * "notYetFixed" are reported, not enforced: tracking cannot join two boxes of the same frame.
 */
class DuplicateReviewReplayTest {
    @Test
    fun replayUserReviewedDuplicates() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val arguments = InstrumentationRegistry.getArguments()
        val source = checkNotNull(arguments.getString("sourceVideoPath"))
        val fixture = JSONObject(instrumentation.context.assets.open("counting_review_20261112.json")
            .bufferedReader().use { it.readText() })
        val frames = fixture.getJSONArray("frames").let { a -> (0 until a.length()).map { a.getJSONObject(it) } }
        val ranges = fixture.getJSONArray("ranges").let { a ->
            (0 until a.length()).map { a.getJSONArray(it).getInt(0)..a.getJSONArray(it).getInt(1) }
        }
        val reader = MediaMetadataRetriever()
        reader.setDataSource(source)
        val width = reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)!!.toInt()
        val height = reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)!!.toInt()
        val rotation = reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)!!.toInt()
        val frameWidth = if (rotation % 180 == 0) width else height
        val frameHeight = if (rotation % 180 == 0) height else width
        val observations = mutableMapOf<Pair<Int, Int>, Int>()
        try {
            for (range in ranges) {
                val tracker = WeedTrackCounter()
                CameraMotionEstimator().use { estimator ->
                    TrackingFrameReader(source, rotation).use { tracking ->
                        var previousTime: Long? = null
                        for (record in frames.filter { it.getInt("frame") in range }) {
                            val number = record.getInt("frame")
                            val time = record.getLong("timeUs")
                            val previous = previousTime
                            val times = if (previous == null) listOf(time) else intermediateMotionTimes(previous, time) + time
                            for (sample in times) {
                                val gray = checkNotNull(tracking.frameAt(sample))
                                val motion = try { estimator.update(gray) } finally { gray.release() }
                                if (previous != null) tracker.advanceMotion(motion, frameWidth, frameHeight)
                            }
                            val sourceBoxes = record.getJSONArray("detections").let { a -> (0 until a.length()).map { a.getJSONObject(it) } }
                            val boxes = sourceBoxes.map { box ->
                                ModelDetection(box.getInt("class"), box.getDouble("confidence").toFloat(),
                                    box.getDouble("x").toFloat(), box.getDouble("y").toFloat(),
                                    box.getDouble("width").toFloat(), box.getDouble("height").toFloat())
                            }
                            // Diagnostics: where the earlier weed of each reviewed pair was predicted at this frame.
                            for (i in 0 until fixture.getJSONArray("userReviewed").length()) {
                                val r = fixture.getJSONArray("userReviewed").getJSONObject(i)
                                if (r.getInt("currentFrame") != number || r.getInt("previousFrame") == number) continue
                                val oldTrack = observations[r.getInt("previousFrame") to r.getInt("previousId")]
                                val state = tracker.motionStates.firstOrNull { it.id == oldTrack }
                                val target = sourceBoxes.first { it.getInt("id") == r.getInt("currentId") }
                                Log.i("DuplicateReview", "diag ${r.getInt("previousId")}->${r.getInt("currentId")} f$number: " +
                                    if (state == null) "old track gone" else
                                        "pred=(${state.prediction.centerX.toInt()},${state.prediction.centerY.toInt()}) " +
                                            "size=${state.prediction.width.toInt()}x${state.prediction.height.toInt()} connected=${state.connected} " +
                                            "steps=${state.steps} unc=${state.uncertainty} prov=${state.provisionalSteps} " +
                                            "new=(${target.getDouble("x").toInt()},${target.getDouble("y").toInt()}) " +
                                            "size=${target.getDouble("width").toInt()}x${target.getDouble("height").toInt()}")
                            }
                            val bitmap = checkNotNull(reader.getFrameAtTime(time, MediaMetadataRetriever.OPTION_CLOSEST))
                            try {
                                tracker.update(boxes, number, frameWidth, frameHeight, time / 1000L, bitmap.weedAppearances(boxes))
                            } finally { bitmap.recycle() }
                            tracker.lastFrameDetections.forEachIndexed { index, box ->
                                observations[number to sourceBoxes[index].getInt("id")] = box.trackId
                            }
                            previousTime = time
                        }
                    }
                }
            }
        } finally { reader.release() }

        val reviews = fixture.getJSONArray("userReviewed")
        val results = JSONArray()
        for (i in 0 until reviews.length()) {
            val review = reviews.getJSONObject(i)
            val before = observations.getValue(review.getInt("previousFrame") to review.getInt("previousId"))
            val after = observations.getValue(review.getInt("currentFrame") to review.getInt("currentId"))
            val passed = (before == after) == review.getBoolean("sameWeed")
            results.put(JSONObject(review.toString()).put("beforeId", before).put("afterId", after).put("passed", passed))
            Log.i("DuplicateReview", "${review.getString("kind")} ${review.getInt("previousId")}->${review.getInt("currentId")} " +
                "same=${review.getBoolean("sameWeed")} got ${before == after}: ${if (passed) "PASS" else "FAIL"}")
        }
        testOutput("counting_duplicate_review.json").writeText(JSONObject().put("reviews", results).toString(2))
        if (arguments.getString("enforceReview") == "true") {
            val enforced = (0 until results.length()).map { results.getJSONObject(it) }
                .filter { it.getString("kind") != "same-frame split" && !it.optBoolean("notYetFixed", false) }
            assertTrue("Reviewed duplicates differ: $results", enforced.all { it.getBoolean("passed") })
        }
    }

    /** Whole 97-weed run: counts with and without bridged matching (no analysis history is written). */
    @Test
    fun replayWholeRunCounts() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val source = checkNotNull(InstrumentationRegistry.getArguments().getString("sourceVideoPath"))
        val run = JSONObject(instrumentation.context.assets.open("tracking_run_20261014.json").bufferedReader().use { it.readText() })
        val frames = run.getJSONArray("frames").let { a -> (0 until a.length()).map { a.getJSONObject(it) } }
        val reader = MediaMetadataRetriever()
        reader.setDataSource(source)
        val width = reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)!!.toInt()
        val height = reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)!!.toInt()
        val rotation = reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)!!.toInt()
        val frameWidth = if (rotation % 180 == 0) width else height
        val frameHeight = if (rotation % 180 == 0) height else width
        val withoutBridge = WeedTrackCounter(bridgedMatching = false)
        val withBridge = WeedTrackCounter()
        val idsWith = mutableMapOf<Int, MutableSet<Int>>() // new id -> original ids
        try {
            CameraMotionEstimator().use { estimator ->
                TrackingFrameReader(source, rotation).use { tracking ->
                    var previousTime: Long? = null
                    for (record in frames) {
                        val time = record.getLong("timeUs")
                        val previous = previousTime
                        val times = if (previous == null) listOf(time) else intermediateMotionTimes(previous, time) + time
                        for (sample in times) {
                            val gray = checkNotNull(tracking.frameAt(sample))
                            val motion = try { estimator.update(gray) } finally { gray.release() }
                            if (previous != null) {
                                withoutBridge.advanceMotion(motion, frameWidth, frameHeight)
                                withBridge.advanceMotion(motion, frameWidth, frameHeight)
                            }
                        }
                        val sourceBoxes = record.getJSONArray("detections").let { a -> (0 until a.length()).map { a.getJSONObject(it) } }
                        val boxes = sourceBoxes.map { box ->
                            ModelDetection(box.getInt("class"), box.getDouble("confidence").toFloat(),
                                box.getDouble("x").toFloat(), box.getDouble("y").toFloat(),
                                box.getDouble("width").toFloat(), box.getDouble("height").toFloat())
                        }
                        val bitmap = checkNotNull(reader.getFrameAtTime(time, MediaMetadataRetriever.OPTION_CLOSEST))
                        try {
                            val appearances = bitmap.weedAppearances(boxes)
                            withoutBridge.update(boxes, record.getInt("frame"), frameWidth, frameHeight, time / 1000L, appearances)
                            withBridge.update(boxes, record.getInt("frame"), frameWidth, frameHeight, time / 1000L, appearances)
                        } finally { bitmap.recycle() }
                        withBridge.lastFrameDetections.forEachIndexed { i, box ->
                            idsWith.getOrPut(box.trackId) { mutableSetOf() } += sourceBoxes[i].getInt("id")
                        }
                        previousTime = time
                    }
                }
            }
        } finally { reader.release() }
        val merged = idsWith.values.filter { it.size > 1 }.map { it.sorted() }
        val countWithout = withoutBridge.update(emptyList(), Int.MAX_VALUE, frameWidth, frameHeight, Long.MAX_VALUE / 2).weedCount
        val countWith = withBridge.update(emptyList(), Int.MAX_VALUE, frameWidth, frameHeight, Long.MAX_VALUE / 2).weedCount
        Log.i("DuplicateReview", "whole run: without bridge $countWithout, with bridge $countWith; joined original IDs $merged")
        testOutput("counting_whole_run_20261112.json").writeText(JSONObject()
            .put("countWithout", countWithout).put("countWith", countWith).put("joined", JSONArray(merged.map { JSONArray(it) })).toString(2))
    }
}
