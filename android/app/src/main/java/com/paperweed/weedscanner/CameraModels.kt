package com.paperweed.weedscanner

import kotlin.math.atan
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.math.tan
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CameraStatus(
    val rearCamera: CheckState = CheckState.Waiting,
    val zoom: String = "Waiting",
    val stabilization: String = "Steady: checking",
    val metadata: String = "Waiting",
    val phoneModel: String = "",
    val lensProfiles: List<LensProfile> = emptyList(),
)

data class LensProfile(
    val label: String,
    val cameraId: String,
    val focalLengthMm: Float,
    val horizontalFovDeg: Float,
    val verticalFovDeg: Float,
) {
    val displayLine: String
        get() = "$label · ${horizontalFovDeg.roundToInt()}° × ${verticalFovDeg.roundToInt()}°"
}

fun selectStandardRearLens(profiles: List<LensProfile>): LensProfile? = profiles
    .filter { it.label == "Rear wide 1x" }
    .minByOrNull { abs(it.horizontalFovDeg - 75f) }

data class PhoneCameraPreset(
    val modelName: String,
    val baseHorizontalFovDeg: Float = 70f,
    val baseVerticalFovDeg: Float = 55f,
    val sourceLabel: String = "estimate",
) {
    val dropdownLabel: String
        get() = modelName
}

const val PhonePresetFovNote =
    "Choose the phone used to record the imported video. If it is not listed, choose Manual / not listed and enter the field of view."

fun String.toFovSourceLabel(): String = when {
    equals("Camera FV-5", ignoreCase = true) -> "Measured"
    equals("official spec", ignoreCase = true) -> "Official spec"
    equals("published FOV", ignoreCase = true) -> "Official spec"
    equals("spec-derived", ignoreCase = true) -> "Estimated from specs"
    startsWith("estimate (Pixel 9 proxy)", ignoreCase = true) -> "Estimated from Pixel 9"
    startsWith("estimate (2024 proxy)", ignoreCase = true) -> "Estimated from 2024 model"
    equals("estimate", ignoreCase = true) -> "Estimated"
    equals("Manual input", ignoreCase = true) -> "Manual"
    equals("Camera default estimate", ignoreCase = true) -> "Estimated"
    equals("Preset estimate", ignoreCase = true) -> "Estimated"
    equals("Default estimate", ignoreCase = true) -> "Estimated"
    equals("Auto checked from this phone", ignoreCase = true) -> "Auto checked"
    equals("Auto check unavailable", ignoreCase = true) -> "Auto check unavailable"
    equals("Legacy/unknown", ignoreCase = true) -> "Unknown"
    isBlank() -> "Unknown"
    else -> this
}

private fun phonePresetFromHfov(
    modelName: String,
    hFovDeg: Float,
    vFovDeg: Float = 0f,
    sourceLabel: String = "Camera FV-5",
): PhoneCameraPreset = PhoneCameraPreset(
    modelName = modelName,
    baseHorizontalFovDeg = hFovDeg,
    baseVerticalFovDeg = vFovDeg.takeIf { it > 0f } ?: estimateVerticalFovFromHorizontal(
        horizontalFovDeg = hFovDeg,
        aspectWidth = 16.0,
        aspectHeight = 9.0,
    ),
    sourceLabel = sourceLabel,
)

fun estimateVerticalFovFromHorizontal(
    horizontalFovDeg: Float,
    aspectWidth: Double,
    aspectHeight: Double,
): Float {
    if (horizontalFovDeg <= 0f || aspectWidth <= 0.0 || aspectHeight <= 0.0) return 55f
    val horizontalRadians = Math.toRadians(horizontalFovDeg / 2.0)
    return Math.toDegrees(
        2.0 * atan(tan(horizontalRadians) * aspectHeight / aspectWidth)
    ).toFloat()
}

private fun phonePresetFromDiagonalFov(
    modelName: String,
    diagonalFovDeg: Float,
    sourceLabel: String = "published FOV",
): PhoneCameraPreset {
    val aspectWidth = 16.0
    val aspectHeight = 9.0
    val diagonalScale = sqrt(aspectWidth * aspectWidth + aspectHeight * aspectHeight)
    val diagonalRadians = Math.toRadians(diagonalFovDeg.toDouble())
    val horizontalFov = Math.toDegrees(
        2.0 * atan(tan(diagonalRadians / 2.0) * aspectWidth / diagonalScale)
    ).toFloat()
    val verticalFov = Math.toDegrees(
        2.0 * atan(tan(diagonalRadians / 2.0) * aspectHeight / diagonalScale)
    ).toFloat()
    return PhoneCameraPreset(
        modelName = modelName,
        baseHorizontalFovDeg = horizontalFov,
        baseVerticalFovDeg = verticalFov,
        sourceLabel = sourceLabel,
    )
}

val CommonPhoneCameraPresets = listOf(
    phonePresetFromHfov("Samsung Galaxy S25 Ultra", 75.7f, 60.5f),
    phonePresetFromHfov("Samsung Galaxy S25", 74.0f, 58.8f, "spec-derived"),
    phonePresetFromHfov("Samsung Galaxy S25+", 74.0f, 58.8f, "spec-derived"),
    phonePresetFromHfov("Samsung Galaxy S24 Ultra", 75.7f, 60.5f, "spec-derived"),
    phonePresetFromHfov("Samsung Galaxy S24", 74.0f, 58.8f, "spec-derived"),
    phonePresetFromHfov("Samsung Galaxy S24+", 74.0f, 58.8f, "spec-derived"),
    phonePresetFromHfov("Samsung Galaxy S24 FE", 71.3f, 56.5f, "spec-derived"),
    phonePresetFromHfov("Samsung Galaxy S23 Ultra", 75.7f, 60.5f, "spec-derived"),
    phonePresetFromDiagonalFov("Samsung Galaxy A56 5G", 85.3f, "spec-derived"),
    phonePresetFromDiagonalFov("Samsung Galaxy A55 5G", 85.3f, "spec-derived"),
    phonePresetFromDiagonalFov("Samsung Galaxy A36 5G", 82.0f, "spec-derived"),
    phonePresetFromDiagonalFov("Samsung Galaxy A35 5G", 82.0f, "spec-derived"),
    phonePresetFromDiagonalFov("Samsung Galaxy A25 5G", 78.5f, "spec-derived"),
    phonePresetFromHfov("Samsung Galaxy A16 5G", 71.3f, 56.5f, "spec-derived"),
    phonePresetFromHfov("Samsung Galaxy A15 5G", 71.3f, 56.5f, "estimate"),
    phonePresetFromHfov("Google Pixel 10 Pro", 70.7f, 56.2f, "estimate (Pixel 9 proxy)"),
    phonePresetFromHfov("Google Pixel 10", 70.7f, 56.2f, "estimate (Pixel 9 proxy)"),
    phonePresetFromHfov("Google Pixel 9 Pro", 70.7f, 56.2f),
    phonePresetFromHfov("Google Pixel 9", 70.7f, 56.2f),
    phonePresetFromHfov("Google Pixel 9a", 70.7f, 56.2f, "spec-derived"),
    phonePresetFromHfov("Google Pixel 8a", 69.0f, 54.8f, "estimate"),
    phonePresetFromHfov("Motorola moto g power 5G (2024)", 60.7f, 47.4f),
    phonePresetFromHfov("Motorola moto g power 5G (2025)", 60.7f, 47.4f, "estimate (2024 proxy)"),
    phonePresetFromHfov("Motorola moto g 5G (2024)", 67.4f, 53.4f, "estimate"),
    phonePresetFromDiagonalFov("Motorola edge (2024)", 85.0f, "spec-derived"),
    phonePresetFromHfov("Motorola moto g stylus 5G (2024)", 67.4f, 53.4f, "estimate"),
    phonePresetFromDiagonalFov("OnePlus 13", 85.0f, "official spec"),
    phonePresetFromDiagonalFov("OnePlus 12", 84.0f, "official spec"),
    phonePresetFromDiagonalFov("Nothing Phone (3a)", 84.5f, "official spec"),
    phonePresetFromDiagonalFov("Nothing Phone (2a)", 84.0f, "calculated from 24mm"),
)

private const val SuperSteadyFovFactor = 0.75f

private const val StabilizedFovFactor = 0.85f

enum class RecordingVideoMode(
    val label: String,
    val cropFactor: Float,
    val confidenceLabel: String,
) {
    Normal(
        label = "Normal",
        cropFactor = 1.0f,
        confidenceLabel = "best area estimate",
    ),
    Stabilized(
        label = "Stabilized",
        cropFactor = StabilizedFovFactor,
        confidenceLabel = "approximate area estimate",
    ),
    StrongStabilization(
        label = "Strong/Super Steady",
        cropFactor = SuperSteadyFovFactor,
        confidenceLabel = "rough area estimate",
    );

    companion object {
        fun fromLabel(label: String): RecordingVideoMode {
            return entries.firstOrNull { it.label == label } ?: StrongStabilization
        }
    }
}

private fun cropFovDegrees(fovDegrees: Float, cropFactor: Float): Float {
    val halfAngleRadians = Math.toRadians(fovDegrees / 2.0)
    return Math.toDegrees(2.0 * atan(tan(halfAngleRadians) * cropFactor)).toFloat()
}

fun LensProfile.effectiveHorizontalFovDeg(mode: RecordingVideoMode): Float =
    cropFovDegrees(horizontalFovDeg, mode.cropFactor)

fun LensProfile.effectiveVerticalFovDeg(mode: RecordingVideoMode): Float =
    cropFovDegrees(verticalFovDeg, mode.cropFactor)

fun PhoneCameraPreset.effectiveHorizontalFovDeg(mode: RecordingVideoMode): Float =
    cropFovDegrees(baseHorizontalFovDeg, mode.cropFactor)

fun PhoneCameraPreset.effectiveVerticalFovDeg(mode: RecordingVideoMode): Float =
    cropFovDegrees(baseVerticalFovDeg, mode.cropFactor)

data class RecordingState(
    val isRecording: Boolean = false,
    val isPaused: Boolean = false,
    val startedAtMillis: Long? = null,
    val message: String = "Ready for camera check",
    val lastSavedPath: String? = null,
)

data class AnalysisState(
    val isRunning: Boolean = false,
    val selectedVideoId: Long? = null,
    val message: String = "Select a video to detect",
    val result: AnalysisResult? = null,
    val selectedAnalysisId: Long? = null,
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

data class TreatmentRecommendation(
    val weedProfile: String,
    val pressure: String,
    val weedDensityPerM2: Double? = null,
    val pressureBasis: String = "",
    val weedCanopyAreaM2: Double? = null,
    val surveyedGroundAreaM2: Double? = null,
    val percentGroundCover: Double? = null,
    val coverageTier: String = "",
    val coverageBasis: String = "",
    val estimatedCarrierVolumeLiters: Double? = null,
    val carrierVolumeBasis: String = "",
    val category: String,
    val detectionSummary: String = "",
    val outputWording: String,
    val activeIngredients: List<String>,
    val requiredInputsBeforeProductOrRate: List<String> = emptyList(),
    val safetyGate: String,
    val globalSafetyNote: String,
    val densityAssessmentNote: String = "",
    val regionScopeNote: String = "",
    val vineAgeCaveat: String = "",
    // Populated when both weed types are present, keeping their reference categories separate.
    // Carrier fields remain for historical compatibility, not current spray planning.
    // `category`/`outputWording`/etc above still hold the blended broad-spectrum alternative.
    val typeBreakdown: List<TypeRecommendation> = emptyList(),
    // Historical threshold-linked mixing note; current reference-only policy clears it.
    val multiTypeTreatmentNote: String = "",
    val databaseVersion: Int = 0,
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
    val estimatedCarrierVolumeLiters: Double? = null,
    val carrierVolumeBasis: String = "",
)

data class RowMetadata(
    val block: String = "",
    val row: String = "",
    val cameraHeightMeters: String = "",
    val tiltDegrees: String = "",
    val tiltSource: String = "",
    /** Paper reference measured in this video (see GroundReference.kt); empty when none. */
    val referenceCalibration: String = "",
    val rowLengthMeters: String = "",
    val phoneModel: String = "",
    val cameraPosition: String = "Rear camera",
    val zoomProfile: String = "1x",
    val lensProfile: String = "Rear wide 1x",
    val recordingMode: String = RecordingVideoMode.StrongStabilization.label,
    val horizontalFovDegrees: String = "",
    val verticalFovDegrees: String = "",
    val fovSource: String = "",
    val gpsLocation: String = "GPS not captured yet",
    val gpsUpdatedAtMillis: Long? = null,
    val gpsAccuracyMeters: Float? = null,
    val locationLabel: String = "",
    /** Under-vine zone lines (UnderVineZone.encode()); empty = whole picture. */
    val underVineZone: String = "",
) {
    val title: String
        get() = displayTitle()

    internal fun displayTitle(savedAtMillis: Long? = null): String {
        locationLabel.trim().takeIf { it.isNotEmpty() }?.let { return it }
        val parts = listOfNotNull(
            block.trim().takeIf { it.isNotEmpty() },
            row.trim().takeIf { it.isNotEmpty() }?.let { "Row $it" },
        )
        if (parts.isNotEmpty()) return parts.joinToString(" · ")
        if (savedAtMillis == null) return "New video"
        val time = SimpleDateFormat("MMM d, yyyy h:mm a", Locale.US).format(Date(savedAtMillis))
        return "Video $time"
    }

    val cameraLine: String
        get() = "$setupLine · GPS: $gpsStatusLine"

    val setupLine: String
        get() = "Height: ${cameraHeightMeters.ifBlank { "Not set" }}${if (cameraHeightMeters.isBlank()) "" else " m"} · " +
            "Tilt: ${tiltDegrees.ifBlank { "Not set" }}${if (tiltDegrees.isBlank()) "" else "°"}"

    val fieldOfViewLabel: String
        get() = if (!hasFieldOfView) "Not set"
            else "$horizontalFovDegrees° × $verticalFovDegrees°"

    val hasFieldOfView: Boolean
        get() = horizontalFovDegrees.isNotBlank() && verticalFovDegrees.isNotBlank()

    val historyGpsLine: String
        get() {
            val accuracyLabel = gpsAccuracyMeters?.let { "Accuracy: ±${it.toInt()} m" } ?: "Accuracy: not available"
            return "GPS: ${gpsLocation.toHistoryGpsLabel()} ($accuracyLabel)"
        }

    val gpsStatusLine: String
        get() = gpsStatusLine(MeasurementUnits.Metric)

    fun gpsStatusLine(units: MeasurementUnits): String {
            val updatedAt = gpsUpdatedAtMillis ?: return when (gpsLocation) {
                "GPS not captured yet" -> "Not captured. Go to Setup and tap Refresh GPS."
                "Location permission needed" -> "Permission needed. Go to Setup and tap Refresh GPS."
                "Waiting for fresh GPS" -> "Waiting. Stay outside and tap Refresh GPS again."
                "GPS unavailable" -> "Unavailable. Turn on Location, then refresh in Setup."
                else -> gpsLocation
            }
            val ageSeconds = ((System.currentTimeMillis() - updatedAt) / 1000).coerceAtLeast(0)
            val ageLabel = if (ageSeconds < 60) {
                "${ageSeconds}s ago"
            } else {
                "${ageSeconds / 60}m ago"
            }
            val accuracyLabel = gpsAccuracyMeters?.let { " · ±${units.length(it.toDouble())}" }.orEmpty()
            return "$gpsLocation · updated $ageLabel$accuracyLabel"
        }

    val gpsSetupStatusLine: String
        get() {
            val updatedAt = gpsUpdatedAtMillis ?: return when (gpsLocation) {
                "GPS not captured yet" -> "Not captured yet."
                "Location permission needed" -> "Location permission needed."
                "Waiting for fresh GPS" -> "Waiting for fresh GPS."
                "GPS unavailable" -> "GPS unavailable. Turn on Location and try again."
                else -> gpsLocation
            }
            return gpsStatusLine
        }

    fun hasFreshGps(
        nowMillis: Long = System.currentTimeMillis(),
        maxAgeMillis: Long = 100_000L,
        maxAccuracyMeters: Float = 20f,
    ): Boolean {
        val updatedAt = gpsUpdatedAtMillis ?: return false
        if (!gpsLocation.isCoordinateLabel()) return false
        if (nowMillis - updatedAt > maxAgeMillis) return false
        val accuracy = gpsAccuracyMeters ?: return true
        return accuracy <= maxAccuracyMeters
    }
}

internal fun String.toHistoryGpsLabel(): String = when (this) {
    "GPS not captured yet" -> "Not captured"
    "Location permission needed" -> "Not captured"
    "Waiting for fresh GPS" -> "Not captured"
    "GPS unavailable" -> "Not available"
    else -> this
}

data class SavedRowVideo(
    val id: Long,
    val filePath: String,
    val metadata: RowMetadata,
    val durationSeconds: Long,
) {
    val title: String
        get() = metadata.displayTitle(id)

    val fileName: String
        get() = filePath.substringAfterLast("/")
}

data class SavedAnalysisRecord(
    val id: Long,
    val sourceVideoId: Long,
    val sourceVideoPath: String,
    val sourceVideoDurationSeconds: Long,
    val metadata: RowMetadata,
    val result: AnalysisResult,
    val growerContext: GrowerContext? = null,
    val personalCoverTargetPercent: Double? = null,
) {
    val title: String
        get() = metadata.displayTitle(sourceVideoId)
}

enum class CheckState {
    Waiting,
    Confirmed,
}

fun formatDuration(totalSeconds: Long): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}

fun formatVolumeCm3(volumeCm3: Long?): String {
    if (volumeCm3 == null) return "Pending"
    if (volumeCm3 <= 0L) return "0 m³"
    return when {
        volumeCm3 < 500L -> "<0.001 m³"
        else -> "%.3f m³".format(Locale.US, volumeCm3 / 1_000_000.0)
    }
}

fun formatAreaM2(areaM2: Double?): String {
    if (areaM2 == null || !areaM2.isFinite()) return "Unavailable"
    if (areaM2 <= 0.0) return "0 m²"
    return when {
        areaM2 >= 0.01 -> "%.2f m²".format(Locale.US, areaM2)
        else -> "%.1f cm²".format(Locale.US, areaM2 * 10_000.0)
    }
}

fun formatPercent(percent: Double?): String {
    if (percent == null || !percent.isFinite()) return "Unavailable"
    return "%.2f%%".format(Locale.US, percent)
}

fun formatLiters(liters: Double?): String {
    if (liters == null || !liters.isFinite()) return "Unavailable"
    return "%.2f L".format(Locale.US, liters)
}

fun formatSavedTime(timestampMillis: Long): String {
    val formatter = SimpleDateFormat("MMM d, h:mm a", Locale.US)
    return formatter.format(Date(timestampMillis))
}

fun String.isCoordinateLabel(): Boolean {
    val parts = split(",").map { it.trim().toDoubleOrNull() }
    if (parts.size != 2 || parts.any { it == null }) return false
    val latitude = parts[0] ?: return false
    val longitude = parts[1] ?: return false
    return latitude in -90.0..90.0 && longitude in -180.0..180.0
}
