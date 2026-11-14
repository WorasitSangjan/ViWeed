package com.paperweed.weedscanner.ml

import java.nio.ByteBuffer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class YuvColorTransformTest {
    @Test fun limitedRangeBlackAndWhite() {
        for (matrix in YuvMatrix.entries) {
            val transform = YuvColorTransform(matrix, false)
            assertEquals(0xff000000.toInt(), transform.argb(16, 128, 128))
            assertEquals(0xffffffff.toInt(), transform.argb(235, 128, 128))
        }
    }

    @Test fun fullRangeBlackAndWhite() {
        val transform = YuvColorTransform(YuvMatrix.Bt709, true)
        assertEquals(0xff000000.toInt(), transform.argb(0, 128, 128))
        assertEquals(0xffffffff.toInt(), transform.argb(255, 128, 128))
    }

    @Test fun matchesLibyuvLumaAndChromaRounding() {
        assertEquals(0xff14ffc8.toInt(), YuvColorTransform(YuvMatrix.Bt601, true).argb(200, 128, 0))
    }

    @Test fun publishedColourMatricesAreNotInterchanged() {
        val red601 = YuvColorTransform(YuvMatrix.Bt601, false).argb(81, 90, 240)
        val red709 = YuvColorTransform(YuvMatrix.Bt709, false).argb(63, 102, 240)
        for (red in listOf(red601, red709)) {
            assertTrue((red ushr 16 and 255) >= 253)
            assertTrue((red ushr 8 and 255) <= 2)
            assertTrue((red and 255) <= 2)
        }
    }

    @Test fun planePositionsPaddingPixelStridesAndOddCropAreRespected() {
        val y = ByteBuffer.wrap(byteArrayOf(99, 16, 16, 16, 99, 16, 235.toByte(), 16, 99, 16, 16, 16, 99))
            .apply { position(1) }
        val u = ByteBuffer.wrap(byteArrayOf(99, 128.toByte(), 99, 128.toByte(), 99, 128.toByte(), 99, 128.toByte()))
            .apply { position(1) }
        val v = u.duplicate()
        val planes = listOf(YuvPlane(y, 4, 1), YuvPlane(u, 4, 2), YuvPlane(v, 4, 2))
        val pixels = yuv420Pixels(planes, 1, 1, 2, 2, YuvColorTransform(YuvMatrix.Bt601, false))
        assertArrayEquals(intArrayOf(0xffffffff.toInt(), 0xff000000.toInt(), 0xff000000.toInt(), 0xff000000.toInt()), pixels)
        assertEquals(1, y.position())
        assertEquals(1, u.position())
    }
}
