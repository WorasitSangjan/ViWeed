package com.paperweed.weedscanner

import java.util.Locale
import kotlin.math.abs

internal enum class DetectedWeedProfile(val storedKey: String) {
    None("no_weeds_detected"), Grass("monocot"), Broadleaf("dicot"), Mixed("mixed"),
    Unconfirmed("unknown_or_low_confidence"),
}

// Both guidance levels read the selected analysis, never the latest camera/setup state.
internal data class DetectionGuidanceEvidence(
    val profile: DetectedWeedProfile,
    val countsConsistent: Boolean,
    val summary: String,
    val interpretation: String,
    val nextStep: String,
    val estimatedWeedAreaM2: Double?,
    val surveyedGroundAreaM2: Double?,
    val measurementsInconsistent: Boolean,
    val savedCategoryMatches: Boolean,
)

internal fun AnalysisResult.detectionGuidanceEvidence(): DetectionGuidanceEvidence {
    val sum = monocotCount.toLong() + dicotCount.toLong()
    val consistent = weedCount >= 0 && monocotCount >= 0 && dicotCount >= 0 && sum == weedCount.toLong()
    val profile = when {
        !consistent -> DetectedWeedProfile.Unconfirmed
        sum == 0L -> DetectedWeedProfile.None
        monocotCount > 0 && dicotCount > 0 -> DetectedWeedProfile.Mixed
        monocotCount > 0 -> DetectedWeedProfile.Grass
        else -> DetectedWeedProfile.Broadleaf
    }
    val summary = when (profile) {
        DetectedWeedProfile.Unconfirmed -> "Saved weed counts do not agree. Run detection again before using category guidance."
        DetectedWeedProfile.None -> "No weeds were counted in the analyzed frames. This does not confirm a weed-free row."
        else -> "Estimated count: $weedCount. Monocot (grass-type): $monocotCount (${countShare(monocotCount, sum)}); " +
            "Dicot (broadleaf-type): $dicotCount (${countShare(dicotCount, sum)}). Shares are of counted weeds, not ground cover."
    }
    val interpretation = when (profile) {
        DetectedWeedProfile.Mixed -> when {
            monocotCount > dicotCount -> "More grass-type weeds were counted, but broadleaf weeds are also present. A grass-only option would not address both detected groups."
            dicotCount > monocotCount -> "More broadleaf-type weeds were counted, but grass-type weeds are also present. A broadleaf-only option would not address both detected groups."
            else -> "Both weed groups have the same estimated count. Review control coverage for each group, not just one."
        }
        DetectedWeedProfile.Grass -> "Only grass-type weeds were counted. Grass-control references are relevant to review; broadleaf absence is not confirmed."
        DetectedWeedProfile.Broadleaf -> "Only broadleaf-type weeds were counted. Broadleaf-control references are relevant to review; grass absence is not confirmed."
        DetectedWeedProfile.None -> "Check the detected video for missed weeds, blur or poor coverage before making a management decision."
        DetectedWeedProfile.Unconfirmed -> "Category matching is paused until the saved counts are consistent."
    }
    val nextStep = when (profile) {
        DetectedWeedProfile.Mixed -> "Confirm species and weed growth stage in both groups. Vine age, vine growth stage, harvest plans and vineyard location then narrow the label checks."
        DetectedWeedProfile.Grass, DetectedWeedProfile.Broadleaf ->
            "Confirm the detected weed species and weed growth stage. Vine age, vine growth stage, harvest plans and vineyard location then narrow the label checks."
        else -> "Review the video and repeat detection if weeds are visible but missing from the result."
    }
    // Edge-only weeds filled in with a typical size leave a full area even though their cause is still recorded.
    val rawArea = if (areaUnavailableCauses.isEmpty() || (areaFilledWeeds > 0 && areaM2 != null))
        areaM2 ?: treatment?.weedCanopyAreaM2 else null
    val rawGround = treatment?.surveyedGroundAreaM2
    val invalid = rawArea?.let { !it.isFinite() || it < 0.0 } == true ||
        rawGround?.let { !it.isFinite() || it <= 0.0 } == true ||
        (rawArea != null && rawGround != null && rawArea > rawGround) ||
        (rawArea != null && treatment?.weedCanopyAreaM2?.let {
            !it.isFinite() || abs(it - rawArea) > maxOf(0.000001, abs(rawArea) * 0.000001)
        } == true)
    return DetectionGuidanceEvidence(profile, consistent, summary, interpretation, nextStep,
        rawArea?.takeIf { !invalid && it.isFinite() && it >= 0.0 },
        rawGround?.takeIf { !invalid && it.isFinite() && it > 0.0 }, invalid,
        treatment == null || (consistent && treatment.weedProfile == profile.storedKey))
}

private fun countShare(count: Int, total: Long): String {
    val percent = count * 100.0 / total
    return if (count > 0 && percent < 0.1) "<0.1%" else String.format(Locale.US, "%.1f%%", percent)
}

internal fun ProductUseAssessment.detectionRelevance(monocots: Int, dicots: Int): String {
    if (use.purpose == ReferencePurpose.BeforeEmergence) {
        return "Prevention only: not control of the weeds counted in this video. Future weed emergence was not measured."
    }
    return when (product.weedGroup) {
        ReferenceWeedGroup.Grass -> "Matches the monocot (grass-type) group: $monocots counted." +
            if (dicots > 0) " It does not cover the $dicots counted dicot (broadleaf-type) weeds." else " Confirm species coverage on the label."
        ReferenceWeedGroup.Broadleaf -> "Matches the dicot (broadleaf-type) group: $dicots counted." +
            if (monocots > 0) " It does not cover the $monocots counted monocot (grass-type) weeds." else " Confirm species coverage on the label."
        ReferenceWeedGroup.GrassAndBroadleaf -> when {
            monocots > 0 && dicots > 0 -> "Matches both detected groups: $monocots monocot and $dicots dicot counts. Species coverage still needs confirmation."
            monocots > 0 -> "Included for the $monocots monocot (grass-type) counts, not evidence that broadleaf control is needed. Confirm species coverage."
            else -> "Included for the $dicots dicot (broadleaf-type) counts, not evidence that grass control is needed. Confirm species coverage."
        }
    }
}
