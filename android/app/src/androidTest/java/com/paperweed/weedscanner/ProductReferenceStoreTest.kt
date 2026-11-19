package com.paperweed.weedscanner

import androidx.test.platform.app.InstrumentationRegistry
import com.paperweed.weedscanner.guidance.*
import com.paperweed.weedscanner.reference.*
import java.time.LocalDate
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductReferenceStoreTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private fun json() = JSONObject(context.assets.open("product_references.json").bufferedReader().use { it.readText() })

    @Test fun allVineyardScenariosHaveExactShortBulletCopyWithoutChangingRules() {
        val catalog = ReferenceData.scenarioCatalog(context)!!
        val summaries = ReferenceData.guidanceSummaries(context)
        val data = JSONObject(context.assets.open("guidance_summaries.json").bufferedReader().use { it.readText() })
            .getJSONArray("entries")
        val sources = (0 until data.length()).map { data.getJSONObject(it).getString("sourceText").trim() }
        assertEquals("Duplicate wording keys would silently replace a summary", sources.size, sources.toSet().size)
        catalog.rules.forEach { rule ->
            val copy = com.paperweed.weedscanner.ui.guidanceCopy(rule.text, summaries)
            assertTrue("Missing reviewed summary for ${rule.id}", copy.isSummary)
            assertEquals(rule.text, copy.original)
            assertEquals(2, copy.bullets.size)
            assertTrue("Long or repeated bullet in ${rule.id}", copy.bullets.all { it.length <= 200 } &&
                copy.bullets.size == copy.bullets.toSet().size)
        }
        fun wording(id: String) = summaries.getValue(catalog.rules.single { it.id == id }.text).joinToString(" ")
        assertTrue(wording("harvest-no").contains("full fruit-free year"))
        assertTrue(wording("stage-flowering-set").contains("shatter"))
        assertTrue(wording("location-ca").contains("not verified"))
        assertTrue(wording("location-or").contains("special-local-needs"))
        assertTrue(wording("location-wa").contains("not verified"))
        assertTrue(wording("age-established").contains("replacement vines"))
    }

    @Test fun reviewFingerprintMatchesTheJsonDatabaseToolAcrossSlashEscaping() {
        assertEquals("0b0f34c49649df93e2528be4773c60cfd4e375ada1507ff18eab496a1ccb8cc3",
            reviewedUseFingerprint(JSONObject().put("a", "x/y")))
    }

    @Test fun bundledCatalogHasExactProductsAndIndependentlyScopedUses() {
        val catalog = parseProductReferenceCatalog(json().toString())
        assertNotNull(catalog)
        assertEquals(setOf("100-1070", "92894-2", "7969-448", "264-1106", "7969-58", "59639-132",
            "279-3242", "71368-1", "524-659", "100-1652", "70506-43", "241-418", "62719-659",
            "59639-99", "100-526", "352-768", "70506-36", "71512-18"),
            catalog!!.products.map { it.epaRegistration }.toSet())
        assertEquals(19, catalog.products.sumOf { it.uses.size })
        assertEquals(102, catalog.products.sumOf { product -> product.uses.sumOf { it.rules.size } })
        assertEquals(setOf("CA", "ID", "MI", "NY", "OR", "PA", "WA"), catalog.targetStates)
        assertEquals(LocalDate.of(2026, 11, 9), catalog.reviewedOn) // Michigan added 2026-11-09
        assertEquals(LabelCurrency.LatestListed, catalog.products.first().currency)
        assertEquals(LabelCurrency.ReferenceSnapshot, catalog.products.last().currency)
    }

    @Test fun unknownSchemaEnumsDatesAndMissingRequiredEvidenceFailClosed() {
        val changes: List<(JSONObject) -> Unit> = listOf(
            { it.put("schemaVersion", 999) },
            { it.put("reviewAfter", "2028-01-01") },
            { it.put("reviewAfter", "2026-10-01") },
            { it.put("reviewedOn", "not a date") },
            { it.getJSONArray("products").getJSONObject(0).put("labelUrl", "") },
            { it.getJSONArray("products").getJSONObject(0).put("currency", "Approved") },
            { it.getJSONArray("products").getJSONObject(0).put("name", JSONObject.NULL) },
            { it.getJSONArray("products").getJSONObject(0).put("labelAcceptedOn", "2027-01-01") },
            { it.getJSONArray("products").getJSONObject(0).put("labelUrl", "http://www3.epa.gov/label.pdf") },
            { it.getJSONArray("products").getJSONObject(0).put("labelUrl", "https://example.com/label.pdf") },
        )
        changes.forEachIndexed { index, mutate ->
            val value = json().also(mutate)
            assertTrue("Invalid catalog $index accepted", runCatching { parseProductReferenceCatalog(value.toString()) }.isFailure)
        }
    }

    @Test fun ruleDriftDuplicateProductsAndExpandedJurisdictionsRequireReview() {
        val changes: List<(JSONObject) -> Unit> = listOf(
            { it.getJSONArray("products").put(it.getJSONArray("products").getJSONObject(0)) },
            { it.getJSONArray("products").getJSONObject(0).put("epaRegistration", "99-99") },
            { it.getJSONArray("products").getJSONObject(0).getJSONArray("uses").getJSONObject(0).put("preharvestDays", 0) },
            { it.getJSONArray("products").getJSONObject(0).getJSONArray("uses").getJSONObject(0).remove("preharvestDays") },
            { it.getJSONArray("products").getJSONObject(0).getJSONArray("uses").getJSONObject(0).put("preharvestDays", "50") },
            { it.getJSONArray("products").getJSONObject(1).getJSONArray("uses").getJSONObject(1).getJSONArray("labelStates").put("OR") },
            { it.getJSONArray("products").getJSONObject(1).getJSONArray("uses").getJSONObject(0).put("minimumEstablishedYears", 1) },
        )
        changes.forEachIndexed { index, mutate ->
            assertTrue("Rule drift $index accepted", runCatching { parseProductReferenceCatalog(json().also(mutate).toString()) }.isFailure)
        }
    }

    @Test fun realCatalogUsesSavedConditionsWithoutModifyingThem() {
        val catalog = ReferenceData.productCatalog(context)!!
        val saved = GrowerContext(VineAge.TwoYears, VineGrowthStage.FruitDevelopment, HarvestExpectation.No,
            1000, vineyardCountry = "USA", vineyardRegion = "or")
        val snapshot = saved.toStoredGrowerContext()
        val restored = snapshot.fromStoredGrowerContext()!!
        val report = catalog.assess(restored, 2, 3, catalog.reviewedOn)
        val california = report.assessments.single { it.use.type == ReferenceUse.CaliforniaNonDormantGrapeWeeds }
        assertEquals(ProductCheckStatus.ConflictsWithAnswers, california.status)
        assertTrue(california.reasons.any { it.contains("grow-tube") })
        assertEquals(snapshot, restored.toStoredGrowerContext())
    }

    @Test fun newProductsKeepExactIdentityAndPurposeAndCurrentAgeRule() {
        val catalog = ReferenceData.productCatalog(context)!!
        val liberty = catalog.products.single { it.epaRegistration == "7969-448" }
        assertEquals("Liberty 280 SL", liberty.name)
        assertEquals(LocalDate.of(2026, 8, 26), liberty.labelAcceptedOn)
        assertTrue(catalog.products.none { it.name.contains("Rely") })
        val alion = catalog.products.single { it.epaRegistration == "264-1106" }.uses.single()
        assertEquals(3, alion.minimumEstablishedYears)
        assertEquals(ReferencePurpose.BeforeEmergence, alion.purpose)
        assertEquals(12, alion.restrictedEntryHours)
        val young = GrowerContext(VineAge.FirstYear, VineGrowthStage.FruitDevelopment, HarvestExpectation.Yes,
            1L, vineyardCountry = "US", vineyardRegion = "WA")
        val report = catalog.assess(young, 2, 3, catalog.reviewedOn)
        val row = report.assessments.single { it.product.epaRegistration == "264-1106" }
        assertEquals(ProductCheckStatus.ConflictsWithAnswers, row.status)
        assertTrue(row.matchedRuleIds.contains("alion-young-standard-use"))
        assertTrue(row.reasons.any { it.contains("not control of the weeds already detected") })
        val ca = catalog.assess(young.copy(vineyardRegion = "CA"), 2, 3, catalog.reviewedOn)
        assertTrue(ca.assessments.single { it.product.epaRegistration == "7969-448" }
            .reasons.any { it.contains("optional California use exclusions") })
    }

    @Test fun everyBundledAnswerCombinationIsHandledWithoutApprovingOrMutating() {
        val catalog = ReferenceData.productCatalog(context)!!
        for (state in listOf("CA", "ID", "MI", "NY", "OR", "PA", "WA", "")) for (age in VineAge.entries)
            for (stage in VineGrowthStage.entries) for (harvest in HarvestExpectation.entries) {
                val saved = GrowerContext(age, stage, harvest, 1L, vineyardCountry = "US", vineyardRegion = state)
                val snapshot = saved.toStoredGrowerContext()
                for ((mono, dicot, expected) in listOf(Triple(2, 0, 14), Triple(0, 2, 16), Triple(2, 2, 19), Triple(0, 0, 0))) {
                    val report = catalog.assess(saved, mono, dicot, catalog.reviewedOn)
                    // A product not found in the state's registry (and with no sibling product there) is not offered.
                    val hidden = catalog.products.filter { state.isNotEmpty() && usStateCode(state) in it.unregisteredStates &&
                        it.coveredCount(mono, dicot) > 0 }
                    assertEquals(expected - hidden.sumOf { it.uses.size }, report.assessments.size)
                    assertEquals(hidden.isNotEmpty(), report.message.contains("Not shown for"))
                    assertTrue(report.assessments.all { it.status in setOf(ProductCheckStatus.NeedsChecks, ProductCheckStatus.ConflictsWithAnswers, ProductCheckStatus.NeedsLabelReview) })
                    assertEquals(snapshot, saved.toStoredGrowerContext())
                }
            }
        assertTrue(catalog.assess(GrowerContext(VineAge.Unknown, VineGrowthStage.Unknown,
            HarvestExpectation.Unknown, 1L, vineyardCountry = "US", vineyardRegion = "TX"), 2, 2, // a state outside the catalog
            catalog.reviewedOn).assessments.isEmpty())
    }

    @Test fun invalidScenarioRulesAndMissingEvidenceFailEvenWithRecomputedFingerprint() {
        val changes: List<(JSONObject) -> Unit> = listOf(
            { it.getJSONArray("scenarioRules").getJSONObject(0).put("field", "GuessPhoneGpsState") },
            { it.getJSONArray("scenarioRules").getJSONObject(0).put("effect", "Approved") },
            { it.getJSONArray("scenarioRules").getJSONObject(0).remove("sourceSection") },
            { it.put("applicationNotes", org.json.JSONArray()) },
            { it.put("purpose", "SprayAutomatically") },
            { it.remove("restrictedEntryHours") },
        )
        changes.forEach { mutate ->
            val value = json()
            val use = value.getJSONArray("products").getJSONObject(0).getJSONArray("uses").getJSONObject(0)
            mutate(use)
            use.put("reviewedDataSha256", reviewedUseFingerprint(use))
            val product = value.getJSONArray("products").getJSONObject(0)
            product.put("reviewedProductSha256", reviewedProductFingerprint(product))
            value.put("reviewedCatalogSha256", reviewedCatalogFingerprint(value))
            assertTrue(runCatching { parseProductReferenceCatalog(value.toString()) }.isFailure)
        }
    }

    @Test fun changingReviewWindowOrProductIdentityNeedsANewReviewFingerprint() {
        for (change in listOf<(JSONObject) -> Unit>(
            { it.put("reviewedOn", "2026-10-21").put("reviewAfter", "2027-01-19") },
            { it.getJSONArray("products").getJSONObject(0).put("weedGroup", "Broadleaf") },
            { it.getJSONArray("products").getJSONObject(0).put("labelAcceptedOn", "2025-09-18")
                .put("labelUrl", "https://www3.epa.gov/pesticides/chem_search/ppls/000100-01070-20250918.pdf") },
        )) {
            assertTrue(runCatching { parseProductReferenceCatalog(json().also(change).toString()) }.isFailure)
        }
    }

    @Test fun everyIngredientHasAnExactReferenceAndMatrixUsesTheSameEvidence() {
        val catalog = ReferenceData.productCatalog(context)!!
        val matrix = JSONObject(context.assets.open("herbicide_rules.json").bufferedReader().use { it.readText() })
        val entries = matrix.getJSONArray("activeIngredientMatrix")
        val keys = (0 until entries.length()).map { entries.getJSONObject(it).getString("activeIngredient") }
        assertEquals(18, keys.size)
        assertEquals(keys.toSet(), catalog.products.map { it.activeIngredientKey }.toSet())
        assertEquals(22, matrix.getInt("version"))
        val summaries = JSONObject(context.assets.open("guidance_summaries.json").bufferedReader().use { it.readText() })
        assertEquals(matrix.getInt("version"), summaries.getInt("sourceDatabaseVersion"))
        for (i in 0 until entries.length()) {
            val entry = entries.getJSONObject(i)
            val products = catalog.products.filter { it.activeIngredientKey == entry.getString("activeIngredient") }
            assertEquals(products.map { it.id }.toSet(), entry.getJSONArray("productReferenceIds").let { ids ->
                (0 until ids.length()).map { ids.getString(it) }.toSet()
            })
            assertEquals(products.map { it.labelUrl }.toSet(), entry.getJSONArray("sourceUrls").let { urls ->
                (0 until urls.length()).map { urls.getString(it) }.toSet()
            })
        }
    }

    @Test fun expandedRulesKeepProductSpecificHarvestAndMissingIntervalsDistinct() {
        val products = ReferenceData.productCatalog(context)!!.products.associateBy { it.activeIngredientKey }
        assertEquals(70, products.getValue("napropamide").uses.single().preharvestDays)
        assertEquals(100, products.getValue("2,4-D").uses.single().preharvestDays)
        assertEquals(48, products.getValue("paraquat").uses.single().restrictedEntryHours)
        for (key in listOf("clethodim", "paraquat", "oryzalin", "simazine")) {
            assertEquals(null, products.getValue(key).uses.single().preharvestDays)
        }
        assertEquals(setOf("CA", "OR", "WA"), products.getValue("2,4-D").uses.single().labelStates)
        assertTrue(products.getValue("paraquat").uses.single().rules.any { it.message.contains("RESTRICTED USE") })
        assertTrue(products.getValue("rimsulfuron").formulation.contains("not the Matrix FNV"))
        assertTrue(products.getValue("flazasulfuron").formulation.contains("not verified"))
    }

    @Test fun comparedSpecimenGapsRequireReviewAndCaliforniaRevisionChecksStayLocal() {
        val catalog = ReferenceData.productCatalog(context)!!
        // Washington: oryzalin is not in Oregon's registry (2026-11-08 check), so it is hidden there.
        val saved = GrowerContext(VineAge.FiveOrMore, VineGrowthStage.AfterHarvest, HarvestExpectation.No,
            1L, vineyardCountry = "US", vineyardRegion = "WA")
        val oregon = catalog.assess(saved, 2, 3, catalog.reviewedOn).assessments
        for (key in listOf("glufosinate", "2,4-D", "oryzalin")) {
            val row = oregon.single { it.product.activeIngredientKey == key }
            assertEquals(key, ProductCheckStatus.NeedsLabelReview, row.status)
            assertTrue(row.reasons.any { it.contains("specimen") || it.contains("marketed-product") })
        }
        assertEquals(ProductCheckStatus.NeedsChecks, oregon.single { it.product.activeIngredientKey == "glyphosate" }.status)
        val california = catalog.assess(saved.copy(vineyardRegion = "CA"), 2, 3, catalog.reviewedOn).assessments
        assertEquals(ProductCheckStatus.NeedsLabelReview, california.single { it.product.activeIngredientKey == "glyphosate" }.status)
        assertTrue(california.single { it.product.activeIngredientKey == "pendimethalin" }
            .matchedRuleIds.contains("prowl-ca-revision"))
        assertTrue(oregon.single { it.product.activeIngredientKey == "pendimethalin" }
            .matchedRuleIds.none { it == "prowl-ca-revision" })
    }

    @Test fun youngVinesBearingStageAndResidualReferencesRemainConservative() {
        val catalog = ReferenceData.productCatalog(context)!!
        val young = GrowerContext(VineAge.FirstYear, VineGrowthStage.FruitDevelopment, HarvestExpectation.Yes,
            1L, vineyardCountry = "US", vineyardRegion = "CA")
        val rows = catalog.assess(young, 2, 3, catalog.reviewedOn).assessments.associateBy { it.product.activeIngredientKey to it.use.type }
        for (key in listOf("clethodim", "2,4-D", "simazine", "rimsulfuron", "flazasulfuron")) {
            assertTrue(key, rows.values.filter { it.product.activeIngredientKey == key }
                .all { it.status == ProductCheckStatus.ConflictsWithAnswers })
        }
        assertEquals(7, rows.values.count { it.use.purpose == ReferencePurpose.BeforeEmergence })
        for (harvest in HarvestExpectation.entries) {
            val clethodim = catalog.assess(young.copy(vineStage = VineGrowthStage.Unknown, harvest = harvest), 2, 0,
                catalog.reviewedOn).assessments.single { it.product.activeIngredientKey == "clethodim" }
            // An expected harvest means the vines bear fruit within a year, which the nonbearing-only use excludes.
            assertEquals(if (harvest == HarvestExpectation.Yes) ProductCheckStatus.ConflictsWithAnswers else ProductCheckStatus.NeedsChecks,
                clethodim.status)
            assertTrue(clethodim.reasons.any { it.contains("year") && it.contains("fruit") })
        }
    }

    @Test fun coverageCannotLoseOrRelabelAnIngredientEvenAfterResealing() {
        for (change in listOf<(JSONObject) -> Unit>(
            { it.getJSONArray("ingredientCoverage").getJSONObject(0).put("activeIngredient", "unreviewed") },
            { it.getJSONArray("ingredientCoverage").getJSONObject(0).put("productIds", org.json.JSONArray()) },
            { it.getJSONArray("products").getJSONObject(0).put("activeIngredientKey", "unreviewed") },
        )) {
            val data = json().also(change)
            val products = data.getJSONArray("products")
            for (i in 0 until products.length()) {
                val product = products.getJSONObject(i)
                product.put("reviewedProductSha256", reviewedProductFingerprint(product))
            }
            data.put("reviewedCatalogSha256", reviewedCatalogFingerprint(data))
            assertTrue(runCatching { parseProductReferenceCatalog(data.toString()) }.isFailure)
        }
    }
}
