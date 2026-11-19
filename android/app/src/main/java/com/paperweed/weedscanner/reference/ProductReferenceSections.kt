package com.paperweed.weedscanner.reference

internal enum class ProductReferenceSection {
    ExistingWeeds, Prevention, Conflicts,
}

// Presentation only: preserve every use assessment and its original restrictions.
internal fun ProductUseAssessment.presentationSection(): ProductReferenceSection = when {
    status == ProductCheckStatus.ConflictsWithAnswers -> ProductReferenceSection.Conflicts
    use.purpose == ReferencePurpose.BeforeEmergence -> ProductReferenceSection.Prevention
    else -> ProductReferenceSection.ExistingWeeds
}

internal enum class ReferenceFit(val label: String) { Best("Best fit"), Partial("Partial fit") }

// Weeds counted in groups this ingredient is listed for. Ordering and the fit label only; it never
// changes which uses are shown or any restriction.
internal fun ProductReference.coveredCount(monocots: Int, dicots: Int): Int {
    val grass = weedGroup == ReferenceWeedGroup.Grass || weedGroup == ReferenceWeedGroup.GrassAndBroadleaf
    val broadleaf = weedGroup == ReferenceWeedGroup.Broadleaf || weedGroup == ReferenceWeedGroup.GrassAndBroadleaf
    return (if (grass) monocots else 0) + (if (broadleaf) dicots else 0)
}

/** Same as [coveredCount] with any weight per group, e.g. each group's weed area. */
internal fun ProductReference.coveredWeight(grass: Double, broadleaf: Double): Double {
    val coversGrass = weedGroup == ReferenceWeedGroup.Grass || weedGroup == ReferenceWeedGroup.GrassAndBroadleaf
    val coversBroadleaf = weedGroup == ReferenceWeedGroup.Broadleaf || weedGroup == ReferenceWeedGroup.GrassAndBroadleaf
    return (if (coversGrass) grass else 0.0) + (if (coversBroadleaf) broadleaf else 0.0)
}

internal fun ProductReference.fit(monocots: Int, dicots: Int): ReferenceFit =
    if (coveredCount(monocots, dicots) == monocots + dicots) ReferenceFit.Best else ReferenceFit.Partial

// Reasons shown above the Conditions and precautions fold: real warnings only. Every other reason
// stays inside the fold, so nothing is dropped. Paraquat's restricted-use notice is always first.
internal fun ProductUseAssessment.prominentReasonCount(): Int = when {
    // Paraquat's restricted-use notice is the first routine check, so it stays visible beside any warnings.
    product.activeIngredientKey == "paraquat" && reasons.size > warningCount -> warningCount + 1
    else -> warningCount
}
