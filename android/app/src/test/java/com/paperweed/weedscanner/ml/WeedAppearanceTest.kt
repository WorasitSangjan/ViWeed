package com.paperweed.weedscanner.ml

import org.junit.Assert.assertTrue
import org.junit.Test

class WeedAppearanceTest {
    @Test
    fun similarVegetationPatternsHaveHighSimilarity() {
        val first = appearance(0.8f, 0.2f, 0.7f, 0.1f)
        val second = appearance(0.75f, 0.25f, 0.65f, 0.15f)

        assertTrue(first.similarity(second) > 0.90f)
    }

    @Test
    fun differentVegetationPatternsHaveLowerSimilarity() {
        val first = appearance(1f, 1f, 0f, 0f)
        val second = appearance(0f, 0f, 1f, 1f)

        assertTrue(first.similarity(second) < 0.60f)
    }

    private fun appearance(vararg greenCells: Float) = WeedAppearance(
        greenGrid = greenCells,
        normalizedRgb = floatArrayOf(0.25f, 0.50f, 0.25f),
    )
}
