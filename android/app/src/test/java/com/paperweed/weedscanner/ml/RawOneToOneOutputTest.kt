package com.paperweed.weedscanner.ml

import org.junit.Assert.assertEquals
import org.junit.Test

class RawOneToOneOutputTest {
    @Test
    fun readsClassScoresAndCornerCoordinatesWithoutChangingClassOrder() {
        val raw = arrayOf(arrayOf(
            floatArrayOf(10f, 20f, 30f, 40f, 0.9f, 0.02f),
            floatArrayOf(100f, 120f, 130f, 140f, 0.01f, 0.85f),
        ))
        val actual = raw.toDetections(0.1f, rawOneToOne = true)
        assertEquals(listOf(0, 1), actual.map { it.classIndex })
        assertEquals(10f, actual[0].left)
        assertEquals(30f, actual[0].right)
        assertEquals(0.9f, actual[0].confidence)
    }

    @Test
    fun keepsTheOriginal300DetectionLimitAndThreshold() {
        val rows = Array(400) { index ->
            floatArrayOf(index * 10f, 0f, index * 10f + 2f, 2f, 0.9f - index / 1000f, 0.01f)
        }
        val actual = arrayOf(rows).toDetections(0.1f, rawOneToOne = true)
        assertEquals(300, actual.size)
        assertEquals(2990f, actual.last().left)
        assertEquals(0, arrayOf(arrayOf(floatArrayOf(1f, 1f, 2f, 2f, 0.09f, 0.01f)))
            .toDetections(0.1f, rawOneToOne = true).size)
    }

    @Test
    fun usesBothClassScoresBeforeExistingOverlapSuppression() {
        val raw = arrayOf(arrayOf(floatArrayOf(10f, 10f, 30f, 30f, 0.8f, 0.9f)))
        val actual = raw.toDetections(0.1f, rawOneToOne = true)
        assertEquals(1, actual.size)
        assertEquals(1, actual.single().classIndex)
        assertEquals(0.9f, actual.single().confidence)
    }

    @Test
    fun legacyEndToEndRowsAreNotReinterpreted() {
        val rows = Array(300) { FloatArray(6) }
        rows[0] = floatArrayOf(10f, 20f, 30f, 40f, 0.9f, 1f)
        val output = arrayOf(rows)
        assertEquals(1, output.toDetections(0.1f).single().classIndex)
    }
}
