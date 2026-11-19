package com.paperweed.weedscanner.ml

import com.paperweed.weedscanner.measure.*
import com.paperweed.weedscanner.measure.AreaUnavailableCause
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

// A weed not seen for this long is forgotten (every weed is counted the first time it is seen).
private const val TrackGapMillis = 2_500L
private const val MaxFrameStepForMatch = 2
private const val MinimumHitsForGapReconnect = 2
private const val MinimumAppearanceSimilarity = 0.56f
private const val MinimumGapAppearanceSimilarity = 0.68f
private const val TrackIouThreshold = 0.04f
private const val ClassMismatchPenalty = 0.85f
private const val VelocitySmoothing = 0.35f
private const val EstablishedTrackFrameWidthRatio = 0.08f
private const val EstablishedTrackFrameHeightRatio = 0.07f
private const val MinimumAnchorAreaRatio = 0.12f
private const val MinimumAnchorAspectRatio = 0.20f
private const val MinimumChangedBoxCoverage = 0.55f
private const val MaxProvisionalMotionSteps = 2
private const val MaxHeightAttempts = 2

// One more attempt when the weed shows up clearly bigger than in its measured views (more of the plant seen).
private const val MaxHeightAttemptsWithBiggerView = 3
private const val BiggerViewRatio = 1.3f

// Heights from views at least this share of the biggest measured view's box area are kept.
private const val KeepViewAreaShare = 0.7f

// Filling in heights for unmeasured weeds from similar measured weeds in the same video.
internal const val MinMeasuredForFill = 10
private const val SimilarWeedsForFill = 7

// Bridged matches (unsure or frozen motion): strict overlap with the predicted box, same class.
private const val BridgedMinimumIou = 0.30f
private const val BridgedMinimumSizeRatio = 0.35f
private const val RecentShiftMaxAgeFrames = 3

internal data class WeedCounts(
    val weedCount: Int = 0,
    val monocotCount: Int = 0,
    val dicotCount: Int = 0,
    val areaM2: Double? = 0.0,
    val volumeCm3: Long? = 0L,
    val monocotAreaM2: Double? = 0.0,
    val dicotAreaM2: Double? = 0.0,
    val areaUnavailableCauses: Set<AreaUnavailableCause> = emptySet(),
    /** Sum of the weeds that do have an area, even when the full total is unavailable. */
    val measuredAreaM2: Double = 0.0,
    /** Counted weeds without an area measurement. */
    val unmeasuredWeeds: Int = 0,
    /** Sum of area x measured height for weeds that have both (experimental). */
    val measuredVolumeCm3: Long = 0L,
    /** Counted weeds with a measured height and an area. */
    val weedsWithVolume: Int = 0,
)

/** One measured motion height and the weed's box area (pixels) in that view. */
internal data class HeightView(val result: MotionHeight.Result.Measured, val boxAreaPx: Float)

/** A counted weed's size for the final volume: area, and the measured height when it has one. */
internal data class CountedWeedSize(
    val classIndex: Int?,
    val areaM2: Double?,
    val measuredHeightCm: Double?,
    val trackId: Int = 0,
    /** Video time (ms) when the weed was first and last seen: its place along the row. */
    val firstSeenMillis: Long? = null,
    val lastSeenMillis: Long? = null,
    /** Measured plant height (weed top), cm; null when not measured. */
    val measuredTopCm: Double? = null,
    /** How much the weed's area changed between the views used for it (standard deviation, m²). */
    val areaSpreadM2: Double? = null,
)

/**
 * Volume of the weeds that have an area: measured heights where available, and for the rest the median height of
 * the [SimilarWeedsForFill] measured weeds of the same type closest in area (all types when one type has too few).
 * Filled only when at least [MinMeasuredForFill] weeds have a measured height.
 */
internal data class FilledVolume(
    val volumeCm3: Long,
    val measuredWeeds: Int,
    val estimatedWeeds: Int,
    /** Filled-in (not measured) height per weed, by track id. */
    val filledHeightsCm: Map<Int, Double> = emptyMap(),
)

internal fun fillVolume(weeds: Collection<CountedWeedSize>): FilledVolume? {
    val withArea = weeds.filter { it.areaM2 != null }
    val measured = withArea.filter { it.measuredHeightCm != null }
    if (measured.size < MinMeasuredForFill) return null
    var total = 0.0
    var estimated = 0
    val filled = mutableMapOf<Int, Double>()
    for (weed in withArea) {
        val area = weed.areaM2 ?: continue
        val height = weed.measuredHeightCm ?: run {
            val sameType = measured.filter { it.classIndex == weed.classIndex }
            val pool = if (sameType.size >= SimilarWeedsForFill) sameType else measured
            val logArea = kotlin.math.ln(area.coerceAtLeast(1e-6))
            val nearest = pool.sortedBy { kotlin.math.abs(kotlin.math.ln(it.areaM2!!.coerceAtLeast(1e-6)) - logArea) }
                .take(SimilarWeedsForFill).map { it.measuredHeightCm!! }.sorted()
            estimated += 1
            nearest[(nearest.size - 1) / 2].also { filled[weed.trackId] = it }
        }
        total += area * 10_000.0 * height
    }
    return FilledVolume(total.roundToLong(), measured.size, estimated, filled)
}

internal data class WeedSizeEstimate(
    val areaM2: Double? = null,
    val volumeCm3: Long? = null,
    val areaUnavailableCause: AreaUnavailableCause? = null,
)

internal data class TrackedDetection(
    val detection: ModelDetection,
    val trackId: Int,
    val isNew: Boolean,
    /** False for a weed followed near the under-vine lines but not (yet) counted. */
    val counted: Boolean = true,
)

internal data class TrackMotionState(
    val id: Int,
    val prediction: ModelDetection,
    val connected: Boolean,
    val steps: Int,
    val uncertainty: Float,
    val provisionalSteps: Int = 0,
)

private data class WeedTrack(
    val id: Int,
    var detection: ModelDetection,
    var lastSeenAtMillis: Long,
    var lastSeenFrameNumber: Int,
    val firstSeenAtMillis: Long = lastSeenAtMillis,
    val anchorDetection: ModelDetection = detection,
    val anchorAppearance: WeedAppearance? = null,
    var latestAppearance: WeedAppearance? = anchorAppearance,
    var motionDetection: ModelDetection = detection,
    var motionConnected: Boolean = true,
    var motionSteps: Int = 0,
    var motionUncertainty: Float = 0f,
    var provisionalMotionSteps: Int = 0,
    var lastMotionDx: Float = 0f,
    var lastMotionDy: Float = 0f,
    var velocityX: Float = 0f,
    var velocityY: Float = 0f,
    var hits: Int = 1,
    /** Views with the root inside the under-vine zone; the weed counts while these are at least half of [hits]. */
    var zoneHits: Int = 1,
    var counted: Boolean = false,
    var countedClassIndex: Int? = null,
    var countedSize: WeedSizeEstimate? = null,
    var countedSizeClassIndex: Int? = null,
    val areaMeasurements: TrackAreaMeasurements = TrackAreaMeasurements(),
    val heightViews: MutableList<HeightView> = mutableListOf(),
    var heightAttempts: Int = 0,
    val classConfidence: MutableMap<Int, Float> = mutableMapOf(
        detection.classIndex to detection.confidence,
    ),
) {
    val classIndex: Int
        get() = classConfidence.maxByOrNull { it.value }?.key ?: detection.classIndex

    fun update(
        next: ModelDetection,
        sampleTimeMillis: Long,
        frameNumber: Int,
        appearance: WeedAppearance?,
    ) {
        val elapsedSeconds = ((sampleTimeMillis - lastSeenAtMillis).coerceAtLeast(1L)) / 1000f
        val measuredVelocityX = (next.centerX - detection.centerX) / elapsedSeconds
        val measuredVelocityY = (next.centerY - detection.centerY) / elapsedSeconds
        if (hits == 1) {
            velocityX = measuredVelocityX
            velocityY = measuredVelocityY
        } else {
            velocityX = velocityX * VelocitySmoothing + measuredVelocityX * (1f - VelocitySmoothing)
            velocityY = velocityY * VelocitySmoothing + measuredVelocityY * (1f - VelocitySmoothing)
        }
        detection = next
        motionDetection = next
        motionConnected = true
        motionSteps = 0
        motionUncertainty = 0f
        provisionalMotionSteps = 0
        lastMotionDx = 0f
        lastMotionDy = 0f
        lastSeenAtMillis = sampleTimeMillis
        lastSeenFrameNumber = frameNumber
        if (appearance != null) latestAppearance = appearance
        hits += 1
        classConfidence[next.classIndex] =
            classConfidence.getOrDefault(next.classIndex, 0f) + next.confidence
    }
}

private data class MatchCandidate(
    val trackIndex: Int,
    val detectionIndex: Int,
    val score: Float,
)

internal class WeedTrackCounter(
    /** Bridged matching for unsure/frozen motion (2026-11-12); off only to compare with the previous behaviour. */
    private val bridgedMatching: Boolean = true,
) {
    private val tracks = mutableListOf<WeedTrack>()
    private var counts = WeedCounts()
    private var nextTrackId = 1
    private var measuredAreaM2 = 0.0
    private var measuredVolumeCm3 = 0L
    private var unmeasuredWeedCount = 0
    private var measuredMonocotAreaM2 = 0.0
    private var measuredDicotAreaM2 = 0.0
    private var unmeasuredMonocotCount = 0
    private var unmeasuredDicotCount = 0
    private val areaFailureCounts = mutableMapOf<AreaUnavailableCause, Int>()
    private var weedsWithVolume = 0
    private val countedWeeds = mutableMapOf<Int, CountedWeedSize>()

    // Ground shift per frame measured from weeds matched in consecutive frames (pixels).
    private var recentShift: Pair<Float, Float>? = null
    private var recentShiftFrame = Int.MIN_VALUE

    var lastFrameDetections: List<TrackedDetection> = emptyList()
        private set

    val motionStates: List<TrackMotionState>
        get() = tracks.map {
            TrackMotionState(it.id, it.motionDetection, it.motionConnected && it.provisionalMotionSteps == 0,
                it.motionSteps, it.motionUncertainty, it.provisionalMotionSteps)
        }

    fun advanceMotion(motion: FrameMotion?, frameWidth: Int, frameHeight: Int) {
        tracks.forEach { track ->
            if (!track.motionConnected) return@forEach
            val prediction = motion?.predict(track.motionDetection, frameWidth, frameHeight)
            if (prediction == null) {
                // Bridge only a short local feature dropout; this is never matchable until verified.
                if (motion != null && motion.points.isNotEmpty() && track.motionSteps > 0 &&
                    track.provisionalMotionSteps < MaxProvisionalMotionSteps
                ) {
                    track.motionDetection = track.motionDetection.copy(
                        centerX = track.motionDetection.centerX + track.lastMotionDx * frameWidth,
                        centerY = track.motionDetection.centerY + track.lastMotionDy * frameHeight,
                    )
                    track.motionSteps += 1
                    track.provisionalMotionSteps += 1
                    track.motionUncertainty += 0.01f
                    if (track.motionUncertainty > 0.04f) track.motionConnected = false
                } else track.motionConnected = false
            } else {
                val dx = (prediction.detection.centerX - track.motionDetection.centerX) / frameWidth
                val dy = (prediction.detection.centerY - track.motionDetection.centerY) / frameHeight
                if (track.provisionalMotionSteps > 0 &&
                    hypot(dx - track.lastMotionDx, dy - track.lastMotionDy) >
                    max(0.025f, hypot(track.lastMotionDx, track.lastMotionDy) * 0.5f)
                ) {
                    track.motionConnected = false
                    return@forEach
                }
                track.motionDetection = prediction.detection
                track.lastMotionDx = dx
                track.lastMotionDy = dy
                track.provisionalMotionSteps = 0
                track.motionUncertainty += prediction.uncertainty
                track.motionSteps += 1
                if (track.motionUncertainty > 0.04f) track.motionConnected = false
            }
        }
        // A weed that has left the image cannot donate its ID to a later arriving weed.
        tracks.removeAll { track ->
            track.motionConnected && track.provisionalMotionSteps == 0 && track.motionSteps > 0 &&
                (track.motionDetection.right < 0f || track.motionDetection.left > frameWidth ||
                    track.motionDetection.bottom < 0f || track.motionDetection.top > frameHeight)
        }
    }

    fun update(
        detections: List<ModelDetection>,
        frameNumber: Int,
        frameWidth: Int,
        frameHeight: Int,
        sampleTimeMillis: Long = (frameNumber - 1L) * 1000L,
        appearances: List<WeedAppearance?> = List(detections.size) { null },
        estimateSize: (ModelDetection, Int) -> WeedSizeEstimate = { _, _ -> WeedSizeEstimate() },
        /** Per detection: is its root inside the under-vine zone in this frame? (All true without a zone.) */
        inZone: List<Boolean> = List(detections.size) { true },
    ): WeedCounts {
        require(inZone.size == detections.size) { "Each detection must have a corresponding zone entry" }
        require(appearances.size == detections.size) {
            "Each detection must have a corresponding appearance entry"
        }
        val frameDetections = arrayOfNulls<TrackedDetection>(detections.size)
        tracks.removeAll { track -> sampleTimeMillis - track.lastSeenAtMillis > TrackGapMillis }

        val shift = recentShift.takeIf { frameNumber - recentShiftFrame in 1..RecentShiftMaxAgeFrames }
        val candidates = tracks.flatMapIndexed { trackIndex, track ->
            detections.mapIndexedNotNull { detectionIndex, detection ->
                val score = track.matchScore(
                    next = detection,
                    nextAppearance = appearances[detectionIndex],
                    sampleTimeMillis = sampleTimeMillis,
                    frameNumber = frameNumber,
                    frameWidth = frameWidth,
                    frameHeight = frameHeight,
                ).takeIf { it > 0f } ?: if (bridgedMatching) track.bridgedMatchScore(detection, frameNumber, shift) else 0f
                score.takeIf { it > 0f }?.let {
                    MatchCandidate(trackIndex, detectionIndex, it)
                }
            }
        }.sortedByDescending { it.score }

        val matchedTracks = mutableSetOf<Int>()
        val matchedDetections = mutableSetOf<Int>()
        val frameShifts = mutableListOf<Pair<Float, Float>>()
        candidates.forEach { candidate ->
            if (candidate.trackIndex in matchedTracks || candidate.detectionIndex in matchedDetections) {
                return@forEach
            }
            val track = tracks[candidate.trackIndex]
            val detection = detections[candidate.detectionIndex]
            if (track.lastSeenFrameNumber == frameNumber - 1) {
                frameShifts += (detection.centerX - track.detection.centerX) to (detection.centerY - track.detection.centerY)
            }
            track.update(
                next = detection,
                sampleTimeMillis = sampleTimeMillis,
                frameNumber = frameNumber,
                appearance = appearances[candidate.detectionIndex],
            )
            if (inZone[candidate.detectionIndex]) track.zoneHits += 1
            collectAreaSample(track, detection, frameWidth, frameHeight, estimateSize)
            // A weed on a zone line counts only while it was inside in at least half of its views.
            val wasCounted = track.counted
            val inside = track.zoneHits * 2 >= track.hits
            if (inside && !wasCounted) countNewTrack(track) else if (!inside && wasCounted) uncountTrack(track)
            correctClassIfChanged(track)
            if (track.counted) refreshCountedSize(track)
            frameDetections[candidate.detectionIndex] = TrackedDetection(
                detection = detection,
                trackId = track.id,
                isNew = track.counted && !wasCounted,
                counted = track.counted,
            )
            matchedTracks += candidate.trackIndex
            matchedDetections += candidate.detectionIndex
        }

        detections.forEachIndexed { detectionIndex, detection ->
            if (detectionIndex !in matchedDetections) {
                val track = WeedTrack(
                    id = nextTrackId++,
                    detection = detection,
                    lastSeenAtMillis = sampleTimeMillis,
                    lastSeenFrameNumber = frameNumber,
                    anchorAppearance = appearances[detectionIndex],
                    zoneHits = if (inZone[detectionIndex]) 1 else 0,
                )
                collectAreaSample(track, detection, frameWidth, frameHeight, estimateSize)
                if (inZone[detectionIndex]) countNewTrack(track)
                tracks += track
                frameDetections[detectionIndex] = TrackedDetection(
                    detection = detection,
                    trackId = track.id,
                    isNew = track.counted,
                    counted = track.counted,
                )
            }
        }

        if (frameShifts.isNotEmpty()) {
            recentShift = frameShifts.map { it.first }.median() to frameShifts.map { it.second }.median()
            recentShiftFrame = frameNumber
        }
        lastFrameDetections = frameDetections.filterNotNull()
        return counts
    }

    /**
     * True while a counted weed has views left to measure: up to [MaxHeightAttempts] clear views, plus one more
     * when it now shows a box at least [BiggerViewRatio] times its biggest measured view (more of the plant seen).
     */
    fun needsHeight(trackId: Int, boxAreaPx: Float): Boolean {
        val track = tracks.firstOrNull { it.id == trackId } ?: return false
        if (!track.counted) return false
        if (track.heightAttempts < MaxHeightAttempts) return true
        val biggest = track.heightViews.maxOfOrNull { it.boxAreaPx } ?: return false
        return track.heightAttempts < MaxHeightAttemptsWithBiggerView && boxAreaPx >= BiggerViewRatio * biggest
    }

    /** Records one view's motion height; the weed's height is the median of its biggest measured views. */
    fun recordHeight(trackId: Int, result: MotionHeight.Result, boxAreaPx: Float) {
        val track = tracks.firstOrNull { it.id == trackId } ?: return
        track.heightAttempts += 1
        if (result is MotionHeight.Result.Measured) {
            track.heightViews += HeightView(result, boxAreaPx)
            if (track.counted) refreshCountedSize(track)
        }
    }

    /** Every counted weed's area and measured height so far (for [fillVolume]). */
    fun countedWeedSizes(): Collection<CountedWeedSize> = countedWeeds.values

    private fun countNewTrack(track: WeedTrack) {
        track.counted = true
        val classIndex = track.classIndex
        track.countedClassIndex = classIndex
        counts = counts.copy(
            weedCount = counts.weedCount + 1,
            dicotCount = counts.dicotCount + if (classIndex == 0) 1 else 0,
            monocotCount = counts.monocotCount + if (classIndex == 1) 1 else 0,
        )
        refreshCountedSize(track)
    }

    /** Takes a weed back out of the count and the size totals (it turned out to sit outside the under-vine zone). */
    private fun uncountTrack(track: WeedTrack) {
        val classIndex = track.countedClassIndex
        counts = counts.copy(
            weedCount = counts.weedCount - 1,
            dicotCount = counts.dicotCount - if (classIndex == 0) 1 else 0,
            monocotCount = counts.monocotCount - if (classIndex == 1) 1 else 0,
        )
        track.counted = false
        track.countedClassIndex = null
        removeCountedSize(track)
        countedWeeds.remove(track.id)
        publishSizeTotals()
    }

    private fun correctClassIfChanged(track: WeedTrack) {
        val previousClass = track.countedClassIndex ?: return
        val newClass = track.classIndex
        if (previousClass == newClass) return

        counts = counts.copy(
            dicotCount = counts.dicotCount - (if (previousClass == 0) 1 else 0) +
                (if (newClass == 0) 1 else 0),
            monocotCount = counts.monocotCount - (if (previousClass == 1) 1 else 0) +
                (if (newClass == 1) 1 else 0),
        )
        track.countedClassIndex = newClass
    }

    private fun collectAreaSample(
        track: WeedTrack,
        detection: ModelDetection,
        frameWidth: Int,
        frameHeight: Int,
        estimateSize: (ModelDetection, Int) -> WeedSizeEstimate,
    ) {
        val estimate = estimateSize(detection, track.classIndex)
        track.areaMeasurements.consider(detection, frameWidth, frameHeight, estimate)
    }

    private fun refreshCountedSize(track: WeedTrack) {
        val area = track.areaMeasurements.areaM2
        val biggestView = track.heightViews.maxOfOrNull { it.boxAreaPx }
        val keptViews = track.heightViews.filter { it.boxAreaPx >= KeepViewAreaShare * (biggestView ?: 0f) }
        val heightCm = keptViews.map { it.result.medianCm }.sorted().takeIf { it.isNotEmpty() }
            ?.let { it[(it.size - 1) / 2] }?.coerceAtLeast(0.0)
        // Plant height (top of the weed, 95th percentile of its pixels): what label height limits refer to.
        val topCm = keptViews.map { it.result.topCm }.sorted().takeIf { it.isNotEmpty() }
            ?.let { it[(it.size - 1) / 2] }?.coerceAtLeast(0.0)
        countedWeeds[track.id] = CountedWeedSize(track.classIndex, area, heightCm, track.id, track.firstSeenAtMillis,
            track.lastSeenAtMillis, topCm, track.areaMeasurements.spreadM2)
        val revised = WeedSizeEstimate(
            areaM2 = area,
            // Measured canopy height (median of the weed's pixels) x ground area; no height, no volume.
            volumeCm3 = if (area != null && heightCm != null) (area * 10_000.0 * heightCm).roundToLong() else null,
            areaUnavailableCause = if (area == null) track.areaMeasurements.lastFailure else null,
        )
        val previous = track.countedSize
        val previousClassIndex = track.countedSizeClassIndex
        if (previous == revised && previousClassIndex == track.classIndex) return

        removeCountedSize(track)
        if (revised.areaM2 == null) unmeasuredWeedCount += 1
        else measuredAreaM2 += revised.areaM2
        measuredVolumeCm3 += revised.volumeCm3 ?: 0L
        if (revised.volumeCm3 != null) weedsWithVolume += 1
        addClassArea(track.classIndex, revised.areaM2)
        revised.areaUnavailableCause?.let { cause ->
            areaFailureCounts[cause] = areaFailureCounts.getOrDefault(cause, 0) + 1
        }

        track.countedSize = revised
        track.countedSizeClassIndex = track.classIndex
        publishSizeTotals()
    }

    /** Takes the weed's current size out of the running totals. */
    private fun removeCountedSize(track: WeedTrack) {
        val previous = track.countedSize ?: return
        previous.areaUnavailableCause?.let { cause ->
            areaFailureCounts[cause] = areaFailureCounts.getValue(cause) - 1
        }
        if (previous.areaM2 == null) unmeasuredWeedCount -= 1
        else measuredAreaM2 -= previous.areaM2
        measuredVolumeCm3 -= previous.volumeCm3 ?: 0L
        if (previous.volumeCm3 != null) weedsWithVolume -= 1
        removeClassArea(track.countedSizeClassIndex, previous.areaM2)
        track.countedSize = null
        track.countedSizeClassIndex = null
    }

    private fun publishSizeTotals() {
        counts = counts.copy(
            areaM2 = if (unmeasuredWeedCount == 0) measuredAreaM2.coerceAtLeast(0.0) else null,
            volumeCm3 = if (unmeasuredWeedCount == 0 && weedsWithVolume == counts.weedCount) measuredVolumeCm3 else null,
            monocotAreaM2 = if (unmeasuredMonocotCount == 0) measuredMonocotAreaM2.coerceAtLeast(0.0) else null,
            dicotAreaM2 = if (unmeasuredDicotCount == 0) measuredDicotAreaM2.coerceAtLeast(0.0) else null,
            areaUnavailableCauses = areaFailureCounts.filterValues { it > 0 }.keys.toSet(),
            measuredAreaM2 = measuredAreaM2.coerceAtLeast(0.0),
            unmeasuredWeeds = unmeasuredWeedCount,
            measuredVolumeCm3 = measuredVolumeCm3.coerceAtLeast(0L),
            weedsWithVolume = weedsWithVolume,
        )
    }

    // Tracks area per weed class alongside the combined total above, so mixed-stand scans can
    // report percent ground cover separately for monocot and dicot weeds. Only classes 0 (dicot)
    // and 1 (monocot) are tracked, matching how monocotCount/dicotCount already ignore other
    // class indices.
    private fun addClassArea(classIndex: Int?, areaM2: Double?) {
        when (classIndex) {
            0 -> if (areaM2 == null) unmeasuredDicotCount += 1 else measuredDicotAreaM2 += areaM2
            1 -> if (areaM2 == null) unmeasuredMonocotCount += 1 else measuredMonocotAreaM2 += areaM2
        }
    }

    private fun removeClassArea(classIndex: Int?, areaM2: Double?) {
        when (classIndex) {
            0 -> if (areaM2 == null) unmeasuredDicotCount -= 1 else measuredDicotAreaM2 -= areaM2
            1 -> if (areaM2 == null) unmeasuredMonocotCount -= 1 else measuredMonocotAreaM2 -= areaM2
        }
    }
}

private fun WeedTrack.matchScore(
    next: ModelDetection,
    nextAppearance: WeedAppearance?,
    sampleTimeMillis: Long,
    frameNumber: Int,
    frameWidth: Int,
    frameHeight: Int,
): Float {
    if (provisionalMotionSteps > 0) return 0f
    if (motionConnected && motionSteps > 0) {
        return measuredMotionScore(next, frameWidth, frameHeight, frameNumber - lastSeenFrameNumber)
    }
    // A broken camera-motion chain cannot reconnect through stale coordinates/green appearance.
    if (!motionConnected && frameNumber - lastSeenFrameNumber > 1) return 0f
    val elapsedSeconds = ((sampleTimeMillis - lastSeenAtMillis).coerceAtLeast(1L)) / 1000f
    val predictionSeconds = elapsedSeconds.coerceAtMost(1f)
    val predictedX = detection.centerX + velocityX * predictionSeconds
    val predictedY = detection.centerY + velocityY * predictionSeconds
    val timeScale = (0.85f + elapsedSeconds * 0.20f).coerceIn(0.95f, 1.35f)
    val established = hits >= 2
    val frameStep = frameNumber - lastSeenFrameNumber
    val latestAppearanceSimilarity = nextAppearance?.let { latestAppearance?.similarity(it) }
    val anchorAppearanceSimilarity = nextAppearance?.let { anchorAppearance?.similarity(it) }
    val appearanceSimilarity = if (frameStep <= 1) {
        latestAppearanceSimilarity ?: anchorAppearanceSimilarity
    } else {
        listOfNotNull(anchorAppearanceSimilarity, latestAppearanceSimilarity).minOrNull()
    }
    val consecutiveAppearanceRecovery = frameStep <= 1 &&
        (latestAppearanceSimilarity ?: 0f) >= MinimumGapAppearanceSimilarity
    val allowedX = if (established) {
        max(detection.width * 0.9f, frameWidth * EstablishedTrackFrameWidthRatio)
    } else {
        max(detection.width * 2.0f, frameWidth * 0.18f)
    } * timeScale
    val allowedY = if (established) {
        max(detection.height * 0.8f, frameHeight * EstablishedTrackFrameHeightRatio)
    } else {
        max(detection.height * 1.4f, frameHeight * 0.14f)
    } * timeScale
    val distanceX = abs(next.centerX - predictedX)
    val distanceY = abs(next.centerY - predictedY)
    if (distanceX > allowedX || distanceY > allowedY) return 0f

    if (frameStep > MaxFrameStepForMatch && hits < MinimumHitsForGapReconnect) return 0f
    val iou = detection.iou(next)
    val sizeRatio = min(detection.area, next.area) / max(detection.area, next.area).coerceAtLeast(1f)
    if (sizeRatio < 0.18f && iou < 0.10f && !consecutiveAppearanceRecovery) return 0f
    if (established && !consecutiveAppearanceRecovery) {
        val anchorAreaRatio = min(anchorDetection.area, next.area) /
            max(anchorDetection.area, next.area).coerceAtLeast(1f)
        val anchorAspectRatio = ratioSimilarity(anchorDetection.aspectRatio, next.aspectRatio)
        if (anchorAreaRatio < MinimumAnchorAreaRatio ||
            anchorAspectRatio < MinimumAnchorAspectRatio
        ) {
            return 0f
        }
    }
    val normalizedDistance = hypot(distanceX / allowedX, distanceY / allowedY)
    val distanceScore = (1f - normalizedDistance / 1.4142f).coerceAtLeast(0f)
    val minimumDistanceScore = if (established) 0.50f else 0.25f
    if (iou < TrackIouThreshold && distanceScore < minimumDistanceScore) return 0f

    if (appearanceSimilarity != null) {
        val requiredSimilarity = if (frameStep > MaxFrameStepForMatch) {
            MinimumGapAppearanceSimilarity
        } else {
            MinimumAppearanceSimilarity
        }
        if (appearanceSimilarity < requiredSimilarity) return 0f
    } else if (frameStep > MaxFrameStepForMatch) {
        return 0f
    }

    val classFactor = if (next.classIndex == classIndex) 1f else ClassMismatchPenalty
    val appearanceScore = appearanceSimilarity ?: 0f
    return (iou * 1.5f + distanceScore + sizeRatio * 0.25f + appearanceScore * 0.75f) * classFactor
}

/**
 * A weed the motion step was unsure about (bridged at its last speed) or lost on the very next
 * frame (moved by the recent ground shift) may continue only when a same-class box overlaps that
 * prediction strongly. Scores below normal matches so a confident match always wins.
 * Added 2026-11-12 from the user's duplicate review of the 97-weed run.
 */
private fun WeedTrack.bridgedMatchScore(next: ModelDetection, frameNumber: Int, recentShift: Pair<Float, Float>?): Float {
    val frameStep = frameNumber - lastSeenFrameNumber
    if (next.classIndex != classIndex) return 0f
    val predicted = when {
        provisionalMotionSteps > 0 && frameStep in 1..2 -> motionDetection
        !motionConnected && motionSteps == 0 && frameStep == 1 && recentShift != null ->
            detection.copy(centerX = detection.centerX + recentShift.first, centerY = detection.centerY + recentShift.second)
        else -> return 0f
    }
    val overlap = predicted.iou(next)
    val sizeRatio = min(predicted.area, next.area) / max(predicted.area, next.area).coerceAtLeast(1f)
    if (overlap < BridgedMinimumIou || sizeRatio < BridgedMinimumSizeRatio) return 0f
    return 0.4f + overlap
}

private fun WeedTrack.measuredMotionScore(
    next: ModelDetection, frameWidth: Int, frameHeight: Int, frameStep: Int,
): Float {
    val predicted = motionDetection
    val allowedX = max(predicted.width * 0.4f, frameWidth * 0.025f) + frameWidth * motionUncertainty
    val allowedY = max(predicted.height * 0.4f, frameHeight * 0.025f) + frameHeight * motionUncertainty
    val dx = abs(next.centerX - predicted.centerX) / allowedX
    val dy = abs(next.centerY - predicted.centerY) / allowedY
    val sizeRatio = min(predicted.area, next.area) / max(predicted.area, next.area).coerceAtLeast(1f)
    val overlap = predicted.iou(next)
    if (dx > 1f || dy > 1f) {
        // A partial box can become a full-plant box without sharing the same centre.
        // Require strong spatial support and a continuous motion chain, not similar colour.
        val intersection = overlap * (predicted.area + next.area) / (1f + overlap)
        val smallerCoverage = intersection / min(predicted.area, next.area).coerceAtLeast(1f)
        if (frameStep == 1 && next.classIndex == classIndex && sizeRatio in 0.15f..0.65f &&
            overlap >= 0.10f && smallerCoverage >= MinimumChangedBoxCoverage
        ) {
            return 0.5f + 2f * overlap + sizeRatio * 0.25f
        }
        return 0f
    }
    if (sizeRatio < 0.15f && overlap < 0.15f) return 0f
    val classFactor = if (next.classIndex == classIndex) 1f else ClassMismatchPenalty
    return (2f * overlap + 1f - hypot(dx, dy) / 1.4142f + sizeRatio * 0.25f) * classFactor
}

private val ModelDetection.aspectRatio: Float
    get() = width / height.coerceAtLeast(1f)

private fun ratioSimilarity(first: Float, second: Float): Float =
    min(first, second) / max(first, second).coerceAtLeast(0.001f)

private fun ModelDetection.iou(other: ModelDetection): Float {
    val intersectionLeft = max(left, other.left)
    val intersectionTop = max(top, other.top)
    val intersectionRight = min(right, other.right)
    val intersectionBottom = min(bottom, other.bottom)
    val intersection = max(0f, intersectionRight - intersectionLeft) *
        max(0f, intersectionBottom - intersectionTop)
    val union = area + other.area - intersection
    return if (union <= 0f) 0f else intersection / union
}
