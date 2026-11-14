package com.paperweed.weedscanner

import android.content.Context
import java.net.URI
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import org.json.JSONArray
import org.json.JSONObject

internal class VineyardScenarioStore(context: Context) {
    val catalog: VineyardScenarioCatalog? = runCatching {
        context.assets.open("vineyard_scenarios.json").bufferedReader().use { parseVineyardScenarios(it.readText()) }
    }.getOrNull()
}

internal fun vineyardScenarioChoices(): Map<VineyardAdviceField, Set<String>> = mapOf(
    VineyardAdviceField.VineAge to VineAge.entries.map { it.name }.toSet(),
    VineyardAdviceField.VineStage to VineGrowthStage.entries.map { it.name }.toSet(),
    VineyardAdviceField.Harvest to HarvestExpectation.entries.map { it.name }.toSet(),
    VineyardAdviceField.WeedProfile to DetectedWeedProfile.entries.map { it.name }.toSet(),
    VineyardAdviceField.Country to setOf("US", "Missing", "Other"),
    VineyardAdviceField.Region to setOf("CA", "ID", "MI", "NY", "OR", "PA", "WA", "Unknown", "OutsideScope"),
)

internal fun parseVineyardScenarios(text: String): VineyardScenarioCatalog {
    val json = JSONObject(text)
    require(json.getInt("schemaVersion") == 1)
    require(json.getString("reviewedCatalogSha256") == reviewedCatalogFingerprint(json))
    val reviewed = LocalDate.parse(json.requiredScenarioText("reviewedOn"))
    val reviewAfter = LocalDate.parse(json.requiredScenarioText("reviewAfter"))
    require(ChronoUnit.DAYS.between(reviewed, reviewAfter) in 1..90)
    val choices = vineyardScenarioChoices()
    val declared = json.getJSONObject("inputChoices")
    require(declared.keys().asSequence().toSet() == choices.keys.map { it.name }.toSet())
    choices.forEach { (field, values) -> require(declared.getJSONArray(field.name).scenarioStrings().toSet() == values) }
    val sourceIds = mutableSetOf<String>()
    val sourcesJson = json.getJSONArray("sources")
    val sources = (0 until sourcesJson.length()).map { index ->
        val source = sourcesJson.getJSONObject(index)
        val id = source.requiredScenarioText("id")
        require(sourceIds.add(id))
        val url = source.requiredScenarioText("url")
        val uri = URI(url)
        require(uri.scheme == "https" && uri.userInfo == null && uri.fragment == null && uri.host in setOf(
            "ipm.ucanr.edu", "pnwhandbooks.org", "www3.epa.gov", "www.epa.gov",
            "apps.cdpr.ca.gov", "www.cdpr.ca.gov", "www.oregon.gov", "agr.wa.gov", "pestreg.isda.idaho.gov", "www.michigan.gov", "extapps.dec.ny.gov", "www.paplants.pa.gov"))
        VineyardAdviceSource(id, source.requiredScenarioText("title"), url, source.requiredScenarioText("section"))
    }
    require(sources.isNotEmpty())
    fun JSONObject.references(): List<String> = getJSONArray("sourceIds").scenarioStrings().also {
        require(it.isNotEmpty() && sourceIds.containsAll(it))
    }
    val ids = mutableSetOf<String>()
    val rulesJson = json.getJSONArray("rules")
    val rules = (0 until rulesJson.length()).map { index ->
        val rule = rulesJson.getJSONObject(index)
        val id = rule.requiredScenarioText("id")
        require(ids.add(id))
        val priority = rule.get("priority")
        require(priority is Int && priority in 0..100)
        val conditions = rule.getJSONObject("whenAll")
        require(conditions.length() > 0)
        val parsed = conditions.keys().asSequence().associate { key ->
            val field = VineyardAdviceField.valueOf(key)
            field to conditions.getJSONArray(key).scenarioStrings().toSet().also { values ->
                require(values.isNotEmpty() && choices.getValue(field).containsAll(values))
            }
        }
        VineyardAdviceRule(id, VineyardAdviceTopic.valueOf(rule.requiredScenarioText("topic")), priority,
            parsed, rule.requiredScenarioText("text"), rule.references())
    }
    require(rules.map { it.topic }.toSet() == VineyardAdviceTopic.entries.toSet())
    val gaps = json.getJSONArray("unresolvedFacts")
    val gapIds = mutableSetOf<String>()
    val unresolved = (0 until gaps.length()).map { index -> gaps.getJSONObject(index).let { fact ->
        val id = fact.requiredScenarioText("id")
        require(gapIds.add(id))
        UnresolvedVineyardFact(id, fact.requiredScenarioText("text"), fact.references())
    } }
    require(unresolved.isNotEmpty())
    return VineyardScenarioCatalog(json.requiredScenarioText("version"), reviewed, reviewAfter, sources, rules, unresolved)
}

private fun JSONObject.requiredScenarioText(key: String): String = (get(key) as? String)
    ?.also { require(it.isNotBlank()) } ?: error("Missing scenario text: $key")

private fun JSONArray.scenarioStrings(): List<String> = (0 until length()).map { index ->
    (get(index) as? String)?.also { require(it.isNotBlank()) } ?: error("Expected scenario string")
}.also { require(it.distinct().size == it.size) }
