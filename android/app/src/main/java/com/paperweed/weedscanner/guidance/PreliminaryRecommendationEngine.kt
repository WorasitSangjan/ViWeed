package com.paperweed.weedscanner.guidance

import com.paperweed.weedscanner.reference.*

internal data class WeedDensityThresholds(
    val lowMaximumWeedsPerM2: Double,
    val mediumMaximumWeedsPerM2: Double,
) {
    init {
        require(lowMaximumWeedsPerM2 >= 0.0)
        require(mediumMaximumWeedsPerM2 > lowMaximumWeedsPerM2)
    }
}

internal data class PreliminaryWeedAssessment(
    val weedProfile: String,
    val pressure: String,
    val weedDensityPerM2: Double?,
    val pressureBasis: String,
)

internal class PreliminaryRecommendationEngine(
    private val densityThresholds: WeedDensityThresholds? = null,
) {
    fun assess(
        monocotCount: Int,
        dicotCount: Int,
        totalCount: Int,
        surveyedGroundAreaM2: Double? = null,
    ): PreliminaryWeedAssessment {
        val safeMonocotCount = monocotCount.coerceAtLeast(0)
        val safeDicotCount = dicotCount.coerceAtLeast(0)
        val safeTotalCount = maxOf(totalCount, safeMonocotCount + safeDicotCount, 0)
        val profile = weedProfile(safeMonocotCount, safeDicotCount, safeTotalCount)

        if (safeTotalCount == 0) {
            return PreliminaryWeedAssessment(
                weedProfile = profile,
                pressure = "None detected",
                weedDensityPerM2 = surveyedGroundAreaM2
                    ?.takeIf { it.isFinite() && it > 0.0 }
                    ?.let { 0.0 },
                pressureBasis = "No weeds crossed the counting line. Review video quality before concluding the row is weed-free.",
            )
        }

        val validSurveyedArea = surveyedGroundAreaM2?.takeIf { it.isFinite() && it > 0.0 }
        if (validSurveyedArea == null) {
            return PreliminaryWeedAssessment(
                weedProfile = profile,
                pressure = "Not calculated",
                weedDensityPerM2 = null,
                pressureBasis = "A surveyed ground area is required to calculate weeds per square meter.",
            )
        }

        val density = safeTotalCount / validSurveyedArea
        val thresholds = densityThresholds
        if (thresholds == null) {
            return PreliminaryWeedAssessment(
                weedProfile = profile,
                pressure = "Not classified",
                weedDensityPerM2 = density,
                pressureBasis = "Density is %.2f weeds/m²; pressure thresholds still require agronomic validation."
                    .format(java.util.Locale.US, density),
            )
        }

        val pressure = when {
            density <= thresholds.lowMaximumWeedsPerM2 -> "Low"
            density <= thresholds.mediumMaximumWeedsPerM2 -> "Medium"
            else -> "High"
        }
        return PreliminaryWeedAssessment(
            weedProfile = profile,
            pressure = pressure,
            weedDensityPerM2 = density,
            pressureBasis = "Based on %.2f weeds/m² across %.2f m² of surveyed ground."
                .format(java.util.Locale.US, density, validSurveyedArea),
        )
    }

    private fun weedProfile(monocotCount: Int, dicotCount: Int, totalCount: Int): String = when {
        totalCount <= 0 -> "no_weeds_detected"
        monocotCount > 0 && dicotCount > 0 -> "mixed"
        monocotCount > dicotCount -> "monocot"
        dicotCount > 0 -> "dicot"
        else -> "unknown_or_low_confidence"
    }
}

internal data class WeedCoverageThresholds(
    val lowMaximumPercent: Double,
    val highMinimumPercent: Double,
) {
    init {
        require(lowMaximumPercent.isFinite() && lowMaximumPercent >= 0.0)
        require(highMinimumPercent.isFinite() && highMinimumPercent <= 100.0)
        require(highMinimumPercent > lowMaximumPercent)
    }
}

internal data class WeedCoverageAssessment(
    val percentGroundCover: Double?,
    // Stable lookup key into herbicide_rules.json's coverageThresholds.tierExplanations,
    // not a display label — HerbicideMatrix resolves it to human-readable text.
    val tier: String,
)

internal fun assessGroundCoverage(
    weedCanopyAreaM2: Double?,
    surveyedGroundAreaM2: Double?,
    thresholds: WeedCoverageThresholds?,
): WeedCoverageAssessment {
    val canopyArea = weedCanopyAreaM2?.takeIf { it.isFinite() && it >= 0.0 }
    val groundArea = surveyedGroundAreaM2?.takeIf { it.isFinite() && it > 0.0 }
    if (canopyArea == null || groundArea == null) {
        return WeedCoverageAssessment(percentGroundCover = null, tier = "not_calculated")
    }
    if (canopyArea > groundArea) {
        return WeedCoverageAssessment(percentGroundCover = null, tier = "inconsistent_area")
    }

    val percent = (canopyArea / groundArea) * 100.0
    if (!percent.isFinite()) {
        return WeedCoverageAssessment(percentGroundCover = null, tier = "inconsistent_area")
    }
    if (thresholds == null) {
        return WeedCoverageAssessment(percentGroundCover = percent, tier = "not_classified")
    }

    val tier = when {
        percent < thresholds.lowMaximumPercent -> "below_threshold"
        percent <= thresholds.highMinimumPercent -> "within_threshold"
        else -> "above_threshold"
    }
    return WeedCoverageAssessment(percentGroundCover = percent, tier = tier)
}
