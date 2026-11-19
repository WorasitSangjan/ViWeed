package com.paperweed.weedscanner.ml

import android.media.MediaMetadataRetriever
import androidx.test.platform.app.InstrumentationRegistry
import com.paperweed.weedscanner.testOutput
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt
import org.json.JSONObject
import org.junit.Test

class DecoderColorProbeTest {
    @Test fun comparePlatformConversionRounding() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val source = InstrumentationRegistry.getArguments().getString("sourceVideoPath")!!
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(source)
            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            val expected = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST)!!
            try {
                TrackingFrameReader(source, rotation).use { reader ->
                    reader.readAt(0L) { image, _ ->
                        val converters = linkedMapOf<String, (Int, Int, Int) -> Int>()
                        for (matrix in YuvMatrix.entries) for (full in listOf(false, true)) {
                            val kr = if (matrix == YuvMatrix.Bt709) 0.2126 else 0.299
                            val kb = if (matrix == YuvMatrix.Bt709) 0.0722 else 0.114
                            val c = if (full) 1.0 else 255.0 / 224
                            val values = listOf(if (full) 1.0 else 255.0 / 219,
                                2 * (1 - kr) * c, 2 * kb * (1 - kb) / (1 - kr - kb) * c,
                                2 * kr * (1 - kr) / (1 - kr - kb) * c, 2 * (1 - kb) * c)
                            for (bits in listOf(0, 6, 8, 10, 14, 16)) for (rounded in listOf(false, true)) {
                                val scale = 1 shl bits
                                val coefficients = values.map {
                                    if (bits == 0) it else (if (rounded) (it * scale).roundToInt() else (it * scale).toInt()).toDouble() / scale
                                }
                                converters["${matrix}_${full}_${bits}_$rounded"] = { y, u, v ->
                                    val yy = (y - if (full) 0 else 16) * coefficients[0]
                                    fun byte(value: Double) = (value + 0.5).toInt().coerceIn(0, 255)
                                    (0xff shl 24) or (byte(yy + (v - 128) * coefficients[1]) shl 16) or
                                        (byte(yy - (u - 128) * coefficients[2] - (v - 128) * coefficients[3]) shl 8) or
                                        byte(yy + (u - 128) * coefficients[4])
                                }
                            }
                            val ub = if (matrix == YuvMatrix.Bt709) (if (full) 119 else 135) else (if (full) 113 else 129)
                            val vr = if (matrix == YuvMatrix.Bt709) (if (full) 101 else 115) else (if (full) 90 else 102)
                            val ug = if (matrix == YuvMatrix.Bt709) (if (full) 12 else 14) else (if (full) 22 else 25)
                            val vg = if (matrix == YuvMatrix.Bt709) (if (full) 30 else 34) else (if (full) 46 else 52)
                            converters["${matrix}_${full}_libyuv"] = { y, u, v ->
                                val yy = ((y * 257 * if (full) 16320 else 18997) shr 16) + if (full) 32 else -1160
                                val red = ((yy + (v - 128) * vr) shr 6).coerceIn(0, 255)
                                val green = ((yy - (u - 128) * ug - (v - 128) * vg) shr 6).coerceIn(0, 255)
                                val blue = ((yy + (u - 128) * ub) shr 6).coerceIn(0, 255)
                                (0xff shl 24) or (red shl 16) or (green shl 8) or blue
                            }
                        }
                        val errors = converters.mapValues { 0L }.toMutableMap()
                        val planes = image.planes.map { YuvPlane(it.buffer.duplicate(), it.rowStride, it.pixelStride) }
                        var count = 0
                        val crop = image.cropRect
                        for (y in crop.top until crop.bottom step 13) for (x in crop.left until crop.right step 17) {
                            val px = x - crop.left
                            val py = y - crop.top
                            val (rx, ry) = when ((rotation % 360 + 360) % 360) {
                                90 -> crop.height() - 1 - py to px
                                180 -> crop.width() - 1 - px to crop.height() - 1 - py
                                270 -> py to crop.width() - 1 - px
                                else -> px to py
                            }
                            val original = expected.getPixel(rx, ry)
                            val yy = planes[0].sample(x, y)
                            val u = planes[1].sample(x / 2, y / 2)
                            val v = planes[2].sample(x / 2, y / 2)
                            converters.forEach { (name, convert) ->
                                val actual = convert(yy, u, v)
                                errors[name] = errors.getValue(name) + (0..2).sumOf {
                                    abs((actual ushr (it * 8) and 255) - (original ushr (it * 8) and 255)).toLong()
                                }
                            }
                            count++
                        }
                        testOutput("decoder_color_probe.json").writeText(JSONObject(errors.toList().sortedBy { it.second }.take(12).associate { it.first to it.second / (count * 3.0) }).toString(2))
                    }
                }
            } finally { expected.recycle() }
        } finally { retriever.release() }
    }
}
