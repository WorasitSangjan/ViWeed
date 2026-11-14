package com.paperweed.weedscanner.ml

import org.junit.Assert.assertEquals
import org.junit.Test

class WeedModelPostprocessingTest {
    @Test
    fun nestedBoxesForOneWeedAreReducedToOneDetection() {
        val detections = listOf(
            detection(confidence = 0.90f, width = 400f, height = 300f),
            detection(confidence = 0.70f, width = 100f, height = 80f),
        )

        val result = detections.nonMaxSuppression()

        assertEquals(1, result.size)
        assertEquals(0.90f, result.single().confidence)
    }

    @Test
    fun overlappingClassPredictionsForOneWeedAreReducedToOneDetection() {
        val detections = listOf(
            detection(classIndex = 0, confidence = 0.80f),
            detection(classIndex = 1, confidence = 0.70f),
        )

        val result = detections.nonMaxSuppression()

        assertEquals(1, result.size)
        assertEquals(0, result.single().classIndex)
    }

    @Test
    fun nearbySeparateWeedsRemainSeparateDetections() {
        val detections = listOf(
            detection(centerX = 400f, confidence = 0.80f),
            detection(centerX = 560f, confidence = 0.70f),
        )

        val result = detections.nonMaxSuppression()

        assertEquals(2, result.size)
    }

    private fun detection(
        classIndex: Int = 0,
        confidence: Float,
        centerX: Float = 500f,
        centerY: Float = 500f,
        width: Float = 120f,
        height: Float = 120f,
    ) = ModelDetection(
        classIndex = classIndex,
        confidence = confidence,
        centerX = centerX,
        centerY = centerY,
        width = width,
        height = height,
    )
}
