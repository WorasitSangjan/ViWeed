package com.paperweed.weedscanner.ml

import android.graphics.Bitmap
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

private const val AppearanceGridSize = 6
private const val SamplesPerCellAxis = 3

internal data class WeedAppearance(
    val greenGrid: FloatArray,
    val normalizedRgb: FloatArray,
) {
    fun similarity(other: WeedAppearance): Float {
        if (greenGrid.size != other.greenGrid.size ||
            normalizedRgb.size != other.normalizedRgb.size ||
            greenGrid.isEmpty() || normalizedRgb.isEmpty()
        ) {
            return 0f
        }

        val gridDifference = greenGrid.indices.sumOf {
            abs(greenGrid[it] - other.greenGrid[it]).toDouble()
        }.toFloat() / greenGrid.size
        val colorDifference = normalizedRgb.indices.sumOf {
            abs(normalizedRgb[it] - other.normalizedRgb[it]).toDouble()
        }.toFloat() / normalizedRgb.size
        val coverageDifference = abs(greenGrid.average().toFloat() - other.greenGrid.average().toFloat())

        return (
            (1f - gridDifference) * 0.65f +
                (1f - colorDifference) * 0.20f +
                (1f - coverageDifference) * 0.15f
            ).coerceIn(0f, 1f)
    }
}

internal fun Bitmap.weedAppearances(detections: List<ModelDetection>): List<WeedAppearance?> {
    val readable = if (config == Bitmap.Config.HARDWARE) copy(Bitmap.Config.ARGB_8888, false) else this
    return try {
        detections.map { readable.weedAppearance(it) }
    } finally {
        if (readable !== this) readable.recycle()
    }
}

private fun Bitmap.weedAppearance(detection: ModelDetection): WeedAppearance? {
    val left = max(0, detection.left.toInt())
    val top = max(0, detection.top.toInt())
    val right = min(width, ceil(detection.right.toDouble()).toInt())
    val bottom = min(height, ceil(detection.bottom.toDouble()).toInt())
    if (right <= left || bottom <= top) return null

    val greenGrid = FloatArray(AppearanceGridSize * AppearanceGridSize)
    var redTotal = 0.0
    var greenTotal = 0.0
    var blueTotal = 0.0
    var colorSamples = 0

    for (cellY in 0 until AppearanceGridSize) {
        for (cellX in 0 until AppearanceGridSize) {
            var greenSamples = 0
            var samples = 0
            for (sampleY in 0 until SamplesPerCellAxis) {
                for (sampleX in 0 until SamplesPerCellAxis) {
                    val normalizedX = (cellX + (sampleX + 0.5) / SamplesPerCellAxis) / AppearanceGridSize
                    val normalizedY = (cellY + (sampleY + 0.5) / SamplesPerCellAxis) / AppearanceGridSize
                    val pixelX = (left + normalizedX * (right - left)).toInt().coerceIn(left, right - 1)
                    val pixelY = (top + normalizedY * (bottom - top)).toInt().coerceIn(top, bottom - 1)
                    val argb = getPixel(pixelX, pixelY)
                    if (isLikelyGreenVegetation(argb)) greenSamples += 1
                    redTotal += (argb ushr 16) and 0xff
                    greenTotal += (argb ushr 8) and 0xff
                    blueTotal += argb and 0xff
                    samples += 1
                    colorSamples += 1
                }
            }
            greenGrid[cellY * AppearanceGridSize + cellX] =
                greenSamples.toFloat() / samples.coerceAtLeast(1)
        }
    }

    val red = redTotal / colorSamples.coerceAtLeast(1)
    val green = greenTotal / colorSamples.coerceAtLeast(1)
    val blue = blueTotal / colorSamples.coerceAtLeast(1)
    val colorSum = (red + green + blue).coerceAtLeast(1.0)
    return WeedAppearance(
        greenGrid = greenGrid,
        normalizedRgb = floatArrayOf(
            (red / colorSum).toFloat(),
            (green / colorSum).toFloat(),
            (blue / colorSum).toFloat(),
        ),
    )
}
