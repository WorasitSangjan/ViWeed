package com.paperweed.weedscanner.measure

import com.paperweed.weedscanner.*
import java.util.Locale

fun formatFovDegrees(degrees: Float): String =
    if (!degrees.isFinite() || degrees !in 1f..170f) ""
    else String.format(Locale.US, "%.2f", degrees).trimEnd('0').trimEnd('.')

fun RowMetadata.withAutoCheckedCamera(camera: CameraStatus): RowMetadata {
    val primary = cameraPosition == "Rear camera" && zoomProfile == "1x"
    val lens = if (primary) selectStandardRearLens(camera.lensProfiles) else null
    val mode = RecordingVideoMode.fromLabel(recordingMode)
    val horizontal = lens?.effectiveHorizontalFovDeg(mode)?.let(::formatFovDegrees).orEmpty()
    val vertical = lens?.effectiveVerticalFovDeg(mode)?.let(::formatFovDegrees).orEmpty()
    return copy(
        phoneModel = camera.phoneModel,
        lensProfile = lens?.label ?: lensProfile,
        horizontalFovDegrees = horizontal,
        verticalFovDegrees = vertical,
        fovSource = when {
            !primary -> "Manual input"
            horizontal.isNotBlank() && vertical.isNotBlank() -> "Auto checked from this phone"
            else -> "Auto check unavailable"
        },
    )
}

fun RowMetadata.withRecordingMode(
    mode: RecordingVideoMode,
    currentCamera: CameraStatus,
    presets: List<PhoneCameraPreset> = CommonPhoneCameraPresets,
): RowMetadata {
    if (recordingMode == mode.label) return this
    val primaryCamera = cameraPosition == "Rear camera" && zoomProfile == "1x"
    val preset = presets.firstOrNull { it.modelName == phoneModel && it.sourceLabel == fovSource }
        ?.takeIf { primaryCamera }
    val ownedAutoCheck = primaryCamera && fovSource == "Auto checked from this phone" &&
        phoneModel.isNotBlank() && phoneModel.equals(currentCamera.phoneModel, ignoreCase = true)
    val lens = if (ownedAutoCheck) selectStandardRearLens(currentCamera.lensProfiles) else null
    val horizontal = preset?.effectiveHorizontalFovDeg(mode) ?: lens?.effectiveHorizontalFovDeg(mode)
    val vertical = preset?.effectiveVerticalFovDeg(mode) ?: lens?.effectiveVerticalFovDeg(mode)
    // Manual effective FOV cannot be re-cropped without knowing the recording camera's base view.
    return copy(recordingMode = mode.label,
        horizontalFovDegrees = horizontal?.let(::formatFovDegrees).orEmpty(),
        verticalFovDegrees = vertical?.let(::formatFovDegrees).orEmpty(),
        fovSource = if (horizontal != null && vertical != null) fovSource else "Manual input")
}
