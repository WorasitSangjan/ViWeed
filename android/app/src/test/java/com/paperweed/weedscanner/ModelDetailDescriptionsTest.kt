package com.paperweed.weedscanner

import com.paperweed.weedscanner.ui.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class ModelDetailDescriptionsTest {
    @Test fun inputSupportsCpuAndGpuLayoutsWithoutGuessingVideoResolution() {
        assertEquals(describeModelInput("[1, 960, 960, 3]"), describeModelInput("[1, 3, 960, 960]"))
        assertTrue(describeModelInput("[1, 3, 640, 960]").startsWith("960 x 640 pixels"))
    }

    @Test fun outputExplainsCandidatesNotActualWeedCounts() {
        assertTrue(describeModelOutput("[1, 18900, 6]").contains("18,900 possible boxes"))
        assertTrue(describeModelOutput("[1, 300, 6]").contains("Up to 300"))
        assertTrue(describeModelOutput("[1, 300, 6]").contains("not a weed count"))
    }

    @Test fun missingAndUnknownHistoricalShapesAreNotMislabelled() {
        assertEquals("Not recorded for this analysis.", describeModelInput(""))
        for (shape in listOf("[1, 960, 960, 1]", "[2, 3, 960, 960]", "[1, 3, 0, 960]", "[1, 3, -1, 960]",
            "[1, 3, 999999999999, 960]", "[1, 3, 960, 960,]", "960 x 960")) {
            assertTrue(describeModelInput(shape).contains("format not recognized"))
        }
        assertTrue(describeModelOutput("[1, 8400, 6]").contains("format not recognized"))
    }

    @Test fun measurementDescriptionsRetainCaveatsAndHistoricalMethods() {
        val selected = describeAreaMethod("Estimated green ground-projected area v3: edge-safe selection")
        assertTrue(selected.contains("median"))
        assertTrue(selected.contains("image edges"))
        assertTrue(selected.contains("non-weed"))
        assertTrue(describeAreaMethod("Estimated green ground-projected area v2: exact projection").contains("non-weed"))
        assertTrue(describeVolumeMethod("Estimated area times assumed weed height (not measured)").contains("assumed"))
        assertEquals("old method", describeCountingMethod("old method"))
        assertEquals("old method", describeAreaMethod("old method"))
        assertEquals("old method", describeVolumeMethod("old method"))
    }

    @Test fun averagesAreLocaleStableAndNotUniqueCounts() {
        val original = Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMANY)
            assertEquals("2.5 per checked frame; not unique weeds.", describeAverageDetections(2.5f))
            assertEquals("Not recorded for this analysis.", describeAverageDetections(Float.NaN))
        } finally { Locale.setDefault(original) }
    }
}
