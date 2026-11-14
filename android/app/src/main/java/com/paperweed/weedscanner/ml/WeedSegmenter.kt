package com.paperweed.weedscanner.ml

import android.content.Context
import android.graphics.Bitmap
import com.paperweed.inference.MaskModel
import kotlin.math.ceil
import kotlin.math.floor

/** Border added around each box before outlining; must match tools/export_weed_crops.py --margin. */
internal const val SegmentationCropMargin = 0.15f
internal const val SegmentationThreshold = 0.5f

/** A weed outline for one detection: probability per model pixel over the crop rectangle. */
internal class WeedMask(
    val cropLeft: Int, val cropTop: Int, val cropRight: Int, val cropBottom: Int,
    private val size: Int, private val probabilities: FloatArray,
) {
    /** True when the frame pixel (x, y) is weed according to the model. Outside the crop: false. */
    fun isWeed(x: Int, y: Int): Boolean {
        if (x < cropLeft || x >= cropRight || y < cropTop || y >= cropBottom) return false
        val mx = ((x - cropLeft + 0.5f) * size / (cropRight - cropLeft)).toInt().coerceIn(0, size - 1)
        val my = ((y - cropTop + 0.5f) * size / (cropBottom - cropTop)).toInt().coerceIn(0, size - 1)
        return probabilities[my * size + mx] >= SegmentationThreshold
    }
}

/** Crop rectangle (box plus border, clipped to the frame) used for both training crops and the app. */
internal fun segmentationCrop(detection: ModelDetection, frameWidth: Int, frameHeight: Int): IntArray? {
    if (listOf(detection.left, detection.top, detection.right, detection.bottom).any { !it.isFinite() }) return null
    val mx = detection.width * SegmentationCropMargin
    val my = detection.height * SegmentationCropMargin
    val left = floor((detection.left - mx).toDouble()).toInt().coerceIn(0, frameWidth)
    val top = floor((detection.top - my).toDouble()).toInt().coerceIn(0, frameHeight)
    val right = ceil((detection.right + mx).toDouble()).toInt().coerceIn(0, frameWidth)
    val bottom = ceil((detection.bottom + my).toDouble()).toInt().coerceIn(0, frameHeight)
    return if (right - left < 2 || bottom - top < 2) null else intArrayOf(left, top, right, bottom)
}

/**
 * Optional weed-outline model. [openIfBundled] returns null until a trained weed_seg.tflite is
 * bundled, and area estimation then keeps the green-colour rule unchanged.
 */
internal class WeedSegmenter private constructor(private val model: MaskModel) : AutoCloseable {
    val size: Int get() = model.size()

    fun maskFor(frame: Bitmap, detection: ModelDetection): WeedMask? {
        val crop = segmentationCrop(detection, frame.width, frame.height) ?: return null
        val (left, top, right, bottom) = crop.toList()
        val region = Bitmap.createBitmap(frame, left, top, right - left, bottom - top)
        val scaled = Bitmap.createScaledBitmap(region, size, size, true)
        val pixels = IntArray(size * size)
        scaled.getPixels(pixels, 0, size, 0, 0, size, size)
        if (scaled !== region) scaled.recycle()
        if (region !== frame) region.recycle()
        val rgb = FloatArray(size * size * 3)
        pixels.forEachIndexed { i, argb ->
            rgb[i * 3] = ((argb ushr 16) and 0xff) / 255f
            rgb[i * 3 + 1] = ((argb ushr 8) and 0xff) / 255f
            rgb[i * 3 + 2] = (argb and 0xff) / 255f
        }
        return WeedMask(left, top, right, bottom, size, model.run(rgb))
    }

    override fun close() = model.close()

    companion object {
        fun openIfBundled(context: Context): WeedSegmenter? = MaskModel.openIfBundled(context)?.let(::WeedSegmenter)
    }
}
