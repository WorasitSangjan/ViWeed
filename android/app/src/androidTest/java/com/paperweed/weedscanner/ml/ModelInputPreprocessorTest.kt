package com.paperweed.weedscanner.ml

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.os.PowerManager
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ModelInputPreprocessorTest {
    @Test(timeout = 180_000)
    fun identicalBytesAcrossLayoutsAndChangingSourceSizes() {
        for (shape in listOf(intArrayOf(1, 3, 960, 960), intArrayOf(1, 960, 960, 3))) {
            val processor = ModelInputPreprocessor(shape)
            var firstBuffer: java.nio.ByteBuffer? = null
            try {
                for ((width, height) in listOf(1080 to 1920, 1920 to 1080, 641 to 481, 7 to 5, 960 to 960)) {
                    val source = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    try {
                        val pixels = IntArray(width * height) { i ->
                            val alpha = if (i % 7 == 0) 127 else 255
                            (alpha shl 24) or ((i * 37 and 255) shl 16) or ((i * 19 and 255) shl 8) or (i * 11 and 255)
                        }
                        source.setPixels(pixels, 0, width, 0, 0, width, height)
                        val expected = source.toModelInput(shape)
                        val actual = processor.prepare(source)
                        assertIdenticalInput(expected, actual)
                        if (firstBuffer == null) firstBuffer = actual.buffer else assertSame(firstBuffer, actual.buffer)
                        assertFalse("Source bitmap must not be recycled", source.isRecycled)
                    } finally { source.recycle() }
                }
            } finally { processor.close() }
            processor.close()
            val source = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
            try { assertTrue(runCatching { processor.prepare(source) }.exceptionOrNull() is IllegalStateException) }
            finally { source.recycle() }
        }
    }

    @Test(timeout = 180_000)
    fun benchmarkIdenticalRealFrames() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val source = checkNotNull(InstrumentationRegistry.getArguments().getString("sourceVideoPath"))
        val power = context.getSystemService(PowerManager::class.java)
        val report = JSONObject().put("thermalBefore", power.currentThermalStatus)
        val retriever = MediaMetadataRetriever()
        val frames = mutableListOf<Bitmap>()
        try {
            retriever.setDataSource(source)
            for (time in listOf(972_000L, 9_728_000L, 24_322_000L, 48_644_000L, 72_966_000L)) {
                frames += checkNotNull(retriever.getFrameAtTime(time, MediaMetadataRetriever.OPTION_CLOSEST))
            }
            val shape = intArrayOf(1, 3, 960, 960)
            ModelInputPreprocessor(shape).use { processor ->
                repeat(2) { frames.first().toModelInput(shape); processor.prepare(frames.first()) }
                val originalTimes = mutableListOf<Double>()
                val pooledTimes = mutableListOf<Double>()
                repeat(4) { round ->
                    for (frame in frames) {
                        lateinit var original: ModelInput
                        lateinit var pooled: ModelInput
                        fun prepareOriginal() {
                            val tick = System.nanoTime()
                            original = frame.toModelInput(shape)
                            originalTimes += (System.nanoTime() - tick) / 1_000_000.0
                        }
                        fun preparePooled() {
                            val tick = System.nanoTime()
                            pooled = processor.prepare(frame)
                            pooledTimes += (System.nanoTime() - tick) / 1_000_000.0
                        }
                        if (round % 2 == 0) { prepareOriginal(); preparePooled() }
                        else { preparePooled(); prepareOriginal() }
                        assertIdenticalInput(original, pooled)
                    }
                }
                report.put("originalMs", JSONArray(originalTimes)).put("pooledMs", JSONArray(pooledTimes))
                    .put("originalMeanMs", originalTimes.average()).put("pooledMeanMs", pooledTimes.average())
                    .put("exactByteComparisons", originalTimes.size)
                    .put("thermalAfter", power.currentThermalStatus)
                File(context.filesDir, "preprocessor_benchmark.json").writeText(report.toString(2))
            }
        } finally {
            frames.forEach { it.recycle() }
            retriever.release()
        }
    }
}

private fun assertIdenticalInput(expected: ModelInput, actual: ModelInput) {
    assertEquals(expected.sourceWidth, actual.sourceWidth)
    assertEquals(expected.sourceHeight, actual.sourceHeight)
    assertEquals(expected.scale, actual.scale, 0f)
    assertEquals(expected.padX, actual.padX, 0f)
    assertEquals(expected.padY, actual.padY, 0f)
    assertEquals("Normalized tensor bytes changed", expected.buffer, actual.buffer)
}
