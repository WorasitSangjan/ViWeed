package com.paperweed.weedscanner.ml

import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import com.paperweed.weedscanner.RowMetadata
import com.paperweed.weedscanner.ScanQuality
import com.paperweed.weedscanner.measure.*
import com.paperweed.weedscanner.testOutput
import java.io.File
import org.json.JSONObject
import org.junit.Test

/**
 * Full Standard detection of one source video with its saved setup, reporting motion heights, volume and timing.
 * Run with -e sourceVideoPath <video>. Writes no analysis history; the annotated video and its log are
 * copied to files/ as a report and then deleted from scan_videos.
 * Optional: -e underVineZone v1;0.10;0.65 (count only between the lines), -e zoneReferenceSeconds 52 (lines drawn on
 * that frame, so they can follow the zone), -e rowLengthMeters 65,
 * -e runName name (report files files/<name>_tracking.jsonl and, with -e keepVideo true, files/<name>.mp4).
 */
class MotionHeightRunTest {
    @Test fun fullRunReportsHeightsAndVolume() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val source = checkNotNull(InstrumentationRegistry.getArguments().getString("sourceVideoPath"))
        // The saved setup of import_20260831_231130.mp4 (Video tab), including its field-of-view source.
        val args = InstrumentationRegistry.getArguments()
        val metadata = RowMetadata(cameraHeightMeters = "0.82", tiltDegrees = "72", lensProfile = "Rear wide 1x",
            horizontalFovDegrees = "60.47", verticalFovDegrees = "47.22", fovSource = "Auto checked from this phone",
            phoneModel = "Samsung SM-S928U1", rowLengthMeters = args.getString("rowLengthMeters") ?: "55",
            underVineZone = args.getString("underVineZone").orEmpty().let { text ->
                val zone = com.paperweed.weedscanner.measure.UnderVineZone.parse(text)
                val seconds = args.getString("zoneReferenceSeconds")?.toDoubleOrNull()
                if (zone == null || seconds == null) text else {
                    val retriever = android.media.MediaMetadataRetriever().apply { setDataSource(source) }
                    val frame = retriever.getFrameAtTime((seconds * 1_000_000).toLong(), android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC)!!
                    retriever.release()
                    zone.copy(referenceProfile = ZoneFollower.encode(ZoneFollower.profile(frame))).encode()
                }
            })
        val runName = args.getString("runName") ?: "motion_height_run"
        val started = System.nanoTime()
        // -e zoneMarginShare 0 gives the earlier rule (a weed counts if it was ever inside the lines).
        val margin = args.getString("zoneMarginShare")?.toFloatOrNull()
        val analyzer = if (margin == null) VideoFrameAnalyzer(context) else VideoFrameAnalyzer(context, zoneMarginShare = margin)
        val result = analyzer.analyzeVideo(source, ScanQuality.Standard, metadata)
        val seconds = (System.nanoTime() - started) / 1e9
        val video = File(checkNotNull(result.annotatedVideoPath))
        val log = File(video.parentFile, video.nameWithoutExtension + "_tracking.jsonl")
        val records = log.readLines().map { JSONObject(it) }
        val heights = records.flatMap { r -> (0 until r.getJSONArray("heights").length()).map { r.getJSONArray("heights").getJSONObject(it) } }
        val heightMs = records.sumOf { it.getJSONObject("timingMs").optDouble("height", 0.0) }
        val measured = heights.filter { it.has("topCm") }
        Log.i("MotionHeightRun", "zone followed ${result.underVineZoneFollowed}, match ${result.underVineZoneMatch}")
        Log.i("MotionHeightRun", "zone '${metadata.underVineZone.take(30)}': weeds ${result.weedCount} (monocot ${result.monocotCount}, " +
            "dicot ${result.dicotCount}), ground ${result.treatment?.surveyedGroundAreaM2} m2, cover ${result.treatment?.percentGroundCover}%")
        Log.i("MotionHeightRun", "weeds ${result.weedCount}, area ${result.areaM2} (at least ${result.areaLowerBoundM2}), " +
            "volume ${result.volumeCm3} (at least ${result.volumeLowerBoundCm3}), weeds with volume ${result.weedsWithVolume}, filled in ${result.weedsWithEstimatedHeight}; " +
            "height attempts ${heights.size}, measured ${measured.size}; height time ${"%.1f".format(heightMs / 1000)} s of ${"%.1f".format(seconds)} s")
        measured.forEach { Log.i("MotionHeightRun", "#${it.getInt("id")}: top ${"%.1f".format(it.getDouble("topCm"))} cm, median ${"%.1f".format(it.getDouble("medianCm"))} cm") }
        heights.filter { it.has("notMeasured") }.groupingBy { it.getString("notMeasured") }.eachCount()
            .forEach { (reason, n) -> Log.i("MotionHeightRun", "not measured x$n: $reason") }
        log.copyTo(testOutput("${runName}_tracking.jsonl"), overwrite = true)
        if (args.getString("keepVideo") == "true") video.copyTo(testOutput("$runName.mp4"), overwrite = true)
        video.delete(); log.delete()
    }
}
