package com.paperweed.weedscanner.ml

import kotlin.math.sqrt

/** Fill-in needs at least this many measured weeds of the same type. */
internal const val MinMeasuredForAreaFill = 10

/** Fill in only when at most this share of the weeds has no measured area. */
internal const val MaxFilledAreaShare = 1.0 / 3.0

/**
 * Weed area with the unmeasured weeds (seen only at the picture edge) given the typical (median) area of the measured
 * weeds of the same type (2026-11-13). [errorPercent] is a 95% range (±1.96 standard deviations) combining:
 * - how much each measured weed's area changed between the frames it was measured in, and
 * - the spread of measured weed sizes, for each filled-in weed.
 * Camera height, tilt and outline errors are not included (not validated yet).
 */
internal data class FilledArea(
    val weeds: List<CountedWeedSize>,
    val areaM2: Double,
    val monocotAreaM2: Double,
    val dicotAreaM2: Double,
    val filledWeeds: Int,
    val errorPercent: Double?,
)

internal fun fillArea(weeds: Collection<CountedWeedSize>): FilledArea? {
    if (weeds.isEmpty()) return null
    val measured = weeds.filter { it.areaM2 != null }
    val unmeasured = weeds.filter { it.areaM2 == null }
    if (unmeasured.size > MaxFilledAreaShare * weeds.size) return null
    fun pool(classIndex: Int?) = measured.filter { classIndex == null || it.classIndex == classIndex }.mapNotNull { it.areaM2 }
    if (unmeasured.any { pool(it.classIndex).size < MinMeasuredForAreaFill }) return null
    fun median(values: List<Double>) = values.sorted().let { if (it.size % 2 == 1) it[it.size / 2] else (it[it.size / 2 - 1] + it[it.size / 2]) / 2.0 }
    fun variance(values: List<Double>): Double {
        val mean = values.average()
        return values.sumOf { (it - mean) * (it - mean) } / (values.size - 1).coerceAtLeast(1)
    }
    var errorVariance = measured.sumOf { (it.areaSpreadM2 ?: 0.0).let { s -> s * s } }
    val filled = weeds.map { weed ->
        if (weed.areaM2 != null) weed else {
            val sizes = pool(weed.classIndex)
            errorVariance += variance(sizes)
            weed.copy(areaM2 = median(sizes))
        }
    }
    val total = filled.sumOf { it.areaM2!! }
    return FilledArea(
        weeds = filled,
        areaM2 = total,
        monocotAreaM2 = filled.filter { it.classIndex == 1 }.sumOf { it.areaM2!! },
        dicotAreaM2 = filled.filter { it.classIndex == 0 }.sumOf { it.areaM2!! },
        filledWeeds = unmeasured.size,
        errorPercent = if (total > 0) 1.96 * sqrt(errorVariance) / total * 100.0 else null,
    )
}
