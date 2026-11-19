package com.paperweed.weedscanner

import com.paperweed.weedscanner.measure.*
import com.paperweed.weedscanner.ml.frameFovDegrees
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GroundReferenceTest {
    private val width = 1080
    private val height = 1920
    private val hFov = 60.47
    private val vFov = 47.22

    /** Projects ground points (metres, Z = 0) with the same pinhole model the area estimate uses. */
    private fun project(
        points: List<Pair<Double, Double>>,
        cameraHeight: Double,
        tiltDegrees: Double,
        yawDegrees: Double = 0.0,
    ): List<ImagePoint> {
        val (fh, fv) = frameFovDegrees(hFov, vFov, width, height)
        val fx = width / 2.0 / tan(Math.toRadians(fh / 2.0))
        val fy = height / 2.0 / tan(Math.toRadians(fv / 2.0))
        val t = Math.toRadians(tiltDegrees)
        val y = Math.toRadians(yawDegrees)
        val forward = doubleArrayOf(cos(t) * sin(y), cos(t) * cos(y), -sin(t))
        val right = doubleArrayOf(cos(y), -sin(y), 0.0)
        val down = doubleArrayOf(
            forward[1] * right[2] - forward[2] * right[1],
            forward[2] * right[0] - forward[0] * right[2],
            forward[0] * right[1] - forward[1] * right[0],
        )
        return points.map { (gx, gy) ->
            val v = doubleArrayOf(gx, gy, -cameraHeight)
            val xc = v[0] * right[0] + v[1] * right[1] + v[2] * right[2]
            val yc = v[0] * down[0] + v[1] * down[1] + v[2] * down[2]
            val zc = v[0] * forward[0] + v[1] * forward[1] + v[2] * forward[2]
            ImagePoint(fx * xc / zc + width / 2.0, fy * yc / zc + height / 2.0)
        }
    }

    /** Corners of a rectangle centred at (cx, cy) on the ground, rotated by angle. */
    private fun paper(cx: Double, cy: Double, angleDegrees: Double, size: ReferenceSize = LetterPaper): List<Pair<Double, Double>> {
        val a = Math.toRadians(angleDegrees)
        val hw = size.shortSideMeters / 2
        val hl = size.longSideMeters / 2
        return listOf(-hw to -hl, hw to -hl, hw to hl, -hw to hl).map { (x, y) ->
            (cx + x * cos(a) - y * sin(a)) to (cy + x * sin(a) + y * cos(a))
        }
    }

    private fun solve(corners: List<ImagePoint>, size: ReferenceSize = LetterPaper, sensorTilt: Double? = null) =
        solveGroundReference(corners, width, height, hFov, vFov, size, sensorTilt)

    @Test
    fun recoversHeightAndTiltForSeveralMounts() {
        for ((h, tilt) in listOf(0.82 to 72.0, 0.6 to 55.0, 1.2 to 85.0, 0.75 to 40.0)) {
            val forwardDistance = h / tan(Math.toRadians(tilt))
            val corners = project(paper(0.05, forwardDistance, 20.0), h, tilt)
            val result = assertNotNullResult(solve(corners))
            assertEquals("height for $h/$tilt", h, result.heightMeters, 1e-6)
            assertEquals("tilt for $h/$tilt", tilt, result.tiltDegrees, 1e-4)
            assertTrue(result.shapeMismatchPercent < 1e-3)
            // With the sensor tilt supplied, the paper sets the height and keeps its own tilt for comparison.
            val withSensor = assertNotNullResult(solve(corners, sensorTilt = tilt))
            assertTrue(withSensor.tiltFromSensor)
            assertEquals(h, withSensor.heightMeters, 1e-6)
            assertEquals(tilt, withSensor.paperTiltDegrees!!, 1e-4)
        }
    }

    @Test
    fun straightDownCameraWorks() {
        val corners = project(paper(0.0, 0.01, 0.0), 0.9, 89.9)
        val result = assertNotNullResult(solve(corners))
        assertEquals(0.9, result.heightMeters, 1e-5)
        assertEquals(89.9, result.tiltDegrees, 1e-2)
    }

    @Test
    fun tapOrderDoesNotMatter() {
        val corners = project(paper(-0.1, 0.4, 35.0), 0.82, 70.0, yawDegrees = 8.0)
        val shuffled = listOf(corners[2], corners[0], corners[3], corners[1])
        val result = assertNotNullResult(solve(shuffled))
        assertEquals(0.82, result.heightMeters, 1e-6)
        assertEquals(70.0, result.tiltDegrees, 1e-4)
    }

    @Test
    fun paperTurnedEitherWayIsRecognised() {
        for (angle in listOf(0.0, 45.0, 90.0, 135.0)) {
            val corners = project(paper(0.0, 0.3, angle), 0.82, 72.0)
            val result = assertNotNullResult(solve(corners))
            assertEquals("angle $angle", 0.82, result.heightMeters, 1e-6)
        }
    }

    @Test
    fun a4SizeIsUsed() {
        val corners = project(paper(0.0, 0.3, 10.0, A4Paper), 0.82, 72.0)
        assertEquals(0.82, assertNotNullResult(solve(corners, A4Paper)).heightMeters, 1e-6)
    }

    @Test
    fun twoPixelTapErrorsStayWithinAFewPercent() {
        val h = 0.82
        val tilt = 72.0
        val corners = project(paper(0.0, h / tan(Math.toRadians(tilt)), 15.0), h, tilt)
        val offsets = listOf(2.0 to -2.0, -2.0 to 2.0, 2.0 to 2.0, -2.0 to -2.0)
        val noisy = corners.zip(offsets).map { (p, o) -> ImagePoint(p.x + o.first, p.y + o.second) }
        // Paper alone: height stays close; tilt from a small sheet is only rough.
        val paperOnly = assertNotNullResult(solve(noisy))
        assertEquals(h, paperOnly.heightMeters, h * 0.05)
        assertEquals(tilt, paperOnly.tiltDegrees, 4.0)
        // With the sensor tilt, the height is tighter.
        val withSensor = assertNotNullResult(solve(noisy, sensorTilt = tilt))
        assertEquals(h, withSensor.heightMeters, h * 0.02)
        assertEquals(tilt, withSensor.tiltDegrees, 1e-9)
    }

    @Test
    fun sensorTiltErrorOfOneDegreeMovesHeightLittle() {
        val corners = project(paper(0.0, 0.27, 15.0), 0.82, 72.0)
        val result = assertNotNullResult(solve(corners, sensorTilt = 73.0))
        assertEquals(0.82, result.heightMeters, 0.82 * 0.02)
    }

    @Test
    fun rejectsUnusableTaps() {
        val corners = project(paper(0.0, 0.3, 0.0), 0.82, 72.0)
        assertNull(solve(corners.take(3)))
        // Three points on one line.
        assertNull(solve(listOf(ImagePoint(100.0, 100.0), ImagePoint(200.0, 100.0), ImagePoint(300.0, 100.0), ImagePoint(200.0, 400.0))))
        // A shape far from any rectangle seen by this camera.
        assertNull(solve(listOf(ImagePoint(500.0, 900.0), ImagePoint(560.0, 900.0), ImagePoint(1000.0, 1700.0), ImagePoint(100.0, 1700.0))))
    }

    @Test
    fun savedReferenceRestoresPreviousSetup() {
        val before = RowMetadata(cameraHeightMeters = "0.82", tiltDegrees = "72.0", tiltSource = "sensor|72.0|70.0|74.0|500|gravity|58")
        val corners = project(paper(0.0, 0.3, 0.0), 0.79, 69.0)
        val result = assertNotNullResult(solve(corners))
        val after = before.withPaperReference(result, LetterPaper, 1500L, corners, width, height)
        assertEquals("0.790", after.cameraHeightMeters)
        assertEquals("69.0", after.tiltDegrees)
        assertTrue(after.usesPaperReference())
        val record = assertNotNullResult(after.paperReference())
        assertEquals(4, record.corners.size)
        assertEquals(1500L, record.frameTimeMillis)
        val restored = after.withoutPaperReference()
        assertEquals("0.82", restored.cameraHeightMeters)
        assertEquals("72.0", restored.tiltDegrees)
        assertEquals(before.tiltSource, restored.tiltSource)
        // Measuring again replaces the reference but keeps the original values for undo.
        val again = after.withPaperReference(result, A4Paper, 2000L, corners, width, height)
        assertEquals("0.82", again.paperReference()?.previousHeightMeters)
        // Editing the height afterwards means the setup no longer uses the paper values.
        assertTrue(!after.copy(cameraHeightMeters = "0.9").usesPaperReference())
    }

    private fun <T> assertNotNullResult(value: T?): T {
        assertNotNull(value)
        return value!!
    }
}
