package com.paperweed.weedscanner.guidance

import com.paperweed.weedscanner.reference.*
import java.time.LocalDate

internal enum class VineyardAdviceTopic { Age, Stage, Harvest, Weed, Location }
internal enum class VineyardAdviceField { VineAge, VineStage, Harvest, WeedProfile, Country, Region }
internal data class VineyardAdviceSource(val id: String, val title: String, val url: String, val section: String)
internal data class VineyardAdviceRule(
    val id: String,
    val topic: VineyardAdviceTopic,
    val priority: Int,
    val conditions: Map<VineyardAdviceField, Set<String>>,
    val text: String,
    val sourceIds: List<String>,
)
internal data class UnresolvedVineyardFact(val id: String, val text: String, val sourceIds: List<String>)
internal data class VineyardScenarioCatalog(
    val version: String,
    val reviewedOn: LocalDate,
    val reviewAfter: LocalDate,
    val sources: List<VineyardAdviceSource>,
    val rules: List<VineyardAdviceRule>,
    val unresolvedFacts: List<UnresolvedVineyardFact>,
)
internal data class VineyardScenarioReport(
    val rules: List<VineyardAdviceRule> = emptyList(),
    val error: String? = null,
)

internal fun VineyardScenarioCatalog.assess(
    answers: GrowerContext,
    profile: DetectedWeedProfile,
    today: LocalDate,
): VineyardScenarioReport {
    if (answers.guidanceVersion != 1) return VineyardScenarioReport(error =
        "Review and save your vineyard answers again before viewing scenario guidance.")
    if (today < reviewedOn || today > reviewAfter) return VineyardScenarioReport(error =
        "Scenario guidance needs a source review, or the phone date is incorrect. Update ViWeed before relying on these checks.")
    val facts = answers.scenarioFacts(profile)
    val selected = VineyardAdviceTopic.entries.map { topic ->
        val matches = rules.filter { rule -> rule.topic == topic &&
            rule.conditions.all { (field, values) -> facts.getValue(field) in values } }
        val highest = matches.maxOfOrNull { it.priority }
        // A gap or equally specific rules cannot silently pick arbitrary advice.
        matches.filter { it.priority == highest }.singleOrNull()
            ?: return VineyardScenarioReport(error = "This answer combination needs a guidance review. No scenario advice has been selected.")
    }
    return VineyardScenarioReport(selected)
}

internal fun GrowerContext.scenarioFacts(profile: DetectedWeedProfile): Map<VineyardAdviceField, String> {
    val country = when {
        vineyardCountry.isBlank() -> "Missing"
        isUnitedStates(vineyardCountry) -> "US"
        else -> "Other"
    }
    val state = usStateCode(vineyardRegion)
    val region = when {
        country == "US" && vineyardRegion == VineyardLocation.AnotherUsState.region -> "OutsideScope"
        country != "US" || state == null -> "Unknown"
        state in setOf("CA", "ID", "MI", "NY", "OR", "PA", "WA") -> state
        else -> "OutsideScope"
    }
    return mapOf(VineyardAdviceField.VineAge to vineAge.name, VineyardAdviceField.VineStage to vineStage.name,
        VineyardAdviceField.Harvest to harvest.name, VineyardAdviceField.WeedProfile to profile.name,
        VineyardAdviceField.Country to country, VineyardAdviceField.Region to region)
}
