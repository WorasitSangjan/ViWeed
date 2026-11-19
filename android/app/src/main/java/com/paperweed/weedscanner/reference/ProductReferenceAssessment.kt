package com.paperweed.weedscanner.reference

import com.paperweed.weedscanner.*
import com.paperweed.weedscanner.guidance.*
import java.time.LocalDate
import java.util.Locale

internal enum class ReferenceWeedGroup { Grass, Broadleaf, GrassAndBroadleaf }
internal enum class ReferenceUse { GrapeGrassControl, DormantGrapeWeeds, CaliforniaNonDormantGrapeWeeds,
    DirectedGrapeWeeds, ResidualGrapeWeeds }
internal enum class ReferencePurpose(val label: String) {
    EmergedWeeds("Emerged-weed control reference"),
    BeforeAndAfterEmergence("Pre- and postemergence reference"),
    BeforeEmergence("Preemergence only: not control of the weeds detected"),
}
internal enum class ScenarioField { VineAge, VineStage, Harvest, State, Soil, Sleeve, GrapeType, WeedHeight }
internal enum class ScenarioOperator { In, NotIn }
internal enum class ScenarioEffect { Conflict, Check, Review }
internal data class ProductScenarioRule(
    val id: String,
    val field: ScenarioField?,
    val operator: ScenarioOperator,
    val values: Set<String>,
    val effect: ScenarioEffect,
    val message: String,
    val sourceSection: String,
)
internal data class LabelUseNote(val text: String, val sourceSection: String)
internal enum class LabelCurrency { LatestListed, ReferenceSnapshot }
internal enum class ProductCheckStatus(val label: String) {
    NeedsChecks("Not verified for use"),
    ConflictsWithAnswers("Use conflicts with your answers"),
    NeedsLabelReview("Label review needed"),
}

internal enum class IngredientBasis { Label, Calculated }

// Printed rate figures from the exact reviewed label, per broadcast acre. Ingredient amounts are lb per acre of
// ground treated, either printed on the label or calculated from the label's formulation strength.
internal data class LabelRates(
    val rateText: String,
    val ingredientUnit: String,
    val ingredientMinPerAcre: Double?,
    val ingredientMaxPerAcre: Double,
    val ingredientBasis: IngredientBasis,
    val rateNote: String?,
    val limitsText: String,
    val harvestText: String,
    val entryText: String,
    val patchAllowed: Boolean,
    val patchNote: String?,
    val source: String,
    // Secondary guides whose figures agreed with the label; empty means the label is the only source checked.
    val crossChecks: List<String> = emptyList(),
)

internal data class ProductUseReference(
    val type: ReferenceUse,
    val title: String,
    val labelSection: String,
    val minimumEstablishedYears: Int?,
    val preharvestDays: Int?,
    val labelStates: Set<String>,
    val purpose: ReferencePurpose = ReferencePurpose.EmergedWeeds,
    val rules: List<ProductScenarioRule> = emptyList(),
    val applicationNotes: List<LabelUseNote> = emptyList(),
    val restrictedEntryHours: Int? = null,
    val labelRates: LabelRates? = null,
)

internal data class ProductReference(
    val id: String,
    val name: String,
    val epaRegistration: String,
    val ingredient: String,
    val formulation: String,
    val weedGroup: ReferenceWeedGroup,
    val labelAcceptedOn: LocalDate,
    val labelUrl: String,
    val productUrl: String,
    val currency: LabelCurrency,
    val uses: List<ProductUseReference>,
    val activeIngredientKey: String = "",
    // States where this registration was not found in the state's own product registry; the product is not offered there.
    val unregisteredStates: Set<String> = emptySet(),
)

internal data class ProductReferenceCatalog(
    val version: String,
    val reviewedOn: LocalDate,
    val reviewAfter: LocalDate,
    val products: List<ProductReference>,
    val targetStates: Set<String> = emptySet(),
)

internal data class ProductUseAssessment(
    val product: ProductReference,
    val use: ProductUseReference,
    val status: ProductCheckStatus,
    val reasons: List<String>,
    val matchedRuleIds: List<String> = emptyList(),
    // Leading reasons that are conflicts or label-review warnings; the rest are routine checks.
    val warningCount: Int = 0,
    // Weed-size checks that matched (also in [reasons]); shown on the card itself, not only in the details fold.
    val sizeWarnings: List<String> = emptyList(),
)

/**
 * Plant heights measured from the video (weed top, ATV-motion method; experimental, not yet checked against ruler
 * heights), grouped like the label height answers. Only weeds with a measured height count; filled-in heights do not.
 */
internal data class MeasuredWeedHeights(val under3: Int, val threeToSix: Int, val over6: Int, val tallestCm: Double,
    /** Which weeds these are, for the sentence shown: "weeds", "grass weeds" or "broadleaf weeds". */
    val group: String = "weeds") {
    val measured: Int get() = under3 + threeToSix + over6

    /** The tallest group holding at least 10% of measured weeds; null when too few weeds were measured. */
    val heightClass: WeedHeight?
        get() = when {
            measured < MinMeasuredForHeightCheck -> null
            over6 * 10 >= measured -> WeedHeight.Over6
            (threeToSix + over6) * 10 >= measured -> WeedHeight.ThreeToSix
            else -> WeedHeight.Under3
        }

    val summary: String
        get() = "Measured from the video (experimental, not yet checked against ruler heights): of $measured $group " +
            "measured, $under3 under 3 in, $threeToSix 3 to 6 in, $over6 over 6 in; tallest " +
            String.format(Locale.US, "%.1f in (%.0f cm).", tallestCm / CmPerInch, tallestCm)

    companion object {
        const val MinMeasuredForHeightCheck = 10
        private const val CmPerInch = 2.54

        /** [classIndex] 1 = grass weeds only, 0 = broadleaf weeds only, null = all weeds. */
        fun from(weeds: List<WeedRecord>, classIndex: Int? = null): MeasuredWeedHeights? {
            val tops = weeds.filter { it.heightSource == HeightSource.Measured && (classIndex == null || it.classIndex == classIndex) }
                .mapNotNull { it.topCm }
            if (tops.size < MinMeasuredForHeightCheck) return null
            return MeasuredWeedHeights(
                under3 = tops.count { it < 3 * CmPerInch },
                threeToSix = tops.count { it >= 3 * CmPerInch && it <= 6 * CmPerInch },
                over6 = tops.count { it > 6 * CmPerInch },
                tallestCm = tops.max(),
                group = when (classIndex) { 1 -> "grass weeds"; 0 -> "broadleaf weeds"; else -> "weeds" },
            )
        }
    }
}

internal data class ProductReferenceReport(
    val message: String,
    val assessments: List<ProductUseAssessment> = emptyList(),
)

// State names resolve jurisdiction, not registration. No state has been verified by this catalog.
internal fun usStateCode(value: String): String? {
    val normalized = value.trim().lowercase(Locale.US).replace(Regex("\\s+"), " ")
    return usStates.entries.firstOrNull { normalized == it.key.lowercase(Locale.US) || normalized == it.value }?.key
}

private val usStates = mapOf(
    "AL" to "alabama", "AK" to "alaska", "AZ" to "arizona", "AR" to "arkansas",
    "CA" to "california", "CO" to "colorado", "CT" to "connecticut", "DE" to "delaware",
    "FL" to "florida", "GA" to "georgia", "HI" to "hawaii", "ID" to "idaho",
    "IL" to "illinois", "IN" to "indiana", "IA" to "iowa", "KS" to "kansas",
    "KY" to "kentucky", "LA" to "louisiana", "ME" to "maine", "MD" to "maryland",
    "MA" to "massachusetts", "MI" to "michigan", "MN" to "minnesota", "MS" to "mississippi",
    "MO" to "missouri", "MT" to "montana", "NE" to "nebraska", "NV" to "nevada",
    "NH" to "new hampshire", "NJ" to "new jersey", "NM" to "new mexico", "NY" to "new york",
    "NC" to "north carolina", "ND" to "north dakota", "OH" to "ohio", "OK" to "oklahoma",
    "OR" to "oregon", "PA" to "pennsylvania", "RI" to "rhode island", "SC" to "south carolina",
    "SD" to "south dakota", "TN" to "tennessee", "TX" to "texas", "UT" to "utah",
    "VT" to "vermont", "VA" to "virginia", "WA" to "washington", "WV" to "west virginia",
    "WI" to "wisconsin", "WY" to "wyoming", "DC" to "district of columbia",
)

internal fun isUnitedStates(value: String): Boolean =
    value.trim().lowercase(Locale.US).replace(".", "").replace(Regex("\\s+"), " ") in
        setOf("us", "usa", "united states", "united states of america")

internal fun ProductReferenceCatalog.assess(
    answers: GrowerContext,
    monocotCount: Int,
    dicotCount: Int,
    today: LocalDate,
    measuredHeights: MeasuredWeedHeights? = null,
    /** Heights of grass weeds only and of broadleaf weeds only, for products that control one type. */
    grassHeights: MeasuredWeedHeights? = null,
    broadleafHeights: MeasuredWeedHeights? = null,
): ProductReferenceReport {
    if (answers.guidanceVersion != 1) return ProductReferenceReport("Review and save your vineyard answers again.")
    if (answers.vineyardCountry.isBlank()) return ProductReferenceReport("Add the vineyard country in Edit answers to check product references.")
    if (!isUnitedStates(answers.vineyardCountry)) return ProductReferenceReport("This catalog covers US label references only. No local product check is available for this country.")
    if (monocotCount <= 0 && dicotCount <= 0) return ProductReferenceReport("No grass or broadleaf detections to match. Review the video before considering treatment.")
    val state = usStateCode(answers.vineyardRegion)
    if (state != null && targetStates.isNotEmpty() && state !in targetStates) {
        return ProductReferenceReport("Detailed checks currently cover ${coveredStatesText()}. No local assessment is available for $state.")
    }
    if (answers.vineyardRegion == VineyardLocation.AnotherUsState.region) {
        return ProductReferenceReport("Detailed checks currently cover ${coveredStatesText()}. No local assessment is available for other states.")
    }
    val locationNote = if (state == null) "State / region is missing or not recognized. Local registration remains unverified."
    else "Local registration and county restrictions in $state remain unverified."
    val offered = products.filter { state == null || state !in it.unregisteredStates }
    val notOffered = products.filter { it !in offered }.map { it.ingredientKey() }
    val rows = offered.filter {
        (it.weedGroup in setOf(ReferenceWeedGroup.Grass, ReferenceWeedGroup.GrassAndBroadleaf) && monocotCount > 0) ||
            (it.weedGroup in setOf(ReferenceWeedGroup.Broadleaf, ReferenceWeedGroup.GrassAndBroadleaf) && dicotCount > 0)
    }.flatMap { product -> product.uses.map { use ->
        // A grass-only or broadleaf-only product is checked against the heights of that weed type only.
        assessUse(product, use, answers, state, today, when (product.weedGroup) {
            ReferenceWeedGroup.Grass -> grassHeights
            ReferenceWeedGroup.Broadleaf -> broadleafHeights
            ReferenceWeedGroup.GrassAndBroadleaf -> measuredHeights
        })
    } }
    val notOfferedNote = if (notOffered.isEmpty()) "" else
        " Not shown for $state (not found in the state's product registry): ${notOffered.joinToString()}."
    return ProductReferenceReport(locationNote + notOfferedNote, rows)
}

private fun ProductReferenceCatalog.coveredStatesText(): String {
    val states = targetStates.sorted()
    return if (states.size <= 1) states.joinToString() else states.dropLast(1).joinToString(", ") + " and " + states.last()
}

private fun ProductReference.ingredientKey(): String = activeIngredientKey.ifBlank { ingredient }

private fun ProductReferenceCatalog.assessUse(
    product: ProductReference,
    use: ProductUseReference,
    answers: GrowerContext,
    state: String?,
    today: LocalDate,
    measuredHeights: MeasuredWeedHeights? = null,
): ProductUseAssessment {
    if (today.isBefore(reviewedOn) || today.isAfter(reviewAfter)) {
        return ProductUseAssessment(product, use, ProductCheckStatus.NeedsLabelReview,
            listOf("The catalog review is out of date or the phone date is incorrect. Recheck the label before interpreting these restrictions."),
            warningCount = 1)
    }
    if (use.rules.isEmpty() || use.applicationNotes.isEmpty()) {
        return ProductUseAssessment(product, use, ProductCheckStatus.NeedsLabelReview,
            listOf("Reviewed scenario rules or label-use details are missing. No use assessment is available."),
            warningCount = 1)
    }
    val conflicts = mutableListOf<String>()
    val checks = mutableListOf<String>()
    if (use.labelStates.isNotEmpty()) {
        if (state == null) checks += "This use is limited to ${use.labelStates.joinToString()}; vineyard state must be confirmed."
        else if (state !in use.labelStates) conflicts += "The reviewed weed-control use is limited to ${use.labelStates.joinToString()}, not $state."
    }
    // No height answer: the label height rules use the heights measured from the video, and say so.
    val usesMeasuredHeight = answers.weedHeight == WeedHeight.Unknown && measuredHeights?.heightClass != null
    val matchedRules = use.rules.filter { it.matches(answers, state, measuredHeights) }

    // The reviewed rule text is kept word for word (it is fingerprinted); only a sentence about "your answer" is left
    // out, because the height then comes from the video, not from an answer.
    fun ProductScenarioRule.text() =
        if (field == ScenarioField.WeedHeight && usesMeasuredHeight) {
            message.split(Regex("(?<=\\.)\\s+")).filterNot { it.startsWith("Your answer") }.joinToString(" ") +
                " " + measuredHeights!!.summary
        } else message
    val reviewReasons = matchedRules.filter { it.effect == ScenarioEffect.Review }.map { it.text() }
    conflicts += matchedRules.filter { it.effect == ScenarioEffect.Conflict }.map { it.text() }
    checks += matchedRules.filter { it.effect == ScenarioEffect.Check }.map { it.text() }
    if (use.minimumEstablishedYears != null) {
        when (answers.vineAge) {
            VineAge.Mixed, VineAge.Unknown -> checks += "Confirm establishment age and any required protection, including replacement vines."
            else -> Unit
        }
    }
    use.preharvestDays?.let { days ->
        checks += when (answers.harvest) {
            HarvestExpectation.Yes -> "At least $days days before harvest for this use; the actual harvest date has not been checked."
            HarvestExpectation.No -> "The $days-day harvest interval still applies; no harvest this season is not a nonbearing-use approval."
            HarvestExpectation.Unknown -> "Harvest plans are unknown; the $days-day harvest interval has not been checked."
        }
    }
    if (product.currency == LabelCurrency.ReferenceSnapshot) checks += "This is a reviewed label snapshot, not confirmation of the latest container label."
    return ProductUseAssessment(product, use,
        when {
            conflicts.isNotEmpty() -> ProductCheckStatus.ConflictsWithAnswers
            reviewReasons.isNotEmpty() -> ProductCheckStatus.NeedsLabelReview
            else -> ProductCheckStatus.NeedsChecks
        },
        (conflicts + reviewReasons + checks).distinct(), matchedRules.map { it.id },
        (conflicts + reviewReasons).distinct().size,
        matchedRules.filter { it.field == ScenarioField.WeedHeight && it.effect == ScenarioEffect.Check }.map { it.text() })
}

private fun ProductScenarioRule.matches(answers: GrowerContext, state: String?, measured: MeasuredWeedHeights?): Boolean {
    if (field == null) return true
    val value = when (field) {
        ScenarioField.VineAge -> answers.vineAge.name
        ScenarioField.VineStage -> answers.vineStage.name
        ScenarioField.Harvest -> answers.harvest.name
        ScenarioField.State -> state ?: "Unknown"
        ScenarioField.Soil -> answers.soil.name
        // A sleeve is asked only for third-year vines, so the answer means nothing for other ages.
        ScenarioField.Sleeve -> if (answers.vineAge == VineAge.ThreeYears) answers.sleeve.name else "NotApplicable"
        ScenarioField.GrapeType -> answers.grapeType.name
        ScenarioField.WeedHeight -> answers.weedHeight.takeIf { it != WeedHeight.Unknown }?.name
            ?: measured?.heightClass?.name ?: WeedHeight.Unknown.name
    }
    // Missing facts and mixed ages cannot establish the opposite of a restriction.
    if (operator == ScenarioOperator.NotIn && (value == "Unknown" ||
            (field == ScenarioField.VineAge && value == VineAge.Mixed.name))) return false
    return when (operator) {
        ScenarioOperator.In -> value in values
        ScenarioOperator.NotIn -> value !in values
    }
}
