package com.paperweed.weedscanner.ml

import android.media.MediaMetadataRetriever
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.content.Context
import com.paperweed.weedscanner.ScanQuality
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.ByteBuffer
import kotlin.math.roundToLong
import org.opencv.android.OpenCVLoader
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.Mat
import org.opencv.imgproc.Imgproc

class CameraMotionReplayTest {
    private fun sourceFile(context: Context): File =
        InstrumentationRegistry.getArguments().getString("sourceVideoPath")?.let { File(it) }
            ?: File(context.getExternalFilesDir(null), "tracking_test_source.mp4")

    @Test
    fun realCameraMotionDoesNotRecountExpandedPlantBox() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val source = sourceFile(context)
        assumeTrue("Real-video fixture must be copied to the phone", source.isFile)
        val boxes = mapOf(
            45 to ModelDetection(0, 0.803f, 211.71547f, 683.52203f, 419.10495f, 319.2467f),
            46 to ModelDetection(0, 0.925f, 317.45862f, 629.3795f, 631.9641f, 710.06006f),
            47 to ModelDetection(0, 0.904f, 759.0515f, 666.181f, 612.28467f, 686.25854f),
            48 to ModelDetection(0, 0.240f, 959.44775f, 763.1727f, 241.10449f, 540.7827f),
        )
        val retriever = MediaMetadataRetriever()
        retriever.setDataSource(source.absolutePath)
        val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toLong()
        val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)!!.toInt()
        val tracker = WeedTrackCounter()
        val ids = mutableListOf<Int>()
        try {
            CameraMotionEstimator().use { estimator ->
                TrackingFrameReader(source.absolutePath, rotation).use { reader ->
                    var previousTime: Long? = null
                    for (number in 44..48) {
                        val time = (((duration - 250L) * (number - 1).toDouble()) / 249).roundToLong() * 1000L
                        val previous = previousTime
                        val times = if (previous == null) listOf(time) else intermediateMotionTimes(previous, time) + time
                        for (sample in times) {
                            val gray = reader.frameAt(sample)!!
                            try {
                                val motion = estimator.update(gray)
                                if (previous != null) tracker.advanceMotion(motion, 1080, 1920)
                            } finally { gray.release() }
                        }
                        tracker.update(listOfNotNull(boxes[number]), number, 1080, 1920, time / 1000L)
                        tracker.lastFrameDetections.firstOrNull()?.let { ids += it.trackId }
                        previousTime = time
                    }
                }
            }
            assertEquals(4, ids.size)
            assertEquals("Same plant's changing box was recounted", 1, ids.toSet().size)
        } finally { retriever.release() }
    }

    @Test
    fun compareTrackingDecodeSpeedAndOrientation() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val source = sourceFile(context)
        assumeTrue("Real-video fixture must be copied to the phone", source.isFile)
        assertTrue(OpenCVLoader.initLocal())
        val retriever = MediaMetadataRetriever()
        retriever.setDataSource(source.absolutePath)
        val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)!!.toInt()
        val times = (0..30).map { 29_000_000L + it * 100_000L }
        val report = JSONObject()
        try {
            for (sequential in listOf(false, true)) {
                val reader = if (sequential) TrackingFrameReader(source.absolutePath, rotation) else null
                val started = System.nanoTime()
                try {
                    CameraMotionEstimator().use { estimator ->
                        for (time in times) {
                            if (reader == null) {
                                val frame = retriever.getScaledFrameAtTime(time, MediaMetadataRetriever.OPTION_CLOSEST, 270, 480)!!
                                try { estimator.update(frame) } finally { frame.recycle() }
                            } else {
                                val gray = reader.frameAt(time)!!
                                try {
                                    assertEquals(480, gray.rows())
                                    assertEquals(270, gray.cols())
                                    estimator.update(gray)
                                } finally { gray.release() }
                            }
                        }
                    }
                } finally { reader?.close() }
                report.put(if (sequential) "sequentialMs" else "legacyMs", (System.nanoTime() - started) / 1_000_000.0)
            }
            // Luma and RGB-derived grayscale differ in range, but must show the same rotated scene.
            TrackingFrameReader(source.absolutePath, rotation).use { reader ->
                val actual = reader.frameAt(times.first())!!
                val frame = retriever.getScaledFrameAtTime(times.first(), MediaMetadataRetriever.OPTION_CLOSEST, 270, 480)!!
                val rgba = Mat()
                val expected = Mat()
                val difference = Mat()
                try {
                    Utils.bitmapToMat(frame, rgba)
                    Imgproc.cvtColor(rgba, expected, Imgproc.COLOR_RGBA2GRAY)
                    Core.absdiff(actual, expected, difference)
                    val error = Core.mean(difference).`val`[0]
                    report.put("grayMeanError", error)
                    assertTrue("Sequential frame is rotated or sampled incorrectly: $error", error < 18.0)
                } finally {
                    listOf(actual, rgba, expected, difference).forEach { it.release() }
                    frame.recycle()
                }
            }
            File(context.getExternalFilesDir(null), "tracking_speed_result.json").writeText(report.toString(2))
        } finally { retriever.release() }
    }

    @Test
    fun actualDetectorAndExportWorkAtEveryQuality() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val source = sourceFile(context)
        assumeTrue("Real-video fixture must be copied to the phone", source.isFile)
        val clip = File(context.cacheDir, "tracking_pipeline_test.mp4")
        copyVideoSection(source, clip, 29_000_000L, 32_000_000L)
        val report = JSONArray()
        try {
            for (quality in ScanQuality.entries) {
                val started = System.nanoTime()
                val result = VideoFrameAnalyzer(context).analyzeVideo(clip.absolutePath, quality)
                val elapsedMs = (System.nanoTime() - started) / 1_000_000.0
                assertEquals("feature_motion_tracks_v19", result.countingMethod)
                assertTrue(result.framesScanned >= 2)
                val output = File(result.annotatedVideoPath!!)
                assertTrue(output.length() > 0)
                val diagnostics = File(output.parentFile, output.nameWithoutExtension + "_tracking.jsonl")
                val records = diagnostics.readLines().map { JSONObject(it) }
                assertEquals(result.framesScanned, records.size)
                assertEquals(result.weedCount, records.last().getInt("count"))
                assertTrue(records.zipWithNext().all { (a, b) -> a.getLong("timeUs") < b.getLong("timeUs") })
                val reader = MediaMetadataRetriever()
                try {
                    reader.setDataSource(output.absolutePath)
                    val bitmap = reader.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST)
                    assertTrue("Detection video cannot be decoded", bitmap != null)
                    bitmap?.recycle()
                } finally {
                    reader.release()
                }
                report.put(JSONObject().put("quality", quality.label).put("frames", result.framesScanned)
                    .put("count", result.weedCount).put("video", output.absolutePath).put("elapsedMs", elapsedMs)
                    .put("timingMs", JSONObject().apply {
                        for (stage in listOf("decode", "tracking", "inference", "counting", "export")) {
                            put(stage, records.sumOf { it.getJSONObject("timingMs").getDouble(stage) })
                        }
                    }))
                File(context.getExternalFilesDir(null), "tracking_pipeline_result.json").writeText(report.toString(2))
            }
        } finally {
            clip.delete()
        }
    }

    @Test
    fun realCameraMotionKeepsTwoManuallyVerifiedWeedsSeparate() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val source = sourceFile(context)
        assumeTrue("Real-video fixture must be copied to the phone", source.isFile)
        // Reviewed against the source: frames 90-92 show one weed, frames 93-94 a second weed.
        // Boxes are from the unchanged detector in the previous annotated result (zero-based frames).
        val boxes = mapOf(
            90 to ModelDetection(0, 0.41f, 71f, 1303f, 142f, 166f),
            91 to ModelDetection(0, 0.79f, 420f, 1337f, 184f, 170f),
            92 to ModelDetection(0, 0.68f, 787f, 1338f, 166f, 176f),
            93 to ModelDetection(0, 0.35f, 427f, 914f, 158f, 132f),
            94 to ModelDetection(0, 0.10f, 784f, 920f, 108f, 124f),
        )
        val retriever = MediaMetadataRetriever()
        retriever.setDataSource(source.absolutePath)
        val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toLong()
        val records = JSONArray()
        val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)!!.toInt()
        try {
            // Withholding frame 91 tests reconnection across a missed detection as well.
            for (skipMiddle in listOf(false, true)) {
                val tracker = WeedTrackCounter()
                val ids = mutableMapOf<Int, Int>()
                var previousTime: Long? = null
                CameraMotionEstimator().use { estimator ->
                    TrackingFrameReader(source.absolutePath, rotation).use { reader ->
                    for (index in 88..95) {
                        val time = (((duration - 250L) * index.toDouble()) / 249).roundToLong() * 1000L
                        val frame = retriever.getFrameAtTime(time, MediaMetadataRetriever.OPTION_CLOSEST)!!
                        val previous = previousTime
                        if (previous != null) {
                            for (intermediate in intermediateMotionTimes(previous, time)) {
                                val small = reader.frameAt(intermediate)!!
                                try {
                                    tracker.advanceMotion(estimator.update(small), frame.width, frame.height)
                                } finally {
                                    small.release()
                                }
                            }
                        }
                        val small = reader.frameAt(time)!!
                        try {
                            val motion = estimator.update(small)
                            if (previousTime != null) tracker.advanceMotion(motion, frame.width, frame.height)
                        } finally {
                            small.release()
                        }
                        val detections = if (skipMiddle && index == 91) emptyList() else listOfNotNull(boxes[index])
                        val motionStates = JSONArray(tracker.motionStates.map {
                            JSONObject().put("id", it.id).put("x", it.prediction.centerX)
                                .put("y", it.prediction.centerY).put("connected", it.connected)
                                .put("steps", it.steps).put("uncertainty", it.uncertainty)
                        })
                        val counts = tracker.update(
                            detections, index + 1, frame.width, frame.height, time / 1000L,
                            frame.weedAppearances(detections),
                        )
                        tracker.lastFrameDetections.firstOrNull()?.let { ids[index] = it.trackId }
                        records.put(JSONObject().put("skipMiddle", skipMiddle).put("frame", index)
                            .put("timeUs", time).put("count", counts.weedCount)
                            .put("motion", motionStates)
                            .put("id", ids[index] ?: JSONObject.NULL))
                        previousTime = time
                        frame.recycle()
                    }
                    }
                }
                File(context.getExternalFilesDir(null), "tracking_replay_result.json").writeText(records.toString(2))
                if (!skipMiddle) assertEquals("Weed A changes ID at frame 91", ids[90], ids[91])
                assertEquals("Weed A changes ID at frame 92", ids[90], ids[92])
                assertEquals("Weed B changes ID at frame 94", ids[93], ids[94])
                assertNotEquals("Different weeds were merged", ids[92], ids[93])
                assertEquals("Two physical weeds should produce two IDs", 2, ids.values.toSet().size)
            }
        } finally {
            retriever.release()
        }
    }

}

internal fun copyVideoSection(source: File, target: File, startUs: Long, endUs: Long) {
        val extractor = MediaExtractor()
        extractor.setDataSource(source.absolutePath)
        val track = (0 until extractor.trackCount).first {
            extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)!!.startsWith("video/")
        }
        val format = extractor.getTrackFormat(track)
        extractor.selectTrack(track)
        extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
        val firstTimeUs = extractor.sampleTime
        val muxer = MediaMuxer(target.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        val metadata = MediaMetadataRetriever()
        try {
            metadata.setDataSource(source.absolutePath)
            muxer.setOrientationHint(
                metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0,
            )
        } finally {
            metadata.release()
        }
        val outputTrack = muxer.addTrack(format)
        val buffer = ByteBuffer.allocate(8 * 1024 * 1024)
        val info = MediaCodec.BufferInfo()
        var started = false
        try {
            muxer.start()
            started = true
            while (extractor.sampleTime in firstTimeUs..endUs) {
                buffer.clear()
                val size = extractor.readSampleData(buffer, 0)
                if (size < 0) break
                info.set(0, size, extractor.sampleTime - firstTimeUs, extractor.sampleFlags)
                muxer.writeSampleData(outputTrack, buffer, info)
                if (!extractor.advance()) break
            }
        } finally {
            extractor.release()
            if (started) muxer.stop()
            muxer.release()
        }
    }
