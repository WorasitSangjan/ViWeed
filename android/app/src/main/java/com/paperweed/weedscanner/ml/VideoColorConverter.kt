package com.paperweed.weedscanner.ml

import android.graphics.Bitmap
import android.media.Image
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.Rect
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc

/** Reuses native buffers; Image planes remain valid until conversion finishes. */
internal class VideoColorConverter : AutoCloseable {
    private val channels = List(3) { Mat() }
    private val expanded = List(2) { Mat() }
    private val floatChannels = List(3) { Mat() }
    private val luminanceTable = Mat(1, 256, CvType.CV_32F)
    private val floating = Mat()
    private val rgb = Mat()
    private val matrix = Mat(3, 4, CvType.CV_32F)

    fun bitmap(image: Image, transform: YuvColorTransform): Bitmap {
        val crop = image.cropRect
        for ((index, plane) in image.planes.withIndex()) {
            check(plane.buffer.isDirect && plane.pixelStride in 1..2) { "Unsupported decoder plane layout" }
            val width = if (index == 0) image.width else (image.width + 1) / 2
            val height = if (index == 0) image.height else (image.height + 1) / 2
            val view = Mat(height, width, CvType.CV_8UC(plane.pixelStride),
                plane.buffer.duplicate().slice(), plane.rowStride.toLong())
            try {
                Core.extractChannel(view, channels[index], 0)
            } finally { view.release() }
        }
        // Expand by exactly 2, then crop: this also preserves odd crop offsets.
        for (index in 0..1) {
            Imgproc.resize(channels[index + 1], expanded[index],
                Size(channels[index + 1].cols() * 2.0, channels[index + 1].rows() * 2.0),
                0.0, 0.0, Imgproc.INTER_NEAREST)
        }
        val rectangle = Rect(crop.left, crop.top, crop.width(), crop.height())
        val views = listOf(channels[0].submat(rectangle), expanded[0].submat(rectangle), expanded[1].submat(rectangle))
        try {
            luminanceTable.put(0, 0, transform.luminanceTable())
            Core.LUT(views[0], luminanceTable, floatChannels[0])
            views[1].convertTo(floatChannels[1], CvType.CV_32F)
            views[2].convertTo(floatChannels[2], CvType.CV_32F)
            Core.merge(floatChannels, floating)
        } finally { views.forEach { it.release() } }
        matrix.put(0, 0, transform.coefficients())
        Core.transform(floating, floating, matrix)
        // Integer numerators have a 1/64 step. This bias makes OpenCV's nearest
        // rounding equivalent to libyuv's floor division, including exact integers.
        floating.convertTo(rgb, CvType.CV_8U, 1.0 / 64.0, -0.5 + 1.0 / 256.0)
        val bitmap = Bitmap.createBitmap(crop.width(), crop.height(), Bitmap.Config.ARGB_8888)
        try {
            Utils.matToBitmap(rgb, bitmap)
            return bitmap
        } catch (error: Throwable) {
            bitmap.recycle()
            throw error
        }
    }

    override fun close() {
        (channels + expanded + floatChannels + listOf(luminanceTable, floating, rgb, matrix)).forEach { it.release() }
    }
}
