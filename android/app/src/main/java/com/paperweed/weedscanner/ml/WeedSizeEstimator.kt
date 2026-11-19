package com.paperweed.weedscanner.ml

import com.paperweed.weedscanner.RowMetadata
import com.paperweed.weedscanner.measure.*
import com.paperweed.weedscanner.measure.AreaUnavailableCause
import com.paperweed.weedscanner.measure.areaCalibrationIssues
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

private const val MinimumGroundRayDegrees = 5.0

internal class WeedSizeEstimator(metadata: RowMetadata?) {
    val calibrationIssues = areaCalibrationIssues(metadata)
    private val cameraHeightMeters = metadata?.cameraHeightMeters?.toDoubleOrNull()
        ?.takeIf { it.isFinite() && it > 0.0 && (it * it).isFinite() }
    private val downwardTiltDegrees = metadata?.tiltDegrees?.toDoubleOrNull()
        ?.takeIf { it.isFinite() && it in 0.0..90.0 }
    private val horizontalFovDegrees = metadata?.horizontalFovDegrees?.toDoubleOrNull()
        ?.takeIf { it.isFinite() && it in 1.0..170.0 }
    private val verticalFovDegrees = metadata?.verticalFovDegrees?.toDoubleOrNull()
        ?.takeIf { it.isFinite() && it in 1.0..170.0 }

    val canEstimateArea: Boolean
        get() = calibrationIssues.isEmpty()

    fun estimate(
        detection: ModelDetection,
        frameWidth: Int,
        frameHeight: Int,
        classIndex: Int,
        vegetation: GreenVegetationSamples,
        /** Tilt at this frame from the phone sensor; the setup tilt is used when null. */
        frameTiltDegrees: Double? = null,
    ): WeedSizeEstimate {
        calibrationIssues.firstOrNull()?.let { return WeedSizeEstimate(areaUnavailableCause = it) }
        val height = cameraHeightMeters ?: return WeedSizeEstimate(areaUnavailableCause = AreaUnavailableCause.CameraHeight)
        val setupTilt = downwardTiltDegrees ?: return WeedSizeEstimate(areaUnavailableCause = AreaUnavailableCause.CameraTilt)
        val tilt = frameTiltDegrees?.takeIf { it.isFinite() && it in 0.0..90.0 } ?: setupTilt
        val horizontalFov = horizontalFovDegrees ?: return WeedSizeEstimate(areaUnavailableCause = AreaUnavailableCause.FieldOfView)
        val verticalFov = verticalFovDegrees ?: return WeedSizeEstimate(areaUnavailableCause = AreaUnavailableCause.FieldOfView)
        if (frameWidth <= 0 || frameHeight <= 0 || !detection.area.isFinite() || detection.area <= 0f ||
            detection.width <= 0f || detection.height <= 0f ||
            listOf(detection.left, detection.right, detection.top, detection.bottom).any { !it.isFinite() }
        ) {
            return WeedSizeEstimate(areaUnavailableCause = AreaUnavailableCause.InvalidFrame)
        }
        if (vegetation.rows.isEmpty() || !vegetation.pixelAreaPerSample.isFinite() || vegetation.pixelAreaPerSample <= 0 ||
            vegetation.rows.any { !it.pixelY.isFinite() || it.pixelY !in 0.5..(frameHeight - 0.5) || it.greenCount < 0 ||
                (it.maxAbsNormalizedX != null && (!it.maxAbsNormalizedX.isFinite() || it.maxAbsNormalizedX !in 0.0..1.0)) }
        ) return WeedSizeEstimate(areaUnavailableCause = AreaUnavailableCause.InvalidPixels)

        val (frameHorizontalFov, frameVerticalFov) = frameFovDegrees(
            horizontalFov, verticalFov, frameWidth, frameHeight,
        )
        val halfHorizontal = tan(Math.toRadians(frameHorizontalFov / 2.0))
        val halfVertical = tan(Math.toRadians(frameVerticalFov / 2.0))
        val tiltRadians = Math.toRadians(tilt)
        val sineTilt = sin(tiltRadians)
        val cosineTilt = cos(tiltRadians)
        val pixelRayArea = height * height * (2.0 * halfHorizontal / frameWidth) *
            (2.0 * halfVertical / frameHeight)
        val minimumDownComponent = sin(Math.toRadians(MinimumGroundRayDegrees))
        var areaM2 = 0.0
        val boxMaxAbsX = maxOf(
            abs(2.0 * detection.left.coerceIn(0f, frameWidth.toFloat()) / frameWidth - 1.0),
            abs(2.0 * detection.right.coerceIn(0f, frameWidth.toFloat()) / frameWidth - 1.0),
        )

        for (row in vegetation.rows) {
            if (row.greenCount == 0) continue
            val upperRay = (2.0 * (row.pixelY - 0.5) / frameHeight - 1.0) * halfVertical
            val lowerRay = (2.0 * (row.pixelY + 0.5) / frameHeight - 1.0) * halfVertical
            val upperDown = sineTilt + upperRay * cosineTilt
            val lowerDown = sineTilt + lowerRay * cosineTilt
            val horizontalRay = (row.maxAbsNormalizedX ?: boxMaxAbsX) * halfHorizontal
            val upperNormalizedDown = upperDown / sqrt(1.0 + horizontalRay * horizontalRay + upperRay * upperRay)
            val lowerNormalizedDown = lowerDown / sqrt(1.0 + horizontalRay * horizontalRay + lowerRay * lowerRay)
            if (minOf(upperNormalizedDown, lowerNormalizedDown) <= minimumDownComponent) {
                return WeedSizeEstimate(areaUnavailableCause = AreaUnavailableCause.NearHorizon)
            }
            // Exact integral of H^2 / down(v)^3 across this pixel row; stable at 90-degree tilt.
            areaM2 += row.greenCount * vegetation.pixelAreaPerSample *
                pixelRayArea * (upperDown + lowerDown) /
                (2.0 * upperDown * upperDown * lowerDown * lowerDown)
        }
        if (!areaM2.isFinite()) return WeedSizeEstimate(areaUnavailableCause = AreaUnavailableCause.InvalidPixels)

        // Volume needs a measured height (MotionHeight); the tracker adds it per weed.
        return WeedSizeEstimate(areaM2 = areaM2)
    }
}

// The video's pixel aspect ratio describes the sampled field of view. Portrait
// video rotates the lens's long axis into the vertical image direction.
internal fun frameFovDegrees(
    horizontalFov: Double,
    verticalFov: Double,
    frameWidth: Int,
    frameHeight: Int,
): Pair<Double, Double> {
    require(frameWidth > 0 && frameHeight > 0)
    require(horizontalFov.isFinite() && verticalFov.isFinite() &&
        horizontalFov in 1.0..170.0 && verticalFov in 1.0..170.0)
    val frameAspect = frameWidth.toDouble() / frameHeight
    val suppliedAspect = tan(Math.toRadians(horizontalFov / 2.0)) /
        tan(Math.toRadians(verticalFov / 2.0))
    if (abs(suppliedAspect - frameAspect) / frameAspect < 0.05) {
        return horizontalFov to verticalFov
    }
    val longAxisFov = maxOf(horizontalFov, verticalFov)
    return if (frameWidth >= frameHeight) {
        longAxisFov to Math.toDegrees(
            2.0 * atan(tan(Math.toRadians(longAxisFov / 2.0)) / frameAspect)
        )
    } else {
        Math.toDegrees(2.0 * atan(tan(Math.toRadians(longAxisFov / 2.0)) * frameAspect)) to
            longAxisFov
    }
}

// Surveyed ground = the across-row ground width seen between two picture heights, times the row length driven.
// The row runs left to right in the portrait picture, so the across-row direction is the picture's HEIGHT
// (before 2026-11-13 the picture width was used, which is the along-row direction). [topShare]/[bottomShare] are
// the under-vine zone lines (whole picture = 0 and 1). Same height/tilt/FOV calibration as weed area.
internal fun estimateSurveyedGroundAreaM2(
    metadata: RowMetadata?,
    frameWidth: Int,
    frameHeight: Int,
    topShare: Double = 0.0,
    bottomShare: Double = 1.0,
): Double? {
    val meta = metadata ?: return null
    val rowLength = meta.rowLengthMeters.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
        ?: return null
    val width = groundWidthBetweenM(meta, frameWidth, frameHeight, topShare, bottomShare) ?: return null
    return (width * rowLength).takeIf { it.isFinite() && it > 0 }
}

/** Ground distance (m, flat ground, picture centre column) between two picture heights given as shares 0..1. */
internal fun groundWidthBetweenM(
    meta: RowMetadata,
    frameWidth: Int,
    frameHeight: Int,
    topShare: Double,
    bottomShare: Double,
): Double? {
    if (areaCalibrationIssues(meta).isNotEmpty()) return null
    val height = meta.cameraHeightMeters.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 } ?: return null
    val tilt = meta.tiltDegrees.toDoubleOrNull()?.takeIf { it.isFinite() && it in 0.0..90.0 } ?: return null
    val horizontalFov = meta.horizontalFovDegrees.toDoubleOrNull()?.takeIf { it.isFinite() && it in 1.0..170.0 } ?: return null
    val verticalFov = meta.verticalFovDegrees.toDoubleOrNull()?.takeIf { it.isFinite() && it in 1.0..170.0 } ?: return null
    if (frameWidth <= 0 || frameHeight <= 0 || !(topShare >= 0.0 && bottomShare <= 1.0 && bottomShare > topShare)) return null
    val (_, frameVerticalFov) = frameFovDegrees(horizontalFov, verticalFov, frameWidth, frameHeight)
    val halfVertical = tan(Math.toRadians(frameVerticalFov / 2.0))
    val sineTilt = sin(Math.toRadians(tilt))
    val cosineTilt = cos(Math.toRadians(tilt))
    val minimumDown = sin(Math.toRadians(MinimumGroundRayDegrees))

    // Ray through a picture height: down component and forward (away from the ATV) component; distance = H * fwd / down.
    fun groundDistance(share: Double): Double? {
        val ray = (2.0 * share - 1.0) * halfVertical
        val down = sineTilt + ray * cosineTilt
        val forward = cosineTilt - ray * sineTilt
        if (down / sqrt(1.0 + ray * ray) <= minimumDown) return null
        return height * forward / down
    }
    val far = groundDistance(topShare) ?: return null
    val near = groundDistance(bottomShare) ?: return null
    return (far - near).takeIf { it.isFinite() && it > 0.0 }
}

/** Old assumed-height volume (16 / 13 cm). Only used to split saved pre-November-2026 volumes by weed type. */
internal fun volumeCm3ForArea(areaM2: Double, classIndex: Int): Long {
    val assumedWeedHeightCm = when (classIndex) {
        0 -> 16.0
        1 -> 13.0
        else -> 14.0
    }
    return (areaM2 * 10_000.0 * assumedWeedHeightCm).roundToLong()
}
