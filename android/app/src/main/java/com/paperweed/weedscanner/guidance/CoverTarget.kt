package com.paperweed.weedscanner.guidance

import com.paperweed.weedscanner.*
import java.util.Locale
import kotlin.math.abs

internal fun Double.isValidCoverTarget(): Boolean = isFinite() && this in 0.0..100.0

internal enum class CoverTargetState { NotSet, Unavailable, Below, At, Above }

internal data class CoverTargetAssessment(
    val state: CoverTargetState,
    val coverPercent: Double? = null,
    val targetPercent: Double? = null,
    val differencePercentagePoints: Double? = null,
    val targetAreaM2: Double? = null,
    val differenceAreaM2: Double? = null,
    val differenceRelativeToTargetPercent: Double? = null,
)

internal fun AnalysisResult.assessCoverTarget(targetPercent: Double?): CoverTargetAssessment {
    if (targetPercent == null || !targetPercent.isValidCoverTarget()) return CoverTargetAssessment(CoverTargetState.NotSet)
    val evidence = detectionGuidanceEvidence()
    val area = evidence.estimatedWeedAreaM2
    val ground = evidence.surveyedGroundAreaM2
    if (!evidence.countsConsistent || !evidence.savedCategoryMatches || area == null || ground == null ||
        (weedCount == 0 && (area > 0 || volumeCm3?.let { it > 0 } == true)))
        return CoverTargetAssessment(CoverTargetState.Unavailable, targetPercent = targetPercent)
    val percent = area / ground * 100.0
    if (!percent.isFinite() || percent !in 0.0..100.0) return CoverTargetAssessment(CoverTargetState.Unavailable,
        targetPercent = targetPercent)
    val difference = percent - targetPercent
    // Only absorb floating-point arithmetic noise, not an agronomic tolerance band.
    val state = when {
        abs(difference) < 1e-8 -> CoverTargetState.At
        difference > 0 -> CoverTargetState.Above
        else -> CoverTargetState.Below
    }
    val targetArea = ground * (targetPercent / 100.0)
    val areaDifference = if (state == CoverTargetState.At) 0.0 else area - targetArea
    val relative = if (targetArea > 0) (abs(areaDifference) / targetArea * 100.0).takeIf { it.isFinite() } else null
    return CoverTargetAssessment(state, percent, targetPercent, if (state == CoverTargetState.At) 0.0 else difference,
        targetArea, areaDifference, relative)
}

internal fun formatCoverTargetNumber(value: Double): String = when {
    value > 0 && value < 0.001 -> "<0.001"
    else -> String.format(Locale.US, "%.3f", value).trimEnd('0').trimEnd('.')
}

// Whole-limit multiple for "above your limit"; one decimal is as precise as an area estimate warrants.
internal fun formatTimesLimit(times: Double): String = String.format(Locale.US, "%.1f", times)
