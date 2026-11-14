package com.paperweed.weedscanner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CameraLensSelectionTest {
    @Test
    fun autoCheckPrefersStandardRearLensOverUltraWide() {
        val ultraWide = profile("Rear ultra-wide", 110f)
        val standard = profile("Rear wide 1x", 75f)

        assertEquals(standard, selectStandardRearLens(listOf(ultraWide, standard)))
    }

    @Test
    fun autoCheckDoesNotTreatUltraWideAsOneX() {
        assertNull(selectStandardRearLens(listOf(profile("Rear ultra-wide", 110f))))
    }

    private fun profile(label: String, horizontalFov: Float) = LensProfile(
        label = label,
        cameraId = "0",
        focalLengthMm = 5f,
        horizontalFovDeg = horizontalFov,
        verticalFovDeg = 60f,
    )
}
