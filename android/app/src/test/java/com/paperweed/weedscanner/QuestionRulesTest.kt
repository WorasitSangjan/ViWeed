package com.paperweed.weedscanner

import com.paperweed.weedscanner.guidance.*
import com.paperweed.weedscanner.reference.*
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestionRulesTest {
    private val today = LocalDate.of(2026, 11, 8)
    private fun rule(id: String, field: ScenarioField, values: Set<String>, effect: ScenarioEffect) =
        ProductScenarioRule(id, field, ScenarioOperator.In, values, effect, "message $id", "PDF p 1")
    private val use = ProductUseReference(ReferenceUse.DirectedGrapeWeeds, "Use", "Section", null, null, emptySet(),
        rules = listOf(
            rule("stony", ScenarioField.Soil, setOf("Stony"), ScenarioEffect.Conflict),
            rule("sandy", ScenarioField.Soil, setOf("Sandy"), ScenarioEffect.Check),
            rule("sleeve", ScenarioField.Sleeve, setOf("No"), ScenarioEffect.Conflict),
            rule("table", ScenarioField.GrapeType, setOf("Table", "Juice"), ScenarioEffect.Conflict),
            rule("tall", ScenarioField.WeedHeight, setOf("ThreeToSix", "Over6"), ScenarioEffect.Check),
        ),
        applicationNotes = listOf(LabelUseNote("Note", "PDF p 1")))
    private val product = ProductReference("p", "Name", "1-1", "Ingredient", "Formulation", ReferenceWeedGroup.Broadleaf,
        LocalDate.of(2026, 1, 1), "https://www3.epa.gov/x.pdf", "https://www3.epa.gov/y", LabelCurrency.LatestListed,
        listOf(use), "ingredient")
    private val catalog = ProductReferenceCatalog("t", LocalDate.of(2026, 10, 20), LocalDate.of(2027, 1, 18), listOf(product))
    private fun context(age: VineAge = VineAge.FiveOrMore, soil: SoilType = SoilType.Unknown, sleeve: VineSleeve = VineSleeve.Unknown,
        grape: GrapeType = GrapeType.Unknown, height: WeedHeight = WeedHeight.Unknown) =
        GrowerContext(age, VineGrowthStage.BeforeBudbreak, HarvestExpectation.Yes, 1L, vineyardCountry = "US", vineyardRegion = "CA",
            soil = soil, sleeve = sleeve, grapeType = grape, weedHeight = height)
    private fun matched(c: GrowerContext) = catalog.assess(c, 0, 3, today).assessments.single().matchedRuleIds.toSet()

    @Test fun unansweredQuestionsMatchNoRule() = assertEquals(emptySet<String>(), matched(context()))

    @Test fun soilAnswersMatchTheirRules() {
        assertEquals(setOf("stony"), matched(context(soil = SoilType.Stony)))
        assertEquals(setOf("sandy"), matched(context(soil = SoilType.Sandy)))
        assertEquals(emptySet<String>(), matched(context(soil = SoilType.LoamOrClay)))
    }

    @Test fun sleeveOnlyCountsForThirdYearVines() {
        assertEquals(setOf("sleeve"), matched(context(age = VineAge.ThreeYears, sleeve = VineSleeve.No)))
        assertEquals(emptySet<String>(), matched(context(age = VineAge.ThreeYears, sleeve = VineSleeve.Yes)))
        assertEquals(emptySet<String>(), matched(context(age = VineAge.FiveOrMore, sleeve = VineSleeve.No)))
    }

    @Test fun grapeTypeAndWeedHeightMatch() {
        assertEquals(setOf("table"), matched(context(grape = GrapeType.Table)))
        assertEquals(emptySet<String>(), matched(context(grape = GrapeType.Wine)))
        assertEquals(setOf("tall"), matched(context(height = WeedHeight.Over6)))
        assertEquals(emptySet<String>(), matched(context(height = WeedHeight.Under3)))
    }

    @Test fun aConflictingAnswerMovesTheUseToConflicts() {
        val status = catalog.assess(context(soil = SoilType.Stony), 0, 3, today).assessments.single().status
        assertEquals(ProductCheckStatus.ConflictsWithAnswers, status)
        assertTrue(catalog.assess(context(soil = SoilType.Sandy), 0, 3, today).assessments.single().status
            != ProductCheckStatus.ConflictsWithAnswers)
    }
}
