package com.paperweed.weedscanner.ml

import com.paperweed.weedscanner.RowMetadata
import com.paperweed.weedscanner.areaCalibrationIssues
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.cos
import kotlin.math.sqrt
import kotlin.math.tan

internal enum class WeedHeightSource { MarkedTopAndBase, AssumedBoxEdges }

internal enum class WeedHeightFailure {
    CalibrationMissing, InvalidFrame, InvalidPoints, ClippedBox, GroundNearHorizon,
    DegenerateView, InconsistentVerticalGeometry, NonPositiveHeight, NoValidObservations,
}

internal data class WeedImagePoint(val x: Double, val y: Double)

internal data class ExperimentalWeedHeight(
    val source: WeedHeightSource,
    val heightMeters: Double? = null,
    val failure: WeedHeightFailure? = null,
    val reprojectionErrorPixels: Double? = null,
)

/**
 * Research-only pinhole model: level ground, upright image (zero camera roll), and
 * a plant top vertically above the marked base. Box edges do not establish these
 * assumptions. Neither this model nor its pixel tolerance has field validation.
 * This estimator is deliberately not called by the production detection pipeline.
 */
internal class ExperimentalWeedHeightEstimator(private val metadata: RowMetadata?) {
    fun estimateFromBox(
        box: ModelDetection,
        frameWidth: Int,
        frameHeight: Int,
    ): ExperimentalWeedHeight {
        val source = WeedHeightSource.AssumedBoxEdges
        if (frameWidth <= 0 || frameHeight <= 0) return unavailable(source, WeedHeightFailure.InvalidFrame)
        if (listOf(box.left, box.top, box.right, box.bottom).any { !it.isFinite() } ||
            box.width <= 0f || box.height <= 0f
        ) return unavailable(source, WeedHeightFailure.InvalidPoints)
        if (box.left <= 0f || box.top <= 0f || box.right >= frameWidth || box.bottom >= frameHeight) {
            return unavailable(source, WeedHeightFailure.ClippedBox)
        }
        return estimate(
            WeedImagePoint(box.centerX.toDouble(), box.top.toDouble()),
            WeedImagePoint(box.centerX.toDouble(), box.bottom.toDouble()),
            frameWidth, frameHeight, source,
        )
    }

    fun estimateFromMarkedPoints(
        top: WeedImagePoint,
        base: WeedImagePoint,
        frameWidth: Int,
        frameHeight: Int,
    ): ExperimentalWeedHeight = estimate(top, base, frameWidth, frameHeight, WeedHeightSource.MarkedTopAndBase)

    private fun estimate(
        top: WeedImagePoint,
        base: WeedImagePoint,
        frameWidth: Int,
        frameHeight: Int,
        source: WeedHeightSource,
    ): ExperimentalWeedHeight {
        if (areaCalibrationIssues(metadata).isNotEmpty()) return unavailable(source, WeedHeightFailure.CalibrationMissing)
        if (frameWidth <= 0 || frameHeight <= 0) return unavailable(source, WeedHeightFailure.InvalidFrame)
        if (listOf(top, base).any { !it.x.isFinite() || !it.y.isFinite() ||
                it.x !in 0.0..frameWidth.toDouble() || it.y !in 0.0..frameHeight.toDouble() } ||
            hypot(top.x - base.x, top.y - base.y) < 2.0
        ) return unavailable(source, WeedHeightFailure.InvalidPoints)

        val meta = requireNotNull(metadata)
        val cameraHeight = meta.cameraHeightMeters.toDouble()
        val tilt = Math.toRadians(meta.tiltDegrees.toDouble())
        val (horizontal, vertical) = frameFovDegrees(meta.horizontalFovDegrees.toDouble(),
            meta.verticalFovDegrees.toDouble(), frameWidth, frameHeight)
        val halfHorizontal = tan(Math.toRadians(horizontal / 2.0))
        val halfVertical = tan(Math.toRadians(vertical / 2.0))
        val s = sin(tilt)
        val c = cos(tilt)
        fun ray(point: WeedImagePoint): Ray {
            val u = (2.0 * point.x / frameWidth - 1.0) * halfHorizontal
            val v = (2.0 * point.y / frameHeight - 1.0) * halfVertical
            return Ray(u, c - v * s, s + v * c)
        }
        val bottomRay = ray(base)
        val normalizedDown = bottomRay.down / sqrt(bottomRay.x * bottomRay.x +
            bottomRay.forward * bottomRay.forward + bottomRay.down * bottomRay.down)
        if (normalizedDown <= sin(Math.toRadians(5.0))) return unavailable(source, WeedHeightFailure.GroundNearHorizon)

        // Intersect the base ray with z=0, then fit the top ray to that vertical line.
        val baseDistance = cameraHeight / bottomRay.down
        val groundX = baseDistance * bottomRay.x
        val groundY = baseDistance * bottomRay.forward
        val topRay = ray(top)
        val horizontalLengthSquared = topRay.x * topRay.x + topRay.forward * topRay.forward
        if (horizontalLengthSquared < 1e-10) return unavailable(source, WeedHeightFailure.DegenerateView)
        val topDistance = (groundX * topRay.x + groundY * topRay.forward) / horizontalLengthSquared
        if (!topDistance.isFinite() || topDistance <= 0.0) return unavailable(source, WeedHeightFailure.InconsistentVerticalGeometry)
        val height = cameraHeight - topDistance * topRay.down
        if (!height.isFinite() || height <= 0.0) return unavailable(source, WeedHeightFailure.NonPositiveHeight)

        // A displaced/leaning top may not lie above the base; reject rather than force a fit.
        val forward = groundY * c + (cameraHeight - height) * s
        if (!forward.isFinite() || forward <= 0.0) return unavailable(source, WeedHeightFailure.InconsistentVerticalGeometry)
        val projectedX = frameWidth * (1.0 + groundX / forward / halfHorizontal) / 2.0
        val projectedY = frameHeight * (1.0 + ((cameraHeight - height) * c - groundY * s) /
            forward / halfVertical) / 2.0
        val error = hypot(projectedX - top.x, projectedY - top.y)
        if (!error.isFinite() || error > 3.0) {
            return ExperimentalWeedHeight(source, failure = WeedHeightFailure.InconsistentVerticalGeometry,
                reprojectionErrorPixels = error.takeIf(Double::isFinite))
        }
        return ExperimentalWeedHeight(source, heightMeters = height, reprojectionErrorPixels = error)
    }

    private data class Ray(val x: Double, val forward: Double, val down: Double)
    private fun unavailable(source: WeedHeightSource, failure: WeedHeightFailure) =
        ExperimentalWeedHeight(source, failure = failure)
}

/** One instance per video and observation source; never associates weeds or assigns track IDs. */
internal class ExperimentalTrackHeights(private val source: WeedHeightSource) {
    private data class Samples(var lastTimestampMillis: Long, val heights: MutableList<Double>)
    private val tracks = mutableMapOf<Int, Samples>()

    fun add(trackId: Int, timestampMillis: Long, estimate: ExperimentalWeedHeight): Boolean {
        if (trackId <= 0 || timestampMillis < 0 || estimate.source != source) return false
        val samples = tracks[trackId]
        if (samples != null && timestampMillis <= samples.lastTimestampMillis) return false
        val state = samples ?: Samples(timestampMillis, mutableListOf()).also { tracks[trackId] = it }
        state.lastTimestampMillis = timestampMillis
        val height = estimate.heightMeters?.takeIf { it.isFinite() && it > 0.0 && estimate.failure == null } ?: return false
        state.heights += height
        if (state.heights.size > 5) state.heights.removeAt(0)
        return true
    }

    fun representativeHeight(trackId: Int): ExperimentalWeedHeight {
        val samples = tracks[trackId]?.heights.orEmpty().sorted()
        if (samples.isEmpty()) return ExperimentalWeedHeight(source, failure = WeedHeightFailure.NoValidObservations)
        val middle = samples.size / 2
        val median = if (samples.size % 2 == 0) samples[middle - 1] / 2.0 + samples[middle] / 2.0 else samples[middle]
        return ExperimentalWeedHeight(source, heightMeters = median)
    }
}

/** Canopy-envelope proxy, not plant material volume, biomass or chemical dose. */
internal fun experimentalCanopyVolumeM3(
    representativeAreaM2: Double?,
    height: ExperimentalWeedHeight,
    allowAssumedBoxHeight: Boolean = false,
): Double? {
    val area = representativeAreaM2?.takeIf { it.isFinite() && it >= 0.0 } ?: return null
    if (area == 0.0) return 0.0
    if (height.failure != null || (height.source == WeedHeightSource.AssumedBoxEdges && !allowAssumedBoxHeight)) return null
    val meters = height.heightMeters?.takeIf { it.isFinite() && it > 0.0 } ?: return null
    return (area * meters).takeIf { it.isFinite() }
}
