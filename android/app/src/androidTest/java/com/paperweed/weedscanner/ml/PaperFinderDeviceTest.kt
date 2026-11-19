package com.paperweed.weedscanner.ml

import android.graphics.BitmapFactory
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import com.paperweed.weedscanner.measure.*
import com.paperweed.weedscanner.measure.ImagePoint
import com.paperweed.weedscanner.measure.LetterPaper
import com.paperweed.weedscanner.measure.solveGroundReference
import com.paperweed.weedscanner.reference.*
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Real vineyard frames (1080 x 1920) with a Letter sheet drawn in at a known camera height and
 * tilt (FOV 60.47 x 47.22 deg). Checks the on-phone finder against the known corners.
 */
class PaperFinderDeviceTest {
    private val assets = InstrumentationRegistry.getInstrumentation().context.assets

    private data class Case(val file: String, val corners: List<ImagePoint>, val height: Double, val tilt: Double)

    private val cases = listOf(
        Case("paper_finder/paper_0.jpg", listOf(ImagePoint(492.5, 1217.0), ImagePoint(890.0, 1072.9), ImagePoint(689.0, 618.1), ImagePoint(322.2, 737.8)), 0.82, 72.0),
        Case("paper_finder/paper_1.jpg", listOf(ImagePoint(864.8, 1155.0), ImagePoint(979.5, 764.2), ImagePoint(454.9, 607.2), ImagePoint(287.9, 960.1)), 0.70, 65.0),
        Case("paper_finder/paper_2.jpg", listOf(ImagePoint(904.1, 879.6), ImagePoint(677.1, 627.0), ImagePoint(336.2, 901.9), ImagePoint(560.5, 1170.4)), 1.00, 80.0),
    )

    @Test
    fun findsPaperCornersAndTheCameraHeight() {
        for (case in cases) {
            val bitmap = assets.open(case.file).use { BitmapFactory.decodeStream(it) }
            val started = System.nanoTime()
            val found = PaperFinder.find(bitmap)
            val ms = (System.nanoTime() - started) / 1e6
            assertNotNull("${case.file}: paper not found", found)
            val worst = case.corners.maxOf { t -> found!!.minOf { hypot(it.x - t.x, it.y - t.y) } }
            val fit = solveGroundReference(found!!, bitmap.width, bitmap.height, 60.47, 47.22, LetterPaper, case.tilt)
            Log.i("PaperFinderDeviceTest", "${case.file}: worst corner ${"%.2f".format(worst)} px, " +
                "height ${fit?.heightMeters} (true ${case.height}), ${"%.1f".format(ms)} ms")
            assertTrue("${case.file}: worst corner $worst px", worst < 4.0)
            assertNotNull(fit)
            assertEquals("${case.file}: height", case.height, fit!!.heightMeters, case.height * 0.03)
        }
    }

    @Test
    fun findsNothingInAFrameWithoutPaper() {
        val bitmap = assets.open("paper_finder/paper_0.jpg").use { BitmapFactory.decodeStream(it) }
        // Cover the drawn sheet with a neighbouring patch of ground.
        val clean = bitmap.copy(bitmap.config!!, true)
        val canvas = android.graphics.Canvas(clean)
        val patch = android.graphics.Bitmap.createBitmap(bitmap, 0, 1300, 1080, 620)
        canvas.drawBitmap(patch, 0f, 600f, null)
        assertNull(PaperFinder.find(clean))
    }
}
