package com.paperweed.weedscanner.ml

import com.paperweed.weedscanner.reference.*
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import org.opencv.calib3d.Calib3d
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Point
import org.opencv.video.DISOpticalFlow

/**
 * Weed height from the ATV's own motion (plane + parallax), ported from tools/parallax_height_research.py.
 *
 * Between two frames a moment apart, a point above the ground moves farther in the image than the ground
 * behind it. With dense optical flow, a ground-plane homography fitted (RANSAC) on soil pixels around the weed,
 * and r = weed flow / plane flow at the same pixel, the height above the ground is h = H * (1 - 1/r).
 * Only flow that returns home forward-then-backward is used. A weed gets a height only when at least three
 * frame pairs agree (one stray pair may be dropped). EXPERIMENTAL: not yet checked against ruler heights.
 *
 * Works on the small grey tracking frames (480 px long side); coordinates here are in that frame.
 */
internal object MotionHeight {
    val GapsUs = longArrayOf(33_000L, 50_000L, 67_000L, 83_000L)
    private const val MinGroundShiftPx = 5.0 // about 20 px at full resolution: ATV nearly stopped below this
    private const val MaxForwardBackwardPx = 1.0 // as tested at quarter size (tools/parallax_height_research.py)
    private const val MinInlierShare = 0.2
    private const val RansacThresholdPx = 1.0
    private const val MinAgreeingPairs = 3
    private const val RingFraction = 0.4

    /** Forward and backward flow between two small grey frames, as interleaved (dx, dy) arrays. */
    class FlowPair(val width: Int, val height: Int, val forward: FloatArray, val backward: FloatArray)

    sealed interface PairResult {
        data class Heights(val topCm: Double, val medianCm: Double, val groundShiftPx: Double) : PairResult
        data class Failed(val reason: String) : PairResult
    }

    sealed interface Result {
        data class Measured(val topCm: Double, val medianCm: Double, val pairs: Int) : Result
        data class NotMeasured(val reason: String) : Result
    }

    fun flows(first: Mat, second: Mat): FlowPair {
        val dis = DISOpticalFlow.create(DISOpticalFlow.PRESET_MEDIUM) // FAST measured 54 instead of 61 weeds for ~8 s less (2026-11-12)
        val f = Mat()
        val b = Mat()
        try {
            dis.calc(first, second, f)
            dis.calc(second, first, b)
            val forward = FloatArray(first.rows() * first.cols() * 2).also { f.get(0, 0, it) }
            val backward = FloatArray(first.rows() * first.cols() * 2).also { b.get(0, 0, it) }
            return FlowPair(first.cols(), first.rows(), forward, backward)
        } finally {
            f.release(); b.release()
        }
    }

    /**
     * One frame pair for one weed. [box] = left, top, right, bottom in small-frame pixels;
     * [isWeed] tells which small-frame pixels belong to the weed (outline model or green rule).
     */
    fun pair(flow: FlowPair, box: IntArray, isWeed: (Int, Int) -> Boolean, cameraHeightM: Double): PairResult {
        val w = flow.width
        val h = flow.height
        val (x1, y1, x2, y2) = intArrayOf(box[0].coerceIn(0, w), box[1].coerceIn(0, h), box[2].coerceIn(0, w), box[3].coerceIn(0, h))
        if (x2 - x1 < 4 || y2 - y1 < 4) return PairResult.Failed("box too small")
        val bw = x2 - x1
        val bh = y2 - y1
        val rx1 = max(0, (x1 - RingFraction * bw).toInt())
        val ry1 = max(0, (y1 - RingFraction * bh).toInt())
        val rx2 = min(w, (x2 + RingFraction * bw).toInt())
        val ry2 = min(h, (y2 + RingFraction * bh).toInt())

        val soilX = ArrayList<Int>()
        val soilY = ArrayList<Int>()
        val weedX = ArrayList<Int>()
        val weedY = ArrayList<Int>()
        for (y in ry1 until ry2) for (x in rx1 until rx2) {
            if (!consistent(flow, x, y)) continue
            val inBox = x in x1 until x2 && y in y1 until y2
            val weed = isWeed(x, y)
            if (inBox && weed) { weedX += x; weedY += y } else if (!inBox && !weed) { soilX += x; soilY += y }
        }
        if (weedX.size < 12 || soilX.size < 120) return PairResult.Failed("too few consistent weed or soil pixels")

        // Ground plane from soil pixels: RANSAC drops trunks, posts and drip tubes (they are not on the ground).
        val step = max(1, soilX.size / 1500)
        val picked = soilX.indices.step(step).toList()
        val src = MatOfPoint2f(*picked.map { Point(soilX[it].toDouble(), soilY[it].toDouble()) }.toTypedArray())
        val dst = MatOfPoint2f(*picked.map {
            val i = (soilY[it] * w + soilX[it]) * 2
            Point(soilX[it] + flow.forward[i].toDouble(), soilY[it] + flow.forward[i + 1].toDouble())
        }.toTypedArray())
        val inlierMask = Mat()
        val homography = try {
            Calib3d.findHomography(src, dst, Calib3d.RANSAC, RansacThresholdPx, inlierMask)
        } finally { src.release(); dst.release() }
        try {
            if (homography.empty()) return PairResult.Failed("no ground plane fit")
            val hm = DoubleArray(9).also { homography.get(0, 0, it) }
            val inliers = ByteArray(picked.size).also { inlierMask.get(0, 0, it) }
            val inlierIdx = picked.filterIndexed { k, _ -> inliers[k].toInt() != 0 }
            if (inlierIdx.size < MinInlierShare * picked.size) return PairResult.Failed("trunk or post next to the weed")

            fun ratio(x: Int, y: Int): Pair<Double, Double>? {
                val zx = hm[0] * x + hm[1] * y + hm[2]
                val zy = hm[3] * x + hm[4] * y + hm[5]
                val zz = hm[6] * x + hm[7] * y + hm[8]
                if (abs(zz) < 1e-9) return null
                val px = zx / zz - x
                val py = zy / zz - y
                val n = hypot(px, py)
                if (n < 1e-6) return null
                val i = (y * w + x) * 2
                return (flow.forward[i] * px / n + flow.forward[i + 1] * py / n) / n to n
            }
            val shifts = inlierIdx.mapNotNull { ratio(soilX[it], soilY[it])?.second }
            if (shifts.isEmpty()) return PairResult.Failed("no ground plane fit")
            val groundShift = shifts.sorted()[shifts.size / 2]
            if (groundShift < MinGroundShiftPx) return PairResult.Failed("ATV nearly stopped")
            val heights = weedX.indices.mapNotNull { k -> ratio(weedX[k], weedY[k])?.first }
                .filter { it > 0.2 }.map { cameraHeightM * (1 - 1 / it) * 100.0 }.sorted()
            if (heights.size < 12) return PairResult.Failed("too few consistent weed or soil pixels")
            return PairResult.Heights(percentile(heights, 0.95), percentile(heights, 0.5), groundShift)
        } finally {
            homography.release(); inlierMask.release()
        }
    }

    /** Height only when at least three pairs agree with their median (within 1.5 cm or 12.5%). */
    fun combine(pairs: List<PairResult>): Result {
        val good = pairs.filterIsInstance<PairResult.Heights>().filter { it.medianCm > -2.0 }
        if (good.size < MinAgreeingPairs) {
            val reasons = pairs.filterIsInstance<PairResult.Failed>().map { it.reason }.distinct()
            return Result.NotMeasured(reasons.joinToString("; ").ifBlank { "negative height" })
        }
        val middle = good.map { it.topCm }.sorted().let { percentile(it, 0.5) }
        val band = max(1.5, 0.125 * middle)
        val keep = good.filter { abs(it.topCm - middle) <= band }
        if (keep.size < MinAgreeingPairs) return Result.NotMeasured("frame pairs disagree")
        return Result.Measured(
            topCm = percentile(keep.map { it.topCm }.sorted(), 0.5),
            medianCm = percentile(keep.map { it.medianCm }.sorted(), 0.5),
            pairs = keep.size,
        )
    }

    private fun consistent(flow: FlowPair, x: Int, y: Int): Boolean {
        val i = (y * flow.width + x) * 2
        val fx = flow.forward[i]
        val fy = flow.forward[i + 1]
        val bx = x + fx
        val by = y + fy
        if (bx < 0 || by < 0 || bx > flow.width - 1 || by > flow.height - 1) return false
        val (backX, backY) = bilinear(flow.backward, flow.width, flow.height, bx, by)
        return hypot((fx + backX).toDouble(), (fy + backY).toDouble()) <= MaxForwardBackwardPx
    }

    private fun bilinear(field: FloatArray, w: Int, h: Int, x: Float, y: Float): Pair<Float, Float> {
        val x0 = floor(x).toInt().coerceIn(0, w - 1)
        val y0 = floor(y).toInt().coerceIn(0, h - 1)
        val x1 = min(x0 + 1, w - 1)
        val y1 = min(y0 + 1, h - 1)
        val ax = x - x0
        val ay = y - y0
        fun at(xx: Int, yy: Int, c: Int) = field[(yy * w + xx) * 2 + c]
        fun mix(c: Int) = (at(x0, y0, c) * (1 - ax) + at(x1, y0, c) * ax) * (1 - ay) +
            (at(x0, y1, c) * (1 - ax) + at(x1, y1, c) * ax) * ay
        return mix(0) to mix(1)
    }

    private fun percentile(sorted: List<Double>, p: Double): Double =
        sorted[((sorted.size - 1) * p).roundToInt().coerceIn(0, sorted.size - 1)]
}
