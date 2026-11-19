package com.paperweed.weedscanner.ml

import java.nio.ByteBuffer
import kotlin.math.roundToInt

internal enum class YuvMatrix { Bt601, Bt709 }

internal class YuvColorTransform(matrix: YuvMatrix, fullRange: Boolean) {
    private val yGain = if (fullRange) 16320 else 18997
    private val yBias = if (fullRange) 32 else -1160
    private val redV: Int
    private val greenU: Int
    private val greenV: Int
    private val blueU: Int

    init {
        val kr = if (matrix == YuvMatrix.Bt709) 0.2126 else 0.299
        val kb = if (matrix == YuvMatrix.Bt709) 0.0722 else 0.114
        val kg = 1.0 - kr - kb
        val chromaScale = if (fullRange) 1.0 else 255.0 / 224.0
        // Match libyuv's unlimited-range integer coefficients used by Android's frame reader.
        redV = (2 * (1 - kr) * chromaScale * 64).roundToInt()
        blueU = (2 * (1 - kb) * chromaScale * 64).roundToInt()
        greenU = (2 * kb * (1 - kb) / kg * chromaScale * 64).roundToInt()
        greenV = (2 * kr * (1 - kr) / kg * chromaScale * 64).roundToInt()
    }

    fun argb(y: Int, u: Int, v: Int): Int {
        val luminance = luminance(y)
        val cb = u - 128
        val cr = v - 128
        val red = ((luminance + redV * cr) shr 6).coerceIn(0, 255)
        val green = ((luminance - greenU * cb - greenV * cr) shr 6).coerceIn(0, 255)
        val blue = ((luminance + blueU * cb) shr 6).coerceIn(0, 255)
        return (0xff shl 24) or (red shl 16) or (green shl 8) or blue
    }

    private fun luminance(y: Int): Int = ((y * 257 * yGain) ushr 16) + yBias

    fun luminanceTable(): FloatArray = FloatArray(256) { luminance(it).toFloat() }

    fun coefficients(): FloatArray = floatArrayOf(
        1f, 0f, redV.toFloat(), (-128 * redV).toFloat(),
        1f, -greenU.toFloat(), -greenV.toFloat(), (128 * (greenU + greenV)).toFloat(),
        1f, blueU.toFloat(), 0f, (-128 * blueU).toFloat(),
    )
}

internal data class YuvPlane(val buffer: ByteBuffer, val rowStride: Int, val pixelStride: Int) {
    private val base = buffer.position()

    fun sample(x: Int, y: Int): Int = buffer.get(base + y * rowStride + x * pixelStride).toInt() and 0xff
}

/** Plain per-pixel conversion; the app decodes with VideoColorConverter. Kept as the reference that the colour
 * tests (YuvColorTransformTest, DecoderColorProbeTest) compare the app's decoding against. */
internal fun yuv420Pixels(
    planes: List<YuvPlane>, left: Int, top: Int, width: Int, height: Int,
    transform: YuvColorTransform,
): IntArray {
    require(planes.size == 3 && width > 0 && height > 0 && left >= 0 && top >= 0)
    return IntArray(width * height).also { pixels ->
        for (y in 0 until height) {
            val sourceY = y + top
            for (x in 0 until width) {
                val sourceX = x + left
                pixels[y * width + x] = transform.argb(
                    planes[0].sample(sourceX, sourceY),
                    planes[1].sample(sourceX / 2, sourceY / 2),
                    planes[2].sample(sourceX / 2, sourceY / 2),
                )
            }
        }
    }
}
