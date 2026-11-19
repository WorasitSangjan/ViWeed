package com.paperweed.weedscanner.ml

import android.media.MediaMetadataRetriever
import androidx.test.platform.app.InstrumentationRegistry
import com.paperweed.weedscanner.RowMetadata
import com.paperweed.weedscanner.ScanQuality
import com.paperweed.weedscanner.testOutput
import java.io.File
import kotlin.math.max
import kotlin.math.min
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UserCountingReviewTest {
    @Test
    fun fullSourceMatchesReviewedIdentities() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val source = checkNotNull(InstrumentationRegistry.getArguments().getString("sourceVideoPath"))
        val fixture = JSONObject(instrumentation.context.assets.open("counting_review_20261013.json")
            .bufferedReader().use { it.readText() })
        val started = System.nanoTime()
        // Historical reviewed frames were sampled at 3 fps; Fast now preserves that schedule.
        val result = VideoFrameAnalyzer(context).analyzeVideo(source, ScanQuality.Fast,
            RowMetadata(cameraHeightMeters = "0.82", tiltDegrees = "-12",
                horizontalFovDegrees = "70", verticalFovDegrees = "55"))
        val elapsed = (System.nanoTime() - started) / 1_000_000.0
        val video = File(checkNotNull(result.annotatedVideoPath))
        val diagnostics = File(video.parentFile, video.nameWithoutExtension + "_tracking.jsonl")
        val records = diagnostics.readLines().map { JSONObject(it) }.associateBy { it.getInt("frame") }
        val observations = mutableMapOf<Pair<Int, Int>, Int>()
        val frames = fixture.getJSONArray("frames")
        for (index in 0 until frames.length()) {
            val reference = frames.getJSONObject(index)
            val number = reference.getInt("frame")
            val current = records.getValue(number)
            assertEquals(reference.getLong("timeUs"), current.getLong("timeUs"))
            val original = reference.getJSONArray("detections")
            val candidates = current.getJSONArray("detections").let { array ->
                (0 until array.length()).map { array.getJSONObject(it) }.toMutableList()
            }
            assertEquals("Detector output count changed at $number", original.length(), candidates.size)
            for (boxIndex in 0 until original.length()) {
                val box = original.getJSONObject(boxIndex)
                val match = checkNotNull(candidates.maxByOrNull { candidate -> box.overlap(candidate) })
                assertEquals(box.getInt("class"), match.getInt("class"))
                assertTrue("Detector box changed at $number", box.overlap(match) >= 0.99)
                observations[number to box.getInt("id")] = match.getInt("id")
                candidates.remove(match)
            }
        }
        val reviews = reviewedRelations(fixture, observations)
        testOutput("counting_full_review.json").writeText(JSONObject()
            .put("video", video.absolutePath).put("elapsedMs", elapsed)
            .put("frames", result.framesScanned).put("weedCount", result.weedCount)
            .put("countingMethod", result.countingMethod).put("reviews", reviews)
            .put("records", JSONArray(records.values.toList())).toString(2))
        assertTrue("Full-video reviewed identities differ: $reviews",
            (0 until reviews.length()).all { reviews.getJSONObject(it).getBoolean("passed") })
    }

    @Test
    fun replayReviewedIdentities() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val arguments = InstrumentationRegistry.getArguments()
        val source = checkNotNull(arguments.getString("sourceVideoPath"))
        val fixture = JSONObject(instrumentation.context.assets.open("counting_review_20261013.json")
            .bufferedReader().use { it.readText() })
        val frames = fixture.getJSONArray("frames").let { array ->
            (0 until array.length()).map { array.getJSONObject(it) }
        }
        val reader = MediaMetadataRetriever()
        reader.setDataSource(source)
        val width = reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)!!.toInt()
        val height = reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)!!.toInt()
        val rotation = reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)!!.toInt()
        val frameWidth = if (rotation % 180 == 0) width else height
        val frameHeight = if (rotation % 180 == 0) height else width
        val observations = mutableMapOf<Pair<Int, Int>, Int>()
        val records = JSONArray()
        val started = System.nanoTime()
        try {
            for (range in listOf(152..160, 203..211, 216..226)) {
                val tracker = WeedTrackCounter()
                CameraMotionEstimator().use { estimator ->
                    TrackingFrameReader(source, rotation).use { tracking ->
                        var previousTime: Long? = null
                        for (record in frames.filter { it.getInt("frame") in range }) {
                            val number = record.getInt("frame")
                            val time = record.getLong("timeUs")
                            val previous = previousTime
                            val steps = JSONArray()
                            val times = if (previous == null) listOf(time) else intermediateMotionTimes(previous, time) + time
                            for (sample in times) {
                                val gray = checkNotNull(tracking.frameAt(sample))
                                val motion = try { estimator.update(gray) } finally { gray.release() }
                                if (previous != null) tracker.advanceMotion(motion, frameWidth, frameHeight)
                                steps.put(JSONObject().put("timeUs", sample)
                                    .put("points", motion?.points?.size ?: 0)
                                    .put("globalReliable", motion?.globalReliable ?: false)
                                    .put("features", if (number in 221..224) JSONArray(motion?.points.orEmpty().map { point ->
                                        JSONArray(listOf(point.x, point.y, point.nextX, point.nextY))
                                    }) else JSONArray()))
                            }
                            val sourceBoxes = record.getJSONArray("detections").let { array ->
                                (0 until array.length()).map { array.getJSONObject(it) }
                            }
                            val boxes = sourceBoxes.map { box ->
                                ModelDetection(box.getInt("class"), box.getDouble("confidence").toFloat(),
                                    box.getDouble("x").toFloat(), box.getDouble("y").toFloat(),
                                    box.getDouble("width").toFloat(), box.getDouble("height").toFloat())
                            }
                            val bitmap = checkNotNull(reader.getFrameAtTime(time, MediaMetadataRetriever.OPTION_CLOSEST))
                            val states = tracker.motionStates
                            try {
                                tracker.update(boxes, number, frameWidth, frameHeight, time / 1000L,
                                    bitmap.weedAppearances(boxes))
                            } finally { bitmap.recycle() }
                            val assigned = JSONArray()
                            tracker.lastFrameDetections.forEachIndexed { index, box ->
                                val originalId = sourceBoxes[index].getInt("id")
                                observations[number to originalId] = box.trackId
                                assigned.put(JSONObject().put("originalId", originalId)
                                    .put("assignedId", box.trackId).put("new", box.isNew))
                            }
                            records.put(JSONObject().put("frame", number).put("timeUs", time).put("steps", steps)
                                .put("motion", JSONArray(states.map { state ->
                                    JSONObject().put("id", state.id).put("connected", state.connected)
                                        .put("provisionalSteps", state.provisionalSteps)
                                        .put("x", state.prediction.centerX).put("y", state.prediction.centerY)
                                        .put("width", state.prediction.width).put("height", state.prediction.height)
                                })).put("assigned", assigned))
                            previousTime = time
                        }
                    }
                }
            }
        } finally { reader.release() }
        val results = reviewedRelations(fixture, observations)
        val report = JSONObject().put("reviews", results).put("records", records)
            .put("elapsedMs", (System.nanoTime() - started) / 1_000_000.0)
        testOutput("counting_user_review.json").writeText(report.toString(2))
        assertEquals(7, results.length())
        if (arguments.getString("enforceReview") == "true") {
            assertTrue("Reviewed identities differ: $results",
                (0 until results.length()).all { results.getJSONObject(it).getBoolean("passed") })
        }
    }

    private fun reviewedRelations(fixture: JSONObject, observations: Map<Pair<Int, Int>, Int>): JSONArray {
        val reviews = fixture.getJSONArray("userReviewed")
        val results = JSONArray()
        for (index in 0 until reviews.length()) {
            val review = reviews.getJSONObject(index)
            val before = observations.getValue(review.getInt("previousFrame") to review.getInt("previousId"))
            val after = observations.getValue(review.getInt("currentFrame") to review.getInt("currentId"))
            val expectedSame = review.getBoolean("sameWeed")
            results.put(JSONObject(review.toString()).put("beforeId", before).put("afterId", after)
                .put("passed", (before == after) == expectedSame))
        }
        return results
    }
}

private fun JSONObject.overlap(other: JSONObject): Double {
    fun JSONObject.edge(axis: String, dimension: String, sign: Int) =
        getDouble(axis) + sign * getDouble(dimension) / 2
    val width = max(0.0, min(edge("x", "width", 1), other.edge("x", "width", 1)) -
        max(edge("x", "width", -1), other.edge("x", "width", -1)))
    val height = max(0.0, min(edge("y", "height", 1), other.edge("y", "height", 1)) -
        max(edge("y", "height", -1), other.edge("y", "height", -1)))
    val intersection = width * height
    val union = getDouble("width") * getDouble("height") +
        other.getDouble("width") * other.getDouble("height") - intersection
    return if (union > 0) intersection / union else 0.0
}
