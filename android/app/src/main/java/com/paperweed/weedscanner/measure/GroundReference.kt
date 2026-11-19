package com.paperweed.weedscanner.measure

import com.paperweed.weedscanner.*
import com.paperweed.weedscanner.ml.frameFovDegrees
import com.paperweed.weedscanner.reference.*
import java.util.Locale
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.sqrt
import kotlin.math.tan

/** A flat rectangle of known size placed on the ground (short side, long side). */
internal data class ReferenceSize(
    val name: String,
    val shortSideMeters: Double,
    val longSideMeters: Double,
    val sourceTitle: String = "",
    val sourceUrl: String = "",
)

internal val LetterPaper = ReferenceSize(
    name = "Letter paper (8.5 × 11 in)",
    shortSideMeters = 0.2159,
    longSideMeters = 0.2794,
    sourceTitle = "Letter paper size: 8.5 × 11 in",
    sourceUrl = "https://en.wikipedia.org/wiki/Letter_(paper_size)",
)

internal val A4Paper = ReferenceSize(
    name = "A4 paper (210 × 297 mm)",
    shortSideMeters = 0.210,
    longSideMeters = 0.297,
    sourceTitle = "ISO 216 A4 paper size: 210 × 297 mm",
    sourceUrl = "https://en.wikipedia.org/wiki/ISO_216",
)

internal data class ImagePoint(val x: Double, val y: Double)

internal data class GroundReferenceResult(
    /** Lens height above the ground plane. */
    val heightMeters: Double,
    /** Downward angle of the viewing direction below horizontal (0 = level, 90 = straight down). */
    val tiltDegrees: Double,
    /** True when the tilt came from the phone sensor and the paper set only the height. */
    val tiltFromSensor: Boolean,
    /** Tilt calculated from the paper alone, for comparison; null if it could not be calculated. */
    val paperTiltDegrees: Double?,
    /** Largest difference between the paper's measured and true side lengths, in percent. */
    val shapeMismatchPercent: Double,
)

/**
 * Camera height and tilt from the four tapped corners of a flat rectangle on the ground.
 *
 * Uses the same pinhole model as the area estimate: the field of view is spread over the
 * frame, with the optical centre in the middle of the frame. Corners may be tapped in any order.
 * Returns null when the corners do not form a usable rectangle view.
 */
internal fun solveGroundReference(
    corners: List<ImagePoint>,
    frameWidth: Int,
    frameHeight: Int,
    horizontalFovDegrees: Double,
    verticalFovDegrees: Double,
    size: ReferenceSize,
    sensorTiltDegrees: Double? = null,
): GroundReferenceResult? {
    if (corners.size != 4 || frameWidth <= 0 || frameHeight <= 0) return null
    if (corners.any { !it.x.isFinite() || !it.y.isFinite() }) return null
    if (size.shortSideMeters <= 0.0 || size.longSideMeters <= 0.0) return null
    val (frameH, frameV) = runCatching {
        frameFovDegrees(horizontalFovDegrees, verticalFovDegrees, frameWidth, frameHeight)
    }.getOrNull() ?: return null
    val fx = frameWidth / 2.0 / tan(Math.toRadians(frameH / 2.0))
    val fy = frameHeight / 2.0 / tan(Math.toRadians(frameV / 2.0))
    val cx = frameWidth / 2.0
    val cy = frameHeight / 2.0

    // Put the corners in order around their centre, then into camera ray coordinates.
    val centreX = corners.sumOf { it.x } / 4.0
    val centreY = corners.sumOf { it.y } / 4.0
    val ordered = corners.sortedBy { atan2(it.y - centreY, it.x - centreX) }
    if (!isConvexQuad(ordered)) return null
    val rays = ordered.map { doubleArrayOf((it.x - cx) / fx, (it.y - cy) / fy) }

    // The first side can be either the short or the long side; keep the fit that is a true rectangle.
    val candidates = listOf(
        size.shortSideMeters to size.longSideMeters,
        size.longSideMeters to size.shortSideMeters,
    ).mapNotNull { (a, b) ->
        val plane = listOf(doubleArrayOf(0.0, 0.0), doubleArrayOf(a, 0.0), doubleArrayOf(a, b), doubleArrayOf(0.0, b))
        poseFromPlaneHomography(plane, rays)
    }
    val pose = candidates.minByOrNull { it.orthogonalityError }
        ?.takeIf { it.orthogonalityError <= 0.25 && it.heightMeters.isFinite() && it.heightMeters > 0.0 && it.tiltDegrees.isFinite() }

    // A small sheet fixes the height well but the tilt only roughly, so a sensor tilt is preferred.
    val sensorTilt = sensorTiltDegrees?.takeIf { it.isFinite() && it in 1.0..90.0 }
    val tilt = sensorTilt ?: pose?.tiltDegrees ?: return null
    val unitGround = groundPointsAtUnitHeight(rays, tilt) ?: return null
    val sides = List(4) { distance(unitGround[it], unitGround[(it + 1) % 4]) }
    val firstPairIsLong = sides[0] + sides[2] >= sides[1] + sides[3]
    val trueSides = List(4) { i ->
        if ((i % 2 == 0) == firstPairIsLong) size.longSideMeters else size.shortSideMeters
    }
    val diagonal = sqrt(size.shortSideMeters * size.shortSideMeters + size.longSideMeters * size.longSideMeters)
    val measured = sides + listOf(distance(unitGround[0], unitGround[2]), distance(unitGround[1], unitGround[3]))
    val expected = trueSides + listOf(diagonal, diagonal)
    // Ground distances grow in proportion to camera height: least-squares scale over sides and diagonals.
    val height = measured.zip(expected).sumOf { (m, e) -> m * e } / measured.sumOf { it * it }
    if (!height.isFinite() || height <= 0.0) return null
    val mismatch = measured.zip(expected).maxOf { (m, e) -> abs(m * height - e) / e } * 100.0
    if (mismatch > 35.0) return null
    return GroundReferenceResult(
        heightMeters = height,
        tiltDegrees = tilt,
        tiltFromSensor = sensorTilt != null,
        paperTiltDegrees = pose?.tiltDegrees,
        shapeMismatchPercent = mismatch,
    )
}

/** Where each camera ray meets the ground for a camera 1 m up (no sideways roll), in metres. */
private fun groundPointsAtUnitHeight(rays: List<DoubleArray>, tiltDegrees: Double): List<DoubleArray>? {
    val t = Math.toRadians(tiltDegrees)
    val s = kotlin.math.sin(t)
    val c = kotlin.math.cos(t)
    return rays.map { (u, v) ->
        val down = s + v * c
        if (down <= 0.02) return null
        doubleArrayOf(u / down, (c - v * s) / down)
    }
}

private fun distance(a: DoubleArray, b: DoubleArray) = sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]))

private class PlanePose(
    val heightMeters: Double,
    val tiltDegrees: Double,
    val orthogonalityError: Double,
)

private fun isConvexQuad(points: List<ImagePoint>): Boolean {
    var sign = 0
    for (i in 0 until 4) {
        val a = points[i]
        val b = points[(i + 1) % 4]
        val c = points[(i + 2) % 4]
        val cross = (b.x - a.x) * (c.y - b.y) - (b.y - a.y) * (c.x - b.x)
        if (abs(cross) < 1e-6) return false
        val s = if (cross > 0) 1 else -1
        if (sign == 0) sign = s else if (s != sign) return false
    }
    return true
}

private fun poseFromPlaneHomography(plane: List<DoubleArray>, rays: List<DoubleArray>): PlanePose? {
    val h = homography(plane, rays) ?: return null
    val h1 = doubleArrayOf(h[0], h[3], h[6])
    val h2 = doubleArrayOf(h[1], h[4], h[7])
    val h3 = doubleArrayOf(h[2], h[5], h[8])
    val n1 = norm(h1)
    val n2 = norm(h2)
    if (n1 <= 0.0 || n2 <= 0.0) return null
    var scale = 2.0 / (n1 + n2)
    if (h3[2] * scale < 0) scale = -scale // the rectangle must be in front of the camera
    val r1 = h1.map { it * scale }.toDoubleArray()
    val r2raw = h2.map { it * scale }.toDoubleArray()
    val t = h3.map { it * scale }.toDoubleArray()
    val orthogonality = abs(n1 - n2) / ((n1 + n2) / 2.0) + abs(dot(r1, r2raw)) / (norm(r1) * norm(r2raw))

    val r1n = normalized(r1)
    val r2o = r2raw.mapIndexed { i, v -> v - dot(r1n, r2raw) * r1n[i] }.toDoubleArray()
    val r2n = normalized(r2o)
    val r3 = cross(r1n, r2n)
    // Camera centre in plane coordinates: C = -R^T t, so its height is -(r3 . t).
    val centreZ = -dot(r3, t)
    val height = abs(centreZ)
    // Viewing direction in plane coordinates is R^T (0,0,1); its "up" component is r3.z (sign by side).
    val upSign = if (centreZ >= 0) 1.0 else -1.0
    val down = (-upSign * r3[2]).coerceIn(-1.0, 1.0)
    val tilt = Math.toDegrees(asin(down))

    return PlanePose(height, tilt, orthogonality)
}

/** Plane-to-image homography (row-major 3x3, h33 = 1) from four point pairs. */
private fun homography(plane: List<DoubleArray>, image: List<DoubleArray>): DoubleArray? {
    val a = Array(8) { DoubleArray(9) }
    for (i in 0 until 4) {
        val (x, y) = plane[i][0] to plane[i][1]
        val (u, v) = image[i][0] to image[i][1]
        a[2 * i] = doubleArrayOf(x, y, 1.0, 0.0, 0.0, 0.0, -u * x, -u * y, u)
        a[2 * i + 1] = doubleArrayOf(0.0, 0.0, 0.0, x, y, 1.0, -v * x, -v * y, v)
    }
    val solution = solveLinear(a) ?: return null
    return solution + 1.0
}

/** Gaussian elimination with partial pivoting on an n x (n+1) augmented matrix. */
private fun solveLinear(matrix: Array<DoubleArray>): DoubleArray? {
    val n = matrix.size
    val m = Array(n) { matrix[it].copyOf() }
    for (col in 0 until n) {
        val pivot = (col until n).maxByOrNull { abs(m[it][col]) } ?: return null
        if (abs(m[pivot][col]) < 1e-12) return null
        val tmp = m[col]; m[col] = m[pivot]; m[pivot] = tmp
        for (row in 0 until n) {
            if (row == col) continue
            val factor = m[row][col] / m[col][col]
            if (factor == 0.0) continue
            for (k in col..n) m[row][k] -= factor * m[col][k]
        }
    }
    return DoubleArray(n) { m[it][n] / m[it][it] }
}

private fun dot(a: DoubleArray, b: DoubleArray) = a[0] * b[0] + a[1] * b[1] + a[2] * b[2]
private fun norm(a: DoubleArray) = sqrt(dot(a, a))
private fun normalized(a: DoubleArray): DoubleArray = norm(a).let { n -> doubleArrayOf(a[0] / n, a[1] / n, a[2] / n) }
private fun cross(a: DoubleArray, b: DoubleArray) = doubleArrayOf(
    a[1] * b[2] - a[2] * b[1],
    a[2] * b[0] - a[0] * b[2],
    a[0] * b[1] - a[1] * b[0],
)

// ---- Saving the reference with the video ----

private const val ReferencePrefix = "paper"
private const val Sep = "|"

internal data class PaperReferenceRecord(
    val sizeName: String,
    val shortSideMeters: Double,
    val longSideMeters: Double,
    val frameTimeMillis: Long,
    val heightMeters: String,
    val tiltDegrees: String,
    val previousHeightMeters: String,
    val previousTiltDegrees: String,
    val previousTiltSource: String,
    val tiltFromSensor: Boolean,
    val shapeMismatchPercent: Double,
    val corners: List<ImagePoint>,
    val frameWidth: Int,
    val frameHeight: Int,
)

private fun Double.fmt(decimals: Int) = String.format(Locale.US, "%.${decimals}f", this)
private fun String.clean() = replace(Sep, "").replace(";", "").replace(",", "")

/** Applies the measured height and tilt to this video's setup and keeps the previous values for undo. */
internal fun RowMetadata.withPaperReference(
    result: GroundReferenceResult,
    size: ReferenceSize,
    frameTimeMillis: Long,
    corners: List<ImagePoint>,
    frameWidth: Int,
    frameHeight: Int,
): RowMetadata {
    val base = paperReference()?.let {
        copy(cameraHeightMeters = it.previousHeightMeters, tiltDegrees = it.previousTiltDegrees, tiltSource = it.previousTiltSource)
    } ?: this
    val height = result.heightMeters.fmt(3)
    val tilt = result.tiltDegrees.fmt(1)
    val record = listOf(
        ReferencePrefix,
        size.name.clean(),
        size.shortSideMeters.toString(),
        size.longSideMeters.toString(),
        frameTimeMillis.toString(),
        height,
        tilt,
        base.cameraHeightMeters.clean(),
        base.tiltDegrees.clean(),
        base.tiltSource.replace(Sep, "/").replace(";", ""),
        if (result.tiltFromSensor) "sensor" else "paper",
        result.shapeMismatchPercent.fmt(1),
        corners.joinToString(";") { "${it.x.fmt(1)},${it.y.fmt(1)}" },
        "${frameWidth}x$frameHeight",
    ).joinToString(Sep)
    return base.copy(cameraHeightMeters = height, tiltDegrees = tilt, referenceCalibration = record)
}

/** The stored paper reference, whether or not the setup has been edited since. */
internal fun RowMetadata.paperReference(): PaperReferenceRecord? {
    val parts = referenceCalibration.split(Sep)
    if (parts.size != 14 || parts[0] != ReferencePrefix) return null
    val (w, h) = parts[13].split("x").mapNotNull { it.toIntOrNull() }.takeIf { it.size == 2 }?.let { it[0] to it[1] } ?: return null
    val corners = parts[12].split(";").mapNotNull { pair ->
        val xy = pair.split(",").mapNotNull { it.toDoubleOrNull() }
        if (xy.size == 2) ImagePoint(xy[0], xy[1]) else null
    }
    return PaperReferenceRecord(
        sizeName = parts[1],
        shortSideMeters = parts[2].toDoubleOrNull() ?: return null,
        longSideMeters = parts[3].toDoubleOrNull() ?: return null,
        frameTimeMillis = parts[4].toLongOrNull() ?: return null,
        heightMeters = parts[5],
        tiltDegrees = parts[6],
        previousHeightMeters = parts[7],
        previousTiltDegrees = parts[8],
        previousTiltSource = parts[9].replace("/", "|"),
        tiltFromSensor = parts[10] == "sensor",
        shapeMismatchPercent = parts[11].toDoubleOrNull() ?: 0.0,
        corners = corners,
        frameWidth = w,
        frameHeight = h,
    )
}

/** True while the video's height and tilt are still the values measured from the paper. */
internal fun RowMetadata.usesPaperReference(): Boolean = paperReference()?.let {
    it.heightMeters == cameraHeightMeters.trim() && it.tiltDegrees == tiltDegrees.trim()
} ?: false

/** Restores the height and tilt from before the paper reference. */
internal fun RowMetadata.withoutPaperReference(): RowMetadata {
    val record = paperReference() ?: return copy(referenceCalibration = "")
    return copy(
        cameraHeightMeters = record.previousHeightMeters,
        tiltDegrees = record.previousTiltDegrees,
        tiltSource = record.previousTiltSource,
        referenceCalibration = "",
    )
}
