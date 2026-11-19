package com.paperweed.weedscanner

import com.paperweed.weedscanner.reference.*
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class ProductReferenceSectionsTest {
    private fun assessment(purpose: ReferencePurpose, status: ProductCheckStatus): ProductUseAssessment {
        val use = ProductUseReference(ReferenceUse.DirectedGrapeWeeds, "Fixture use", "Fixture section",
            null, null, emptySet(), purpose = purpose)
        val product = ProductReference("fixture", "Fixture product", "1-2", "Fixture ingredient", "Fixture",
            ReferenceWeedGroup.GrassAndBroadleaf, LocalDate.of(2026, 10, 20), "https://example.org/label",
            "https://example.org/product", LabelCurrency.LatestListed, listOf(use))
        return ProductUseAssessment(product, use, status, listOf("Original restriction"), listOf("rule"))
    }

    @Test fun conflictsAreNeverPresentedAsExistingWeedOrPreventionOptions() {
        ReferencePurpose.entries.forEach {
            assertEquals(ProductReferenceSection.Conflicts,
                assessment(it, ProductCheckStatus.ConflictsWithAnswers).presentationSection())
        }
    }

    @Test fun preventionOnlyNeverClaimsControlOfExistingWeeds() {
        for (status in listOf(ProductCheckStatus.NeedsChecks, ProductCheckStatus.NeedsLabelReview)) {
            assertEquals(ProductReferenceSection.Prevention,
                assessment(ReferencePurpose.BeforeEmergence, status).presentationSection())
        }
    }

    @Test fun combinedAndEmergedUsesKeepTheirUnverifiedOrLabelReviewStatus() {
        for (purpose in listOf(ReferencePurpose.EmergedWeeds, ReferencePurpose.BeforeAndAfterEmergence)) {
            for (status in listOf(ProductCheckStatus.NeedsChecks, ProductCheckStatus.NeedsLabelReview)) {
                val row = assessment(purpose, status)
                assertEquals(ProductReferenceSection.ExistingWeeds, row.presentationSection())
                assertEquals(status, row.status)
            }
        }
    }

    @Test fun partitionPreservesAllRestrictionsSourcesAndUsePatternsExactlyOnce() {
        val rows = ReferencePurpose.entries.flatMap { purpose ->
            ProductCheckStatus.entries.map { assessment(purpose, it) }
        }
        val snapshot = rows.toList()
        val groups = rows.groupBy { it.presentationSection() }
        val flattened = groups.values.flatten()
        assertEquals(rows.size, flattened.size)
        rows.forEach { row -> assertEquals(1, flattened.count { it === row }) }
        assertEquals(snapshot, rows)
    }

    private fun product(id: String, group: ReferenceWeedGroup) = ProductReference(id, id, "1-2", id, "Fixture", group,
        LocalDate.of(2026, 10, 20), "https://example.org/label", "https://example.org/product",
        LabelCurrency.LatestListed, emptyList())

    @Test fun fitCountsOnlyWeedsInTheGroupsAnIngredientIsListedFor() {
        val grass = product("g", ReferenceWeedGroup.Grass)
        val broadleaf = product("b", ReferenceWeedGroup.Broadleaf)
        val both = product("x", ReferenceWeedGroup.GrassAndBroadleaf)
        assertEquals(2, grass.coveredCount(2, 95))
        assertEquals(95, broadleaf.coveredCount(2, 95))
        assertEquals(97, both.coveredCount(2, 95))
        assertEquals(ReferenceFit.Best, both.fit(2, 95))
        assertEquals(ReferenceFit.Partial, grass.fit(2, 95))
        assertEquals(ReferenceFit.Partial, broadleaf.fit(2, 95))
        // A single detected group is fully covered by an ingredient for that group.
        assertEquals(ReferenceFit.Best, broadleaf.fit(0, 95))
        assertEquals(ReferenceFit.Best, grass.fit(3, 0))
    }
}
