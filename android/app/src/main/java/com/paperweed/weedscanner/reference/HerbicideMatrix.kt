package com.paperweed.weedscanner.reference

import com.paperweed.weedscanner.*
import com.paperweed.weedscanner.guidance.*
import org.json.JSONArray
import org.json.JSONObject

/** The herbicide matrix (herbicide_rules.json): weed-type categories, cover thresholds and safety notes. */
class HerbicideMatrix(text: String) {
    private val database = JSONObject(text).also(::validateDatabase)

    fun recommend(
        monocotCount: Int,
        dicotCount: Int,
        totalCount: Int,
        surveyedGroundAreaM2: Double? = null,
        weedCanopyAreaM2: Double? = null,
        monocotAreaM2: Double? = null,
        dicotAreaM2: Double? = null,
    ): TreatmentRecommendation {
        val assessment = PreliminaryRecommendationEngine(
            densityThresholds = database.densityThresholdsOrNull(),
        ).assess(
            monocotCount = monocotCount,
            dicotCount = dicotCount,
            totalCount = totalCount,
            surveyedGroundAreaM2 = surveyedGroundAreaM2,
        )
        val rule = findRule(assessment.weedProfile)
        val activeIngredients = rule.optJSONArray("candidateActiveIngredients").toStringList()
        val typeBreakdown = if (assessment.weedProfile == "mixed") {
            listOf(
                buildTypeRecommendation(
                    ruleId = "monocot",
                    typeLabel = "Monocot (grass) weeds",
                    typeAreaM2 = monocotAreaM2,
                    surveyedGroundAreaM2 = surveyedGroundAreaM2,
                ),
                buildTypeRecommendation(
                    ruleId = "dicot",
                    typeLabel = "Dicot (broadleaf) weeds",
                    typeAreaM2 = dicotAreaM2,
                    surveyedGroundAreaM2 = surveyedGroundAreaM2,
                ),
            )
        } else {
            emptyList()
        }

        return TreatmentRecommendation(
            weedProfile = assessment.weedProfile,
            weedCanopyAreaM2 = weedCanopyAreaM2,
            surveyedGroundAreaM2 = surveyedGroundAreaM2,
            category = rule.optString("category", "Manual review"),
            outputWording = rule.optString("outputWording", "Review detection before choosing a treatment category."),
            activeIngredients = activeIngredients,
            requiredInputsBeforeProductOrRate = rule.optJSONArray("requiredInputsBeforeProductOrRate")
                .toStringList().ifEmpty { listOf("Field details and current product label.") },
            safetyGate = rule.optString("safetyGate", "Require label confirmation before rate."),
            typeBreakdown = typeBreakdown,
        ).asReferenceGuidance()
    }

    private fun buildTypeRecommendation(
        ruleId: String,
        typeLabel: String,
        typeAreaM2: Double?,
        surveyedGroundAreaM2: Double?,
    ): TypeRecommendation {
        val rule = findRule(ruleId)
        val activeIngredients = rule.optJSONArray("candidateActiveIngredients").toStringList()
        return TypeRecommendation(
            typeLabel = typeLabel,
            weedCanopyAreaM2 = typeAreaM2,
            surveyedGroundAreaM2 = surveyedGroundAreaM2,
            category = rule.optString("category", "Manual review"),
            outputWording = rule.optString("outputWording", "Review detection before choosing a treatment category."),
            activeIngredients = activeIngredients,
            requiredInputsBeforeProductOrRate = rule.optJSONArray("requiredInputsBeforeProductOrRate")
                .toStringList().ifEmpty { listOf("Field details and current product label.") },
            safetyGate = rule.optString("safetyGate", "Require label confirmation before rate."),
        )
    }

    private fun findRule(ruleId: String): JSONObject {
        val rules = database.getJSONArray("rules")
        for (index in 0 until rules.length()) {
            val rule = rules.getJSONObject(index)
            if (rule.optString("id") == ruleId) return rule
        }
        for (index in 0 until rules.length()) {
            val rule = rules.getJSONObject(index)
            if (rule.optString("id") == "unknown_or_low_confidence") return rule
        }
        return JSONObject()
    }
}

private fun validateDatabase(database: JSONObject) {
    requireCheckedFileHeader(database, "herbicide_rules.json")
    val sourceIds = database.optJSONArray("sources")?.let { list ->
        (0 until list.length()).map { list.getJSONObject(it) }.onEach { source ->
            require(source.optString("title").isNotBlank()) { "Source ${source.optString("id")} has no title." }
            require(source.optString("url").startsWith("https://")) { "Source ${source.optString("id")} needs an https link." }
        }.map { it.getString("id") }.toSet()
    }.orEmpty()
    fun requireKnown(ids: JSONArray?, where: String) = ids?.let { list ->
        (0 until list.length()).forEach { require(list.getString(it) in sourceIds) { "$where cites unknown source ${list.getString(it)}." } }
    }
    requireKnown(database.optJSONObject("coverageThresholds")?.optJSONArray("sourceIds"), "coverageThresholds")
    requireKnown(database.optJSONObject("carrierVolumeGuidance")?.optJSONArray("sourceIds"), "carrierVolumeGuidance")
    database.optJSONObject("noteSourceIds")?.let { notes -> notes.keys().forEach { requireKnown(notes.optJSONArray(it), it) } }
    require(database.optInt("version", 0) >= 2) { "Herbicide database version is missing or unsupported." }
    require(database.optString("purpose").isNotBlank()) { "Herbicide database purpose is required." }
    require(database.optString("globalSafetyNote").isNotBlank()) { "Global safety note is required." }
    require(database.optString("densityAssessmentNote").isNotBlank()) { "Density assessment note is required." }
    require(database.optString("regionScopeNote").isNotBlank()) { "Region scope note is required." }
    require(
        database.optJSONObject("coverageThresholds")?.optString("vineAgeCaveat")?.isNotBlank() == true,
    ) { "Coverage thresholds vine-age caveat is required." }
    require(database.optString("multiTypeTreatmentNote").isNotBlank()) { "Multi-type treatment note is required." }

    val tierExplanations = database.optJSONObject("coverageThresholds")?.optJSONObject("tierExplanations")
        ?: error("Coverage tier explanations are required.")
    val requiredTiers = setOf("not_calculated", "not_classified", "below_threshold", "within_threshold", "above_threshold")
    for (tierId in requiredTiers) {
        val explanation = tierExplanations.optJSONObject(tierId)
            ?: error("Coverage tier explanation '$tierId' is required.")
        require(explanation.optString("label").isNotBlank()) { "Coverage tier '$tierId' has no label." }
        require(explanation.optString("explanation").isNotBlank()) { "Coverage tier '$tierId' has no explanation." }
    }

    database.optJSONObject("carrierVolumeGuidance")?.let { guidance ->
        require((guidance.finiteDoubleOrNull("literPerSquareMeter") ?: -1.0) > 0.0) {
            "Carrier volume guidance must have a positive literPerSquareMeter."
        }
        require(guidance.optString("basis").isNotBlank()) { "Carrier volume guidance needs a basis." }
    }

    val rules = database.optJSONArray("rules") ?: error("Herbicide rules are required.")
    val ruleIds = mutableSetOf<String>()
    for (index in 0 until rules.length()) {
        val rule = rules.getJSONObject(index)
        val id = rule.optString("id")
        require(id.isNotBlank()) { "Rule at index $index has no id." }
        require(ruleIds.add(id)) { "Duplicate herbicide rule id: $id" }
        require(rule.optString("category").isNotBlank()) { "Rule $id has no category." }
        require(rule.optString("outputWording").isNotBlank()) { "Rule $id has no output wording." }
        require((rule.optJSONArray("requiredInputsBeforeProductOrRate")?.length() ?: 0) > 0) {
            "Rule $id has no requiredInputsBeforeProductOrRate checklist."
        }
    }
    require("unknown_or_low_confidence" in ruleIds) { "The fallback herbicide rule is required." }
    require("no_weeds_detected" in ruleIds) { "The no-weeds herbicide rule is required." }

    val ingredients = database.optJSONArray("activeIngredientMatrix")
        ?: error("Active ingredient matrix is required.")
    val ingredientNames = mutableSetOf<String>()
    for (index in 0 until ingredients.length()) {
        val ingredient = ingredients.getJSONObject(index)
        val name = ingredient.optString("activeIngredient")
        require(name.isNotBlank()) { "Active ingredient at index $index has no name." }
        require(ingredientNames.add(name.lowercase())) { "Duplicate active ingredient: $name" }
        require(ingredient.optJSONArray("sourceUrls")?.length() ?: 0 > 0) {
            "Active ingredient $name has no source URL."
        }
    }
}

private fun JSONObject.densityThresholdsOrNull(): WeedDensityThresholds? {
    val pressureRules = optJSONObject("pressureRules") ?: return null
    val lowMaximum = pressureRules.finiteDoubleOrNull("lowMaximumWeedsPerM2") ?: return null
    val mediumMaximum = pressureRules.finiteDoubleOrNull("mediumMaximumWeedsPerM2") ?: return null
    return runCatching { WeedDensityThresholds(lowMaximum, mediumMaximum) }.getOrNull()
}

private fun JSONObject.finiteDoubleOrNull(name: String): Double? {
    if (!has(name) || isNull(name)) return null
    return optDouble(name, Double.NaN).takeIf { it.isFinite() }
}

private fun org.json.JSONArray?.toStringList(): List<String> {
    if (this == null) return emptyList()
    return List(length()) { index -> optString(index) }.filter { it.isNotBlank() }
}
