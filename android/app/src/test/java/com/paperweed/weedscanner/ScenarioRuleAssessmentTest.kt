package com.paperweed.weedscanner

import com.paperweed.weedscanner.guidance.*
import com.paperweed.weedscanner.reference.*
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScenarioRuleAssessmentTest {
    private val today = LocalDate.of(2026, 10, 19)
    private val answers = GrowerContext(
        VineAge.FourYears, VineGrowthStage.FruitDevelopment, HarvestExpectation.Yes, 1000,
        vineyardCountry = "United States", vineyardRegion = "CA",
    )
    private val reviewedSection = "Reviewed synthetic fixture section"
    private val notes = listOf(LabelUseNote("Fixture application details still require confirmation.", reviewedSection))

    private fun rule(
        id: String,
        field: ScenarioField? = null,
        values: Set<String> = emptySet(),
        operator: ScenarioOperator = ScenarioOperator.In,
        effect: ScenarioEffect = ScenarioEffect.Check,
        message: String = "Fixture restriction: $id",
    ) = ProductScenarioRule(id, field, operator, values, effect, message, reviewedSection)

    private fun use(
        rules: List<ProductScenarioRule> = listOf(rule("always-check")),
        applicationNotes: List<LabelUseNote> = notes,
        purpose: ReferencePurpose = ReferencePurpose.EmergedWeeds,
    ) = ProductUseReference(
        type = ReferenceUse.DirectedGrapeWeeds,
        title = "Synthetic directed-grape reference",
        labelSection = reviewedSection,
        minimumEstablishedYears = null,
        preharvestDays = null,
        labelStates = emptySet(),
        purpose = purpose,
        rules = rules,
        applicationNotes = applicationNotes,
    )

    private fun catalog(
        uses: List<ProductUseReference> = listOf(use()),
        group: ReferenceWeedGroup = ReferenceWeedGroup.GrassAndBroadleaf,
    ) = ProductReferenceCatalog(
        version = "synthetic-rules-test",
        reviewedOn = today,
        reviewAfter = today.plusDays(90),
        products = listOf(ProductReference(
            id = "synthetic-product", name = "Synthetic product", epaRegistration = "1-2",
            ingredient = "Fixture ingredient", formulation = "Fixture formulation", weedGroup = group,
            labelAcceptedOn = today.minusYears(1), labelUrl = "https://www3.epa.gov/fixture.pdf",
            productUrl = "https://nufarm.com/", currency = LabelCurrency.LatestListed, uses = uses,
        )),
        targetStates = setOf("CA", "OR", "WA"),
    )

    private fun assess(rules: List<ProductScenarioRule>, context: GrowerContext = answers) =
        catalog(listOf(use(rules))).assess(context, 1, 1, today).assessments.single()

    @Test fun sourceBackedAgeStageAndHarvestRulesMatchInAndNotInSets() {
        val cases = listOf(
            Triple(ScenarioField.VineAge, setOf("FirstYear", "TwoYears"),
                VineAge.entries.map { it.name to answers.copy(vineAge = it) }),
            Triple(ScenarioField.VineStage, setOf("BeforeBudbreak", "AfterHarvest"),
                VineGrowthStage.entries.map { it.name to answers.copy(vineStage = it) }),
            Triple(ScenarioField.Harvest, setOf("No", "Unknown"),
                HarvestExpectation.entries.map { it.name to answers.copy(harvest = it) }),
        )
        for ((field, values, contexts) in cases) for (operator in ScenarioOperator.entries) {
            for (effect in ScenarioEffect.entries) for ((value, context) in contexts) {
                val restriction = rule("field-rule", field, values, operator, effect)
                val result = assess(listOf(restriction), context)
                val matches = if (operator == ScenarioOperator.In) value in values else
                    value !in values && value != "Unknown" && !(field == ScenarioField.VineAge && value == "Mixed")
                val label = "$field $operator $effect $value"
                assertEquals(label, if (matches) listOf(restriction.id) else emptyList<String>(), result.matchedRuleIds)
                assertEquals(label, matches, restriction.message in result.reasons)
                assertEquals(label,
                    if (matches && effect == ScenarioEffect.Conflict) ProductCheckStatus.ConflictsWithAnswers
                    else if (matches && effect == ScenarioEffect.Review) ProductCheckStatus.NeedsLabelReview
                    else ProductCheckStatus.NeedsChecks, result.status)
                assertEquals(reviewedSection, result.use.rules.single().sourceSection)
                assertEquals(notes, result.use.applicationNotes)
            }
        }
    }

    @Test fun stateRulesUseCanonicalCodesAndDoNotMatchOtherSupportedStates() {
        for (operator in ScenarioOperator.entries) for (effect in ScenarioEffect.entries) {
            val restriction = rule("state-rule", ScenarioField.State, setOf("CA", "WA"), operator, effect)
            for ((region, code) in listOf(" California " to "CA", "or" to "OR", "Washington" to "WA")) {
                val result = assess(listOf(restriction), answers.copy(vineyardRegion = region))
                val matches = if (operator == ScenarioOperator.In) code in restriction.values else code !in restriction.values
                assertEquals("$operator $effect $region", matches, restriction.id in result.matchedRuleIds)
                assertEquals(matches, restriction.message in result.reasons)
                assertEquals(if (matches && effect == ScenarioEffect.Conflict) ProductCheckStatus.ConflictsWithAnswers
                else if (matches && effect == ScenarioEffect.Review) ProductCheckStatus.NeedsLabelReview
                else ProductCheckStatus.NeedsChecks, result.status)
            }
        }
    }

    @Test fun unknownStateNeverSatisfiesNotInOrClaimsAKnownStateMatch() {
        for (region in listOf("", "Unknown", "California county", "CA / OR")) {
            for (effect in ScenarioEffect.entries) {
                val rules = listOf(
                    rule("not-ca", ScenarioField.State, setOf("CA"), ScenarioOperator.NotIn, effect),
                    rule("not-unknown", ScenarioField.State, setOf("Unknown"), ScenarioOperator.NotIn, effect),
                    rule("in-ca", ScenarioField.State, setOf("CA"), effect = effect),
                    rule("unknown-state", ScenarioField.State, setOf("Unknown")),
                )
                val report = catalog(listOf(use(rules))).assess(answers.copy(vineyardRegion = region), 1, 1, today)
                val result = report.assessments.single()
                assertEquals(region, listOf("unknown-state"), result.matchedRuleIds)
                assertEquals(listOf(rules.last().message), result.reasons)
                assertEquals(ProductCheckStatus.NeedsChecks, result.status)
                assertTrue(report.message.contains("unverified"))
            }
        }
    }

    @Test fun nullFieldAlwaysMatchesWithAnEmptyValueSet() {
        for (effect in ScenarioEffect.entries) {
            val restriction = rule("always", effect = effect)
            val unknown = answers.copy(vineAge = VineAge.Unknown, vineStage = VineGrowthStage.Unknown,
                harvest = HarvestExpectation.Unknown, vineyardRegion = "")
            for (context in listOf(answers, unknown)) {
                val result = assess(listOf(restriction), context)
                assertEquals(listOf("always"), result.matchedRuleIds)
                assertEquals(listOf(restriction.message), result.reasons)
                assertEquals(if (effect == ScenarioEffect.Conflict) ProductCheckStatus.ConflictsWithAnswers
                else if (effect == ScenarioEffect.Review) ProductCheckStatus.NeedsLabelReview
                else ProductCheckStatus.NeedsChecks, result.status)
            }
        }
    }

    @Test fun matchedRuleIdsTraceOnlyMatchingRulesEvenWhenMessagesAreShared() {
        val sharedMessage = "Shared fixture restriction"
        val rules = listOf(
            rule("always", message = sharedMessage),
            rule("unmatched-age", ScenarioField.VineAge, setOf("FirstYear"), effect = ScenarioEffect.Conflict),
            rule("ca-conflict", ScenarioField.State, setOf("CA"), effect = ScenarioEffect.Conflict, message = sharedMessage),
            rule("harvest-check", ScenarioField.Harvest, setOf("Yes")),
        )
        val result = assess(rules)
        assertEquals(ProductCheckStatus.ConflictsWithAnswers, result.status)
        assertEquals(listOf("always", "ca-conflict", "harvest-check"), result.matchedRuleIds)
        assertEquals(listOf(sharedMessage, rules.last().message), result.reasons)
        assertEquals(rules, result.use.rules)
    }

    @Test fun noMatchingRulesStillLeavesTheUseUnverified() {
        val result = assess(listOf(rule("young-only", ScenarioField.VineAge, setOf("FirstYear"))))
        assertEquals(ProductCheckStatus.NeedsChecks, result.status)
        assertTrue(result.matchedRuleIds.isEmpty())
        assertTrue(result.reasons.isEmpty())
    }

    @Test fun unknownFactsRemainUnverifiedAcrossEverySupportedStateAndMissingLocation() {
        val rules = listOf(
            rule("unknown-age", ScenarioField.VineAge, setOf("Unknown")),
            rule("unknown-stage", ScenarioField.VineStage, setOf("Unknown")),
            rule("unknown-harvest", ScenarioField.Harvest, setOf("Unknown")),
            rule("unknown-state", ScenarioField.State, setOf("Unknown")),
        )
        for (state in listOf("CA", "OR", "WA", "")) {
            val context = answers.copy(vineAge = VineAge.Unknown, vineStage = VineGrowthStage.Unknown,
                harvest = HarvestExpectation.Unknown, vineyardRegion = state)
            val result = assess(rules, context)
            assertEquals(ProductCheckStatus.NeedsChecks, result.status)
            assertEquals(rules.take(if (state.isEmpty()) 4 else 3).map { it.id }, result.matchedRuleIds)
            assertEquals(result.matchedRuleIds.map { id -> rules.single { it.id == id }.message }, result.reasons)
        }
    }

    @Test fun unsupportedTargetStatesHaveNoLocalAssessments() {
        for (state in listOf("NY", "New York", "NV", "Texas")) {
            val report = catalog().assess(answers.copy(vineyardRegion = state), 1, 1, today)
            assertTrue(state, report.assessments.isEmpty())
            assertTrue(report.message.contains("No local assessment"))
        }
        for (state in listOf("CA", "California", "OR", "Oregon", "WA", "Washington")) {
            val report = catalog().assess(answers.copy(vineyardRegion = state), 1, 1, today)
            assertEquals(state, ProductCheckStatus.NeedsChecks, report.assessments.single().status)
            assertTrue(report.message.contains("unverified"))
        }
    }

    @Test fun bothWeedGroupMatchesEitherDetectionWithoutDuplicatingTheUse() {
        val both = catalog()
        for ((grass, broadleaf) in listOf(1 to 0, 0 to 1, 2 to 3, -1 to 2, 2 to -1)) {
            val result = both.assess(answers, grass, broadleaf, today).assessments.single()
            assertEquals(ReferenceWeedGroup.GrassAndBroadleaf, result.product.weedGroup)
            assertEquals(ProductCheckStatus.NeedsChecks, result.status)
        }
        for ((grass, broadleaf) in listOf(0 to 0, -1 to -2, 0 to -1)) {
            assertTrue(both.assess(answers, grass, broadleaf, today).assessments.isEmpty())
        }
        assertTrue(catalog(group = ReferenceWeedGroup.Grass).assess(answers, 0, 1, today).assessments.isEmpty())
        assertTrue(catalog(group = ReferenceWeedGroup.Broadleaf).assess(answers, 1, 0, today).assessments.isEmpty())
    }

    @Test fun beforeEmergenceRemainsASeparatePurposeNotControlOfDetectedWeeds() {
        val emerged = use()
        val residual = use(purpose = ReferencePurpose.BeforeEmergence).copy(
            type = ReferenceUse.ResidualGrapeWeeds, title = "Synthetic residual-grape reference",
        )
        val report = catalog(listOf(emerged, residual)).assess(answers, 2, 3, today)
        assertEquals(2, report.assessments.size)
        val emergedResult = report.assessments.single { it.use.type == ReferenceUse.DirectedGrapeWeeds }
        val residualResult = report.assessments.single { it.use.type == ReferenceUse.ResidualGrapeWeeds }
        assertEquals(ReferencePurpose.EmergedWeeds, emergedResult.use.purpose)
        assertEquals(ReferencePurpose.BeforeEmergence, residualResult.use.purpose)
        assertTrue(residualResult.use.purpose.label.contains("not control of the weeds detected"))
        assertFalse(residualResult.use.purpose == ReferencePurpose.BeforeAndAfterEmergence)
        assertTrue(report.assessments.all { it.status == ProductCheckStatus.NeedsChecks })
    }

    @Test fun missingRulesOrApplicationNotesFailClosedBeforeEvaluatingConflicts() {
        val conflict = rule("otherwise-conflicts", effect = ScenarioEffect.Conflict)
        val incomplete = listOf(
            use(rules = emptyList()),
            use(rules = listOf(conflict), applicationNotes = emptyList()),
            use(rules = emptyList(), applicationNotes = emptyList()),
        )
        for (reference in incomplete) {
            val result = catalog(listOf(reference)).assess(answers, 1, 1, today).assessments.single()
            assertEquals(ProductCheckStatus.NeedsLabelReview, result.status)
            assertTrue(result.matchedRuleIds.isEmpty())
            assertTrue(result.reasons.any { it.contains("missing") && it.contains("No use assessment") })
            assertFalse(conflict.message in result.reasons)
        }
        assertEquals(ProductCheckStatus.ConflictsWithAnswers, assess(listOf(conflict)).status)
    }
}
