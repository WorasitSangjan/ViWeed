package com.paperweed.weedscanner.reference

import com.paperweed.weedscanner.measure.*
import java.math.BigDecimal
import java.math.MathContext
import java.time.LocalDate
import java.util.Locale

private const val SquareMetersPerAcre = 4046.8564224
private const val GramsPerPound = 453.59237
private const val GramsPerOunce = 28.349523125

/** WholeStrip = all ground monitored; WeedyStretches = the parts of the row that had weeds; WeedPatches = weed area only. */
internal enum class TreatedArea { WholeStrip, WeedyStretches, WeedPatches }

// Where an amount cannot be shown, the reason is a plain sentence for the card.
internal sealed interface IngredientAmount {
    data class Shown(val minGrams: Double?, val maxGrams: Double) : IngredientAmount
    data class Unavailable(val reason: String) : IngredientAmount
}

// Amount of active ingredient for the treated ground at the label's per-acre figures. The label rate applies
// per acre of ground treated, so the amount scales with the area sprayed, not with the vineyard row spacing.
internal fun LabelRates.ingredientAmount(
    area: TreatedArea,
    surveyedGroundAreaM2: Double?,
    weedAreaM2: Double?,
    /** Share of the row's stretches that had weeds (0..1), for [TreatedArea.WeedyStretches]. */
    weedyShare: Double? = null,
): IngredientAmount {
    if (area != TreatedArea.WholeStrip && !patchAllowed) {
        return IngredientAmount.Unavailable(patchNote ?: "The label does not allow treating weed patches only.")
    }
    val ground = surveyedGroundAreaM2?.takeIf { it.isFinite() && it > 0.0 }
        ?: return IngredientAmount.Unavailable("Ground area was not calculated for this run, so no amount is shown.")
    val treated = when (area) {
        TreatedArea.WholeStrip -> ground
        TreatedArea.WeedyStretches -> weedyShare?.takeIf { it.isFinite() && it in 0.0..1.0 }?.let { ground * it }
            ?: return IngredientAmount.Unavailable("Where the weeds were along the row was not saved for this run, so no amount is shown.")
        TreatedArea.WeedPatches -> weedAreaM2?.takeIf { it.isFinite() && it >= 0.0 }
            ?: return IngredientAmount.Unavailable("Weed area was not calculated for this run, so no patch amount is shown.")
    }
    if (treated > ground) return IngredientAmount.Unavailable("The weed area is larger than the ground monitored, so no amount is shown.")
    if (treated == 0.0) return IngredientAmount.Unavailable("No weed area was measured, so no patch amount is shown.")
    val gramsPerM2 = GramsPerPound / SquareMetersPerAcre
    return IngredientAmount.Shown(ingredientMinPerAcre?.let { it * gramsPerM2 * treated }, ingredientMaxPerAcre * gramsPerM2 * treated)
}

// One unit for both ends of a range, chosen from the larger figure. Small US amounts also show grams,
// because a fraction of an ounce is hard to measure.
internal fun IngredientAmount.Shown.format(units: MeasurementUnits): String {
    if (units == MeasurementUnits.Metric) return range(1.0, "g", 1000.0, "kg", 1000.0)
    val text = range(GramsPerOunce, "oz", GramsPerPound, "lb", GramsPerPound)
    return if (maxGrams / GramsPerOunce < 0.1) "$text (${range(1.0, "g", 1000.0, "kg", 1000.0)})" else text
}

private fun IngredientAmount.Shown.range(perSmall: Double, small: String, perLarge: Double, large: String, largeFrom: Double): String {
    val useLarge = maxGrams >= largeFrom
    val divisor = if (useLarge) perLarge else perSmall
    val symbol = if (useLarge) large else small
    val high = number(maxGrams / divisor)
    val low = minGrams?.let { number(it / divisor) }
    return when {
        low == null -> "up to $high $symbol"
        low == high -> "about $high $symbol"
        else -> "$low to $high $symbol"
    }
}

// Two significant figures below 1, so small amounts never collapse to zero.
private fun number(value: Double): String = when {
    value >= 10.0 -> String.format(Locale.US, "%.0f", value)
    value >= 1.0 -> String.format(Locale.US, "%.1f", value)
    value <= 0.0 -> "0"
    else -> BigDecimal(value).round(MathContext(2)).stripTrailingZeros().toPlainString()
}

internal fun LabelRates.ingredientName(): String = when (ingredientUnit) {
    "lb ae" -> "active ingredient (acid equivalent)"
    "lb cation" -> "active ingredient (cation)"
    else -> "active ingredient"
}

internal fun IngredientBasis.explanation(): String = when (this) {
    IngredientBasis.Label -> "Printed on the label."
    IngredientBasis.Calculated -> "Calculated from the label's formulation strength."
}

// A label accepted this long ago may differ from the container; the note is a prompt to check, not a rule.
internal const val OlderLabelYears = 3L

internal fun ProductReference.isOlderLabel(today: LocalDate): Boolean =
    labelAcceptedOn.plusYears(OlderLabelYears).isBefore(today)
