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

// Phone camera, lens and field-of-view presets, recording modes and the recording state. (split from AppModels.kt on 2026-11-17)

data class CameraStatus(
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
)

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
    val startedAtMillis: Long? = null,
    val message: String = "Ready for camera check",
    val lastSavedPath: String? = null,
)
