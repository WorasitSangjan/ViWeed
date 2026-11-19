package com.paperweed.weedscanner.ml

import android.graphics.Bitmap
import com.paperweed.weedscanner.measure.*
import com.paperweed.weedscanner.measure.ImagePoint
import kotlin.math.abs
import kotlin.math.hypot
import org.opencv.android.OpenCVLoader
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.MatOfInt
import org.opencv.core.MatOfPoint
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Point
import org.opencv.core.Scalar
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc

private const val WorkingWidth = 540.0
private const val MaxSaturation = 28.0
private const val MinValue = 140.0

/**
 * Finds a sheet of white paper (or other nearly colourless, bright flat board) lying on the ground.
 *
 * Paper is nearly colourless (HSV saturation about 8 of 255) while dry straw, soil and leaves are
 * coloured (straw about 66), so a low-saturation, fairly bright mask isolates it. The largest
 * solid four-sided region is kept, a straight line is fitted along the middle of each side, and
 * the corners are where the lines meet. Returns corners in full-frame pixels, or null.
 *
 * Desktop prototype on real vineyard frames with a perspective-correct Letter sheet: 39 of 46
 * found within 4 px (typically about 1.3 px), 4 missed, 3 off; no finds on frames without paper.
 * Callers must still check the result against the paper size and let the user adjust it.
 */
internal object PaperFinder {
    private val ready: Boolean by lazy { runCatching { OpenCVLoader.initLocal() }.getOrDefault(false) }

    fun find(bitmap: Bitmap): List<ImagePoint>? {
        if (!ready || bitmap.width < 16 || bitmap.height < 16) return null
        val mats = mutableListOf<Mat>()
        fun <T : Mat> track(m: T): T = m.also { mats += it }
        try {
            val readable = if (bitmap.config == Bitmap.Config.ARGB_8888) bitmap else bitmap.copy(Bitmap.Config.ARGB_8888, false)
            val rgba = track(Mat())
            Utils.bitmapToMat(readable, rgba)
            val scale = WorkingWidth / bitmap.width
            val small = track(Mat())
            Imgproc.resize(rgba, small, Size(WorkingWidth, Math.round(bitmap.height * scale).toDouble()), 0.0, 0.0, Imgproc.INTER_AREA)
            val rgb = track(Mat())
            Imgproc.cvtColor(small, rgb, Imgproc.COLOR_RGBA2RGB)
            val hsv = track(Mat())
            Imgproc.cvtColor(rgb, hsv, Imgproc.COLOR_RGB2HSV)
            val mask = track(Mat())
            Core.inRange(hsv, Scalar(0.0, 0.0, MinValue), Scalar(180.0, MaxSaturation - 1, 255.0), mask)
            Imgproc.morphologyEx(mask, mask, Imgproc.MORPH_OPEN, track(Mat.ones(3, 3, CvType.CV_8U)))
            Imgproc.morphologyEx(mask, mask, Imgproc.MORPH_CLOSE, track(Mat.ones(5, 5, CvType.CV_8U)))

            val contours = ArrayList<MatOfPoint>()
            Imgproc.findContours(mask, contours, track(Mat()), Imgproc.RETR_EXTERNAL, Imgproc.CHAIN_APPROX_NONE)
            contours.forEach { track(it) }
            val total = small.rows().toDouble() * small.cols()
            var best: Triple<Double, Array<Point>, Array<Point>>? = null
            for (contour in contours) {
                val area = Imgproc.contourArea(contour)
                if (area < 0.0015 * total || area > 0.4 * total) continue
                val hull = hullOf(contour) ?: continue
                track(hull)
                val hullArea = Imgproc.contourArea(hull)
                if (hullArea <= 0.0 || area / hullArea < 0.88) continue
                val hull2f = track(MatOfPoint2f(*hull.toArray()))
                val perimeter = Imgproc.arcLength(hull2f, true)
                var quad: Array<Point>? = null
                for (eps in doubleArrayOf(0.02, 0.03, 0.04, 0.05, 0.06)) {
                    val approx = track(MatOfPoint2f())
                    Imgproc.approxPolyDP(hull2f, approx, eps * perimeter, true)
                    val points = approx.toArray()
                    if (points.size == 4 && Imgproc.isContourConvex(track(MatOfPoint(*points)))) {
                        quad = points
                        break
                    }
                }
                val q = quad ?: continue
                val quadArea = Imgproc.contourArea(track(MatOfPoint2f(*q)))
                if (quadArea <= 0.0 || area / quadArea !in 0.88..1.12) continue
                val score = area * minOf(area / quadArea, quadArea / area) * (area / hullArea)
                if (best == null || score > best.first) best = Triple(score, q, contour.toArray())
            }
            val (_, quad, outline) = best ?: return null
            val corners = cornersFromSideLines(quad, outline) ?: return null
            // Outline pixels sit just inside the paper edge at the working scale: move out by half a working pixel.
            val cx = corners.sumOf { it.x } / 4.0
            val cy = corners.sumOf { it.y } / 4.0
            return corners.map { p ->
                val x = p.x / scale
                val y = p.y / scale
                val dx = x - cx / scale
                val dy = y - cy / scale
                val length = hypot(dx, dy)
                val push = if (length > 0) 0.5 / scale / length else 0.0
                ImagePoint(
                    (x + dx * push).coerceIn(0.0, bitmap.width.toDouble()),
                    (y + dy * push).coerceIn(0.0, bitmap.height.toDouble()),
                )
            }
        } catch (_: Exception) {
            return null
        } finally {
            mats.forEach { it.release() }
        }
    }

    private fun hullOf(contour: MatOfPoint): MatOfPoint? {
        val indices = MatOfInt()
        Imgproc.convexHull(contour, indices)
        val points = contour.toArray()
        val hull = indices.toArray().map { points[it] }
        indices.release()
        return if (hull.size >= 3) MatOfPoint(*hull.toTypedArray()) else null
    }

    /** Fits a line to the outline points along the middle 70% of each side and intersects neighbours. */
    private fun cornersFromSideLines(quad: Array<Point>, outline: Array<Point>): List<Point>? {
        val lines = ArrayList<DoubleArray>(4) // x0, y0, vx, vy
        for (i in 0 until 4) {
            val p = quad[i]
            val q = quad[(i + 1) % 4]
            val length = hypot(q.x - p.x, q.y - p.y)
            if (length < 4) return null
            val ux = (q.x - p.x) / length
            val uy = (q.y - p.y) / length
            val side = outline.filter {
                val t = (it.x - p.x) * ux + (it.y - p.y) * uy
                val off = abs(-(it.x - p.x) * uy + (it.y - p.y) * ux)
                t > 0.15 * length && t < 0.85 * length && off < 4
            }
            if (side.size < 5) return null
            val points = MatOfPoint2f(*side.toTypedArray())
            val line = Mat()
            Imgproc.fitLine(points, line, Imgproc.DIST_HUBER, 0.0, 0.01, 0.01)
            lines += doubleArrayOf(line.get(2, 0)[0], line.get(3, 0)[0], line.get(0, 0)[0], line.get(1, 0)[0])
            points.release()
            line.release()
        }
        return (0 until 4).map { i ->
            val a = lines[(i + 3) % 4]
            val b = lines[i]
            val det = a[2] * -b[3] - (-b[2]) * a[3]
            if (abs(det) < 1e-9) return null
            val rx = b[0] - a[0]
            val ry = b[1] - a[1]
            val s = (rx * -b[3] - (-b[2]) * ry) / det
            Point(a[0] + s * a[2], a[1] + s * a[3])
        }
    }
}
