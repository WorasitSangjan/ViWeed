package com.paperweed.weedscanner

import com.paperweed.weedscanner.reference.*
import com.paperweed.weedscanner.ui.ingredientHeading
import com.paperweed.weedscanner.ui.ingredientReferenceText
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IngredientReferenceCopyTest {
    @Test fun activeIngredientNotBrandOrConcentrationIsTheHeading() {
        val product = ProductReference("id", "Brand name", "1-2", "Compound 40%", "Formulation",
            ReferenceWeedGroup.Broadleaf, LocalDate.of(2026, 1, 1), "https://example.org/label",
            "https://example.org/", LabelCurrency.ReferenceSnapshot, emptyList(), "compound")
        assertEquals("Compound", product.ingredientHeading)
        assertEquals("Compound 40%", product.copy(activeIngredientKey = "").ingredientHeading)
        assertEquals("2,4-D", product.copy(activeIngredientKey = "2,4-D").ingredientHeading)
    }

    @Test fun unknownCopyAndNumericRestrictionsAreNeverRemovedOrGuessed() {
        for (source in listOf("New Brand label adds a restriction.",
            "At least 70 days before harvest for this use; the actual harvest date has not been checked.",
            "The reviewed label prohibits use in Nassau and Suffolk counties. County has not been checked.",
            "RESTRICTED USE: only appropriately certified applicators may use this product.")) {
            assertEquals(source, ingredientReferenceText(source))
        }
    }

    @Test fun neutralCopyPreservesContainerAndFormulationLimits() {
        val text = ingredientReferenceText("This is the Valor master snapshot for EPA 59639-99, which lists Chateau SW as an alternate brand. Confirm the actual Chateau SW container directions; do not substitute a liquid formulation.")
        assertTrue(text.contains("federal master label"))
        assertTrue(text.contains("container"))
        assertTrue(text.contains("do not substitute a liquid formulation"))
        assertTrue(!text.contains("Chateau") && !text.contains("Valor"))
    }

    @Test fun labelReviewWarningsAreShortAndStillMatchTheCatalogText() {
        // Unit tests run from the app module, so the bundled catalog is read as plain text.
        val catalog = java.io.File("../../shared/reference-data/product_references.json").readText()
        // State-registry checks (added 2026-11-08) share the Review effect but are not label-review text.
        val sources = Regex("\"effect\": \"Review\",\\s*\"message\": \"([^\"]+)\"").findAll(catalog).map { it.groupValues[1] }
            .filterNot { "state's product registry" in it }.toList()
        assertEquals(4, sources.size)
        for (source in sources) {
            val short = ingredientReferenceText(source)
            assertTrue(source, short != source && short.length < source.length / 2)
            assertTrue(short, "label" in short)
        }
    }
}
