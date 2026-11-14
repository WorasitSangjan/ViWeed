package com.paperweed.weedscanner.ml

import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import com.paperweed.inference.MaskModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Loads an UNTRAINED test outline model (pipeline check only, not for the app) exported by
 * tools/train_weed_segmentation.py, and runs it the way the app does.
 */
class MaskModelDeviceTest {
    @Test fun exportedModelLoadsAndRunsOnThePhone() {
        val assets = InstrumentationRegistry.getInstrumentation().context.assets
        val model = assets.open("segmentation/untrained_test_model.tflite").use { MaskModel.open(it) }
        model.use {
            assertEquals(256, it.size())
            val input = FloatArray(256 * 256 * 3) { i -> (i % 255) / 255f }
            it.run(input) // warm-up
            val started = System.nanoTime()
            val out = it.run(input)
            val ms = (System.nanoTime() - started) / 1e6
            Log.i("MaskModelDeviceTest", "one 256x256 crop: ${"%.1f".format(ms)} ms")
            assertEquals(256 * 256, out.size)
            assertTrue(out.all { v -> v.isFinite() && v in 0f..1f })
        }
    }

    @Test fun appHasNoBundledOutlineModelYet() {
        // Until a trained model is reviewed and bundled, area keeps the green-colour rule.
        assertNull(MaskModel.openIfBundled(InstrumentationRegistry.getInstrumentation().targetContext))
    }
}
