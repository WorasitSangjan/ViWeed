package com.paperweed.weedscanner

import com.paperweed.weedscanner.guidance.*
import com.paperweed.weedscanner.reference.*
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductReferenceAssessmentTest {
    private val today = LocalDate.of(2026, 10, 19)
    private val answers = GrowerContext(VineAge.FirstYear, VineGrowthStage.BudbreakToFlowering,
        HarvestExpectation.Yes, 1000, vineyardCountry = "United States", vineyardRegion = "California")
    private fun use(type: ReferenceUse) = ProductUseReference(type, type.name, "Reviewed section",
        if (type == ReferenceUse.GrapeGrassControl) null else 3,
        when (type) { ReferenceUse.GrapeGrassControl -> 50; ReferenceUse.CaliforniaNonDormantGrapeWeeds -> 14; else -> null },
        if (type == ReferenceUse.CaliforniaNonDormantGrapeWeeds) setOf("CA") else emptySet(),
        rules = fixtureRules(type),
        applicationNotes = listOf(LabelUseNote("Fixture application details require label confirmation.", "Reviewed section")))

    // Explicit fixtures preserve the former Fusilade / Goal checks without loading Android assets.
    private fun fixtureRules(type: ReferenceUse): List<ProductScenarioRule> = when (type) {
        ReferenceUse.GrapeGrassControl -> listOf(
            ProductScenarioRule("grass-species", null, ScenarioOperator.In, emptySet(), ScenarioEffect.Check,
                "A grass detection does not identify the species or confirm label coverage.", "Reviewed grass-control section"),
            ProductScenarioRule("grass-ny-counties", ScenarioField.State, ScenarioOperator.In, setOf("NY"), ScenarioEffect.Check,
                "Confirm the county: use is prohibited in Nassau and Suffolk counties.", "Reviewed county restrictions"),
        )
        ReferenceUse.DormantGrapeWeeds -> listOf(
            ProductScenarioRule("dormant-active-growth", ScenarioField.VineStage, ScenarioOperator.In,
                setOf("BudbreakToFlowering", "FloweringToFruitSet", "FruitDevelopment"), ScenarioEffect.Conflict,
                "Active vine growth conflicts with the dormant-only weed-control use.", "Reviewed dormant-grape section"),
            ProductScenarioRule("dormancy-unconfirmed", ScenarioField.VineStage, ScenarioOperator.In,
                setOf("BeforeBudbreak", "AfterHarvest", "Unknown"), ScenarioEffect.Check,
                "The reported stage is not enough to confirm actual dormancy; inspect buds and remaining foliage.",
                "Reviewed dormant-grape section"),
            ProductScenarioRule("dormant-young-vines", ScenarioField.VineAge, ScenarioOperator.In,
                setOf("FirstYear", "TwoYears"), ScenarioEffect.Check,
                "Vines under three years require the label exception and protection at least 3 ft above the soil.",
                "Reviewed dormant-grape young-vine exception"),
        )
        ReferenceUse.CaliforniaNonDormantGrapeWeeds -> listOf(
            ProductScenarioRule("non-dormant-before-bloom", ScenarioField.VineStage, ScenarioOperator.In,
                setOf("BeforeBudbreak", "BudbreakToFlowering"), ScenarioEffect.Conflict,
                "The non-dormant use requires bloom to be complete; the reported stage is too early.",
                "Reviewed California non-dormant section"),
            ProductScenarioRule("non-dormant-bloom-unconfirmed", ScenarioField.VineStage, ScenarioOperator.In,
                setOf("FloweringToFruitSet", "Unknown"), ScenarioEffect.Check,
                "Confirm that bloom is fully complete before considering this use.", "Reviewed California non-dormant section"),
            ProductScenarioRule("non-dormant-young-vines", ScenarioField.VineAge, ScenarioOperator.In,
                setOf("FirstYear", "TwoYears"), ScenarioEffect.Check,
                "Vines under three years require the label's grow-tube protection exception.",
                "Reviewed California non-dormant young-vine exception"),
        )
        else -> error("No legacy fixture rules for $type")
    }
    private fun product(group: ReferenceWeedGroup, vararg uses: ReferenceUse) = ProductReference(
        group.name, group.name, "1-2", "ingredient", "EC", group, today.minusYears(1),
        "https://www3.epa.gov/label.pdf", "https://nufarm.com/", LabelCurrency.ReferenceSnapshot, uses.map { use(it) })
    private val catalog = ProductReferenceCatalog("test", today, today.plusDays(90), listOf(
        product(ReferenceWeedGroup.Grass, ReferenceUse.GrapeGrassControl),
        product(ReferenceWeedGroup.Broadleaf, ReferenceUse.DormantGrapeWeeds, ReferenceUse.CaliforniaNonDormantGrapeWeeds)))
    private fun rows(context: GrowerContext = answers) = catalog.assess(context, 3, 4, today).assessments

    @Test fun jurisdictionAliasesAreExactNotSubstringMatches() {
        for (value in listOf("US", " U.S. ", "USA", "United States", "United States of America")) assertTrue(isUnitedStates(value))
        for (value in listOf("Australia", "Canada", "", "US Virgin Islands", "United States extra")) assertFalse(isUnitedStates(value))
        assertEquals("CA", usStateCode(" California "))
        assertEquals("OR", usStateCode("or"))
        assertEquals("NC", usStateCode("north   carolina"))
        assertEquals(null, usStateCode("CA / OR"))
        assertEquals(null, usStateCode("California county"))
    }

    @Test fun missingOrUnsupportedCountryCannotBorrowUSReferences() {
        for (country in listOf("", "Canada", "Australia")) {
            assertTrue(catalog.assess(answers.copy(vineyardCountry = country), 3, 4, today).assessments.isEmpty())
        }
        assertTrue(catalog.assess(answers.copy(guidanceVersion = 999), 3, 4, today).assessments.isEmpty())
    }

    @Test fun missingStateKeepsCaliforniaUseUnconfirmedNotApprovedOrExcluded() {
        val value = rows(answers.copy(vineyardRegion = "", vineStage = VineGrowthStage.FruitDevelopment))
            .single { it.use.type == ReferenceUse.CaliforniaNonDormantGrapeWeeds }
        assertEquals(ProductCheckStatus.NeedsChecks, value.status)
        assertTrue(value.reasons.any { it.contains("state must be confirmed") })
    }

    @Test fun californiaWeedUseIsNotGeneralizedToOregonSuckerControl() {
        val value = rows(answers.copy(vineyardRegion = "Oregon", vineStage = VineGrowthStage.FruitDevelopment))
            .single { it.use.type == ReferenceUse.CaliforniaNonDormantGrapeWeeds }
        assertEquals(ProductCheckStatus.ConflictsWithAnswers, value.status)
        assertTrue(value.reasons.any { it.contains("not OR") })
    }

    @Test fun dormantAndNonDormantReferencesHaveIndependentTimingChecks() {
        val values = rows()
        assertEquals(2, values.count { it.status == ProductCheckStatus.ConflictsWithAnswers })
        val flowering = rows(answers.copy(vineStage = VineGrowthStage.FloweringToFruitSet))
            .single { it.use.type == ReferenceUse.CaliforniaNonDormantGrapeWeeds }
        assertEquals(ProductCheckStatus.NeedsChecks, flowering.status)
        assertTrue(flowering.reasons.any { it.contains("bloom is fully complete") })
        for (stage in listOf(VineGrowthStage.BeforeBudbreak, VineGrowthStage.AfterHarvest)) {
            val value = rows(answers.copy(vineStage = stage)).single { it.use.type == ReferenceUse.DormantGrapeWeeds }
            assertEquals(ProductCheckStatus.NeedsChecks, value.status)
            assertTrue(value.reasons.any { it.contains("not enough") })
        }
    }

    @Test fun youngVinesRequireExceptionsRatherThanAutomaticExclusion() {
        val values = rows(answers.copy(vineStage = VineGrowthStage.FruitDevelopment))
        assertTrue(values.single { it.use.type == ReferenceUse.DormantGrapeWeeds }.reasons.any { it.contains("at least 3 ft") })
        assertTrue(values.single { it.use.type == ReferenceUse.CaliforniaNonDormantGrapeWeeds }.reasons.any { it.contains("grow-tube") })
        for (age in listOf(VineAge.Unknown, VineAge.Mixed)) {
            assertTrue(rows(answers.copy(vineAge = age)).filter { it.use.minimumEstablishedYears != null }
                .all { row -> row.reasons.any { it.contains("replacement vines") } })
        }
    }

    @Test fun harvestPlansNeverConfirmPHIOrNonbearingStatus() {
        for (harvest in HarvestExpectation.entries) {
            val values = rows(answers.copy(harvest = harvest))
            assertTrue(values.first().reasons.any { it.contains("50") })
            assertTrue(values.last().reasons.any { it.contains("14") })
            assertTrue(values.none { it.status.label.contains("Suitable") })
        }
    }

    @Test fun futureOrExpiredReviewRequiresNewLabelReview() {
        for (date in listOf(today.minusDays(1), today.plusDays(91))) {
            assertTrue(catalog.assess(answers, 3, 4, date).assessments.all { it.status == ProductCheckStatus.NeedsLabelReview })
        }
        assertTrue(catalog.assess(answers, 3, 4, today.plusDays(90)).assessments.none { it.status == ProductCheckStatus.NeedsLabelReview })
    }

    @Test fun specimenReviewCannotBeClearedByFavorableVineyardAnswers() {
        val base = catalog.products.first()
        val review = ProductScenarioRule("specimen-gap", null, ScenarioOperator.In, emptySet(), ScenarioEffect.Review,
            "Confirm a grape use on the exact marketed label.", "Compared specimen and federal master")
        val reference = base.copy(uses = listOf(base.uses.first().copy(rules = base.uses.first().rules + review)))
        val reviewed = catalog.copy(products = listOf(reference))
        for (age in VineAge.entries) for (stage in VineGrowthStage.entries) for (harvest in HarvestExpectation.entries) {
            val row = reviewed.assess(answers.copy(vineAge = age, vineStage = stage, harvest = harvest), 2, 0, today)
                .assessments.single()
            assertEquals(ProductCheckStatus.NeedsLabelReview, row.status)
            assertTrue(row.reasons.contains(review.message))
            assertTrue(row.reasons.any { it.contains("50") })
            assertTrue(row.matchedRuleIds.contains(review.id))
            // Only the review warning leads; the routine checks follow it.
            assertEquals(1, row.warningCount)
            assertEquals(review.message, row.reasons.first())
        }
    }

    @Test fun definiteConflictRemainsVisibleAlongsideLabelReview() {
        val base = catalog.products.last()
        val use = base.uses.first()
        val review = ProductScenarioRule("specimen-gap", null, ScenarioOperator.In, emptySet(), ScenarioEffect.Review,
            "The marketed label needs review.", "Reviewed comparison")
        val checked = catalog.copy(products = listOf(base.copy(uses = listOf(use.copy(rules = use.rules + review)))))
        val row = checked.assess(answers, 0, 2, today).assessments.single()
        assertEquals(ProductCheckStatus.ConflictsWithAnswers, row.status)
        assertTrue(row.reasons.contains(review.message))
        assertTrue(row.reasons.any { it.contains("Active vine growth") })
        assertEquals(2, row.warningCount)
        assertEquals(setOf("Active vine growth conflicts with the dormant-only weed-control use.", review.message),
            row.reasons.take(row.warningCount).toSet())
    }

    @Test fun plainChecksAreNotWarnings() {
        val row = rows().first { it.status == ProductCheckStatus.NeedsChecks }
        assertEquals(0, row.warningCount)
        assertEquals(0, row.prominentReasonCount())
    }

    @Test fun staleCatalogLeadsWithItsSingleWarning() {
        val row = catalog.assess(answers, 3, 4, today.plusDays(91)).assessments.first()
        assertEquals(1, row.warningCount)
        assertEquals(1, row.prominentReasonCount())
    }

    @Test fun weedGroupsAreReferencesNotSpeciesOrTreatmentTriggers() {
        assertEquals(1, catalog.assess(answers, 2, 0, today).assessments.size)
        assertEquals(2, catalog.assess(answers, 0, 2, today).assessments.size)
        assertTrue(catalog.assess(answers, 0, 0, today).assessments.isEmpty())
        assertTrue(catalog.assess(answers, -1, -2, today).assessments.isEmpty())
        assertTrue(rows().first().reasons.any { it.contains("does not identify") })
    }

    @Test fun newYorkGetsCountyWarningWithoutPretendingToKnowCounty() {
        assertTrue(rows(answers.copy(vineyardRegion = "NY")).first().reasons.any { it.contains("Nassau and Suffolk") })
    }

    @Test fun everyAnswerCombinationRemainsUnverifiedAndDoesNotMutateSavedAnswers() {
        for (age in VineAge.entries) for (stage in VineGrowthStage.entries) for (harvest in HarvestExpectation.entries) {
            val context = answers.copy(vineAge = age, vineStage = stage, harvest = harvest)
            val original = context.copy()
            val report = catalog.assess(context, 3, 4, today)
            assertEquals(3, report.assessments.size)
            assertTrue(report.message.contains("remain unverified"))
            assertTrue(report.assessments.all { it.status in setOf(ProductCheckStatus.NeedsChecks, ProductCheckStatus.ConflictsWithAnswers) })
            assertEquals(original, context)
        }
    }
}
