package com.paperweed.weedscanner.ml

import com.paperweed.weedscanner.measure.*
import com.paperweed.weedscanner.measure.AreaUnavailableCause
import kotlin.math.max
import kotlin.math.min

private const val MaxAreaSamples = 5
private const val FrameEdgeMarginFraction = 0.01f

/** Selects representative measurements, without changing track identity or counting. */
internal class TrackAreaMeasurements {
    private data class Sample(val areaM2: Double, val confidence: Float)
    private val samples = mutableListOf<Sample>()

    var lastFailure = AreaUnavailableCause.NoMeasurement
        private set

    val areaM2: Double?
        get() {
            if (samples.isEmpty()) return null
            val sorted = samples.map { it.areaM2 }.sorted()
            val middle = sorted.size / 2
            return if (sorted.size % 2 == 0) sorted[middle - 1] / 2.0 + sorted[middle] / 2.0
            else sorted[middle]
        }

    /** Standard deviation of the kept views' areas (how much this weed's size changed between frames); null below 2 views. */
    val spreadM2: Double?
        get() {
            if (samples.size < 2) return null
            val mean = samples.sumOf { it.areaM2 } / samples.size
            return kotlin.math.sqrt(samples.sumOf { (it.areaM2 - mean) * (it.areaM2 - mean) } / (samples.size - 1))
        }

    fun consider(detection: ModelDetection, frameWidth: Int, frameHeight: Int, estimate: WeedSizeEstimate) {
        val area = estimate.areaM2?.takeIf { it.isFinite() && it >= 0.0 }
        if (area == null) {
            lastFailure = estimate.areaUnavailableCause ?: AreaUnavailableCause.NoMeasurement
            return
        }
        if (frameWidth <= 0 || frameHeight <= 0 || detection.width <= 0f || detection.height <= 0f ||
            !detection.confidence.isFinite() || detection.confidence !in 0f..1f ||
            listOf(detection.left, detection.top, detection.right, detection.bottom).any { !it.isFinite() }
        ) {
            lastFailure = AreaUnavailableCause.InvalidFrame
            return
        }
        val margin = max(1f, min(frameWidth, frameHeight) * FrameEdgeMarginFraction)
        if (detection.left < margin || detection.top < margin ||
            detection.right > frameWidth - margin || detection.bottom > frameHeight - margin
        ) {
            lastFailure = AreaUnavailableCause.IncompleteView
            return
        }
        // Confidence ranks edge-safe views, not area magnitude. Newer samples break ties.
        samples.add(0, Sample(area, detection.confidence))
        samples.sortByDescending { it.confidence }
        if (samples.size > MaxAreaSamples) samples.removeAt(samples.lastIndex)
    }
}
