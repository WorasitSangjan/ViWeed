package com.paperweed.weedscanner.measure

import com.paperweed.weedscanner.*

enum class AreaUnavailableCause {
    CameraHeight, CameraTilt, FieldOfView, NearHorizon, InvalidFrame, InvalidPixels, NoMeasurement, IncompleteView,
}

fun areaCalibrationIssues(metadata: RowMetadata?): Set<AreaUnavailableCause> = buildSet {
    val height = metadata?.cameraHeightMeters?.toDoubleOrNull()
    val tilt = metadata?.tiltDegrees?.toDoubleOrNull()
    val horizontal = metadata?.horizontalFovDegrees?.toDoubleOrNull()
    val vertical = metadata?.verticalFovDegrees?.toDoubleOrNull()
    val source = metadata?.fovSource.orEmpty().trim().lowercase()
    val unconfirmedSource = source in setOf("", "default estimate", "camera default estimate", "preset estimate",
        "legacy/unknown", "auto check unavailable", "manual input needed")
    val unsupportedCamera = metadata != null &&
        (metadata.cameraPosition != "Rear camera" || metadata.zoomProfile != "1x") &&
        source !in setOf("manual input", "manual")
    if (height == null || !height.isFinite() || height <= 0 || !(height * height).isFinite()) {
        add(AreaUnavailableCause.CameraHeight)
    }
    if (tilt == null || !tilt.isFinite() || tilt !in 0.0..90.0) add(AreaUnavailableCause.CameraTilt)
    if (horizontal == null || vertical == null || !horizontal.isFinite() || !vertical.isFinite() ||
        horizontal !in 1.0..170.0 || vertical !in 1.0..170.0 || unconfirmedSource || unsupportedCamera
    ) add(AreaUnavailableCause.FieldOfView)
}

fun AnalysisResult.areaUnavailableExplanation(): String? {
    if (areaM2 != null && areaM2.isFinite()) return null
    if (areaUnavailableCauses.isEmpty()) {
        return "This saved result has no recorded area failure reason. Detect the video again to check."
    }
    val messages = mutableListOf<String>()
    val height = AreaUnavailableCause.CameraHeight in areaUnavailableCauses
    val tilt = AreaUnavailableCause.CameraTilt in areaUnavailableCauses
    if (height || tilt) {
        val field = when {
            height && tilt -> "Camera height and tilt are"
            height -> "Camera height is"
            else -> "Camera tilt is"
        }
        messages += "$field missing or invalid. Video > Detect > Edit setup: enter the original mounting data, save, and detect again."
        if (tilt) messages += "Tilt is the downward camera angle (0 to 90 degrees). Mount the phone and use its tilt reading, or enter the angle used when the video was recorded."
    }
    if (AreaUnavailableCause.FieldOfView in areaUnavailableCauses) {
        messages += "Field of view is missing, invalid or unconfirmed. Video > Detect > Edit setup: enter the recording video's field of view, save, and detect again."
    }
    if (AreaUnavailableCause.NearHorizon in areaUnavailableCauses) {
        messages += "Some weed areas are viewed almost horizontally (near the horizon). Verify the recording's tilt and field of view. For new videos, aim farther down."
    }
    if (AreaUnavailableCause.InvalidFrame in areaUnavailableCauses) {
        messages += "No usable video frames were available. Check that the video plays, then detect again."
    }
    if (AreaUnavailableCause.InvalidPixels in areaUnavailableCauses) {
        messages += "Some green-area measurements could not be used. Detect the video again."
    }
    if (AreaUnavailableCause.IncompleteView in areaUnavailableCauses) {
        messages += "Some weeds touched the picture edge in every frame, so their size could not be measured. Setting the under-vine lines, or detecting again with Thorough check (more frames per second), may help."
    }
    if (AreaUnavailableCause.NoMeasurement in areaUnavailableCauses) {
        messages += "Some tracked weeds had no usable area measurement. Check the video and camera settings, then detect again."
    }
    return messages.joinToString("\n")
}
