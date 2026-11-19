package com.paperweed.weedscanner.ml

import android.graphics.Bitmap
import android.util.Log
import com.paperweed.weedscanner.RowMetadata
import com.paperweed.weedscanner.measure.*
import org.junit.Assert.assertEquals
import org.junit.Test

class VegetationAreaTest {
    @Test
    fun fullyVisibleWeedProducesSelectedArea() {
        val bitmap = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(0xff398339.toInt())
        val box = ModelDetection(0, 0.9f, 200f, 200f, 120f, 120f)
        try {
            val estimator = WeedSizeEstimator(RowMetadata(cameraHeightMeters = "1", tiltDegrees = "90",
                horizontalFovDegrees = "90", verticalFovDegrees = "90", fovSource = "Manual input"))
            val sample = bitmap.greenVegetationSamples(box)
            val counts = WeedTrackCounter().update(listOf(box), 1, 400, 400,
                estimateSize = { detection, classIndex -> estimator.estimate(detection, 400, 400, classIndex, sample) })
            assertEquals(1, counts.weedCount)
            assertEquals(0.36, counts.areaM2!!, 1e-6)
            assertEquals(emptySet<com.paperweed.weedscanner.measure.AreaUnavailableCause>(), counts.areaUnavailableCauses)
        } finally { bitmap.recycle() }
    }

    @Test
    fun fullResolutionOverlapsConvertToOneGroundArea() {
        val bitmap = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(0xff398339.toInt())
        val boxes = listOf(
            ModelDetection(0, 0.9f, 360f, 960f, 720f, 1920f),
            ModelDetection(1, 0.8f, 720f, 960f, 720f, 1920f),
        )
        try {
            val started = System.nanoTime()
            val masks = bitmap.greenVegetationSamples(boxes)
            val elapsedMs = (System.nanoTime() - started) / 1_000_000.0
            assertEquals(1080 * 1920, masks.sumOf { sample -> sample.rows.sumOf { it.greenCount } })
            val estimator = WeedSizeEstimator(RowMetadata(
                cameraHeightMeters = "1", tiltDegrees = "90",
                horizontalFovDegrees = "90", verticalFovDegrees = "90",
                fovSource = "Manual input",
            ))
            val area = boxes.indices.sumOf { estimator.estimate(boxes[it], 1080, 1920,
                boxes[it].classIndex, masks[it]).areaM2!! }
            assertEquals(2.25, area, 0.000001)
            Log.i("WeedAreaTest", "Full-resolution overlapping masks: ${elapsedMs}ms; combined ${area}m2")
        } finally { bitmap.recycle() }
    }
}
