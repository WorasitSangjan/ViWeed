package com.paperweed.weedscanner.ml

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.min

/** Video-scoped scratch storage; each input is consumed before preparing the next frame. */
internal class ModelInputPreprocessor(inputShape: IntArray) : AutoCloseable {
    private val channelsFirst = inputShape.size == 4 && inputShape[1] == 3
    private val width: Int
    private val height: Int
    private val pixels: IntArray
    private val values: FloatArray
    private val buffer: ByteBuffer
    private val floats: java.nio.FloatBuffer
    private val letterboxed: Bitmap
    private val canvas: Canvas
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private var closed = false

    init {
        require(inputShape.size == 4 && inputShape[0] == 1)
        require(if (channelsFirst) inputShape[1] == 3 else inputShape[3] == 3)
        width = if (channelsFirst) inputShape[3] else inputShape[2]
        height = if (channelsFirst) inputShape[2] else inputShape[1]
        require(width > 0 && height > 0)
        pixels = IntArray(width * height)
        values = FloatArray(pixels.size * 3)
        buffer = ByteBuffer.allocateDirect(values.size * Float.SIZE_BYTES).order(ByteOrder.nativeOrder())
        floats = buffer.asFloatBuffer()
        letterboxed = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        canvas = Canvas(letterboxed)
    }

    fun prepare(source: Bitmap): ModelInput {
        check(!closed) { "Preprocessor is closed" }
        val scale = min(width / source.width.toFloat(), height / source.height.toFloat())
        val resizedWidth = (source.width * scale).toInt().coerceAtLeast(1)
        val resizedHeight = (source.height * scale).toInt().coerceAtLeast(1)
        val padX = (width - resizedWidth) / 2f
        val padY = (height - resizedHeight) / 2f
        val resized = Bitmap.createScaledBitmap(source, resizedWidth, resizedHeight, true)
        try {
            canvas.drawColor(Color.rgb(114, 114, 114))
            canvas.drawBitmap(resized, padX, padY, paint)
            letterboxed.getPixels(pixels, 0, width, 0, 0, width, height)
            if (channelsFirst) {
                for (index in pixels.indices) {
                    val pixel = pixels[index]
                    values[index] = ((pixel shr 16) and 0xFF) / 255f
                    values[pixels.size + index] = ((pixel shr 8) and 0xFF) / 255f
                    values[pixels.size * 2 + index] = (pixel and 0xFF) / 255f
                }
            } else {
                for (index in pixels.indices) {
                    val pixel = pixels[index]
                    values[index * 3] = ((pixel shr 16) and 0xFF) / 255f
                    values[index * 3 + 1] = ((pixel shr 8) and 0xFF) / 255f
                    values[index * 3 + 2] = (pixel and 0xFF) / 255f
                }
            }
            floats.clear()
            floats.put(values)
            buffer.rewind()
            return ModelInput(buffer, source.width, source.height, scale, padX, padY)
        } finally {
            if (resized !== source) resized.recycle()
        }
    }

    override fun close() {
        if (closed) return
        closed = true
        canvas.setBitmap(null)
        letterboxed.recycle()
    }
}
