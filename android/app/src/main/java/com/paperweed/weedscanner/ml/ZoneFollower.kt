package com.paperweed.weedscanner.ml

import android.graphics.Bitmap
import android.util.Base64
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Follows the under-vine zone as the ATV drifts toward or away from the row (2026-11-13; port of
 * tools/under_vine_zone_follow_research.py). Each picture is reduced to a per-row "profile" (greenness, brightness,
 * share of dark pixels, vertical edges); the profile of each frame is aligned to the profile of the frame where the
 * operator drew the lines (shift up/down and a small scale change), and the lines move with it.
 *
 * Checked on the user's two November 2026 videos against the drip pipe: worst line error 3.5% / 3.3% of the picture
 * height instead of 17% / 10.6% with fixed lines. Older videos (camera pointing down, no lane, uniform dry grass)
 * match poorly, so following is used only when the video matches well ([FollowVideoScore]); otherwise lines stay fixed.
 */
internal object ZoneFollower {
    const val ProfileWidth = 135
    const val ProfileHeight = 240
    private const val Features = 4
    private const val MaxShiftShare = 0.25
    private val Scales = DoubleArray(13) { 0.88 + 0.02 * it }

    /** Follow the zone in a video only when its sample frames match the reference this well (median score). */
    const val FollowVideoScore = 0.7

    /** A single frame's match below this is ignored (the lines hold still). */
    const val MinFrameScore = 0.6

    /** Neither line may move faster than this share of the picture height per second (checked per line). */
    const val MaxMovePerSecond = 0.08

    /** Neither line may end up further than this from where it was drawn (largest real drift seen: 12%). */
    const val MaxMoveFromDrawn = 0.2

    /** Where the drawn lines are in this frame: shift (share of picture height) and scale about the picture centre. */
    data class Placement(val shift: Double, val scale: Double, val score: Double) {
        fun move(share: Float): Float = (((share - 0.5) * scale) + 0.5 + shift).toFloat().coerceIn(0f, 1f)
        companion object { val Drawn = Placement(0.0, 1.0, 1.0) }
    }

    fun profile(picture: Bitmap): Array<DoubleArray> {
        val small = Bitmap.createScaledBitmap(picture, ProfileWidth, ProfileHeight, true)
        val pixels = IntArray(ProfileWidth * ProfileHeight)
        small.getPixels(pixels, 0, ProfileWidth, 0, 0, ProfileWidth, ProfileHeight)
        if (small !== picture) small.recycle()
        return profile(pixels, ProfileWidth, ProfileHeight)
    }

    /** Per-row features of an ARGB picture, smoothed down the rows and standardised per feature. */
    fun profile(pixels: IntArray, w: Int, h: Int): Array<DoubleArray> {
        val bright = DoubleArray(w * h)
        val rows = Array(h) { DoubleArray(Features) }
        for (y in 0 until h) for (x in 0 until w) {
            val p = pixels[y * w + x]
            val r = (p shr 16 and 0xFF).toDouble(); val g = (p shr 8 and 0xFF).toDouble(); val b = (p and 0xFF).toDouble()
            val v = (r + g + b) / 3.0 / 255.0
            bright[y * w + x] = v
            rows[y][0] += (2 * g - r - b) / (r + g + b + 1) / w
            rows[y][1] += v / w
            if (v < 0.22) rows[y][2] += 1.0 / w
        }
        fun at(x: Int, y: Int) = bright[reflect(y, h) * w + reflect(x, w)]
        for (y in 0 until h) for (x in 0 until w) {
            // Sobel in y (3x3), absolute value: horizontal edges such as the zone's borders.
            val gy = (at(x - 1, y + 1) + 2 * at(x, y + 1) + at(x + 1, y + 1)) - (at(x - 1, y - 1) + 2 * at(x, y - 1) + at(x + 1, y - 1))
            rows[y][3] += abs(gy) / w
        }
        // Gaussian blur down the rows (9 taps, sigma 1.7, as OpenCV GaussianBlur((1, 9), 0)).
        val kernel = DoubleArray(9) { exp(-((it - 4) * (it - 4)) / (2 * 1.7 * 1.7)) }.let { k -> val s = k.sum(); DoubleArray(9) { k[it] / s } }
        val blurred = Array(h) { y -> DoubleArray(Features) { f -> (0 until 9).sumOf { i -> kernel[i] * rows[reflect(y + i - 4, h)][f] } } }
        for (f in 0 until Features) {
            val mean = blurred.sumOf { it[f] } / h
            val sd = sqrt(blurred.sumOf { (it[f] - mean) * (it[f] - mean) } / h) + 1e-6
            for (y in 0 until h) blurred[y][f] = (blurred[y][f] - mean) / sd
        }
        return blurred
    }

    /** Best shift/scale placing [reference] rows onto [current] rows; score = correlation of the overlap. */
    fun align(reference: Array<DoubleArray>, current: Array<DoubleArray>): Placement {
        val h = reference.size
        val maxShift = (MaxShiftShare * h).toInt()
        var best = Placement(0.0, 1.0, -9.0)
        val minRows = (0.6 * h).toInt()
        for (k in Scales) for (d in -maxShift..maxShift) {
            var n = 0; var sumRc = 0.0; var sumR = 0.0; var sumR2 = 0.0; var sumC = 0.0; var sumC2 = 0.0
            for (y in 0 until h) {
                val src = (y - d) / k + (1 - 1 / k) * h / 2.0
                if (src < 0 || src > h - 1) continue
                val y0 = src.toInt().coerceAtMost(h - 2); val t = src - y0
                for (f in 0 until Features) {
                    val r = reference[y0][f] * (1 - t) + reference[y0 + 1][f] * t
                    val c = current[y][f]
                    sumRc += r * c; sumR += r; sumR2 += r * r; sumC += c; sumC2 += c * c
                }
                n++
            }
            if (n < minRows) continue
            val m = (n * Features).toDouble()
            val sdR = sqrt((sumR2 / m - (sumR / m) * (sumR / m)).coerceAtLeast(0.0))
            val sdC = sqrt((sumC2 / m - (sumC / m) * (sumC / m)).coerceAtLeast(0.0))
            val score = (sumRc / m) / (sdR * sdC + 1e-6)
            if (score > best.score) best = Placement(d.toDouble() / h, k, score)
        }
        return best
    }

    /** Reference profile as text for the saved lines (int8 per value, Base64). */
    fun encode(profile: Array<DoubleArray>): String {
        val bytes = ByteArray(profile.size * Features)
        profile.forEachIndexed { y, row -> row.forEachIndexed { f, v -> bytes[y * Features + f] = (v * 20).roundToInt().coerceIn(-127, 127).toByte() } }
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun decode(text: String): Array<DoubleArray>? = runCatching {
        val bytes = Base64.decode(text, Base64.NO_WRAP)
        if (bytes.size != ProfileHeight * Features) return null
        Array(ProfileHeight) { y -> DoubleArray(Features) { f -> bytes[y * Features + f] / 20.0 } }
    }.getOrNull()

    private fun reflect(i: Int, n: Int): Int = when {
        n == 1 -> 0
        i < 0 -> -i
        i >= n -> 2 * n - 2 - i
        else -> i
    }

    /**
     * Frame-by-frame following (lines start where they were drawn at [top]/[bottom]). A frame moves the lines only
     * when it matches well, each line moves no faster than [MaxMovePerSecond], and stays within [MaxMoveFromDrawn].
     * Tuned on the two November 2026 videos (tools/under_vine_zone_follow_research.py): 1 frame in 10 off by more
     * than 3.0% / 2.7% of the picture height; the end-of-row headland no longer squeezes the zone.
     */
    class Tracker(
        private val reference: Array<DoubleArray>,
        private val top: Float,
        private val bottom: Float,
        /** Typical match of this video; a frame must come close to it (end-of-row headland matches worse). */
        videoScore: Double = FollowVideoScore,
    ) {
        private val minScore = maxOf(MinFrameScore, videoScore - 0.1)
        var placement = Placement.Drawn
            private set
        private var lastAcceptedMs: Long? = null

        fun update(picture: Bitmap, timeMs: Long): Placement {
            val measured = align(reference, profile(picture))
            val seconds = ((timeMs - (lastAcceptedMs ?: timeMs)) / 1000.0).coerceAtLeast(0.2)
            val limit = MaxMovePerSecond * seconds
            val linesOk = listOf(top, bottom).all { line ->
                abs(measured.move(line) - placement.move(line)) <= limit && abs(measured.move(line) - line) <= MaxMoveFromDrawn
            }
            if (measured.score >= minScore && linesOk) {
                placement = measured
                lastAcceptedMs = timeMs
            }
            return placement
        }
    }
}
