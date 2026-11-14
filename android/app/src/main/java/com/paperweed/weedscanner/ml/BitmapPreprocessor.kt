package com.paperweed.weedscanner.ml

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.min

data class ModelInput(
    val buffer: ByteBuffer,
    val sourceWidth: Int,
    val sourceHeight: Int,
    val scale: Float,
    val padX: Float,
    val padY: Float,
)

fun Bitmap.toModelInput(inputShape: IntArray): ModelInput {
    val channelsFirst = inputShape.size == 4 && inputShape[1] == 3
    val width = if (channelsFirst) inputShape[3] else inputShape[2]
    val height = if (channelsFirst) inputShape[2] else inputShape[1]
    val scale = min(width / this.width.toFloat(), height / this.height.toFloat())
    val resizedWidth = (this.width * scale).toInt().coerceAtLeast(1)
    val resizedHeight = (this.height * scale).toInt().coerceAtLeast(1)
    val padX = (width - resizedWidth) / 2f
    val padY = (height - resizedHeight) / 2f
    val resized = Bitmap.createScaledBitmap(this, resizedWidth, resizedHeight, true)
    val letterboxed = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(letterboxed)
    try {
        canvas.drawColor(Color.rgb(114, 114, 114))
        canvas.drawBitmap(resized, padX, padY, Paint(Paint.FILTER_BITMAP_FLAG))
        val pixels = IntArray(width * height)
        letterboxed.getPixels(pixels, 0, width, 0, 0, width, height)
        val buffer = ByteBuffer.allocateDirect(width * height * 3 * Float.SIZE_BYTES)
            .order(ByteOrder.nativeOrder())
            .apply {
                if (channelsFirst) {
                    writeChannelFirst(pixels)
                } else {
                    writeChannelLast(pixels)
                }
                rewind()
            }
        return ModelInput(buffer, this.width, this.height, scale, padX, padY)
    } finally {
        canvas.setBitmap(null)
        letterboxed.recycle()
        if (resized !== this) resized.recycle()
    }
}

private fun ByteBuffer.writeChannelLast(pixels: IntArray) {
    pixels.forEach { pixel ->
        putFloat(((pixel shr 16) and 0xFF) / 255f)
        putFloat(((pixel shr 8) and 0xFF) / 255f)
        putFloat((pixel and 0xFF) / 255f)
    }
}

private fun ByteBuffer.writeChannelFirst(pixels: IntArray) {
    pixels.forEach { pixel -> putFloat(((pixel shr 16) and 0xFF) / 255f) }
    pixels.forEach { pixel -> putFloat(((pixel shr 8) and 0xFF) / 255f) }
    pixels.forEach { pixel -> putFloat((pixel and 0xFF) / 255f) }
}
