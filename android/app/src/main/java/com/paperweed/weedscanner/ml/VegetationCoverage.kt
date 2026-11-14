package com.paperweed.weedscanner.ml

import android.graphics.Bitmap
import java.util.BitSet
import kotlin.math.ceil
import kotlin.math.floor

internal data class GreenSampleRow(
    val pixelY: Double,
    val greenCount: Int,
    val maxAbsNormalizedX: Double? = null,
)

internal data class GreenVegetationSamples(
    val pixelAreaPerSample: Double,
    val rows: List<GreenSampleRow>,
)

internal fun Bitmap.greenVegetationSamples(detection: ModelDetection): GreenVegetationSamples =
    greenVegetationSamples(listOf(detection)).single()

internal fun Bitmap.greenVegetationSamples(
    detections: List<ModelDetection>,
    masks: List<WeedMask?>? = null,
): List<GreenVegetationSamples> {
    if (detections.isEmpty()) return emptyList()
    val readable = if (config == Bitmap.Config.HARDWARE) copy(Bitmap.Config.ARGB_8888, false) else this
    // A weed outline from the segmentation model replaces the colour rule for its box; no outline keeps the rule.
    val weedPixel: ((Int, Int, Int, Int) -> Boolean)? = masks?.let { list ->
        { index, x, y, argb -> list.getOrNull(index)?.isWeed(x, y) ?: isLikelyGreenVegetation(argb) }
    }
    return try {
        greenVegetationSamples(width, height, detections, weedPixel = weedPixel) { x, y, count, pixels ->
            readable.getPixels(pixels, 0, count, x, y, count, 1)
        }
    } finally {
        if (readable !== this) readable.recycle()
    }
}

internal fun greenVegetationSamples(
    frameWidth: Int,
    frameHeight: Int,
    detections: List<ModelDetection>,
    /** (detection index, x, y, argb) -> weed pixel; null uses the green-colour rule. */
    weedPixel: ((Int, Int, Int, Int) -> Boolean)? = null,
    readRow: (x: Int, y: Int, count: Int, pixels: IntArray) -> Unit,
): List<GreenVegetationSamples> {
    require(frameWidth > 0 && frameHeight > 0 && frameWidth.toLong() * frameHeight <= Int.MAX_VALUE)
    val result = MutableList(detections.size) { GreenVegetationSamples(0.0, emptyList()) }
    val claimed = BitSet()
    val pixels = IntArray(frameWidth)
    // Each green pixel belongs to one box in this frame; the stronger detection wins overlaps.
    for (index in detections.indices.sortedByDescending { detections[it].confidence }) {
        val detection = detections[index]
        if (listOf(detection.left, detection.top, detection.right, detection.bottom).any { !it.isFinite() }) continue
        val left = floor(detection.left.toDouble()).toInt().coerceIn(0, frameWidth)
        val top = floor(detection.top.toDouble()).toInt().coerceIn(0, frameHeight)
        val right = ceil(detection.right.toDouble()).toInt().coerceIn(0, frameWidth)
        val bottom = ceil(detection.bottom.toDouble()).toInt().coerceIn(0, frameHeight)
        if (right <= left || bottom <= top) continue
        val rows = ArrayList<GreenSampleRow>(bottom - top)
        for (y in top until bottom) {
            readRow(left, y, right - left, pixels)
            var greenCount = 0
            var firstGreenX = -1
            var lastGreenX = -1
            for (x in left until right) {
                val pixelIndex = y * frameWidth + x
                val argb = pixels[x - left]
                val isWeed = weedPixel?.invoke(index, x, y, argb) ?: isLikelyGreenVegetation(argb)
                if (!claimed[pixelIndex] && isWeed) {
                    claimed.set(pixelIndex)
                    greenCount += 1
                    if (firstGreenX < 0) firstGreenX = x
                    lastGreenX = x
                }
            }
            val maxAbsX = if (greenCount == 0) null else maxOf(
                kotlin.math.abs(2.0 * firstGreenX / frameWidth - 1.0),
                kotlin.math.abs(2.0 * (lastGreenX + 1) / frameWidth - 1.0),
            )
            rows += GreenSampleRow(y + 0.5, greenCount, maxAbsX)
        }
        result[index] = GreenVegetationSamples(1.0, rows)
    }
    return result
}

internal fun isLikelyGreenVegetation(argb: Int): Boolean {
    val red = (argb ushr 16) and 0xff
    val green = (argb ushr 8) and 0xff
    val blue = argb and 0xff
    return green >= 30 && green - red >= 10 && green * 100 >= red * 110 &&
        green * 100 >= blue * 108
}
