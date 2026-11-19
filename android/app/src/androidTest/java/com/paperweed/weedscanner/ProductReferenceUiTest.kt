package com.paperweed.weedscanner

import android.graphics.Bitmap
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.paperweed.weedscanner.guidance.*
import com.paperweed.weedscanner.reference.*
import com.paperweed.weedscanner.ui.FieldGuidanceScreen
import com.paperweed.weedscanner.ui.ProductReferenceContent
import com.paperweed.weedscanner.ui.guidanceCopy
import com.paperweed.weedscanner.ui.ingredientReferenceText
import com.paperweed.weedscanner.ui.theme.WeedError
import com.paperweed.weedscanner.ui.theme.WeedMutedText
import com.paperweed.weedscanner.ui.theme.WeedScannerTheme
import com.paperweed.weedscanner.ui.theme.WeedText
import com.paperweed.weedscanner.ui.theme.WeedWarning
import java.io.File
import java.time.LocalDate
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class ProductReferenceUiTest {
    @get:Rule val compose = createComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val catalog = ReferenceData.productCatalog(context)!!

    // The catalog review date: an earlier "today" makes every row start with an out-of-date warning.
    private val today = catalog.reviewedOn
    private val answers = GrowerContext(VineAge.TwoYears, VineGrowthStage.FruitDevelopment,
        HarvestExpectation.Yes, 1000, vineyardCountry = "USA", vineyardRegion = "Oregon")

    @Before fun keepTestActivityAwake() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).forEach {
                it.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    @Test fun referenceChecksFitNormalPhone() = checkLayout(414, 1f)

    @Test fun referenceChecksFitSmallPhoneWithLargeText() = checkLayout(320, 1.5f)

    @Test fun scenarioChecksFitNormalPhone() = checkScenarioLayout(414, 1f)

    @Test fun scenarioChecksFitSmallPhoneWithLargeText() = checkScenarioLayout(320, 1.5f)

    @Test fun californiaWorkedExampleFitsNormalPhone() = checkWorkedExample(414, 780, 1f)

    @Test fun californiaWorkedExampleFitsSmallPhoneWithLargeText() = checkWorkedExample(320, 640, 1.5f)

    @Test fun californiaWorkedExampleFitsLandscape() = checkWorkedExample(640, 360, 1f)

    private fun checkWorkedExample(width: Int, height: Int, font: Float) {
        val savedAnswers = answers.copy(vineyardRegion = "California")
        val result = AnalysisResult(100, 60, 40, framesScanned = 300, videoDurationSeconds = 60,
            avgDetectionsPerFrame = 2f, countingMethod = "unchanged", scanQuality = "Standard", samplingRate = "5 fps",
            annotatedVideoPath = null, confidenceThreshold = 0.1f, modelInput = "input", modelOutput = "output")
        val record = SavedAnalysisRecord(1000, 1, "source.mp4", 60,
            RowMetadata(locationLabel = "Example vineyard"), result, growerContext = savedAnswers)
        var edited = false
        var returned = false
        compose.setContent {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                CompositionLocalProvider(LocalDensity provides Density(constraints.maxWidth.toFloat() / maxOf(414, width), font)) {
                    WeedScannerTheme {
                        Box(Modifier.width(width.dp).height(height.dp).testTag("reference-page")) {
                            FieldGuidanceScreen(record, { returned = true }, { edited = true })
                        }
                    }
                }
            }
        }
        fun screenshot(name: String) {
            checkText()
            capture("worked_example_${width}_$name.png")
        }
        compose.onNodeWithText("Detailed guidance").performScrollTo()
        screenshot("vineyard")
        compose.onNodeWithText("Country: USA").assertDoesNotExist()
        // 2026-11-09 layout: answers and counts sit in the compact "Your vineyard" card.
        val basis = hasAnyAncestor(hasTestTag("guidance-basis"))
        compose.onNode(hasText("California") and basis).performScrollTo().assertIsDisplayed()
        compose.onNode(hasText("60") and basis).assertIsDisplayed()
        compose.onNode(hasText("40") and basis).assertIsDisplayed()
        compose.onNodeWithText("Herbicide options for these weeds").performScrollTo().assertIsDisplayed()
        screenshot("options")
        // Vineyard checks and the general notes are folded into Sources and notes.
        compose.onNodeWithText("Checks for your vineyard").assertDoesNotExist()
        compose.onNodeWithText("Sources and notes").performScrollTo().performClick()
        compose.onNodeWithText("Checks for your vineyard").performScrollTo().assertIsDisplayed()
        for (text in listOf("Check weed competition under young vines. Keep spray off green bark and shoots.",
            "Protect fruit and green vine tissue.",
            "Check the days between application and harvest against your product's required waiting period.",
            "Check your product's current California DPR registration and county restrictions.")) {
            compose.onNodeWithText(text).performScrollTo().assertIsDisplayed()
        }
        compose.onNodeWithText("These are options to review, not instructions to apply or combine products.", substring = true)
            .performScrollTo().assertIsDisplayed()
        screenshot("local_checks")
        compose.onNodeWithText("Sources and notes").performScrollTo().performClick()
        // FieldGuidanceScreen assesses with the phone date.
        val report = catalog.assess(savedAnswers, 60, 40, LocalDate.now())
        openOtherOptions()
        for (ingredient in listOf("fluazifop-P-butyl", "carfentrazone-ethyl")) {
            val row = report.assessments.single { it.product.activeIngredientKey == ingredient }
            compose.onNodeWithTag("product-use-${row.product.id}-${row.use.type}").performScrollTo().assertIsDisplayed()
            compose.onNodeWithTag("reference-sources-${row.product.id}").performScrollTo().performClick()
            assertEveryConditionShown(row)
            screenshot(ingredient)
            compose.onNodeWithTag("reference-sources-${row.product.id}").performScrollTo().performClick()
            compose.onNodeWithTag("reference-details-${row.product.id}").assertDoesNotExist()
        }
        val conflicts = report.assessments.filter { it.presentationSection() == ProductReferenceSection.Conflicts }
        val clethodim = conflicts.single { it.product.activeIngredientKey == "clethodim" }
        compose.onNodeWithTag("product-use-${clethodim.product.id}-${clethodim.use.type}").assertDoesNotExist()
        compose.onNodeWithTag("show-conflicts").performScrollTo().performClick()
        compose.onNode(hasText("The selected fruit-development stage conflicts with this nonbearing-only reference.", substring = true) and
            hasAnyAncestor(hasTestTag("conflict-${clethodim.product.id}"))).performScrollTo().assertIsDisplayed()
        screenshot("conflict")
        compose.onNodeWithTag("edit-answers").performScrollTo().performClick()
        compose.onNodeWithText("Back").performScrollTo().performClick()
        compose.runOnIdle {
            assertTrue(edited && returned)
            assertTrue(record.result == result && record.growerContext == savedAnswers)
        }
    }

    private fun checkScenarioLayout(width: Int, font: Float) {
        val scenarioCatalog = ReferenceData.scenarioCatalog(context)!!
        val result = AnalysisResult(5, 2, 3, framesScanned = 20, videoDurationSeconds = 10,
            avgDetectionsPerFrame = 1f, countingMethod = "unchanged", scanQuality = "Standard", samplingRate = "5 fps",
            annotatedVideoPath = null, confidenceThreshold = 0.1f, modelInput = "input", modelOutput = "output")
        val original = SavedAnalysisRecord(1000, 1, "source.mp4", 10, RowMetadata(), result, growerContext = answers)
        val record = mutableStateOf(original)
        compose.setContent {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                CompositionLocalProvider(LocalDensity provides Density(constraints.maxWidth / 414f, font)) {
                    WeedScannerTheme {
                        Box(Modifier.width(width.dp).height(640.dp).testTag("reference-page")) {
                            FieldGuidanceScreen(record.value, {}, {})
                        }
                    }
                }
            }
        }
        fun assertRule(id: String) {
            val rule = scenarioCatalog.rules.single { it.id == id }
            guidanceCopy(rule.text, ReferenceData.guidanceSummaries(context)).bullets.forEach {
                compose.onNodeWithText(it).performScrollTo().assertIsDisplayed()
            }
        }
        compose.onNodeWithText("Sources and notes").performScrollTo().performClick()
        compose.onNodeWithText("Checks for your vineyard").performScrollTo().assertIsDisplayed()
        assertRule("age-young-active")
        compose.onNodeWithText("\u2022 ${scenarioCatalog.rules.single { it.id == "age-young" }.text}").assertDoesNotExist()
        assertRule("stage-fruit-development")
        assertRule("harvest-yes")
        // Weed checks are no longer repeated on this page; each herbicide card states the groups it covers.
        compose.onNodeWithText("Weed checks").assertDoesNotExist()
        assertRule("location-or")
        checkText()
        capture("vineyard_scenario_${width}_checks.png")
        compose.onNodeWithText("Not checked by this app").performScrollTo().assertIsDisplayed()
        // The harvest-dates fact is left out when a Harvest check already says the dates are unconfirmed.
        scenarioCatalog.unresolvedFacts.filterNot { it.id == "harvest-dates" }.forEach { fact ->
            compose.onNodeWithText(fact.text).performScrollTo().assertIsDisplayed()
        }
        compose.onNodeWithText("EPA: Endangered Species Protection Bulletins").performScrollTo().assertIsDisplayed()
        checkText()
        capture("vineyard_scenario_${width}_sources.png")
        // The fold stays open: the checks for the next answers are read from it.
        compose.runOnIdle { record.value = original.copy(growerContext = answers.copy(vineAge = VineAge.FiveOrMore,
            vineStage = VineGrowthStage.AfterHarvest, harvest = HarvestExpectation.No, vineyardRegion = "WA")) }
        assertRule("age-established")
        assertRule("stage-after-harvest")
        assertRule("harvest-no")
        assertRule("location-wa")
        compose.runOnIdle { record.value = original.copy(growerContext = answers.copy(vineAge = VineAge.Unknown,
            vineStage = VineGrowthStage.Unknown, harvest = HarvestExpectation.Unknown, vineyardCountry = "Canada")) }
        assertRule("age-unknown")
        assertRule("stage-unknown")
        assertRule("harvest-unknown")
        assertRule("location-country-other")
        compose.onNodeWithText("Fluazifop-P-butyl").assertDoesNotExist()
        compose.runOnIdle { assertTrue(original.result == result && original.growerContext == answers) }
    }

    @Test fun detailedGuidanceUsesTheSelectedAnalysissSavedAnswers() {
        val result = AnalysisResult(5, 2, 3, framesScanned = 20, videoDurationSeconds = 10,
            avgDetectionsPerFrame = 1f, countingMethod = "unchanged", scanQuality = "Standard", samplingRate = "5 fps",
            annotatedVideoPath = null, confidenceThreshold = 0.1f, modelInput = "input", modelOutput = "output")
        val record = SavedAnalysisRecord(1000, 1, "source.mp4", 10,
            RowMetadata(locationLabel = "Test vineyard"), result, growerContext = answers)
        var edited = false
        var backed = false
        compose.setContent { WeedScannerTheme { FieldGuidanceScreen(record, { backed = true }, { edited = true }) } }
        compose.onNode(hasText("Oregon") and hasAnyAncestor(hasTestTag("guidance-basis"))).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Herbicide options for these weeds").performScrollTo().assertIsDisplayed()
        expandSecondaryReferences()
        compose.onNodeWithText("The reviewed weed-control use is limited to CA, not OR.", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("edit-answers").performScrollTo().performClick()
        compose.onNodeWithText("Back").performScrollTo().performClick()
        compose.runOnIdle {
            assertTrue(edited && backed)
            assertTrue(record.growerContext == answers && record.result == result)
        }
    }

    private fun checkLayout(width: Int, font: Float) {
        compose.setContent {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                CompositionLocalProvider(LocalDensity provides Density(constraints.maxWidth / 414f, font)) {
                    WeedScannerTheme {
                        Box(Modifier.width(width.dp).height(640.dp).testTag("reference-page")) {
                            Column(Modifier.verticalScroll(rememberScrollState()).padding(18.dp)) {
                                ProductReferenceContent(catalog, answers, 2, 3, today)
                            }
                        }
                    }
                }
            }
        }
        compose.onNodeWithText("Herbicide options for these weeds").assertIsDisplayed()
        val report = catalog.assess(answers, 2, 3, today)
        // Closest fits show at once; other options, prevention rows and conflict reasons stay folded.
        openOtherOptions()
        report.assessments.forEach { row ->
            val node = compose.onNodeWithTag("product-use-${row.product.id}-${row.use.type}")
            if (row.presentationSection() == ProductReferenceSection.ExistingWeeds) node.assertExists()
            else node.assertDoesNotExist()
        }
        assertBrandsAbsent()
        capture("product_reference_${width}_overview.png")
        checkText()
        compose.onNodeWithText("To prevent new weeds", substring = true).performScrollTo()
        checkText()
        capture("product_reference_${width}_sections.png")
        expandSecondaryReferences()
        // Indaziflam needs vines of at least three years, so for these 2-year vines it is listed under
        // Not shown for your vineyard with that reason, without label figures or details.
        val alion = "alion_264_1106_20250519"
        compose.onNodeWithTag("reference-sources-$alion").assertDoesNotExist()
        val ageReason = report.assessments.single { it.product.id == alion }.reasons.first()
        compose.onNode(hasText(ingredientReferenceText(ageReason)) and hasAnyAncestor(hasTestTag("conflict-$alion")))
            .performScrollTo().assertIsDisplayed()
        // A shown prevention ingredient keeps the full label summary in its Details and sources.
        val residual = report.assessments.first { it.presentationSection() == ProductReferenceSection.Prevention }.product.id
        compose.onNodeWithTag("reference-sources-$residual").performScrollTo().performClick()
        compose.onNode(hasText("Precautions (label summary)") and hasAnyAncestor(hasTestTag("reference-details-$residual")))
            .performScrollTo().assertIsDisplayed()
        checkText()
        capture("product_reference_${width}_application.png")
        compose.onNodeWithTag("reference-sources-$residual").performScrollTo().performClick()
        val fusilade = "fusilade_dx_100_1070"
        compose.onNodeWithTag("reference-sources-$fusilade").performScrollTo().performClick()
        compose.onNode(hasText("Reviewed label") and hasAnyAncestor(hasTestTag("reference-details-$fusilade"))).performScrollTo().assertIsDisplayed()
        compose.onNode(hasText("Open the reviewed EPA label (PDF)") and hasAnyAncestor(hasTestTag("reference-details-$fusilade"))).performScrollTo().assertIsDisplayed()
        checkText()
        capture("product_reference_${width}_source.png")
        compose.onNodeWithTag("reference-sources-$fusilade").performScrollTo().performClick()
        compose.onNodeWithText("Open the reviewed EPA label (PDF)").assertDoesNotExist()
        assertBrandsAbsent()
        // The California-only use of this ingredient is listed under Not shown for your vineyard.
        compose.onNode(hasText("The reviewed weed-control use is limited to CA, not OR.", substring = true) and
            hasAnyAncestor(hasTestTag("conflict-goal_2xl_92894_2"))).performScrollTo().assertIsDisplayed()
        checkText()
        capture("product_reference_${width}_restriction.png")
        compose.onNodeWithText("${catalog.products.size} products; an omitted product is not ruled out.", substring = true)
            .performScrollTo().assertIsDisplayed()
        checkText()
        // Oryzalin is not in Oregon's registry (2026-11-08 check), so only glufosinate is shown here.
        for (key in listOf("glufosinate", "oryzalin").filter { k -> report.assessments.any { it.product.activeIngredientKey == k } }) {
            val row = report.assessments.single { it.product.activeIngredientKey == key }
            val tag = "product-use-${row.product.id}-${row.use.type}"
            compose.onNode(hasText("Label review needed") and hasAnyAncestor(hasTestTag(tag)))
                .performScrollTo().assertIsDisplayed()
            val warning = row.use.rules.single { it.effect == ScenarioEffect.Review && it.field == null }.message
            // The card shows the short plain-language form of the catalog warning.
            compose.onNode(hasText(ingredientReferenceText(warning)) and hasAnyAncestor(hasTestTag(tag))).performScrollTo().assertIsDisplayed()
            checkText()
            capture("cdms_review_${width}_$key.png")
        }
    }

    @Test fun ingredientGuidanceAndExpandedPrecautionsHideBrandsButKeepRestrictionsAndSources() {
        compose.setContent {
            WeedScannerTheme {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(18.dp)) {
                    ProductReferenceContent(catalog, answers, 2, 3, today)
                }
            }
        }
        expandSecondaryReferences()
        val shown = catalog.assess(answers, 2, 3, today).assessments
            .filter { it.presentationSection() != ProductReferenceSection.Conflicts }.map { it.product }.distinct()
        shown.forEach { product ->
            compose.onNodeWithTag("reference-sources-${product.id}").performScrollTo().performClick()
            compose.onNodeWithTag("reference-details-${product.id}").assertExists()
        }
        assertBrandsAbsent()
        compose.onNodeWithText("Each card's conditions come from one reviewed label.", substring = true)
            .performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("This grape reference requires vines established for at least three years.", substring = true)
            .performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("The selected fruit-development stage conflicts with this nonbearing-only reference.", substring = true)
            .performScrollTo().assertIsDisplayed()
        val liberty = "liberty_280_sl_7969_448_20260826"
        compose.onNode(hasText("Reviewed label") and hasAnyAncestor(hasTestTag("reference-details-$liberty"))).performScrollTo().assertIsDisplayed()
        compose.onNode(hasText("Open the reviewed EPA label (PDF)") and hasAnyAncestor(hasTestTag("reference-details-$liberty"))).performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("reference-sources-$liberty").performScrollTo().performClick()
        compose.onNodeWithTag("reference-details-$liberty").assertDoesNotExist()
        assertBrandsAbsent()
        checkText()
    }

    @Test fun disclosuresKeepEveryConditionAndProminentWarningWithoutDuplicatingReasons() {
        val report = catalog.assess(answers, 2, 3, today)
        compose.setContent { WeedScannerTheme {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(18.dp)) {
                ProductReferenceContent(catalog, answers, 2, 3, today)
            }
        } }
        expandSecondaryReferences()
        assertTextRole(hasText("These are options to review, not instructions to apply or combine products.", substring = true), WeedMutedText, 13)
        assertTextRole(hasText("Herbicide options for these weeds"), WeedText, 17)
        val shown = report.assessments.filter { it.presentationSection() != ProductReferenceSection.Conflicts }
        for (row in shown) {
            val scope = hasAnyAncestor(hasTestTag("product-use-${row.product.id}-${row.use.type}"))
            val warnings = row.prominentReasonCount()
            // "Not verified for use" applies to every option, so only the statuses that add something are shown.
            if (row.status == ProductCheckStatus.NeedsChecks) compose.onNode(hasText(row.status.label) and scope).assertDoesNotExist()
            else assertTextRole(hasText(row.status.label) and scope,
                if (row.status == ProductCheckStatus.ConflictsWithAnswers) WeedError else WeedWarning, 14)
            row.reasons.forEachIndexed { index, reason ->
                val prominent = index < warnings
                compose.onAllNodes(hasText(ingredientReferenceText(reason)) and scope)
                    .assertCountEquals(if (prominent) 1 else 0)
                if (prominent) assertTextRole(hasText(ingredientReferenceText(reason)) and scope,
                    if (row.product.activeIngredientKey == "paraquat") WeedError else WeedText, 14)
            }
        }
        // Details and sources is one fold per ingredient: open each once, check every use, close it.
        for ((product, rows) in shown.groupBy { it.product }) {
            compose.onNodeWithTag("reference-sources-${product.id}").performScrollTo().performClick()
            rows.forEach { row ->
                assertEveryConditionShown(row)
                row.use.applicationNotes.forEach { note ->
                    assertTrue("Missing precaution: ${note.text}", compose.onAllNodes(hasText(ingredientReferenceText(note.text)) and
                        hasAnyAncestor(hasTestTag("reference-details-${product.id}"))).fetchSemanticsNodes().isNotEmpty())
                }
            }
            compose.onNodeWithTag("reference-sources-${product.id}").performScrollTo().performClick()
            rows.forEach { row ->
                val scope = hasAnyAncestor(hasTestTag("product-use-${row.product.id}-${row.use.type}"))
                row.reasons.forEachIndexed { index, reason ->
                    compose.onAllNodes(hasText(ingredientReferenceText(reason)) and scope)
                        .assertCountEquals(if (index < row.prominentReasonCount()) 1 else 0)
                }
            }
        }
        assertBrandsAbsent()
        checkText()
    }

    /** Every reason is on the card or in its Details and sources (harvest-interval checks repeat a shown row). */
    private fun assertEveryConditionShown(row: ProductUseAssessment) {
        val days = row.use.preharvestDays
        val inCard = hasAnyAncestor(hasTestTag("product-use-${row.product.id}-${row.use.type}"))
        val inDetails = hasAnyAncestor(hasTestTag("reference-details-${row.product.id}"))
        row.reasons.filterNot { reason -> row.use.labelRates != null && days != null &&
            (reason.startsWith("At least $days days before harvest") || reason.startsWith("The $days-day harvest interval") ||
                reason.startsWith("Harvest plans are unknown; the $days-day")) }.forEach { reason ->
            val text = ingredientReferenceText(reason)
            assertTrue("Missing condition: $reason", (compose.onAllNodes(hasText(text) and inCard).fetchSemanticsNodes() +
                compose.onAllNodes(hasText(text) and inDetails).fetchSemanticsNodes()).isNotEmpty())
        }
    }

    /** Opens "Other options (N)" when the closest fits leave other ingredients folded. */
    private fun openOtherOptions() {
        val toggle = compose.onAllNodes(hasTestTag("other-options")).fetchSemanticsNodes()
        if (toggle.isNotEmpty() && compose.onAllNodes(hasText("Hide other options")).fetchSemanticsNodes().isEmpty()) {
            compose.onNodeWithTag("other-options").performScrollTo().performClick()
        }
        openReferenceRows(compose)
    }

    private fun assertTextRole(matcher: SemanticsMatcher, color: Color, size: Int) {
        val node = compose.onNode(matcher).fetchSemanticsNode()
        compose.runOnIdle {
            val layouts = mutableListOf<TextLayoutResult>()
            node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
            assertTrue(layouts.isNotEmpty())
            layouts.forEach {
                org.junit.Assert.assertEquals(color, it.layoutInput.style.color)
                org.junit.Assert.assertEquals(size.sp, it.layoutInput.style.fontSize)
            }
        }
    }

    private fun assertBrandsAbsent() {
        (catalog.products.map { it.name } + listOf("Liberty ULTRA", "Rely", "Valor", "Mission", "Karmex DF"))
            .forEach { brand ->
                val pattern = Regex("(?<![A-Za-z0-9])${Regex.escape(brand)}(?![A-Za-z0-9])", RegexOption.IGNORE_CASE)
                val matcher = SemanticsMatcher("contains the brand name $brand") { node ->
                    val texts = runCatching {
                        node.config[androidx.compose.ui.semantics.SemanticsProperties.Text]
                    }.getOrNull().orEmpty()
                    texts.any { pattern.containsMatchIn(it.text) }
                }
                compose.onAllNodes(matcher).assertCountEquals(0)
            }
    }

    /** Opens everything folded on the 2026-11-09 page: other options, prevention rows, conflict reasons and notes. */
    private fun expandSecondaryReferences() {
        openOtherOptions()
        val sections = catalog.assess(answers, 2, 3, today).assessments.groupBy { it.presentationSection() }
        sections[ProductReferenceSection.Prevention].orEmpty().map { it.product }.distinct().forEach { product ->
            if (compose.onAllNodes(hasTestTag("reference-sources-${product.id}")).fetchSemanticsNodes().isEmpty() &&
                compose.onAllNodes(hasTestTag("reference-row-${product.id}")).fetchSemanticsNodes().isNotEmpty())
                compose.onNodeWithTag("reference-row-${product.id}").performScrollTo().performClick()
        }
        if (compose.onAllNodes(hasTestTag("show-conflicts")).fetchSemanticsNodes().isNotEmpty())
            compose.onNodeWithTag("show-conflicts").performScrollTo().performClick()
        compose.onNodeWithText("Sources and notes").performScrollTo().performClick()
    }

    @Test fun displayedOptionsFollowTheDetectedGroupsAndNeverPromotePreventionOrConflicts() {
        val counts = mutableStateOf(2 to 95)
        compose.setContent { WeedScannerTheme {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(18.dp)) {
                ProductReferenceContent(catalog, answers, counts.value.first, counts.value.second, today)
            }
        } }
        for (pair in listOf(2 to 95, 2 to 0, 0 to 95, 0 to 0)) {
            compose.runOnIdle { counts.value = pair }
            openOtherOptions()
            val rows = catalog.assess(answers, pair.first, pair.second, today).assessments
            catalog.products.forEach { product -> product.uses.forEach { use ->
                val visible = rows.any { it.product == product && it.use == use &&
                    it.presentationSection() == ProductReferenceSection.ExistingWeeds }
                val node = compose.onNodeWithTag("product-use-${product.id}-${use.type}")
                if (visible) node.assertExists() else node.assertDoesNotExist()
            } }
        }
        compose.onNodeWithText("No grass or broadleaf detections to match. Review the video before considering treatment.")
            .performScrollTo().assertIsDisplayed()
    }

    @Test fun missingCountryUnsupportedCountryOutdatedAndMissingCatalogHaveRecovery() {
        val value = mutableStateOf(answers.copy(vineyardCountry = ""))
        val date = mutableStateOf(today)
        val data = mutableStateOf<ProductReferenceCatalog?>(catalog)
        compose.setContent {
            WeedScannerTheme {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(18.dp)) {
                    ProductReferenceContent(data.value, value.value, 2, 3, date.value)
                }
            }
        }
        compose.onNodeWithText("Add the vineyard country in Edit answers to check product references.").assertIsDisplayed()
        compose.onNodeWithText("Fusilade DX").assertDoesNotExist()
        compose.runOnIdle { value.value = answers.copy(vineyardCountry = "Canada") }
        compose.onNodeWithText("This catalog covers US label references only. No local product check is available for this country.").assertIsDisplayed()
        compose.runOnIdle { value.value = answers; date.value = today.plusDays(91) }
        openOtherOptions()
        compose.onAllNodes(SemanticsMatcher.expectValue(androidx.compose.ui.semantics.SemanticsProperties.Text,
            listOf(androidx.compose.ui.text.AnnotatedString("Label review needed"))))[0].performScrollTo().assertIsDisplayed()
        compose.runOnIdle { data.value = null }
        compose.onNodeWithText("Product references could not be loaded. Reopen ViWeed or update the app; no product has been verified.")
            .performScrollTo().assertIsDisplayed()
    }

    private fun checkText() {
        val nodes = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), true).fetchSemanticsNodes()
        compose.runOnIdle {
            nodes.forEach { node ->
                val layouts = mutableListOf<TextLayoutResult>()
                node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
                layouts.forEach { layout ->
                    assertTrue("Clipped: ${layout.layoutInput.text}; height=${layout.multiParagraph.height}/${layout.size.height}",
                        layout.multiParagraph.height - layout.size.height <= 2f &&
                            (0 until layout.lineCount).none { layout.getLineRight(it) - layout.size.width > 2f })
                }
            }
        }
    }

    private fun capture(name: String) {
        testOutput(name).outputStream().use {
            compose.onNodeWithTag("reference-page").captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
