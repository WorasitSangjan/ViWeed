package com.paperweed.weedscanner

import com.paperweed.weedscanner.guidance.*
import com.paperweed.weedscanner.measure.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.math.tan

// A detection run: its state on screen, its result, the weeds it counted, detection modes and saved herbicide references. (split from AppModels.kt on 2026-11-17)

/** Open this saved analysis on its result page (e.g. after tapping "Detection finished"). */
data class ResultNavigationRequest(val analysisId: Long, val requestedAtMillis: Long = System.currentTimeMillis())

data class AnalysisState(
    val isRunning: Boolean = false,
    val selectedVideoId: Long? = null,
    val message: String = "Select a video to detect",
    val result: AnalysisResult? = null,
    val selectedAnalysisId: Long? = null,
    /** Percent done while a detection runs. */
    val progressPercent: Int? = null,
)

data class AnalysisResult(
    val weedCount: Int,
    val monocotCount: Int,
    val dicotCount: Int,
    val areaM2: Double? = null,
    val areaMethod: String = "",
    val volumeCm3: Long? = null,
    val volumeMethod: String = "",
    val framesScanned: Int,
    val videoDurationSeconds: Long,
    val avgDetectionsPerFrame: Float,
    val countingMethod: String,
    val scanQuality: String,
    val samplingRate: String,
    val annotatedVideoPath: String?,
    val confidenceThreshold: Float,
    val modelInput: String,
    val modelOutput: String,
    val treatment: TreatmentRecommendation? = null,
    val areaUnavailableCauses: Set<AreaUnavailableCause> = emptySet(),
    /** Lower limit when only edge-only or unmeasured weeds are missing (camera setup was valid). */
    val areaLowerBoundM2: Double? = null,
    val unmeasuredWeedCount: Int = 0,
    /** Experimental motion-height volume of the weeds that got a height, when not every weed did. */
    val volumeLowerBoundCm3: Long? = null,
    val weedsWithVolume: Int = 0,
    /** Weeds whose height was filled in from similar measured weeds in the same video (not measured). */
    val weedsWithEstimatedHeight: Int = 0,
    /** One entry per counted weed; saved in the weeds table, not in the record text. */
    val weeds: List<WeedRecord> = emptyList(),
    /** Under-vine zone the weeds were counted in (UnderVineZone.encode()); empty = whole picture. */
    val underVineZone: String = "",
    /** True when the lines followed the zone as the ATV moved (the video matched the drawn frame well). */
    val underVineZoneFollowed: Boolean = false,
    /** Median match of the video's sample frames with the frame the lines were drawn on (0-1); null = not checked. */
    val underVineZoneMatch: Double? = null,
    /** Weeds seen only at the picture edge whose area was filled in with the typical size of measured weeds. */
    val areaFilledWeeds: Int = 0,
    /** Likely error of the weed area (95% range, ±%), from frame-to-frame size changes and filled-in weeds. */
    val areaErrorPercent: Double? = null,
)

enum class HeightSource { Measured, Filled }

/** Measured = from the weed's own views; Filled = typical area of measured weeds of its type (seen only at the edge). */
enum class AreaSource { Measured, Filled }

/** One counted weed in one drive. Seconds are video time: the weed's place along the row. */
data class WeedRecord(
    val trackId: Int,
    /** 0 = broadleaf (dicot), 1 = grass (monocot), null = unknown. */
    val classIndex: Int?,
    val firstSeenSeconds: Double?,
    val lastSeenSeconds: Double?,
    val areaM2: Double?,
    val heightCm: Double?,
    val heightSource: HeightSource?,
    /** Measured plant height (top of the weed), cm; only for measured weeds. Experimental. */
    val topCm: Double? = null,
    val areaSource: AreaSource? = null,
) {
    val volumeCm3: Double?
        get() = if (areaM2 != null && heightCm != null) areaM2 * 10_000.0 * heightCm else null
}

enum class ScanQuality(
    val label: String,
    val framesPerSecond: String,
    val samplingRate: String,
    val definition: String,
    val sampleIntervalMillis: Long,
    val maxFrames: Int,
) {
    Fast(
        label = "Fast",
        framesPerSecond = "3 frames per second",
        samplingRate = "3 frames per sec, max 900",
        definition = "Shorter processing time.",
        sampleIntervalMillis = 333L,
        maxFrames = 900,
    ),
    Standard(
        label = "Standard",
        framesPerSecond = "5 frames per second",
        samplingRate = "5 frames per sec, max 1500",
        definition = "Recommended for everyday use.",
        sampleIntervalMillis = 200L,
        maxFrames = 1500,
    ),
    High(
        label = "High",
        framesPerSecond = "8 frames per second",
        samplingRate = "8 frames per sec, max 2400",
        definition = "Examines more of the video; takes longer.",
        sampleIntervalMillis = 125L,
        maxFrames = 2400,
    );

    val fps: Int get() = (1000.0 / sampleIntervalMillis).roundToInt()

    // Keep label stable for saved results and benchmark records.
    val displayLabel: String get() = when (this) {
        Fast -> "Quick check"
        Standard -> "Standard check"
        High -> "Thorough check"
    }
}

fun String.toDetectionModeLabel(): String = ScanQuality.entries
    .firstOrNull { it.label == this || it.displayLabel == this }?.displayLabel ?: this

/**
 * The herbicide reference saved with a drive: weed group, cover, category, candidate ingredients and checks.
 * Older drives also stored pressure tiers, spray volumes and general notes; those were never shown and were removed
 * on 2026-11-16 (older saves still load; the extra values are ignored).
 */
data class TreatmentRecommendation(
    val weedProfile: String,
    val weedCanopyAreaM2: Double? = null,
    val surveyedGroundAreaM2: Double? = null,
    val percentGroundCover: Double? = null,
    val coverageTier: String = "",
    val coverageBasis: String = "",
    val category: String,
    val outputWording: String,
    val activeIngredients: List<String>,
    val requiredInputsBeforeProductOrRate: List<String> = emptyList(),
    val safetyGate: String,
    /** Separate grass and broadleaf references when both weed types are present. */
    val typeBreakdown: List<TypeRecommendation> = emptyList(),
)

data class TypeRecommendation(
    val typeLabel: String,
    val weedCanopyAreaM2: Double? = null,
    val surveyedGroundAreaM2: Double? = null,
    val percentGroundCover: Double? = null,
    val coverageTier: String = "",
    val coverageBasis: String = "",
    val category: String,
    val outputWording: String,
    val activeIngredients: List<String>,
    val requiredInputsBeforeProductOrRate: List<String> = emptyList(),
    val safetyGate: String,
)
