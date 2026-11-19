package com.paperweed.weedscanner

import com.paperweed.weedscanner.guidance.*
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class VineyardScenarioGuidanceTest {
    private val date = LocalDate.of(2026, 10, 20)
    private val answers = GrowerContext(VineAge.TwoYears, VineGrowthStage.FruitDevelopment,
        HarvestExpectation.Yes, 1000, vineyardCountry = "USA", vineyardRegion = "Oregon")
    private fun rule(id: String, topic: VineyardAdviceTopic, priority: Int = 10,
        conditions: Map<VineyardAdviceField, Set<String>> = mapOf(VineyardAdviceField.Country to setOf("US"))) =
        VineyardAdviceRule(id, topic, priority, conditions, id, listOf("source"))
    private val catalog = VineyardScenarioCatalog("test", date, date.plusDays(90), emptyList(),
        VineyardAdviceTopic.entries.map { rule(it.name, it) }, emptyList())

    @Test fun combinationRuleReplacesItsBaseNoteWithoutDuplicatingOrChangingAnswers() {
        val combined = rule("young-active", VineyardAdviceTopic.Age, 20, mapOf(
            VineyardAdviceField.VineAge to setOf("FirstYear", "TwoYears", "ThreeYears"),
            VineyardAdviceField.VineStage to setOf("BudbreakToFlowering", "FloweringToFruitSet", "FruitDevelopment")))
        val snapshot = answers.copy()
        val report = catalog.copy(rules = catalog.rules + combined).assess(answers, DetectedWeedProfile.Mixed, date)
        assertNull(report.error)
        assertEquals(5, report.rules.size)
        assertEquals("young-active", report.rules.first().id)
        assertEquals(snapshot, answers)
        assertEquals("Age", catalog.copy(rules = catalog.rules + combined)
            .assess(answers.copy(vineStage = VineGrowthStage.AfterHarvest), DetectedWeedProfile.Mixed, date).rules.first().id)
    }

    @Test fun unknownAnswersNeverSatisfySpecificYoungActiveOrHarvestConditions() {
        val unknown = answers.copy(vineAge = VineAge.Unknown, vineStage = VineGrowthStage.Unknown,
            harvest = HarvestExpectation.Unknown)
        val facts = unknown.scenarioFacts(DetectedWeedProfile.Unconfirmed)
        assertEquals("Unknown", facts[VineyardAdviceField.VineAge])
        assertEquals("Unknown", facts[VineyardAdviceField.VineStage])
        assertEquals("Unknown", facts[VineyardAdviceField.Harvest])
        assertEquals("Unconfirmed", facts[VineyardAdviceField.WeedProfile])
    }

    @Test fun countryAndRegionAreVineyardAnswersNotPhoneLocationOrPartialMatches() {
        for (country in listOf("US", "USA", "United States", "U.S."))
            assertEquals("OR", answers.copy(vineyardCountry = country).scenarioFacts(DetectedWeedProfile.Grass)[VineyardAdviceField.Region])
        for (country in listOf("", "Canada", "Australia", "US extra")) {
            val facts = answers.copy(vineyardCountry = country, vineyardRegion = "California").scenarioFacts(DetectedWeedProfile.Grass)
            assertEquals("Unknown", facts[VineyardAdviceField.Region])
            assertNotEquals("US", facts[VineyardAdviceField.Country])
        }
        // NY joined the covered states on 2026-11-08; TX is still outside them.
        assertEquals("OutsideScope", answers.copy(vineyardRegion = "TX").scenarioFacts(DetectedWeedProfile.Grass)[VineyardAdviceField.Region])
        assertEquals("Unknown", answers.copy(vineyardRegion = "OR / WA").scenarioFacts(DetectedWeedProfile.Grass)[VineyardAdviceField.Region])
    }

    @Test fun missingOrAmbiguousRulesReturnNoScenarioAdvice() {
        val missing = catalog.copy(rules = catalog.rules.drop(1)).assess(answers, DetectedWeedProfile.Mixed, date)
        assertNotNull(missing.error)
        assertTrue(missing.rules.isEmpty())
        val duplicate = catalog.copy(rules = catalog.rules + rule("duplicate-age", VineyardAdviceTopic.Age))
            .assess(answers, DetectedWeedProfile.Mixed, date)
        assertNotNull(duplicate.error)
        assertTrue(duplicate.rules.isEmpty())
    }

    @Test fun outdatedFutureDateAndUnknownVersionDoNotReuseAdvice() {
        for (day in listOf(date.minusDays(1), date.plusDays(91))) {
            val report = catalog.assess(answers, DetectedWeedProfile.Mixed, day)
            assertNotNull(report.error)
            assertTrue(report.rules.isEmpty())
        }
        assertTrue(catalog.assess(answers.copy(guidanceVersion = 999), DetectedWeedProfile.Mixed, date).rules.isEmpty())
        assertNull(catalog.assess(answers, DetectedWeedProfile.Mixed, date.plusDays(90)).error)
    }
}
