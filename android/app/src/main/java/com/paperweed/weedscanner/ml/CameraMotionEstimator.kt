package com.paperweed.weedscanner.ml

import android.graphics.Bitmap
import com.paperweed.weedscanner.reference.*
import kotlin.math.hypot
import org.opencv.android.OpenCVLoader
import org.opencv.android.Utils
import org.opencv.calib3d.Calib3d
import org.opencv.core.Mat
import org.opencv.core.MatOfByte
import org.opencv.core.MatOfFloat
import org.opencv.core.MatOfPoint
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc
import org.opencv.video.Video

internal class CameraMotionEstimator : AutoCloseable {
    private var previous: Mat? = null

    init {
        check(OpenCVLoader.initLocal()) { "Unable to initialize camera-motion tracking" }
    }

    fun update(bitmap: Bitmap): FrameMotion? {
        val rgba = Mat()
        val gray = Mat()
        val readable = if (bitmap.config == Bitmap.Config.HARDWARE) {
            bitmap.copy(Bitmap.Config.ARGB_8888, false)
        } else bitmap
        try {
            Utils.bitmapToMat(readable, rgba)
            Imgproc.cvtColor(rgba, gray, Imgproc.COLOR_RGBA2GRAY)
        } catch (error: Throwable) {
            gray.release()
            throw error
        } finally {
            rgba.release()
            if (readable !== bitmap) readable.recycle()
        }
        return updateOwnedGray(gray)
    }

    fun update(gray: Mat): FrameMotion? = updateOwnedGray(gray.clone())

    private fun updateOwnedGray(gray: Mat): FrameMotion? {
        val old = previous
        previous = gray
        if (old == null) return null
        return try {
            if (old.size() != gray.size()) null else estimate(old, gray)
        } finally {
            old.release()
        }
    }

    private fun estimate(old: Mat, next: Mat): FrameMotion? {
        val corners = MatOfPoint()
        val start = MatOfPoint2f()
        val end = MatOfPoint2f()
        val back = MatOfPoint2f()
        val status = MatOfByte()
        val backStatus = MatOfByte()
        val error = MatOfFloat()
        val backError = MatOfFloat()
        val from = MatOfPoint2f()
        val to = MatOfPoint2f()
        val inliers = Mat()
        var affine: Mat? = null
        try {
            Imgproc.goodFeaturesToTrack(old, corners, 500, 0.01, 5.0)
            if (corners.total() < 3) return null
            start.fromArray(*corners.toArray())
            Video.calcOpticalFlowPyrLK(old, next, start, end, status, error, Size(21.0, 21.0), 4)
            Video.calcOpticalFlowPyrLK(next, old, end, back, backStatus, backError, Size(21.0, 21.0), 4)
            val starts = start.toArray()
            val ends = end.toArray()
            val backs = back.toArray()
            val statuses = status.toArray()
            val backStatuses = backStatus.toArray()
            val errors = error.toArray()
            val valid = starts.indices.filter { index ->
                val point = ends[index]
                statuses[index].toInt() != 0 && backStatuses[index].toInt() != 0 &&
                    errors[index] < 25f && point.x >= 0 && point.y >= 0 &&
                    point.x < next.cols() && point.y < next.rows() &&
                    hypot(starts[index].x - backs[index].x, starts[index].y - backs[index].y) < 1.5
            }
            if (valid.size < 3) return null
            val width = old.cols().toDouble()
            val height = old.rows().toDouble()
            val points = valid.map { index ->
                MotionPoint(
                    (starts[index].x / width).toFloat(), (starts[index].y / height).toFloat(),
                    (ends[index].x / width).toFloat(), (ends[index].y / height).toFloat(),
                )
            }
            // A failed whole-scene fit does not invalidate consistent local plant features.
            val localOnly = FrameMotion(1f, 0f, 0f, 0f, 1f, 0f,
                points = points, globalReliable = false)
            if (valid.size < 12) return localOnly
            from.fromArray(*valid.map { starts[it] }.toTypedArray())
            to.fromArray(*valid.map { ends[it] }.toTypedArray())
            affine = Calib3d.estimateAffinePartial2D(from, to, inliers, Calib3d.RANSAC, 2.5)
            if (affine.empty()) return localOnly
            val values = DoubleArray(6)
            affine.get(0, 0, values)
            if (values.any { !it.isFinite() }) return localOnly
            val scale = hypot(values[0], values[3])
            if (scale !in 0.85..1.18) return localOnly
            val flags = ByteArray(valid.size)
            inliers.get(0, 0, flags)
            val accepted = valid.indices.filter { flags[it].toInt() != 0 }
            val globalReliable = accepted.size >= 15 && accepted.size.toFloat() / valid.size >= 0.55f &&
                accepted.map { points[it].x }.let { it.max() - it.min() >= 0.25f } &&
                accepted.map { points[it].y }.let { it.max() - it.min() >= 0.25f }
            val residual = accepted.map { index ->
                val a = starts[valid[index]]
                val b = ends[valid[index]]
                hypot(
                    ((values[0] * a.x + values[1] * a.y + values[2] - b.x) / width).toFloat(),
                    ((values[3] * a.x + values[4] * a.y + values[5] - b.y) / height).toFloat(),
                )
            }.let { if (it.isEmpty()) 0.04f else it.median().coerceAtLeast(0.001f) }
            return FrameMotion(
                xx = values[0].toFloat(), xy = (values[1] * height / width).toFloat(),
                tx = (values[2] / width).toFloat(),
                yx = (values[3] * width / height).toFloat(), yy = values[4].toFloat(),
                ty = (values[5] / height).toFloat(),
                points = points,
                uncertainty = residual,
                globalReliable = globalReliable,
            )
        } finally {
            listOf(corners, start, end, back, status, backStatus, error, backError, from, to, inliers)
                .forEach { it.release() }
            affine?.release()
        }
    }

    override fun close() {
        previous?.release()
        previous = null
    }
}
