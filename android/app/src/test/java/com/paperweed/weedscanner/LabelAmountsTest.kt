package com.paperweed.weedscanner

import com.paperweed.weedscanner.measure.*
import com.paperweed.weedscanner.reference.*
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private inline fun <reified T> assertIs(value: Any?): T {
    assertTrue("Expected ${T::class.simpleName} but was $value", value is T)
    return value as T
}

class LabelAmountsTest {
    private fun rates(min: Double? = 0.045, max: Double = 0.065, patch: Boolean = true) = LabelRates(
        "3.5 to 5.0 fl oz per acre", "lb ai", min, max, IngredientBasis.Label, null, "limits", "14 days", "12 hours",
        patch, if (patch) null else "The label does not allow spot spraying.", "PDF p 6")

    @Test fun wholeStripScalesWithGroundArea() {
        // One acre is 4046.86 m2, so 1 acre of ground at 0.065 lb ai is 29.48 g.
        val shown = assertIs<IngredientAmount.Shown>(rates().ingredientAmount(TreatedArea.WholeStrip, 4046.8564224, 10.0))
        assertEquals(0.045 * 453.59237, shown.minGrams!!, 1e-6)
        assertEquals(0.065 * 453.59237, shown.maxGrams, 1e-6)
    }

    @Test fun patchesUseWeedAreaAndNotGround() {
        val shown = assertIs<IngredientAmount.Shown>(rates().ingredientAmount(TreatedArea.WeedPatches, 4046.8564224, 404.68564224))
        assertEquals(0.065 * 453.59237 / 10.0, shown.maxGrams, 1e-6)
    }

    @Test fun noPatchAmountWhenLabelDisallowsSpotSpraying() {
        val result = assertIs<IngredientAmount.Unavailable>(rates(patch = false).ingredientAmount(TreatedArea.WeedPatches, 100.0, 5.0))
        assertTrue("spot spraying" in result.reason)
        assertIs<IngredientAmount.Shown>(rates(patch = false).ingredientAmount(TreatedArea.WholeStrip, 100.0, 5.0))
    }

    @Test fun missingOrInconsistentAreasShowReasonsNotNumbers() {
        assertIs<IngredientAmount.Unavailable>(rates().ingredientAmount(TreatedArea.WholeStrip, null, 5.0))
        assertIs<IngredientAmount.Unavailable>(rates().ingredientAmount(TreatedArea.WholeStrip, 0.0, 5.0))
        assertIs<IngredientAmount.Unavailable>(rates().ingredientAmount(TreatedArea.WeedPatches, 100.0, null))
        assertIs<IngredientAmount.Unavailable>(rates().ingredientAmount(TreatedArea.WeedPatches, 100.0, 200.0))
        assertIs<IngredientAmount.Unavailable>(rates().ingredientAmount(TreatedArea.WeedPatches, 100.0, 0.0))
        assertIs<IngredientAmount.Unavailable>(rates().ingredientAmount(TreatedArea.WholeStrip, Double.NaN, 5.0))
    }

    @Test fun formatsOneUnitForBothEnds() {
        assertEquals("1.3 to 1.8 g", IngredientAmount.Shown(1.3, 1.8).format(MeasurementUnits.Metric))
        assertEquals("up to 17 g", IngredientAmount.Shown(null, 17.2).format(MeasurementUnits.Metric))
        assertEquals("about 1.8 g", IngredientAmount.Shown(1.8, 1.8).format(MeasurementUnits.Metric))
        assertEquals("0.9 to 1.5 kg", IngredientAmount.Shown(900.0, 1500.0).format(MeasurementUnits.Metric))
        assertEquals("0.3 to 0.6 oz", IngredientAmount.Shown(8.5, 17.0).format(MeasurementUnits.US))
    }

    @Test fun smallAmountsKeepTwoSignificantFiguresAndShowGramsInUsUnits() {
        // Rimsulfuron on 33.7 m2: 0.0625 lb ai per acre is 0.24 g.
        assertEquals("about 0.0083 oz (about 0.24 g)", IngredientAmount.Shown(0.236, 0.236).format(MeasurementUnits.US))
        assertEquals("0.012 to 0.049 oz (0.35 to 1.4 g)", IngredientAmount.Shown(0.35, 1.4).format(MeasurementUnits.US))
        assertEquals("0.12 to 0.2 oz", IngredientAmount.Shown(3.32, 5.67).format(MeasurementUnits.US))
        assertEquals("about 0.24 g", IngredientAmount.Shown(0.236, 0.236).format(MeasurementUnits.Metric))
    }

    @Test fun olderLabelNoteStartsAfterThreeYears() {
        val product = ProductReference("p", "n", "1-1", "i", "f", ReferenceWeedGroup.Grass, LocalDate.of(2023, 11, 1), "u", "u",
            LabelCurrency.ReferenceSnapshot, emptyList())
        assertEquals(false, product.isOlderLabel(LocalDate.of(2026, 11, 1)))
        assertEquals(true, product.isOlderLabel(LocalDate.of(2026, 11, 2)))
    }
}
