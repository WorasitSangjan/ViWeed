package com.paperweed.weedscanner.ml

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.os.Build
import android.util.Log
import com.paperweed.weedscanner.AnalysisResult
import com.paperweed.weedscanner.HeightSource
import com.paperweed.weedscanner.ScanQuality
import com.paperweed.weedscanner.WeedRecord
import com.paperweed.weedscanner.measure.*
import com.paperweed.weedscanner.measure.AreaUnavailableCause
import com.paperweed.weedscanner.measure.underVineZoneOrNull
import com.paperweed.weedscanner.measure.usesPaperReference
import com.paperweed.weedscanner.reference.*
import com.paperweed.weedscanner.reference.ReferenceData
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import org.json.JSONArray
import org.json.JSONObject

private const val ConfidenceThreshold = 0.10f
private const val CountingMethod = "feature_motion_tracks_v19"
private const val AreaMethod = "Estimated green ground-projected area v3: exact pixel-row projection, median of up to five highest-confidence edge-safe views per track; may include non-weed greenery"
private const val FrameTiltAreaNote = "tilt per frame from the phone sensor"
private const val PaperHeightAreaNote = "camera height from paper reference"
private const val AreaFillNote = "weeds seen only at the picture edge given the typical area of measured weeds of their type"
private const val SegmentationAreaNote = "weed outline from the segmentation model"

// Missing weeds, not a wrong camera setup: the measured weeds still give an honest lower limit.
private val LowerBoundCauses = setOf(
    com.paperweed.weedscanner.measure.AreaUnavailableCause.IncompleteView,
    com.paperweed.weedscanner.measure.AreaUnavailableCause.NoMeasurement,
)
private const val VolumeMethod = "Weed area times weed height measured from ATV motion (experimental; not yet checked against ruler heights)"
private const val VolumeMethodFilled = "Weed area times weed height measured from ATV motion, with similar-weed heights for unmeasured weeds (experimental; not yet checked against ruler heights)"
private const val OutputBitrate = 4_000_000
private const val OutputIFrameInterval = 1

class VideoFrameAnalyzer(
    private val context: Context,
    private val useSharedDecoder: Boolean = true,
    private val useGpu: Boolean = true,
    private val usePooledInput: Boolean = true,
    /**
     * Weeds rooted within this share of the picture height outside an under-vine line are still followed, so a weed
     * on a line counts by where it sits in most of its views (2026-11-14). 0 = count any weed ever seen inside.
     */
    private val zoneMarginShare: Float = 0.08f,
) {
    fun analyzeVideo(
        videoPath: String,
        quality: ScanQuality = ScanQuality.Standard,
        metadata: com.paperweed.weedscanner.RowMetadata? = null,
        /** Called before each sampled frame with (frames done, frames in total). */
        onProgress: (Int, Int) -> Unit = { _, _ -> },
        /** Checked before each frame; true stops the analysis with a CancellationException and removes its files. */
        isStopped: () -> Boolean = { false },
    ): AnalysisResult {
        WeedModel(context, preferGpu = useGpu).use { model ->
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(videoPath)
            val durationMillis = readDurationMillis(retriever)
            val frameTimes = sampleFrameTimes(
                durationMillis = durationMillis,
                sampleIntervalMillis = quality.sampleIntervalMillis,
                maxFrames = quality.maxFrames,
            )
            val sizeEstimator = WeedSizeEstimator(metadata)
            // Optional weed-outline model; null (no bundled model) keeps the green-colour rule.
            val segmenter = if (sizeEstimator.canEstimateArea) WeedSegmenter.openIfBundled(context) else null
            val frameTilt = com.paperweed.weedscanner.measure.frameTiltProvider(
                metadata, com.paperweed.weedscanner.measure.TiltTimeline.load(videoPath),
            )
            val tracker = WeedTrackCounter()
            val motionEstimator = CameraMotionEstimator()
            var trackingReader = try {
                TrackingFrameReader(videoPath,
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0)
            } catch (error: Exception) {
                Log.w("WeedDetection", "Sequential tracking unavailable; using frame-extraction fallback", error)
                null
            }
            // Experimental weed height from the ATV's motion: a second decoder reads the small grey frames
            // just after each detection frame, so the motion tracker's decoder order is untouched.
            val cameraHeightM = metadata?.cameraHeightMeters?.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
            // Under-vine zone (2026-11-13): only weeds rooted between the two setup lines are counted; null = whole picture.
            val zone = metadata?.underVineZoneOrNull
            // Lines follow the zone only when this video matches the reference frame well (15 sample frames).
            val zoneCheck = zone?.referenceProfile?.takeIf { it.isNotEmpty() }?.let(ZoneFollower::decode)
                ?.let { reference -> checkZoneFollowing(retriever, durationMillis, reference) }
            val zoneTracker = zoneCheck?.takeIf { it.follow }?.let { ZoneFollower.Tracker(it.reference, zone.top, zone.bottom, it.medianScore) }
            var heightReader: TrackingFrameReader? = if (sizeEstimator.canEstimateArea && cameraHeightM != null) try {
                TrackingFrameReader(videoPath,
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0)
            } catch (error: Exception) {
                Log.w("WeedDetection", "Motion height unavailable", error)
                null
            } else null
            var weedsHeightTried = 0

            /** Heights for this frame's weeds that still need one; returns one log entry per weed tried. */
            fun measureHeights(timeUs: Long, frame: Bitmap, candidates: List<TrackedDetection>,
                masks: Map<ModelDetection, WeedMask?>): List<JSONObject> {
                val reader = heightReader ?: return emptyList()
                val height = cameraHeightM ?: return emptyList()
                val mats = ArrayList<org.opencv.core.Mat>()
                try {
                    val first = reader.frameAt(timeUs)?.also { mats += it } ?: return emptyList()
                    val flows = MotionHeight.GapsUs.toList().mapNotNull { gap ->
                        reader.frameAt(timeUs + gap)?.also { mats += it }?.let { MotionHeight.flows(first, it) }
                    }
                    val scale = first.cols().toDouble() / frame.width
                    return candidates.map { tracked ->
                        val d = tracked.detection
                        val mask = masks[d]
                        val box = intArrayOf((d.left * scale).toInt(), (d.top * scale).toInt(),
                            kotlin.math.ceil(d.right * scale).toInt(), kotlin.math.ceil(d.bottom * scale).toInt())
                        val isWeed: (Int, Int) -> Boolean = { sx, sy ->
                            val fx = ((sx + 0.5) / scale).toInt().coerceIn(0, frame.width - 1)
                            val fy = ((sy + 0.5) / scale).toInt().coerceIn(0, frame.height - 1)
                            mask?.isWeed(fx, fy) ?: isLikelyGreenVegetation(frame.getPixel(fx, fy))
                        }
                        val result = MotionHeight.combine(flows.map { MotionHeight.pair(it, box, isWeed, height) })
                        tracker.recordHeight(tracked.trackId, result, d.width * d.height)
                        weedsHeightTried += 1
                        when (result) {
                            is MotionHeight.Result.Measured -> JSONObject().put("id", tracked.trackId)
                                .put("topCm", result.topCm).put("medianCm", result.medianCm).put("pairs", result.pairs)
                            is MotionHeight.Result.NotMeasured -> JSONObject().put("id", tracked.trackId)
                                .put("notMeasured", result.reason)
                        }
                    }
                } catch (error: Exception) {
                    Log.w("WeedDetection", "Motion height failed; continuing without it", error)
                    try { reader.close() } catch (_: Exception) {}
                    heightReader = null
                    return emptyList()
                } finally {
                    mats.forEach { it.release() }
                }
            }

            var previousDetectionTimeUs: Long? = null
            var runningCounts = WeedCounts()
            var totalDetections = 0
            var framesScanned = 0
            var writer: DetectionVideoWriter? = null
            var annotatedVideoPath: String? = null
            var sampleFrameWidth = 0
            var sampleFrameHeight = 0
            var diagnostics: java.io.BufferedWriter? = null
            var trackingTimeNs = 0L
            var sharedDecoderEnabled = useSharedDecoder
            var sharedDecoderChecked = false
            var inputPreprocessor: ModelInputPreprocessor? = null
            var pooledInputEnabled = usePooledInput

            fun advanceTracking(timeUs: Long, width: Int, height: Int, advance: Boolean = true) {
                val started = System.nanoTime()
                try {
                    val reader = trackingReader
                    if (reader != null) {
                        try {
                            val gray = reader.frameAt(timeUs)
                            val motion = try {
                                gray?.let { motionEstimator.update(it) }
                            } finally {
                                gray?.release()
                            }
                            if (advance) tracker.advanceMotion(motion, width, height)
                            return
                        } catch (error: Exception) {
                            Log.w("WeedDetection", "Sequential tracking failed; using frame-extraction fallback", error)
                            try { reader.close() } catch (closeError: Exception) {
                                Log.w("WeedDetection", "Unable to close tracking decoder", closeError)
                            }
                            trackingReader = null
                            motionEstimator.close()
                        }
                    }
                    val small = extractTrackingFrame(retriever, timeUs, width, height)
                    try {
                        val motion = small?.let { motionEstimator.update(it) }
                        if (advance) tracker.advanceMotion(motion, width, height)
                    } finally {
                        small?.recycle()
                    }
                } finally { trackingTimeNs += System.nanoTime() - started }
            }

            try { try {
                frameTimes.forEachIndexed { frameIndex, timeUs ->
                    if (isStopped()) throw kotlinx.coroutines.CancellationException("Analysis stopped")
                    onProgress(frameIndex, frameTimes.size)
                    val startedNs = System.nanoTime()
                    trackingTimeNs = 0L
                    val previousTimeUs = previousDetectionTimeUs
                    val intermediateFramesAlreadyRead = sharedDecoderEnabled && previousTimeUs != null
                    if (intermediateFramesAlreadyRead) {
                        for (trackingTimeUs in intermediateMotionTimes(previousTimeUs, timeUs)) {
                            advanceTracking(trackingTimeUs, sampleFrameWidth, sampleFrameHeight)
                        }
                    }
                    val decoded = if (sharedDecoderEnabled) try {
                        var candidate = trackingReader?.detectionFrameAt(timeUs)
                        if (candidate != null && !sharedDecoderChecked) {
                            var expected: Bitmap? = null
                            try {
                                expected = checkNotNull(extractFrame(retriever, timeUs))
                                if (!candidate.bitmap.sameAs(expected)) {
                                    Log.w("WeedDetection", "Decoded pixels differ from platform reader; using original colour frames")
                                    sharedDecoderEnabled = false
                                    candidate.bitmap.recycle()
                                    candidate = candidate.copy(bitmap = expected)
                                    expected = null
                                }
                                sharedDecoderChecked = true
                            } catch (error: Exception) {
                                candidate?.bitmap?.recycle()
                                candidate?.gray?.release()
                                throw error
                            } finally { expected?.recycle() }
                        }
                        candidate
                    } catch (error: Exception) {
                        Log.w("WeedDetection", "Shared decoder unavailable; using frame-extraction fallback", error)
                        try { trackingReader?.close() } catch (closeError: Exception) {
                            Log.w("WeedDetection", "Unable to close shared decoder", closeError)
                        }
                        trackingReader = null
                        sharedDecoderEnabled = false
                        motionEstimator.close()
                        null
                    } else null
                    val frame = decoded?.bitmap ?: extractFrame(retriever, timeUs) ?: return@forEachIndexed
                    try {
                        val decodeTimeNs = System.nanoTime() - startedNs - trackingTimeNs
                        if (writer == null) {
                            val outputFile = createDetectionVideoFile()
                            writer = DetectionVideoWriter(
                                outputFile = outputFile,
                                width = frame.width.even(),
                                height = frame.height.even(),
                                frameIntervalUs = frameTimes.averageIntervalUs(),
                                zone = zone,
                            )
                            annotatedVideoPath = outputFile.absolutePath
                            diagnostics = File(outputFile.parentFile, outputFile.nameWithoutExtension + "_tracking.jsonl")
                                .bufferedWriter()
                            sampleFrameWidth = frame.width
                            sampleFrameHeight = frame.height
                        }

                        if (!intermediateFramesAlreadyRead && previousTimeUs != null) {
                            for (trackingTimeUs in intermediateMotionTimes(previousTimeUs, timeUs)) {
                                advanceTracking(trackingTimeUs, frame.width, frame.height)
                            }
                        }
                        if (decoded == null) {
                            advanceTracking(timeUs, frame.width, frame.height, advance = previousTimeUs != null)
                        } else {
                            val trackingStarted = System.nanoTime()
                            val motion = motionEstimator.update(decoded.gray)
                            if (previousTimeUs != null) tracker.advanceMotion(motion, frame.width, frame.height)
                            trackingTimeNs += System.nanoTime() - trackingStarted
                        }
                        previousDetectionTimeUs = timeUs
                        val trackedNs = System.nanoTime()

                        val input = if (pooledInputEnabled) {
                            try {
                                val processor = inputPreprocessor ?: ModelInputPreprocessor(model.inputShape)
                                    .also { inputPreprocessor = it }
                                processor.prepare(frame)
                            } catch (error: OutOfMemoryError) {
                                inputPreprocessor?.close()
                                inputPreprocessor = null
                                pooledInputEnabled = false
                                Log.w("WeedDetection", "Input cache unavailable; using original preparation", error)
                                frame.toModelInput(model.inputShape)
                            }
                        } else frame.toModelInput(model.inputShape)
                        val preparedNs = System.nanoTime()
                        val output = model.run(input.buffer)
                        val executedNs = System.nanoTime()
                        val allDetections = output
                            .toDetections(ConfidenceThreshold, model.hasRawOneToOneOutput)
                            .map { it.fromModelInputToSource(input) }
                            .filter { it.area > 0f }
                        // Root point = bottom-centre of the box (where the plant meets the ground).
                        val placement = zoneTracker?.update(frame, timeUs / 1000L) ?: ZoneFollower.Placement.Drawn
                        val zoneNow = zone?.let { z -> z.copy(top = placement.move(z.top), bottom = placement.move(z.bottom)) }
                        val detections = if (zoneNow == null) allDetections else allDetections.filter {
                            it.bottom / frame.height in (zoneNow.top - zoneMarginShare)..(zoneNow.bottom + zoneMarginShare) ||
                                zoneNow.containsRoot(it.bottom, frame.height)
                        }
                        val inZone = detections.map { zoneNow?.containsRoot(it.bottom, frame.height) ?: true }
                        val inferredNs = System.nanoTime()

                        totalDetections += inZone.count { it }
                        framesScanned += 1
                        val motionStates = tracker.motionStates
                        val tiltAtFrame = frameTilt?.invoke(timeUs / 1000L)
                        val masks = if (sizeEstimator.canEstimateArea) segmenter?.let { s -> detections.map { s.maskFor(frame, it) } } else null
                        val vegetation = if (sizeEstimator.canEstimateArea) {
                            detections.zip(frame.greenVegetationSamples(detections, masks)).toMap()
                        } else emptyMap()
                        runningCounts = tracker.update(
                            detections = detections,
                            frameNumber = framesScanned,
                            frameWidth = frame.width,
                            frameHeight = frame.height,
                            sampleTimeMillis = timeUs / 1000L,
                            appearances = frame.weedAppearances(detections),
                            estimateSize = { detection, classIndex ->
                                if (!sizeEstimator.canEstimateArea) WeedSizeEstimate(
                                    areaUnavailableCause = sizeEstimator.calibrationIssues.first(),
                                ) else sizeEstimator.estimate(
                                    detection = detection,
                                    frameWidth = frame.width,
                                    frameHeight = frame.height,
                                    classIndex = classIndex,
                                    vegetation = vegetation.getValue(detection),
                                    frameTiltDegrees = tiltAtFrame,
                                )
                            },
                            inZone = inZone,
                        )
                        val countedNs = System.nanoTime()
                        val edge = maxOf(1f, 0.01f * minOf(frame.width, frame.height))
                        val heightCandidates = if (heightReader == null) emptyList() else tracker.lastFrameDetections.filter {
                            tracker.needsHeight(it.trackId, it.detection.width * it.detection.height) && it.detection.left >= edge && it.detection.top >= edge &&
                                it.detection.right <= frame.width - edge && it.detection.bottom <= frame.height - edge
                        }
                        val heightLog = if (heightCandidates.isEmpty()) emptyList() else
                            measureHeights(timeUs, frame, heightCandidates,
                                masks?.let { detections.zip(it).toMap() } ?: emptyMap())
                        val heightNs = System.nanoTime()

                        writer?.writeFrame(
                            bitmap = frame,
                            detections = tracker.lastFrameDetections.filter { it.counted },
                            runningCounts = runningCounts,
                            frameNumber = framesScanned,
                            totalFrames = frameTimes.size,
                            timeSeconds = timeUs / 1_000_000f,
                            zoneNow = zoneNow,
                        )
                        val exportedNs = System.nanoTime()
                        diagnostics?.apply {
                            write(JSONObject().put("frame", framesScanned).put("timeUs", timeUs)
                                .put("inferenceBackend", model.backendName)
                                .put("gpuFallbackReason", model.fallbackReason)
                                .put("inputPreparation", if (pooledInputEnabled) "pooled" else "one_shot")
                                .put("decoder", if (decoded == null || !sharedDecoderEnabled) "frame_extraction" else "shared_sequential")
                                .put("decodedTimeUs", decoded?.presentationTimeUs ?: JSONObject.NULL)
                                .put("count", runningCounts.weedCount)
                                .put("outsideZone", allDetections.size - inZone.count { it })
                                .put("zoneTop", zoneNow?.top ?: JSONObject.NULL)
                                .put("zoneBottom", zoneNow?.bottom ?: JSONObject.NULL)
                                .put("zoneMatch", if (zoneTracker != null) placement.score else JSONObject.NULL)
                                .put("tiltDeg", tiltAtFrame ?: JSONObject.NULL)
                                .put("heights", JSONArray(heightLog))
                                .put("timingMs", JSONObject()
                                    .put("decode", decodeTimeNs / 1_000_000.0)
                                    .put("tracking", trackingTimeNs / 1_000_000.0)
                                    .put("inference", (inferredNs - trackedNs) / 1_000_000.0)
                                    .put("preprocess", (preparedNs - trackedNs) / 1_000_000.0)
                                    .put("modelExecution", (executedNs - preparedNs) / 1_000_000.0)
                                    .put("postprocess", (inferredNs - executedNs) / 1_000_000.0)
                                    .put("counting", (countedNs - inferredNs) / 1_000_000.0)
                                    .put("height", (heightNs - countedNs) / 1_000_000.0)
                                    .put("export", (exportedNs - countedNs) / 1_000_000.0))
                                .put("motion", JSONArray(motionStates.map {
                                    JSONObject().put("id", it.id).put("x", it.prediction.centerX)
                                        .put("y", it.prediction.centerY).put("connected", it.connected)
                                        .put("steps", it.steps).put("uncertainty", it.uncertainty)
                                        .put("provisionalSteps", it.provisionalSteps)
                                }))
                                .put("detections", JSONArray(tracker.lastFrameDetections.map {
                                    JSONObject().put("id", it.trackId).put("new", it.isNew).put("counted", it.counted)
                                        .put("class", it.detection.classIndex).put("confidence", it.detection.confidence)
                                        .put("x", it.detection.centerX).put("y", it.detection.centerY)
                                        .put("width", it.detection.width).put("height", it.detection.height)
                                })).toString())
                            newLine()
                        }
                    } finally {
                        decoded?.gray?.release()
                        frame.recycle()
                    }
                }
            } finally {
                try {
                    writer?.close()
                } finally {
                    try {
                        diagnostics?.close()
                    } finally {
                        try {
                            trackingReader?.close()
                            heightReader?.close()
                        } finally {
                            try {
                                motionEstimator.close()
                            } finally {
                                try { retriever.release() } finally { inputPreprocessor?.close() }
                            }
                        }
                    }
                }
            }
            } catch (error: Throwable) {
                // Stopped or failed: remove the half-written detection video and its log.
                annotatedVideoPath?.let { path ->
                    val video = File(path)
                    video.delete()
                    File(video.parentFile, video.nameWithoutExtension + "_tracking.jsonl").delete()
                }
                throw error
            }
            onProgress(frameTimes.size, frameTimes.size)

            val surveyedGroundAreaM2 = estimateSurveyedGroundAreaM2(
                metadata = metadata,
                frameWidth = sampleFrameWidth,
                frameHeight = sampleFrameHeight,
                topShare = zone?.top?.toDouble() ?: 0.0,
                bottomShare = zone?.bottom?.toDouble() ?: 1.0,
            )
            // Weeds seen only at the picture edge get the typical area of measured weeds of their type (when few).
            val areaFill = fillArea(tracker.countedWeedSizes()).takeIf {
                framesScanned > 0 && sizeEstimator.calibrationIssues.isEmpty() &&
                    runningCounts.areaUnavailableCauses.all { cause -> cause in LowerBoundCauses }
            }
            val recommendation = ReferenceData.herbicideMatrix(context).recommend(
                monocotCount = runningCounts.monocotCount,
                dicotCount = runningCounts.dicotCount,
                totalCount = runningCounts.weedCount,
                surveyedGroundAreaM2 = surveyedGroundAreaM2,
                weedCanopyAreaM2 = areaFill?.areaM2 ?: runningCounts.areaM2,
                monocotAreaM2 = areaFill?.monocotAreaM2 ?: runningCounts.monocotAreaM2,
                dicotAreaM2 = areaFill?.dicotAreaM2 ?: runningCounts.dicotAreaM2,
            )

            segmenter?.close()
            // Weeds without a measured height get the typical height of similar measured weeds (>= 10 measured).
            val filled = fillVolume(areaFill?.weeds ?: tracker.countedWeedSizes())?.takeIf { it.estimatedWeeds > 0 && framesScanned > 0 }
            val allAreas = runningCounts.areaM2 != null || areaFill != null
            return AnalysisResult(
                weedCount = runningCounts.weedCount,
                monocotCount = runningCounts.monocotCount,
                dicotCount = runningCounts.dicotCount,
                areaM2 = if (framesScanned == 0) null else areaFill?.areaM2 ?: runningCounts.areaM2,
                areaFilledWeeds = areaFill?.filledWeeds ?: 0,
                areaErrorPercent = areaFill?.errorPercent,
                areaUnavailableCauses = when {
                    framesScanned == 0 -> setOf(AreaUnavailableCause.InvalidFrame)
                    runningCounts.areaM2 == null && sizeEstimator.calibrationIssues.isNotEmpty() -> sizeEstimator.calibrationIssues
                    areaFill != null -> emptySet()
                    else -> runningCounts.areaUnavailableCauses
                },
                areaMethod = listOfNotNull(
                    AreaMethod,
                    FrameTiltAreaNote.takeIf { frameTilt != null },
                    PaperHeightAreaNote.takeIf { metadata?.usesPaperReference() == true },
                    SegmentationAreaNote.takeIf { segmenter != null },
                    AreaFillNote.takeIf { (areaFill?.filledWeeds ?: 0) > 0 },
                ).joinToString("; "),
                areaLowerBoundM2 = runningCounts.measuredAreaM2.takeIf {
                    framesScanned > 0 && runningCounts.areaM2 == null && areaFill == null && sizeEstimator.calibrationIssues.isEmpty() &&
                        runningCounts.unmeasuredWeeds > 0 && runningCounts.unmeasuredWeeds < runningCounts.weedCount &&
                        runningCounts.areaUnavailableCauses.isNotEmpty() &&
                        runningCounts.areaUnavailableCauses.all { it in LowerBoundCauses }
                },
                unmeasuredWeedCount = runningCounts.unmeasuredWeeds,
                volumeCm3 = if (filled != null) filled.volumeCm3.takeIf { allAreas } else runningCounts.volumeCm3,
                volumeLowerBoundCm3 = if (filled != null) filled.volumeCm3.takeIf { !allAreas } else
                    runningCounts.measuredVolumeCm3.takeIf {
                        runningCounts.volumeCm3 == null && runningCounts.weedsWithVolume > 0
                    },
                weedsWithVolume = filled?.measuredWeeds ?: runningCounts.weedsWithVolume,
                weedsWithEstimatedHeight = filled?.estimatedWeeds ?: 0,
                volumeMethod = if (filled != null) VolumeMethodFilled else VolumeMethod,
                framesScanned = framesScanned,
                videoDurationSeconds = durationMillis / 1000,
                avgDetectionsPerFrame = if (framesScanned == 0) {
                    0f
                } else {
                    totalDetections.toFloat() / framesScanned
                },
                countingMethod = CountingMethod,
                scanQuality = quality.label,
                samplingRate = actualSamplingRate(framesScanned, durationMillis),
                annotatedVideoPath = annotatedVideoPath,
                confidenceThreshold = ConfidenceThreshold,
                modelInput = model.inputShape.joinToString(prefix = "[", postfix = "]"),
                modelOutput = model.outputShape.joinToString(prefix = "[", postfix = "]"),
                treatment = recommendation,
                underVineZone = zone?.encode().orEmpty(),
                underVineZoneFollowed = zoneTracker != null,
                underVineZoneMatch = zoneCheck?.medianScore,
                weeds = (areaFill?.weeds ?: tracker.countedWeedSizes()).sortedBy { it.trackId }.map { weed ->
                    val filledCm = filled?.filledHeightsCm?.get(weed.trackId)
                    val measuredArea = tracker.countedWeedSizes().firstOrNull { it.trackId == weed.trackId }?.areaM2 != null
                    WeedRecord(
                        trackId = weed.trackId,
                        classIndex = weed.classIndex,
                        firstSeenSeconds = weed.firstSeenMillis?.let { it / 1000.0 },
                        lastSeenSeconds = weed.lastSeenMillis?.let { it / 1000.0 },
                        areaM2 = weed.areaM2,
                        heightCm = weed.measuredHeightCm ?: filledCm,
                        heightSource = when {
                            weed.measuredHeightCm != null -> HeightSource.Measured
                            filledCm != null -> HeightSource.Filled
                            else -> null
                        },
                        topCm = weed.measuredTopCm,
                        areaSource = when {
                            measuredArea -> com.paperweed.weedscanner.AreaSource.Measured
                            weed.areaM2 != null -> com.paperweed.weedscanner.AreaSource.Filled
                            else -> null
                        },
                    )
                },
            )
        }
    }

    private fun readDurationMillis(retriever: MediaMetadataRetriever): Long = retriever
        .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
        ?.toLongOrNull()
        ?: 0L

    private fun sampleFrameTimes(
        durationMillis: Long,
        sampleIntervalMillis: Long,
        maxFrames: Int,
    ): List<Long> {
        if (durationMillis <= 0L) return listOf(0L)
        val sampleCount = max(1, minOf(maxFrames, (durationMillis / sampleIntervalMillis).toInt() + 1))
        if (sampleCount == 1) return listOf(0L)
        val lastSampleMillis = max(0L, durationMillis - 250L)
        return (0 until sampleCount).map { index ->
            ((lastSampleMillis * index.toDouble()) / (sampleCount - 1)).roundToLong() * 1000L
        }
    }

    private class ZoneCheck(val reference: Array<DoubleArray>, val medianScore: Double) {
        val follow: Boolean get() = medianScore >= ZoneFollower.FollowVideoScore
    }

    /** Median match of 15 frames spread over 5-95% of the video against the frame the lines were drawn on. */
    private fun checkZoneFollowing(retriever: MediaMetadataRetriever, durationMillis: Long, reference: Array<DoubleArray>): ZoneCheck {
        val scores = (0 until 15).mapNotNull { i ->
            val timeUs = (durationMillis * (0.05 + 0.9 * i / 14.0)).toLong() * 1000L
            val picture = (if (Build.VERSION.SDK_INT >= 27) retriever.getScaledFrameAtTime(timeUs,
                MediaMetadataRetriever.OPTION_CLOSEST_SYNC, ZoneFollower.ProfileWidth * 2, ZoneFollower.ProfileHeight * 2)
            else retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)) ?: return@mapNotNull null
            try { ZoneFollower.align(reference, ZoneFollower.profile(picture)).score } finally { picture.recycle() }
        }.sorted()
        return ZoneCheck(reference, if (scores.isEmpty()) 0.0 else scores[scores.size / 2])
    }

    private fun extractFrame(retriever: MediaMetadataRetriever, timeUs: Long): Bitmap? =
        retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST)

    private fun extractTrackingFrame(
        retriever: MediaMetadataRetriever,
        timeUs: Long,
        width: Int,
        height: Int,
    ): Bitmap? {
        val scale = 480f / max(width, height)
        val targetWidth = (width * scale).roundToInt().coerceAtLeast(1)
        val targetHeight = (height * scale).roundToInt().coerceAtLeast(1)
        if (Build.VERSION.SDK_INT >= 27) {
            return retriever.getScaledFrameAtTime(
                timeUs, MediaMetadataRetriever.OPTION_CLOSEST, targetWidth, targetHeight,
            )
        }
        val frame = extractFrame(retriever, timeUs) ?: return null
        return try {
            Bitmap.createScaledBitmap(frame, targetWidth, targetHeight, true)
                .also { if (it !== frame) frame.recycle() }
        } catch (error: Exception) {
            frame.recycle()
            throw error
        }
    }

    private fun actualSamplingRate(framesScanned: Int, durationMillis: Long): String {
        if (framesScanned <= 0 || durationMillis <= 0L) return "$framesScanned frames"
        val framesPerSecond = framesScanned / (durationMillis / 1000.0)
        return String.format(Locale.US, "%.1f frames per sec, %d frames", framesPerSecond, framesScanned)
    }

    private fun createDetectionVideoFile(): File {
        val directory = File(context.getExternalFilesDir(null), "scan_videos").apply {
            mkdirs()
        }
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(System.currentTimeMillis())
        return File(directory, "scan_$timestamp.mp4")
    }
}

internal fun intermediateMotionTimes(previousTimeUs: Long, timeUs: Long): List<Long> {
    if (timeUs <= previousTimeUs) return emptyList()
    val steps = ((timeUs - previousTimeUs + 99_999L) / 100_000L).toInt().coerceAtLeast(1)
    return (1 until steps).map { previousTimeUs + (timeUs - previousTimeUs) * it / steps }
}

private class DetectionVideoWriter(
    outputFile: File,
    private val width: Int,
    private val height: Int,
    private val frameIntervalUs: Long,
    private val zone: com.paperweed.weedscanner.measure.UnderVineZone? = null,
) : AutoCloseable {
    private val outsideZonePaint = Paint().apply { color = Color.argb(140, 0, 0, 0) }
    private val zoneLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4f
        color = Color.rgb(255, 200, 40)
    }
    private val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
    private val muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
    private val bufferInfo = MediaCodec.BufferInfo()
    private var muxerStarted = false
    private var trackIndex = -1
    private var writtenFrameCount = 0L
    private val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 5f
        color = Color.rgb(40, 210, 110)
    }
    private val labelBackgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(210, 8, 18, 12)
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 42f
        typeface = android.graphics.Typeface.DEFAULT_BOLD
    }

    // The encoder must be configured before its input surface can be created.
    private val inputSurface = run {
        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, OutputBitrate)
            setInteger(MediaFormat.KEY_FRAME_RATE, (1_000_000.0 / frameIntervalUs).roundToInt().coerceAtLeast(1))
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, OutputIFrameInterval)
        }
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        codec.createInputSurface().also { codec.start() }
    }

    fun writeFrame(
        bitmap: Bitmap,
        detections: List<TrackedDetection>,
        runningCounts: WeedCounts,
        frameNumber: Int,
        totalFrames: Int,
        timeSeconds: Float,
        zoneNow: com.paperweed.weedscanner.measure.UnderVineZone? = zone,
    ) {
        // The encoder reports a refused frame only as a bare IllegalStateException (seen on an Android 10 emulator).
        val canvas = try {
            drainEncoder(false)
            inputSurface.lockCanvas(null)
        } catch (error: IllegalStateException) {
            throw IllegalStateException("this phone could not make the marked video", error)
        }
        try {
            canvas.drawColor(Color.BLACK)
            val imageRect = canvas.drawFittedBitmap(bitmap)
            zoneNow?.let { z ->
                // Shade what was ignored: beyond the row (above) and the driving lane (below).
                val topY = imageRect.top + z.top * imageRect.height()
                val bottomY = imageRect.top + z.bottom * imageRect.height()
                canvas.drawRect(imageRect.left, imageRect.top, imageRect.right, topY, outsideZonePaint)
                canvas.drawRect(imageRect.left, bottomY, imageRect.right, imageRect.bottom, outsideZonePaint)
                canvas.drawLine(imageRect.left, topY, imageRect.right, topY, zoneLinePaint)
                canvas.drawLine(imageRect.left, bottomY, imageRect.right, bottomY, zoneLinePaint)
            }
            canvas.drawDetections(detections, imageRect, bitmap.width, bitmap.height)
            canvas.drawScanLabel(
                text = "Monocot: ${runningCounts.monocotCount} | Dicot: ${runningCounts.dicotCount}",
                x = 24f,
                y = (height - 104f).coerceAtLeast(24f),
            )
        } finally {
            inputSurface.unlockCanvasAndPost(canvas)
        }
    }

    private fun Canvas.drawFittedBitmap(bitmap: Bitmap): RectF {
        val scale = min(width / bitmap.width.toFloat(), height / bitmap.height.toFloat())
        val drawWidth = bitmap.width * scale
        val drawHeight = bitmap.height * scale
        val left = (width - drawWidth) / 2f
        val top = (height - drawHeight) / 2f
        val rect = RectF(left, top, left + drawWidth, top + drawHeight)
        drawBitmap(bitmap, null, rect, null)
        return rect
    }

    private fun Canvas.drawDetections(
        detections: List<TrackedDetection>,
        imageRect: RectF,
        frameWidth: Int,
        frameHeight: Int,
    ) {
        val scaleX = imageRect.width() / frameWidth
        val scaleY = imageRect.height() / frameHeight
        detections.forEach { trackedDetection ->
            val detection = trackedDetection.detection
            val rect = RectF(
                imageRect.left + detection.left * scaleX,
                imageRect.top + detection.top * scaleY,
                imageRect.left + detection.right * scaleX,
                imageRect.top + detection.bottom * scaleY,
            )
            drawRect(rect, boxPaint)
            drawScanLabel(
                text = buildString {
                    append(if (trackedDetection.isNew) "COUNTED #" else "SAME #")
                    append("${trackedDetection.trackId} ")
                    append("${detection.classLabel()} ${(detection.confidence * 100).roundToInt()}%")
                },
                x = rect.left.coerceAtLeast(8f),
                y = (rect.top - 42f).coerceAtLeast(8f),
            )
        }
    }

    private fun Canvas.drawScanLabel(text: String, x: Float, y: Float) {
        val padding = 10f
        val baseline = y + padding - labelPaint.fontMetrics.ascent
        val labelWidth = labelPaint.measureText(text) + padding * 2
        val labelHeight = labelPaint.fontMetrics.descent - labelPaint.fontMetrics.ascent + padding * 2
        drawRoundRect(RectF(x, y, x + labelWidth, y + labelHeight), 12f, 12f, labelBackgroundPaint)
        drawText(text, x + padding, baseline, labelPaint)
    }

    private fun drainEncoder(endOfStream: Boolean) {
        if (endOfStream) {
            codec.signalEndOfInputStream()
        }
        while (true) {
            val outputBufferIndex = codec.dequeueOutputBuffer(bufferInfo, 0)
            when {
                outputBufferIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    if (!endOfStream) return
                }
                outputBufferIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    check(!muxerStarted) { "Output format changed after muxer started" }
                    trackIndex = muxer.addTrack(codec.outputFormat)
                    muxer.start()
                    muxerStarted = true
                }
                outputBufferIndex >= 0 -> {
                    val encodedData = codec.getOutputBuffer(outputBufferIndex)
                    if (encodedData != null && bufferInfo.size > 0 && muxerStarted) {
                        encodedData.position(bufferInfo.offset)
                        encodedData.limit(bufferInfo.offset + bufferInfo.size)
                        bufferInfo.presentationTimeUs = writtenFrameCount * frameIntervalUs
                        muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                        writtenFrameCount += 1
                    }
                    val endReached = bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                    codec.releaseOutputBuffer(outputBufferIndex, false)
                    if (endReached) return
                }
            }
        }
    }

    override fun close() {
        runCatching { drainEncoder(endOfStream = true) }
        runCatching { codec.stop() }
        runCatching { codec.release() }
        runCatching { inputSurface.release() }
        runCatching {
            if (muxerStarted) muxer.stop()
        }
        runCatching { muxer.release() }
    }
}

private fun List<Long>.averageIntervalUs(): Long {
    if (size < 2) return 1_000_000L
    return ((last() - first()) / (size - 1L)).coerceAtLeast(1L)
}

private fun ModelDetection.classLabel(): String = when (classIndex) {
    0 -> "dicot"
    1 -> "monocot"
    else -> "weed"
}

private fun Int.even(): Int = (if (this % 2 == 0) this else this - 1).coerceAtLeast(2)
