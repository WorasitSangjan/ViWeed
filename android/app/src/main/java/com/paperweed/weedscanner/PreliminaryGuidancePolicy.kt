package com.paperweed.weedscanner

// Apply to new results and display copies of historical results; never rewrite history on read.
internal fun TreatmentRecommendation.asReferenceGuidance(): TreatmentRecommendation {
    val coverage = assessGroundCoverage(weedCanopyAreaM2, surveyedGroundAreaM2, thresholds = null)
    return copy(
        pressure = when {
            weedProfile == "no_weeds_detected" -> "None detected"
            weedDensityPerM2?.let { it.isFinite() && it >= 0.0 } == true -> "Not classified"
            else -> "Not calculated"
        },
        pressureBasis = "No validated vineyard treatment threshold is applied to counts or cover.",
        percentGroundCover = coverage.percentGroundCover,
        coverageTier = coverage.displayLabel,
        coverageBasis = coverage.explanation,
        estimatedCarrierVolumeLiters = null,
        carrierVolumeBasis = "",
        outputWording = referenceWording(weedProfile),
        activeIngredients = activeIngredients.referenceIngredients(),
        densityAssessmentNote = "Counts and estimated cover are observations, not automatic treatment triggers. No validated vineyard cutoff is applied.",
        vineAgeCaveat = "Vine age, growth stage and harvest plans affect precautions. They do not establish product suitability or a treatment threshold.",
        multiTypeTreatmentNote = "",
        typeBreakdown = typeBreakdown.map { type ->
            val typeCoverage = assessGroundCoverage(type.weedCanopyAreaM2, type.surveyedGroundAreaM2, thresholds = null)
            type.copy(
                percentGroundCover = typeCoverage.percentGroundCover,
                coverageTier = typeCoverage.displayLabel,
                coverageBasis = typeCoverage.explanation,
                estimatedCarrierVolumeLiters = null,
                carrierVolumeBasis = "",
                outputWording = when (type.typeLabel) {
                    "Monocot (grass) weeds" -> referenceWording("monocot")
                    "Dicot (broadleaf) weeds" -> referenceWording("dicot")
                    else -> ResultWording.text(ResultText.UnknownGroupReference, "group" to type.typeLabel)
                },
                activeIngredients = type.activeIngredients.referenceIngredients(),
            )
        },
    )
}

private fun referenceWording(profile: String): String = when (profile) {
    "no_weeds_detected" -> ResultWording.text(ResultText.NoWeedsReference)
    "unknown_or_low_confidence" -> ResultWording.text(ResultText.ReviewDetectedVideo)
    "monocot" -> ResultWording.text(ResultText.ConfirmGrassSpecies)
    "dicot" -> ResultWording.text(ResultText.ConfirmBroadleafSpecies)
    "mixed" -> ResultWording.text(ResultText.ConfirmMixedSpecies)
    else -> ResultWording.text(ResultText.ReferenceUnverified)
}

private fun List<String>.referenceIngredients(): List<String> =
    filterNot { it.trim().equals("tank mixes based on label", ignoreCase = true) }.distinct()

private val WeedCoverageAssessment.displayLabel: String
    get() = when (tier) {
        "inconsistent_area" -> "Check area inputs"
        "not_calculated" -> "Unavailable"
        else -> "Not classified"
    }

private val WeedCoverageAssessment.explanation: String
    get() = when (tier) {
        "inconsistent_area" -> "Estimated weed area exceeds surveyed ground area, or the ratio is invalid. Check camera height, tilt, field of view and row length; overlap or duplicate counting may also affect area. Cover is unavailable until these estimates are consistent."
        "not_calculated" -> "Cover needs valid weed area and surveyed ground area. Check camera height, tilt, field of view and row length."
        else -> "Estimated cover is shown without a treatment threshold. No validated vineyard cutoff is applied."
    }
