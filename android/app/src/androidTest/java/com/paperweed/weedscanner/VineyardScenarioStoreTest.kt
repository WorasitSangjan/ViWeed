package com.paperweed.weedscanner

import androidx.test.platform.app.InstrumentationRegistry
import com.paperweed.weedscanner.guidance.*
import com.paperweed.weedscanner.reference.*
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class VineyardScenarioStoreTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private fun json() = JSONObject(context.assets.open("vineyard_scenarios.json").bufferedReader().use { it.readText() })

    @Test fun bundledSourcesAndChoicesAreCompleteAndFingerprinted() {
        val catalog = parseVineyardScenarios(json().toString())
        assertEquals(30, catalog.rules.size)
        assertEquals(16, catalog.sources.size)
        assertEquals(6, catalog.unresolvedFacts.size)
        assertEquals(VineyardAdviceTopic.entries.toSet(), catalog.rules.map { it.topic }.toSet())
        assertTrue(catalog.sources.all { it.section.isNotBlank() })
    }

    @Test fun all6930InputCombinationsHaveOneSourcedNotePerTopicAndCorrectIngredientGroupChecks() {
        val catalog = ReferenceData.scenarioCatalog(context)!!
        val products = ReferenceData.productCatalog(context)!!
        val visited = mutableSetOf<String>()
        var combinations = 0
        for (age in VineAge.entries) for (stage in VineGrowthStage.entries)
            for (harvest in HarvestExpectation.entries) for (profile in DetectedWeedProfile.entries)
                // Every covered state (CA, ID, MI, NY, OR, PA, WA since 2026-11-09), one outside (TX) and missing answers.
                for ((country, state) in listOf("US" to "CA", "US" to "ID", "US" to "MI", "US" to "NY", "US" to "OR",
                    "US" to "PA", "US" to "WA", "US" to "", "US" to "TX", "" to "CA", "Canada" to "CA")) {
                    val answers = GrowerContext(age, stage, harvest, 1000, vineyardCountry = country, vineyardRegion = state)
                    val snapshot = answers.copy()
                    val report = catalog.assess(answers, profile, catalog.reviewedOn)
                    assertNull(report.error)
                    assertEquals(5, report.rules.size)
                    assertEquals(5, report.rules.map { it.topic }.distinct().size)
                    visited += report.rules.map { it.id }
                    assertEquals(snapshot, answers)
                    val (mono, dicot) = when (profile) {
                        DetectedWeedProfile.Grass -> 10 to 0
                        DetectedWeedProfile.Broadleaf -> 0 to 10
                        DetectedWeedProfile.Mixed -> 10 to 1
                        else -> 0 to 0
                    }
                    val references = products.assess(answers, mono, dicot, catalog.reviewedOn).assessments
                    assertTrue(references.none { it.status.name in setOf("Approved", "Suitable") })
                    if (profile == DetectedWeedProfile.Grass) assertTrue(references.none { it.product.weedGroup == ReferenceWeedGroup.Broadleaf })
                    if (profile == DetectedWeedProfile.Broadleaf) assertTrue(references.none { it.product.weedGroup == ReferenceWeedGroup.Grass })
                    if (profile in setOf(DetectedWeedProfile.None, DetectedWeedProfile.Unconfirmed) || country != "US" || state == "TX")
                        assertTrue(references.isEmpty())
                    combinations++
                }
        assertEquals(6930, combinations)
        assertEquals(catalog.rules.map { it.id }.toSet(), visited)
    }

    @Test fun corruptionOrUnknownConditionsAndMissingSourcesCannotBeSealedIntoAcceptance() {
        val mutations: List<(JSONObject) -> Unit> = listOf(
            { it.put("schemaVersion", 999) },
            { it.put("reviewAfter", "2028-01-01") },
            { it.getJSONObject("inputChoices").getJSONArray("VineAge").put("GuessAge") },
            { it.getJSONArray("rules").getJSONObject(0).getJSONObject("whenAll").put("PhoneGpsState", JSONArray().put("CA")) },
            { it.getJSONArray("rules").getJSONObject(0).getJSONObject("whenAll").put("VineAge", JSONArray().put("UnknownIsMature")) },
            { it.getJSONArray("rules").getJSONObject(0).put("topic", "ApproveProduct") },
            { it.getJSONArray("rules").getJSONObject(0).put("sourceIds", JSONArray()) },
            { it.getJSONArray("rules").getJSONObject(0).put("sourceIds", JSONArray().put("invented-source")) },
            { it.getJSONArray("sources").getJSONObject(0).put("url", "https://example.org/unsupported") },
            { it.getJSONArray("sources").getJSONObject(0).put("section", "") },
            { it.getJSONArray("unresolvedFacts").getJSONObject(0).put("text", "") },
        )
        mutations.forEachIndexed { index, mutate ->
            val value = json().also(mutate)
            value.put("reviewedCatalogSha256", reviewedCatalogFingerprint(value))
            assertTrue("Invalid scenario data $index accepted", runCatching { parseVineyardScenarios(value.toString()) }.isFailure)
        }
        val unreviewed = json().apply { getJSONArray("rules").getJSONObject(0).put("text", "Changed without review") }
        assertTrue(runCatching { parseVineyardScenarios(unreviewed.toString()) }.isFailure)
    }

    @Test fun unknownAndCombinedAnswersHaveTargetedChecksNotAssumptions() {
        val catalog = ReferenceData.scenarioCatalog(context)!!
        val unknown = GrowerContext(VineAge.Unknown, VineGrowthStage.Unknown, HarvestExpectation.Unknown,
            1000, vineyardCountry = "", vineyardRegion = "California")
        assertEquals(setOf("age-unknown", "stage-unknown", "harvest-unknown", "weed-unconfirmed", "location-country-missing"),
            catalog.assess(unknown, DetectedWeedProfile.Unconfirmed, catalog.reviewedOn).rules.map { it.id }.toSet())
        val active = unknown.copy(vineAge = VineAge.TwoYears, vineStage = VineGrowthStage.FruitDevelopment,
            harvest = HarvestExpectation.No, vineyardCountry = "US", vineyardRegion = "WA")
        val report = catalog.assess(active, DetectedWeedProfile.Mixed, catalog.reviewedOn)
        assertTrue(report.rules.any { it.id == "age-young-active" })
        assertTrue(report.rules.none { it.id == "age-young" })
        assertTrue(report.rules.single { it.topic == VineyardAdviceTopic.Harvest }.text.contains("does not prove nonbearing"))
        assertEquals("location-wa", report.rules.single { it.topic == VineyardAdviceTopic.Location }.id)
    }
}
