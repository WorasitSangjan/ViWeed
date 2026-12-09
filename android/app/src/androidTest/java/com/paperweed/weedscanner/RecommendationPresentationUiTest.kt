package com.paperweed.weedscanner

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.espresso.Espresso
import androidx.test.platform.app.InstrumentationRegistry
import com.paperweed.weedscanner.guidance.*
import com.paperweed.weedscanner.measure.*
import com.paperweed.weedscanner.reference.*
import com.paperweed.weedscanner.ui.FieldGuidanceScreen
import com.paperweed.weedscanner.ui.GrowerQuestionsScreen
import com.paperweed.weedscanner.ui.LocalMeasurementUnits
import com.paperweed.weedscanner.ui.PreliminaryResultsCard
import com.paperweed.weedscanner.ui.guidanceCopy
import com.paperweed.weedscanner.ui.theme.WeedCompositionBroadleaf
import com.paperweed.weedscanner.ui.theme.WeedCompositionGrass
import com.paperweed.weedscanner.ui.theme.WeedControlGuidanceContainer
import com.paperweed.weedscanner.ui.theme.WeedControlGuidanceMutedText
import com.paperweed.weedscanner.ui.theme.WeedDetectionResultsContainer
import com.paperweed.weedscanner.ui.theme.WeedError
import com.paperweed.weedscanner.ui.theme.WeedInfoText
import com.paperweed.weedscanner.ui.theme.WeedMutedText
import com.paperweed.weedscanner.ui.theme.WeedScannerTheme
import com.paperweed.weedscanner.ui.theme.WeedSurface
import com.paperweed.weedscanner.ui.theme.WeedText
import com.paperweed.weedscanner.ui.theme.WeedWarning
import java.io.File
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RecommendationPresentationUiTest {
    @get:Rule val compose = createComposeRule()
    private val args = InstrumentationRegistry.getArguments()
    private val width = args.getString("widthDp")?.toInt() ?: 320
    private val font = args.getString("fontScale")?.toFloat() ?: 1.5f
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private fun result(treatment: TreatmentRecommendation) = AnalysisResult(5, 3, 2,
        framesScanned = 10, videoDurationSeconds = 2, avgDetectionsPerFrame = 2f,
        countingMethod = "feature_motion_tracks_v19", scanQuality = "Standard", samplingRate = "5 fps",
        annotatedVideoPath = null, confidenceThreshold = 0.1f, modelInput = "[1,3,960,960]",
        modelOutput = "[1,18900,6]", treatment = treatment)

    @Test fun preliminaryAndDetailedGuidanceUseTheSameSavedDetection() {
        val treatment = ReferenceData.herbicideMatrix(context).recommend(3, 2, 5, 100.0, 2.0, 1.0, 1.0)
        val result = result(treatment).copy(areaM2 = 2.0)
        val evidence = result.detectionGuidanceEvidence()
        val answers = GrowerContext(VineAge.TwoYears, VineGrowthStage.FruitDevelopment,
            HarvestExpectation.Yes, 1000, vineyardCountry = "USA", vineyardRegion = "Oregon")
        val record = SavedAnalysisRecord(1000, 1, "source.mp4", 10, RowMetadata(), result, growerContext = answers)
        val detailed = mutableStateOf(false)
        compose.setContent {
            Viewport {
                if (detailed.value) FieldGuidanceScreen(record, { detailed.value = false }, {})
                else Column(Modifier.verticalScroll(rememberScrollState())) {
                    PreliminaryResultsCard(result, onDetailedGuidance = { detailed.value = true },
                        hasSavedGrowerContext = true, growerContext = answers)
                }
            }
        }
        compose.onNodeWithText("Weeds counted").assertExists()
        // Ingredients and precautions are only in Detailed guidance; the results page has just the button.
        compose.onNodeWithTag("preliminary-option-0").assertDoesNotExist()
        compose.onNodeWithText("View detailed guidance").performScrollTo().assertIsDisplayed()
        checkLayouts()
        screenshot("connected_preliminary")
        compose.onNodeWithText("View detailed guidance").performScrollTo().performClick()
        assertFontSize(hasText("Detailed guidance"), 24)
        // 2026-11-09 layout: "Your vineyard" is a small label over answer and count pairs.
        assertFontSize(hasText("Your vineyard"), 13)
        compose.onNodeWithText("Reference guidance only. No product or application rate has been selected.").assertDoesNotExist()
        assertDetectedCounts(monocots = "3", dicots = "2")
        compose.onNodeWithText("What your results mean").assertDoesNotExist()
        compose.onNodeWithText(evidence.summary).assertDoesNotExist()
        checkLayouts()
        screenshot("connected_detailed_basis")
        compose.onNodeWithText("Herbicide options for these weeds").performScrollTo().assertIsDisplayed()
        openReferenceRows(compose)
        compose.onAllNodes(hasTestTagStartingWith("product-use-") and
            hasAnyAncestor(hasTestTag("existing-weed-options"))).onFirst().performScrollTo().assertIsDisplayed()
        checkLayouts()
        screenshot("connected_ingredient")
        compose.onNodeWithTag("show-conflicts").performScrollTo().performClick()
        compose.onNodeWithText("The reviewed weed-control use is limited to CA, not OR.", substring = true)
            .performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Back").performScrollTo().performClick()
        assertReportValue("Monocot (grass-type) weeds", "3")
        compose.runOnIdle { assertEquals(result, record.result); assertEquals(answers, record.growerContext) }
    }

    @Test fun preliminaryMeasurementsAndCompactDetailedSummaryUseTheSameSavedResultInBothUnits() {
        val treatment = ReferenceData.herbicideMatrix(context).recommend(3, 2, 5, 100.0, 4.0, 1.0, 3.0)
        val original = result(treatment).copy(areaM2 = 4.0, volumeCm3 = 600_000,
            volumeMethod = "Estimated area times assumed weed height (not measured)")
        val answers = GrowerContext(VineAge.TwoYears, VineGrowthStage.FruitDevelopment,
            HarvestExpectation.Yes, 1000, vineyardCountry = "US", vineyardRegion = "Oregon")
        val record = SavedAnalysisRecord(1000, 1, "source.mp4", 10, RowMetadata(), original, growerContext = answers)
        val detailed = mutableStateOf(false)
        val units = mutableStateOf(MeasurementUnits.US)
        compose.setContent {
            Viewport {
                CompositionLocalProvider(LocalMeasurementUnits provides units.value) {
                    if (detailed.value) FieldGuidanceScreen(record, {}, {})
                    else Column(Modifier.verticalScroll(rememberScrollState())) {
                        PreliminaryResultsCard(original, hasSavedGrowerContext = true, growerContext = answers)
                    }
                }
            }
        }
        for (unit in MeasurementUnits.entries) for (page in listOf(false, true)) {
            compose.runOnIdle { units.value = unit; detailed.value = page }
            val sentences = original.measurementSentences(unit)
            if (page) {
                assertDetectedCounts(monocots = "3", dicots = "2")
                compose.onNodeWithText("Area and volume").assertDoesNotExist()
                compose.onNodeWithText("What your results mean").assertDoesNotExist()
                compose.onNodeWithText("Back").performScrollTo().assertIsDisplayed()
                screenshot("organized_${unit.name}_detailed_summary")
                // The general option notes moved to Sources and notes > Before you spray (2026-11-09).
                compose.onNodeWithText("Sources and notes").performScrollTo().performClick()
                compose.onNodeWithText("These are options to review, not instructions to apply or combine products.", substring = true)
                    .performScrollTo().assertIsDisplayed()
                checkLayouts()
                screenshot("organized_${unit.name}_detailed_options")
            } else {
                compose.onNodeWithText("Monocot / dicot composition").performScrollTo().assertIsDisplayed()
                compose.onNodeWithText("Weeds counted").assertExists()
                screenshot("organized_${unit.name}_preliminary_counts")
                sentences.values.forEach { assertReportValue(it.label, it.value) }
                assertReportValue("Estimated weed cover", sentences.coverPercent!!)
                sentences.groupValues.forEach { assertReportValue(it.label, it.value) }
                assertReportValue("Estimated weed volume", sentences.volumeValue!!)
                screenshot("organized_${unit.name}_preliminary_area")
                compose.onNodeWithTag("preliminary-interpretation-0").assertDoesNotExist()
                compose.onNodeWithText("What your results mean").assertDoesNotExist()
                compose.onNodeWithText(sentences.volumeExplanation).assertDoesNotExist()
                compose.onNodeWithText("How these estimates work").assertDoesNotExist()
                openDisclosure("How these were estimated")
                compose.onNodeWithText(groupedNote(ResultText.EstimateVolumeAssumedMethod))
                    .performScrollTo().assertIsDisplayed()
                compose.onNodeWithText(original.detectionGuidanceEvidence().summary).assertDoesNotExist()
                checkLayouts()
                screenshot("organized_${unit.name}_preliminary_explanation")
                compose.onNodeWithText("How these were estimated").performScrollTo().performClick()
            }
        }
        compose.runOnIdle { assertEquals(original, record.result); assertEquals(answers, record.growerContext) }
    }

    @Test fun inconsistentCountsAndOldCategoryDoNotDisplayIngredientAdvice() {
        val treatment = ReferenceData.herbicideMatrix(context).recommend(3, 2, 5)
        val value = mutableStateOf(result(treatment).copy(weedCount = 10))
        compose.setContent {
            Viewport {
                Column(Modifier.verticalScroll(rememberScrollState())) { PreliminaryResultsCard(value.value) }
            }
        }
        clickUnavailable("Monocot (grass-type) weeds")
        compose.onNodeWithText("Saved weed counts do not agree. Run detection again before using category guidance.")
            .performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Basic control guidance").assertDoesNotExist()
        compose.onNodeWithText("Reference active ingredients (alternatives)").assertDoesNotExist()
        compose.runOnIdle { value.value = result(treatment).copy(weedCount = 3, dicotCount = 0) }
        compose.onNodeWithText("The saved preliminary category does not match these counts. Run detection again to update it.")
            .performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Reference active ingredients (alternatives)").assertDoesNotExist()
        checkLayouts()
    }

    @Test fun sprayChecksSitInBasicGuidanceAndEstimateNotesStayWithTheDetection() {
        val treatment = ReferenceData.herbicideMatrix(context).recommend(3, 2, 5, 100.0, 2.0, 1.0, 1.0)
        val result = result(treatment).copy(areaM2 = 2.0)
        val current = mutableStateOf(result)
        compose.setContent { Viewport {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                PreliminaryResultsCard(current.value, onDetailedGuidance = {})
            }
        } }
        // Chemical and spray reminders belong to Basic control guidance, with no ingredient list on this page.
        compose.onNode(hasText(ResultWording.text(ResultText.SprayChecksNote)) and
            hasAnyAncestor(hasTestTag("preliminary-control-guidance"))).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Reasoning and safety disclaimer").assertDoesNotExist()
        compose.onNodeWithTag("preliminary-option-0").assertDoesNotExist()
        treatment.typeBreakdown.forEach { option ->
            option.activeIngredients.forEach { compose.onNodeWithText(it, substring = true).assertDoesNotExist() }
        }
        // Reminders about the estimates sit inside "How these were estimated".
        compose.onNodeWithText(groupedNote(ResultText.EstimatesNote)).assertDoesNotExist()
        openDisclosure("How these were estimated")
        compose.onNodeWithText(groupedNote(ResultText.EstimatesNote)).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(ResultWording.text(ResultText.NoWeedsNote)).assertDoesNotExist()
        compose.runOnIdle { current.value = result.copy(weedCount = 0, monocotCount = 0, dicotCount = 0, areaM2 = 0.0,
            treatment = treatment.copy(weedProfile = "no_weeds_detected", typeBreakdown = emptyList())) }
        openDisclosure("How these were estimated")
        compose.onNodeWithText(ResultWording.text(ResultText.NoWeedsNote)).performScrollTo().assertIsDisplayed()
        checkLayouts()
        screenshot("estimate_and_spray_notes")
    }

    @Test fun summariesMatchSavedNotesAndRetainSafetyAndUncertainty() {
        val catalog = ReferenceData.guidanceSummaries(context)
        assertEquals(39, catalog.size)
        val database = context.assets.open("herbicide_rules.json").bufferedReader().use { JSONObject(it.readText()) }
        val notes = listOf(database.getString("regionScopeNote"), database.getString("densityAssessmentNote"),
            database.getJSONObject("coverageThresholds").getString("vineAgeCaveat"),
            database.getString("multiTypeTreatmentNote"), database.getString("globalSafetyNote"),
            database.getJSONObject("carrierVolumeGuidance").getString("applicability"))
        notes.forEach {
            val copy = guidanceCopy(it, catalog)
            assertTrue("Known note should have concise bullets", copy.isSummary)
            assertEquals(it, copy.original)
        }
        val safety = guidanceCopy(database.getString("globalSafetyNote"), catalog).bullets.joinToString(" ")
        listOf("not a final", "current product label", "state registration", "vine age", "species", "growth stage",
            "PHI", "REI", "PPE", "seasonal", "drift").forEach { assertTrue(it, safety.contains(it, ignoreCase = true)) }
        val age = guidanceCopy(database.getJSONObject("coverageThresholds").getString("vineAgeCaveat"), catalog).bullets.joinToString(" ")
        listOf("not made for vineyards", "20% less growth").forEach { assertTrue(it, it in age) }
        val mixing = guidanceCopy(database.getString("multiTypeTreatmentNote"), catalog).bullets.joinToString(" ")
        listOf("tank mix", "broad-spectrum", "separate sprays", "weaken", "both labels", "small batch")
            .forEach { assertTrue(it, it in mixing) }
    }

    @Test fun preliminaryUsesNeutralSurfaceConsistentTypeAndReservesRedForActualProblems() {
        assertTrue("Offline wording catalog must be packaged in the Android app", ResultWording.isAvailable)
        val treatment = ReferenceData.herbicideMatrix(context).recommend(3, 2, 5, 100.0, 4.0, 1.0, 3.0)
        val original = result(treatment).copy(areaM2 = 4.0, volumeCm3 = 600_000,
            volumeMethod = "Estimated area times assumed weed height (not measured)")
        val current = mutableStateOf(original)
        compose.setContent { Viewport {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                PreliminaryResultsCard(current.value, onDetailedGuidance = {}, hasSavedGrowerContext = true)
            }
        } }
        assertFontSize(hasText("Detection results"), 21) // block title since the 2026-11-10 restyle
        assertFontSize(hasText("Monocot / dicot composition"), 14)
        assertFontSize(hasText("Basic control guidance"), 21)
        openDisclosure("How these were estimated")
        compose.onNodeWithText("Weeds detected").assertDoesNotExist()
        compose.onNodeWithText("Area and volume").assertDoesNotExist()
        compose.onNodeWithText("What your results mean").assertDoesNotExist()
        compose.onNodeWithText("Options for existing grass weeds").assertDoesNotExist()
        compose.onNodeWithText("Options for existing broadleaf weeds").assertDoesNotExist()
        compose.onNodeWithText("Grass-control references are shown for this detected group.", substring = true)
            .assertDoesNotExist()
        compose.onNodeWithText("Broadleaf-control references are shown for this detected group.", substring = true)
            .assertDoesNotExist()
        assertFontSize(hasText("Estimated monocot area"), 14)
        assertFontSize(hasText("Monocot (grass-type) weeds"), 14)
        for (tag in listOf("preliminary-volume-basis")) {
            val node = compose.onNodeWithTag(tag).fetchSemanticsNode()
            compose.runOnIdle {
                val layouts = mutableListOf<TextLayoutResult>()
                node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
                val layout = layouts.single()
                val note = layout.layoutInput.text.text
                assertFalse(note.startsWith("[") || note.endsWith("]"))
                assertEquals(WeedMutedText, layout.layoutInput.style.color)
                // The volume caveat uses the shared 13 sp explainer role.
                assertEquals(13.sp, layout.layoutInput.style.fontSize)
            }
        }
        compose.onNodeWithTag("preliminary-reference-note").assertDoesNotExist()
        compose.onNodeWithText("Reference only: no product or rate recommendation. Local registration is unverified.")
            .assertDoesNotExist()
        compose.onNodeWithText("Estimated cover is an observation, not a treatment trigger.").assertDoesNotExist()
        compose.onNodeWithText("Detection results").performScrollTo()
        compose.onNode(hasText("Detection results") and hasAnyAncestor(hasTestTag("preliminary-detection-summary")))
            .assertIsDisplayed()
        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), true)
            .fetchSemanticsNodes().forEach { node ->
                compose.runOnIdle {
                    val layouts = mutableListOf<TextLayoutResult>()
                    node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
                    layouts.forEach { assertFalse("Normal results should not be red: ${it.layoutInput.text}",
                        it.layoutInput.style.color == WeedError) }
                }
            }
        checkLayouts()
        screenshot("quiet_preliminary_top")
        for ((tag, color) in listOf("preliminary-detection-summary" to WeedDetectionResultsContainer,
            "preliminary-control-guidance" to WeedControlGuidanceContainer)) {
            compose.onNodeWithTag(tag).performScrollTo()
            val band = compose.onNodeWithTag(tag).captureToImage().asAndroidBitmap()
            // Rounded corners since the 2026-11-10 restyle: sample inside the side padding, not the corner.
            assertEquals(color.toArgb(), band.getPixel(band.width - 6, band.height / 2))
            screenshot("emphasis_$tag")
        }
        openDisclosure("How these were estimated")
        compose.onNodeWithTag("preliminary-volume-basis").performScrollTo().assertIsDisplayed()
        screenshot("bracket_volume")
        compose.onNodeWithText("Basic control guidance").performScrollTo().assertIsDisplayed()
        screenshot("quiet_control_guidance")
        compose.runOnIdle { current.value = original.copy(areaM2 = null) }
        original.measurementSentences(MeasurementUnits.Metric).values.first().let { assertReportValue(it.label, it.value) }
        compose.onNodeWithText("This saved result has no recorded area failure reason. Detect the video again to check.")
            .assertDoesNotExist()
        compose.runOnIdle { current.value = original.copy(areaM2 = null,
            areaUnavailableCauses = setOf(AreaUnavailableCause.NearHorizon)) }
        val warning = current.value.areaUnavailableExplanation()!!
        compose.onNodeWithText(warning).assertDoesNotExist()
        clickUnavailable("Estimated weed area")
        val node = compose.onNodeWithText(warning).performScrollTo().assertIsDisplayed().fetchSemanticsNode()
        compose.runOnIdle {
            val layouts = mutableListOf<TextLayoutResult>()
            node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
            assertEquals(WeedError, layouts.single().layoutInput.style.color)
        }
        compose.onNodeWithText("We could not estimate the weed-covered area. Check the area warning in this analysis for the reason.")
            .assertDoesNotExist()
        checkLayouts()
        screenshot("quiet_area_problem")
        assertEquals(4.0, original.areaM2!!, 0.0)
        assertTrue(original.areaUnavailableCauses.isEmpty())
    }

    @Test fun reportRowsWrapLargeValuesAndKeepUnavailableReasonsCollapsed() {
        val treatment = ReferenceData.herbicideMatrix(context).recommend(3, 2, 5)
        val current = mutableStateOf(result(treatment).copy(weedCount = Int.MAX_VALUE,
            monocotCount = Int.MAX_VALUE - 1, dicotCount = 1, areaM2 = null, volumeCm3 = null))
        compose.setContent { Viewport {
            Column(Modifier.verticalScroll(rememberScrollState())) { PreliminaryResultsCard(current.value) }
        } }
        compose.onNodeWithText("Weeds counted").assertExists()
        assertReportValue("Monocot (grass-type) weeds", (Int.MAX_VALUE - 1).toString())
        // With no area, ground or cover, one not-calculated message replaces the area rows and the volume group.
        compose.onNodeWithTag("area-not-calculated").performScrollTo().assertIsDisplayed()
        assertReportValue("Weed area", "Unavailable")
        assertReportValue("Weed volume", "Unavailable")
        checkLayouts()
        screenshot("report_large_counts")
        compose.runOnIdle {
            current.value = result(treatment).copy(areaM2 = 1_000_000.0, volumeCm3 = Long.MAX_VALUE,
                treatment = treatment.copy(weedCanopyAreaM2 = 1_000_000.0,
                    surveyedGroundAreaM2 = 10_000_000.0, typeBreakdown = emptyList()))
        }
        val sentences = current.value.measurementSentences(MeasurementUnits.Metric)
        sentences.values.forEach { assertReportValue(it.label, it.value) }
        assertReportValue("Estimated weed volume", sentences.volumeValue!!)
        checkLayouts()
        screenshot("report_large_measurements")
    }

    @Test fun compactOverviewLabelsItsBasisKeepsDetailsAvailableAndDrawsTheActualSplit() {
        val treatment = ReferenceData.herbicideMatrix(context).recommend(3, 2, 5, 100.0, 4.0, 1.0, 3.0)
        val original = result(treatment).copy(areaM2 = 4.0, volumeCm3 = 600_000,
            volumeMethod = "Estimated area times assumed weed height (not measured)")
        val current = mutableStateOf(original)
        compose.setContent { Viewport {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                PreliminaryResultsCard(current.value, onDetailedGuidance = {}, hasSavedGrowerContext = true)
            }
        } }
        assertReportValue("Monocot (grass-type) weeds", "3")
        assertReportValue("Dicot (broadleaf) weeds", "2")
        assertReportValue("Estimated weed area", MeasurementUnits.Metric.area(4.0))
        openDisclosure("How these were estimated")
        assertReportValue("Estimated weed volume", MeasurementUnits.Metric.volume(600_000))
        compose.onNodeWithTag("preliminary-volume-basis").assertExists()
        val comparison = compose.onNodeWithTag("weed-composition").fetchSemanticsNode()
        val area = compose.onNodeWithTag("measurement-area").fetchSemanticsNode()
        compose.onNode(hasTestTag("weed-composition") and hasAnyAncestor(hasTestTag("measurement-detection"))).assertExists()
        assertTrue(comparison.positionInRoot.y + comparison.size.height <= area.positionInRoot.y)
        assertReportValue("Estimated weed cover", "4.0%")
        compose.onNodeWithText("Weeds counted").assertExists()
        compose.onNodeWithText("Share of estimated weed-covered area").assertExists()
        compose.onNodeWithText("25.0%").assertExists()
        compose.onNodeWithText("75.0%").assertExists()
        compose.onNodeWithText("View detailed guidance").performScrollTo().assertIsDisplayed()
        // The volume method sits once, inside "How these were estimated" (opened above), and is not repeated elsewhere.
        compose.onAllNodes(hasText(groupedNote(ResultText.EstimateVolumeAssumedMethod))).assertCountEquals(1)
        compose.onNodeWithTag("preliminary-reference-note").assertDoesNotExist()
        checkLayouts()
        compose.onNodeWithText("Detection results").performScrollTo()
        screenshot("compact_overview")
        compose.onNodeWithTag("weed-composition-bar").performScrollTo()
        val bar = compose.onNodeWithTag("weed-composition-bar").captureToImage().asAndroidBitmap()
        assertTrue(bar.width > 0 && bar.height > 0)
        assertEquals(WeedCompositionGrass.toArgb(), bar.getPixel(bar.width / 8, bar.height / 2))
        assertEquals(WeedCompositionBroadleaf.toArgb(), bar.getPixel(bar.width / 2, bar.height / 2))
        val description = compose.onNodeWithTag("weed-composition-bar").fetchSemanticsNode()
            .config[SemanticsProperties.ContentDescription].single()
        assertTrue(description.contains("25.0%") && description.contains("75.0%") && description.contains("weed-covered area"))
        openDisclosure("How these were estimated")
        assertReportValue("Estimated weed volume", MeasurementUnits.Metric.volume(600_000))
        compose.onNodeWithText(groupedNote(ResultText.EstimateVolumeAssumedMethod)).assertExists()
        compose.runOnIdle { current.value = original.copy(areaM2 = null,
            areaUnavailableCauses = setOf(AreaUnavailableCause.NearHorizon)) }
        assertReportValue("Estimated weed cover", "Unavailable")
        compose.onNodeWithText("Share of counted weeds, not ground cover").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("60.0%").assertExists()
        compose.onNodeWithText("40.0%").assertExists()
        checkLayouts()
        screenshot("compact_count_fallback")
        compose.runOnIdle { current.value = original.copy(weedCount = 0, monocotCount = 0, dicotCount = 0,
            areaM2 = 0.0, volumeCm3 = 0, treatment = treatment.copy(weedProfile = "no_weeds_detected",
                weedCanopyAreaM2 = 0.0, typeBreakdown = emptyList())) }
        assertReportValue("Estimated weed cover", "0.0%")
        compose.onNodeWithTag("weed-composition-bar").assertDoesNotExist()
        compose.onNodeWithText(ResultWording.text(ResultText.CoverTargetUnset)).assertExists()
        compose.runOnIdle { current.value = original.copy(weedCount = 10) }
        compose.onNodeWithTag("weed-composition-bar").assertDoesNotExist()
        assertReportValue("Estimated weed cover", "Unavailable")
        compose.onNodeWithTag("preliminary-option-0").assertDoesNotExist()
        compose.onNode(hasText(current.value.detectionGuidanceEvidence().summary) and
            hasAnyAncestor(hasTestTag("preliminary-control-guidance"))).performScrollTo().assertIsDisplayed()
    }

    @Test fun unavailableValuesRevealTheirOwnReasonAndCollapseAgain() {
        val treatment = ReferenceData.herbicideMatrix(context).recommend(3, 2, 5, 100.0, 4.0, 1.0, 3.0)
        val original = result(treatment).copy(areaM2 = 4.0)
        val current = mutableStateOf(original)
        compose.setContent { Viewport {
            Column(Modifier.verticalScroll(rememberScrollState())) { PreliminaryResultsCard(current.value) }
        } }
        assertReportValue("Estimated weed area", MeasurementUnits.Metric.area(4.0))
        assertReportValue("Estimated weed volume", "Unavailable")
        compose.onNodeWithText(original.measurementSentences(MeasurementUnits.Metric).volumeExplanation).assertDoesNotExist()
        clickUnavailable("Estimated weed volume")
        compose.onNodeWithText(original.measurementSentences(MeasurementUnits.Metric).volumeExplanation)
            .performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("result-unavailable-reason-Weed area").assertDoesNotExist()
        checkLayouts()
        screenshot("unavailable_volume_expanded")
        clickUnavailable("Estimated weed volume")
        compose.onNodeWithTag("result-unavailable-reason-Weed volume").assertDoesNotExist()
        compose.runOnIdle { current.value = original.copy(areaM2 = null,
            areaUnavailableCauses = setOf(AreaUnavailableCause.NearHorizon)) }
        val areaReason = current.value.areaUnavailableExplanation()!!
        compose.onNodeWithText(areaReason).assertDoesNotExist()
        clickUnavailable("Estimated weed area")
        compose.onNodeWithText(areaReason).performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("result-unavailable-reason-Weed volume").assertDoesNotExist()
        checkLayouts()
        screenshot("unavailable_area_expanded")
        clickUnavailable("Estimated weed area")
        compose.onNodeWithText(areaReason).assertDoesNotExist()
        compose.runOnIdle { current.value = original.copy(volumeCm3 = 600_000, volumeMethod = "assumed") }
        assertReportValue("Estimated weed volume", MeasurementUnits.Metric.volume(600_000))
        compose.onNodeWithTag("result-unavailable-reason-Weed volume").assertDoesNotExist()
    }

    @Test fun measurementNotesStayWithResultsWithoutRepeatingTheirNumbersOrInterpretation() {
        val treatment = ReferenceData.herbicideMatrix(context).recommend(3, 2, 5, 100.0, 4.0, 1.0, 3.0)
        val original = result(treatment).copy(areaM2 = 4.0, volumeCm3 = 600_000, volumeMethod = "assumed")
        val current = mutableStateOf(original)
        compose.setContent { Viewport {
            Column(Modifier.verticalScroll(rememberScrollState())) { PreliminaryResultsCard(current.value) }
        } }
        assertReportValue("Ground monitored", MeasurementUnits.Metric.area(100.0))
        compose.onAllNodes(hasText("Weed area")).assertCountEquals(1)
        compose.onAllNodes(hasText("Estimated weed cover")).assertCountEquals(1)
        compose.onNode(hasText("How these were estimated") and hasAnyAncestor(hasTestTag("preliminary-detection-summary")))
            .performScrollTo().performClick()
        compose.onNodeWithText("How these estimates work").assertDoesNotExist()
        // Notes follow the result order (2026-11): area notes, then cover, then volume.
        val methods = listOf(ResultWording.text(ResultText.EstimateGroundMethod), ResultWording.text(ResultText.EstimateAreaMethod),
            ResultWording.text(ResultText.AreaDisplayRounding), groupedNote(ResultText.EstimateCoverMethod),
            groupedNote(ResultText.EstimateVolumeAssumedMethod))
        methods.forEach { text -> compose.onNodeWithText(text).performScrollTo().assertIsDisplayed() }
        methods.zipWithNext().forEach { (before, after) ->
            val first = compose.onNodeWithText(before).fetchSemanticsNode()
            val next = compose.onNodeWithText(after).fetchSemanticsNode()
            assertTrue(first.positionInRoot.y + first.size.height <= next.positionInRoot.y)
        }
        compose.onNodeWithText(original.detectionGuidanceEvidence().summary).assertDoesNotExist()
        compose.onNodeWithText(original.detectionGuidanceEvidence().interpretation).assertDoesNotExist()
        compose.onNodeWithText(original.detectionGuidanceEvidence().nextStep).assertDoesNotExist()
        compose.onNodeWithText("Frames checked: ${original.framesScanned}").assertDoesNotExist()
        checkLayouts()
        screenshot("measurement_notes_simplified")
        compose.runOnIdle { current.value = original.copy(treatment = treatment.copy(surveyedGroundAreaM2 = null)) }
        assertReportValue("Estimated weed area", MeasurementUnits.Metric.area(4.0))
        assertReportValue("Ground monitored", "Unavailable")
        assertReportValue("Estimated weed cover", "Unavailable")
        compose.onNodeWithTag("result-unavailable-reason-Ground monitored").assertDoesNotExist()
        clickUnavailable("Ground monitored")
        compose.onNodeWithText(ResultWording.text(ResultText.GroundMissing)).performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("result-unavailable-reason-Estimated weed cover").assertDoesNotExist()
        checkLayouts()
    }

    @Test fun groupedMeasurementsPrecedeCoverAndPersonalInterpretationWithoutDuplicates() {
        val treatment = ReferenceData.herbicideMatrix(context).recommend(3, 2, 5, 100.0, 4.0, 1.0, 3.0)
        val original = result(treatment).copy(areaM2 = 4.0, volumeCm3 = 600_000, volumeMethod = "assumed")
        val current = mutableStateOf(original)
        compose.setContent { Viewport {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                PreliminaryResultsCard(current.value, personalCoverTargetPercent = 10.0, onSaveCoverTarget = { true })
            }
        } }
        compose.onNode(hasText("Detection results") and hasAnyAncestor(hasTestTag("preliminary-detection-summary")))
            .performScrollTo().assertIsDisplayed()
        compose.onNode(hasText("Basic control guidance") and hasAnyAncestor(hasTestTag("preliminary-detection-summary")))
            .assertDoesNotExist()
        assertReportValue("Monocot (grass-type) weeds", "3")
        assertReportValue("Dicot (broadleaf) weeds", "2")
        assertReportValue("Estimated monocot area", MeasurementUnits.Metric.area(1.0))
        assertReportValue("Estimated dicot area", MeasurementUnits.Metric.area(3.0))
        compose.onAllNodes(hasText("Estimated monocot area")).assertCountEquals(1)
        compose.onAllNodes(hasText("Estimated dicot area")).assertCountEquals(1)
        compose.onNodeWithText("Weeds counted").assertExists()
        compose.onNode(hasText("Monocot (grass-type) weeds") and hasAnyAncestor(hasTestTag("measurement-detection"))).assertExists()
        compose.onNode(hasText("Estimated monocot area") and hasAnyAncestor(hasTestTag("measurement-area"))).assertExists()
        openDisclosure("How these were estimated")
        compose.onNode(hasText("Weed volume") and hasAnyAncestor(hasTestTag("key-figures"))).assertExists()
        // Key figures come first, then the cards with the breakdowns.
        val ground = compose.onNodeWithTag("result-value-Ground monitored").fetchSemanticsNode()
        val totalArea = compose.onNodeWithTag("result-value-Weed area").fetchSemanticsNode()
        assertTrue(totalArea.positionInRoot.y + totalArea.size.height <= ground.positionInRoot.y)
        assertFontSize(hasText("Estimated dicot area"), 14) // body text since the 2026-11-10 restyle
        // Results first; then the limit section (button, scope, verdict, rows); the notes come last.
        val headline = compose.onNodeWithTag("detection-headline").fetchSemanticsNode()
        val cover = compose.onNodeWithTag("result-value-Estimated weed cover").fetchSemanticsNode()
        val takeaway = compose.onNodeWithTag("preliminary-takeaway").fetchSemanticsNode()
        val edit = compose.onNodeWithTag("edit-cover-target").fetchSemanticsNode()
        val scope = compose.onNodeWithTag("cover-target-scope").fetchSemanticsNode()
        val status = compose.onNodeWithTag("cover-target-status").fetchSemanticsNode()
        val comparison = compose.onNodeWithTag("cover-target-comparison").fetchSemanticsNode()
        val notes = compose.onNodeWithTag("preliminary-measurement-notes").fetchSemanticsNode()
        assertTrue(cover.positionInRoot.y + cover.size.height <= headline.positionInRoot.y)
        assertTrue(cover.positionInRoot.y + cover.size.height <= takeaway.positionInRoot.y)
        assertTrue(edit.positionInRoot.y + edit.size.height <= scope.positionInRoot.y)
        assertTrue(scope.positionInRoot.y + scope.size.height <= status.positionInRoot.y)
        assertTrue(status.positionInRoot.y + status.size.height <= comparison.positionInRoot.y)
        assertTrue(takeaway.positionInRoot.y + takeaway.size.height <= notes.positionInRoot.y)
        assertFontSize(hasTestTag("cover-target-scope"), 13)
        compose.onNodeWithText(ResultWording.text(ResultText.CoverTargetBelow), substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("What this suggests").assertDoesNotExist()
        checkLayouts()
        screenshot("compact_interpretation")
        compose.onNodeWithText("Detection results").performScrollTo()
        screenshot("standalone_preliminary")
        compose.runOnIdle { current.value = original.copy(areaM2 = null,
            areaUnavailableCauses = setOf(AreaUnavailableCause.NearHorizon)) }
        compose.onNodeWithText(ResultWording.text(ResultText.CoverTargetUnavailable)).performScrollTo().assertIsDisplayed()
        compose.runOnIdle { current.value = original.copy(weedCount = 10) }
        compose.onNodeWithText(ResultWording.text(ResultText.CoverTargetUnavailable)).assertExists()
    }

    @Test fun blueControlGuidanceRequiresSavedAnswersAndPreservesTheGreenResults() {
        val treatment = ReferenceData.herbicideMatrix(context).recommend(3, 2, 5, 100.0, 4.0, 1.0, 3.0)
        val original = result(treatment).copy(areaM2 = 4.0, volumeCm3 = 600_000, volumeMethod = "assumed")
        val record = mutableStateOf(SavedAnalysisRecord(1000, 1, "source.mp4", 10, RowMetadata(), original))
        val screen = mutableStateOf("results")
        val allowSave = mutableStateOf(false)
        compose.setContent { Viewport {
            when (screen.value) {
                "questions" -> GrowerQuestionsScreen(record.value, { screen.value = "results" }) { current, answers ->
                    if (allowSave.value) {
                        record.value = current.copy(growerContext = answers)
                        screen.value = "guidance"
                        true
                    } else false
                }
                "guidance" -> FieldGuidanceScreen(record.value, { screen.value = "results" }, { screen.value = "questions" })
                else -> Column(Modifier.verticalScroll(rememberScrollState())) {
                    PreliminaryResultsCard(record.value.result,
                        onDetailedGuidance = { screen.value = if (record.value.growerContext == null) "questions" else "guidance" },
                        hasSavedGrowerContext = record.value.growerContext != null,
                        growerContext = record.value.growerContext,
                        personalCoverTargetPercent = record.value.personalCoverTargetPercent)
                }
            }
        } }
        fun assertLocked() {
            assertFontSize(hasText("Basic control guidance"), 21)
            compose.onAllNodes(hasTestTag("guidance-heading-icon") and
                hasAnyAncestor(hasTestTag("preliminary-control-guidance")), useUnmergedTree = true).assertCountEquals(1)
            compose.onNode(hasText("Basic control guidance") and
                SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)).assertExists()
            compose.onNodeWithTag("preliminary-option-0").assertDoesNotExist()
            compose.onNodeWithTag("preliminary-reference-note").assertDoesNotExist()
            compose.onNodeWithText("Reference active ingredients (alternatives)").assertDoesNotExist()
            compose.onNodeWithText("Weed-specific precautions").assertDoesNotExist()
            // Before answers are saved the block shows only its heading and the "Add vineyard conditions" button.
            compose.onNode(hasText(ResultWording.text(ResultText.GetDetailedGuidance)) and
                hasAnyAncestor(hasTestTag("preliminary-control-guidance"))).performScrollTo().assertIsDisplayed()
        }
        assertLocked()
        compose.onNodeWithText(ResultWording.text(ResultText.CoverTargetUnset)).assertExists()
        compose.onNode(hasText(ResultWording.text(ResultText.SprayChecksNote)) and
            hasAnyAncestor(hasTestTag("preliminary-control-guidance"))).performScrollTo().assertIsDisplayed()
        compose.onNode(hasText("Add vineyard conditions") and hasAnyAncestor(hasTestTag("preliminary-control-guidance")))
            .performScrollTo().assertIsDisplayed()
        val action = compose.onNodeWithTag("detailed-guidance-action").captureToImage().asAndroidBitmap()
        assertEquals(WeedInfoText.toArgb(), action.getPixel(action.width / 2, 2))
        checkLayouts()
        screenshot("blue_guidance_locked")
        compose.onNodeWithText("Add vineyard conditions").performClick()
        compose.onNodeWithText("Save & view guidance").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText("Back").performScrollTo().performClick()
        assertLocked()
        compose.onNodeWithText("Add vineyard conditions").performScrollTo().performClick()
        for ((title, option) in listOf("Vineyard location" to "Oregon", "Vine age" to "2 years", "Vine growth stage" to "After harvest",
            "Harvest expected this season?" to "No")) {
            compose.onNodeWithContentDescription("Choose $title").performScrollTo().performClick()
            compose.onNodeWithText(option).performClick()
        }
        checkLayouts()
        screenshot("blue_vineyard_conditions")
        compose.onNodeWithText("Save & view guidance").performScrollTo().performClick()
        compose.onNodeWithText("Could not save answers. Try again or return to Analysis.").performScrollTo().assertIsDisplayed()
        compose.runOnIdle { assertEquals(null, record.value.growerContext); allowSave.value = true }
        compose.onNodeWithText("Save & view guidance").performScrollTo().performClick()
        compose.onNodeWithText("Detailed guidance").assertExists()
        compose.onNodeWithText("Back").performScrollTo().performClick()
        compose.onNodeWithText("Add vineyard conditions").assertDoesNotExist()
        compose.onNodeWithText("View detailed guidance").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(ResultWording.text(ResultText.CoverTargetUnset)).assertExists()
        assertFontSize(hasText("Basic control guidance"), 21)
        compose.onAllNodes(hasTestTag("guidance-heading-icon") and
            hasAnyAncestor(hasTestTag("preliminary-control-guidance")), useUnmergedTree = true).assertCountEquals(1)
        compose.onNode(hasText("Basic control guidance") and
            SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)).assertExists()
        compose.onNodeWithText("Basic control guidance").performScrollTo()
        checkLayouts()
        screenshot("blue_guidance_saved")
        // Ingredients and precautions are only in Detailed guidance, so the saved view adds nothing but the button.
        compose.onNodeWithTag("preliminary-option-0").assertDoesNotExist()
        compose.onNodeWithTag("preliminary-reference-note").assertDoesNotExist()
        compose.onNodeWithText("Weed-specific precautions").assertDoesNotExist()
        screenshot("spray_safety_note")
        assertReportValue("Monocot (grass-type) weeds", "3")
        assertReportValue("Dicot (broadleaf) weeds", "2")
        assertReportValue("Estimated weed area", MeasurementUnits.Metric.area(4.0))
        openDisclosure("How these were estimated")
        assertReportValue("Estimated weed volume", MeasurementUnits.Metric.volume(600_000))
        compose.runOnIdle { assertEquals(original, record.value.result) }
        compose.runOnIdle { record.value = record.value.copy(personalCoverTargetPercent = 10.0) }
        compose.onNodeWithText("60% lower", substring = true)
            .performScrollTo().assertIsDisplayed()
        compose.runOnIdle { record.value = record.value.copy(growerContext = record.value.growerContext!!.copy(vineAge = VineAge.FiveOrMore)) }
        compose.onNodeWithText("60% lower", substring = true).assertIsDisplayed()
        checkLayouts()
        screenshot("established_monitoring_checks")
        compose.runOnIdle { record.value = record.value.copy(id = 2000, growerContext = null) }
        assertLocked()
    }

    @Test fun personalCoverTargetCanBeSavedComparedEditedRemovedAndFailWithoutChangingResults() {
        val treatment = ReferenceData.herbicideMatrix(context).recommend(3, 2, 5, 100.0, 12.0, 4.0, 8.0)
        val original = result(treatment).copy(areaM2 = 12.0, volumeCm3 = 600_000, volumeMethod = "assumed")
        val target = mutableStateOf<Double?>(null)
        val allowSave = mutableStateOf(false)
        compose.setContent { Viewport {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                PreliminaryResultsCard(original, personalCoverTargetPercent = target.value,
                    onSaveCoverTarget = { value -> if (allowSave.value) { target.value = value; true } else false })
            }
        } }
        compose.onNodeWithText(ResultWording.text(ResultText.CoverTargetUnset)).performScrollTo().assertIsDisplayed()
        compose.onNode(hasTestTag("edit-cover-target") and hasAnyAncestor(hasTestTag("cover-target-invitation")))
            .performScrollTo().assertIsDisplayed()
        val invitation = compose.onNodeWithTag("cover-target-invitation-text").fetchSemanticsNode()
        val setAction = compose.onNodeWithTag("edit-cover-target").fetchSemanticsNode()
        assertTrue(setAction.positionInRoot.y + setAction.size.height <= invitation.positionInRoot.y)
        screenshot("target_invitation_grouped")
        compose.onNodeWithTag("edit-cover-target").performScrollTo().performClick()
        compose.onNode(hasText("Your weed area limit") and hasAnyAncestor(hasTestTag("cover-target-dialog"))).assertExists()
        compose.onNodeWithText("Maximum weed area (% of monitored ground)").assertExists()
        compose.onNodeWithText("Save limit").assertExists()
        compose.onNodeWithText("Weed cover (%)").assertDoesNotExist()
        compose.onNodeWithTag("save-cover-target").assertIsNotEnabled()
        compose.onNodeWithTag("cover-target-input").performTextReplacement("101")
        Espresso.closeSoftKeyboard()
        compose.onNodeWithTag("save-cover-target").assertIsNotEnabled()
        compose.onNodeWithTag("cover-target-input").performTextReplacement("10")
        Espresso.closeSoftKeyboard()
        checkLayouts()
        screenshot("cover_target_dialog")
        compose.onNodeWithTag("save-cover-target").performClick()
        compose.onNodeWithText("Could not save the limit. Try again.").assertExists()
        compose.runOnIdle { assertEquals(null, target.value); allowSave.value = true }
        compose.onNodeWithTag("save-cover-target").performClick()
        compose.onNodeWithText(ResultWording.text(ResultText.CoverTargetAbove), substring = true).performScrollTo().assertIsDisplayed()
        // The ratio is part of the status chip: "Above your limit \u00b7 1.2\u00d7".
        compose.onNodeWithTag("cover-target-status").assertTextContains("1.2\u00d7", substring = true)
        checkLayouts()
        screenshot("cover_target_above")
        compose.onNodeWithTag("edit-cover-target").performScrollTo().performClick()
        compose.onNodeWithTag("cover-target-input").performTextReplacement("20")
        Espresso.closeSoftKeyboard()
        compose.onNodeWithTag("save-cover-target").performClick()
        compose.onNodeWithText(ResultWording.text(ResultText.CoverTargetBelow), substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("edit-cover-target").performScrollTo().performClick()
        compose.onNodeWithTag("cover-target-input").performTextReplacement("12")
        Espresso.closeSoftKeyboard()
        compose.onNodeWithTag("save-cover-target").performClick()
        compose.onNodeWithText(ResultWording.text(ResultText.CoverTargetAt)).performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("edit-cover-target").performScrollTo().performClick()
        compose.onNodeWithTag("remove-cover-target").performScrollTo().performClick()
        compose.onNodeWithText(ResultWording.text(ResultText.CoverTargetUnset)).performScrollTo().assertIsDisplayed()
        compose.runOnIdle { assertEquals(null, target.value); assertEquals(12.0, original.areaM2!!, 0.0) }
        assertReportValue("Estimated weed volume", "0.600 m\u00b3")
        assertReportValue("Estimated monocot area", MeasurementUnits.Metric.area(4.0))
        assertReportValue("Estimated dicot area", MeasurementUnits.Metric.area(8.0))
        checkLayouts()
        screenshot("grouped_measurements")
    }

    @Test fun closeClassSubtotalsAreSecondaryAndNotRoundedToTheSameTotal() {
        val total = 0.6328374157164093
        val treatment = ReferenceData.herbicideMatrix(context).recommend(2, 95, 97, 31.09324948540003,
            total, 0.0007761436050322578, 0.6320612721113771)
        val original = result(treatment).copy(weedCount = 97, monocotCount = 2, dicotCount = 95, areaM2 = total)
        compose.setContent { Viewport {
            Column(Modifier.verticalScroll(rememberScrollState())) { PreliminaryResultsCard(original) }
        } }
        assertReportValue("Ground monitored", "31.09 m\u00b2")
        assertReportValue("Estimated weed area", "0.633 m\u00b2")
        assertReportValue("Estimated monocot area", "0.001 m\u00b2")
        assertReportValue("Estimated dicot area", "0.632 m\u00b2")
        // The group areas are ordinary rows in the Area card now: same size and ink as every other row.
        assertFontSize(hasText("Estimated monocot area"), 14)
        assertFontSize(hasText("0.632 m\u00b2"), 14)
        val node = compose.onNodeWithText("0.632 m\u00b2").fetchSemanticsNode()
        compose.runOnIdle {
            val layouts = mutableListOf<TextLayoutResult>()
            node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
            assertEquals(WeedText, layouts.single().layoutInput.style.color)
        }
        checkLayouts()
        screenshot("distinct_area_breakdown")
        assertEquals(total, original.areaM2!!, 0.0)
    }

    @Test fun targetComparisonUsesPhysicalAreaAndExplicitTargetPercentageInBothUnits() {
        val treatment = ReferenceData.herbicideMatrix(context).recommend(3, 2, 5, 100.0, 6.5, 2.5, 4.0)
        val original = result(treatment).copy(areaM2 = 6.5)
        val current = mutableStateOf(original)
        val target = mutableStateOf(10.0)
        val units = mutableStateOf(MeasurementUnits.Metric)
        compose.setContent { Viewport {
            CompositionLocalProvider(LocalMeasurementUnits provides units.value) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    PreliminaryResultsCard(current.value, personalCoverTargetPercent = target.value)
                }
            }
        } }
        val comparisonScope = hasAnyAncestor(hasTestTag("cover-target-comparison"))
        // One short value per row: limit, area difference and ratio, with the limit area in the note.
        compose.onNodeWithTag("cover-target-status").performScrollTo().assertTextContains("35% lower", substring = true)
        compose.onNode(hasText("3.50 m\u00b2") and comparisonScope).assertExists()
        compose.onNode(hasText("10%") and comparisonScope).assertExists()
        compose.onNode(hasText("10% of the ground monitored is 10.00 m\u00b2.") and comparisonScope).assertExists()
        compose.onNode(hasText("Under limit by") and comparisonScope).assertExists()
        // Cover is a key figure at the top, so the limit card does not repeat it.
        compose.onNodeWithTag("result-value-Your weed cover").assertDoesNotExist()
        compose.onAllNodes(hasText("\u2022") and hasAnyAncestor(hasTestTag("preliminary-takeaway"))).assertCountEquals(0)
        checkLayouts()
        screenshot("area_target_below")
        compose.runOnIdle { units.value = MeasurementUnits.US }
        compose.onNode(hasText("37.67 ft\u00b2") and comparisonScope).assertExists()
        compose.runOnIdle { target.value = 0.0 }
        compose.onNode(hasText("69.97 ft\u00b2") and comparisonScope).assertExists()
        compose.onNode(hasText("0%") and comparisonScope).assertExists()
        compose.runOnIdle { target.value = 6.5 }
        compose.onNodeWithText(ResultWording.text(ResultText.CoverTargetAt)).assertExists()
        compose.runOnIdle { current.value = original.copy(weedCount = 99) }
        compose.onNodeWithTag("preliminary-control-focus").assertDoesNotExist()
        compose.onNodeWithTag("cover-target-comparison").assertDoesNotExist()
        compose.onNodeWithText(ResultWording.text(ResultText.CoverTargetUnavailable)).assertExists()
        checkLayouts()
    }

    @Test fun blueGuidanceIsTheOnlyNextStepAndKeepsBothNavigationFlows() {
        val treatment = ReferenceData.herbicideMatrix(context).recommend(3, 2, 5, 100.0, 12.0, 4.0, 8.0)
        val original = result(treatment).copy(areaM2 = 12.0)
        val record = mutableStateOf(SavedAnalysisRecord(1000, 1, "source.mp4", 10, RowMetadata(), original,
            personalCoverTargetPercent = 10.0))
        val screen = mutableStateOf("results")
        val actionAvailable = mutableStateOf(true)
        val requested = mutableListOf<Long>()
        compose.setContent { Viewport {
            when (screen.value) {
                "questions" -> GrowerQuestionsScreen(record.value, { screen.value = "results" }) { current, answers ->
                    record.value = current.copy(growerContext = answers)
                    screen.value = "guidance"
                    true
                }
                "guidance" -> FieldGuidanceScreen(record.value, { screen.value = "results" }, { screen.value = "questions" })
                else -> Column(Modifier.verticalScroll(rememberScrollState())) {
                    PreliminaryResultsCard(record.value.result,
                        personalCoverTargetPercent = record.value.personalCoverTargetPercent,
                        hasSavedGrowerContext = record.value.growerContext != null,
                        onDetailedGuidance = if (actionAvailable.value) ({
                            requested.add(record.value.id)
                            screen.value = if (record.value.growerContext == null) "questions" else "guidance"
                        }) else null)
                }
            }
        } }
        fun clickGuidance(label: String) {
            compose.onNodeWithTag("weed-limit-next-step").assertDoesNotExist()
            compose.onAllNodes(hasTestTag("detailed-guidance-action")).assertCountEquals(1)
            compose.onNodeWithText(label).performScrollTo().assertIsDisplayed().performClick()
        }
        compose.onNodeWithTag("cover-target-status").assertTextContains("1.2\u00d7", substring = true)
        compose.onNodeWithTag("weed-limit-next-step").assertDoesNotExist()
        compose.onNodeWithTag("cover-target-comparison").performScrollTo().assertIsDisplayed()
        checkLayouts()
        screenshot("single_guidance_weed_limit")
        compose.onNodeWithTag("detailed-guidance-action").performScrollTo().assertIsDisplayed()
        checkLayouts()
        screenshot("single_guidance_action")
        clickGuidance("Add vineyard conditions")
        compose.onNodeWithText("Vineyard conditions").assertExists()
        compose.onNodeWithText("Save & view guidance").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText("Back").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(null, record.value.growerContext) }

        compose.runOnIdle { record.value = record.value.copy(growerContext = GrowerContext(VineAge.TwoYears,
            VineGrowthStage.AfterHarvest, HarvestExpectation.No, 1000)) }
        clickGuidance("View detailed guidance")
        compose.onNodeWithText("Detailed guidance").assertExists()
        compose.onNodeWithText("Back").performScrollTo().performClick()

        for (limit in listOf(null, 12.0, 20.0)) {
            compose.runOnIdle { record.value = record.value.copy(personalCoverTargetPercent = limit) }
            compose.onNodeWithTag("weed-limit-next-step").assertDoesNotExist()
        }
        for (invalid in listOf(original.copy(areaM2 = null, areaUnavailableCauses = setOf(AreaUnavailableCause.NearHorizon)),
            original.copy(weedCount = 99), original.copy(treatment = treatment.copy(weedProfile = "dicot")))) {
            compose.runOnIdle { record.value = record.value.copy(result = invalid, personalCoverTargetPercent = 10.0) }
            compose.onNodeWithTag("weed-limit-next-step").assertDoesNotExist()
        }
        compose.runOnIdle { record.value = record.value.copy(result = original, personalCoverTargetPercent = 0.0) }
        compose.onNodeWithTag("weed-limit-next-step").assertDoesNotExist()
        compose.onAllNodes(hasTestTag("detailed-guidance-action")).assertCountEquals(1)
        compose.onNode(hasText("12.00 m\u00b2") and hasAnyAncestor(hasTestTag("cover-target-comparison"))).assertExists()
        compose.runOnIdle { actionAvailable.value = false; record.value = record.value.copy(growerContext = null) }
        compose.onNodeWithTag("weed-limit-next-step").assertDoesNotExist()
        compose.onNodeWithTag("detailed-guidance-action").assertDoesNotExist()
        compose.onNode(hasText("12.00 m\u00b2") and hasAnyAncestor(hasTestTag("cover-target-comparison"))).assertExists()
        compose.runOnIdle {
            actionAvailable.value = true
            record.value = record.value.copy(id = 2000, sourceVideoId = 2, growerContext = null)
        }
        clickGuidance("Add vineyard conditions")
        compose.onNodeWithText("Vineyard conditions").assertExists()
        compose.runOnIdle { assertEquals(listOf(1000L, 1000L, 2000L), requested); assertEquals(original, record.value.result) }
    }

    @Test fun savedAnswersAreChangedWithEditOnly() {
        val treatment = ReferenceData.herbicideMatrix(context).recommend(3, 2, 5, 100.0, 4.0, 1.0, 3.0)
        val answers = GrowerContext(VineAge.TwoYears, VineGrowthStage.FruitDevelopment,
            HarvestExpectation.Yes, 1000, vineyardCountry = "US", vineyardRegion = "Oregon")
        val record = SavedAnalysisRecord(1000, 1, "source.mp4", 10, RowMetadata(), result(treatment), growerContext = answers)
        var edits = 0
        compose.setContent { Viewport { FieldGuidanceScreen(record, {}, { edits++ }) } }
        compose.onNodeWithTag("clear-answers").assertDoesNotExist()
        compose.onNodeWithTag("edit-answers").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(1, edits) }
        checkLayouts()
    }

    private fun assertReportValue(label: String, value: String) {
        // Weed area and volume moved from rows to the key-figure tiles, which use shorter labels.
        val shown = mapOf("Estimated weed area" to "Weed area", "Estimated weed volume" to "Weed volume")[label] ?: label
        val scope = hasAnyAncestor(hasTestTag("result-value-$shown"))
        compose.onNode(hasText(shown) and scope).performScrollTo().assertIsDisplayed()
        compose.onNode(hasText(value) and scope).performScrollTo().assertIsDisplayed()
    }

    private fun clickUnavailable(label: String) {
        val shown = mapOf("Estimated weed area" to "Weed area", "Estimated weed volume" to "Weed volume")[label] ?: label
        compose.onNode(hasText("Unavailable") and hasAnyAncestor(hasTestTag("result-value-$shown")))
            .performScrollTo().performClick()
    }

    /** A note alone under its group heading ("Weed volume", "All estimates") is shown without its "Volume: " prefix. */
    private fun groupedNote(key: ResultText) =
        ResultWording.text(key).let { it.substringAfter(": ", it).replaceFirstChar { c -> c.uppercase() } }

    private fun openDisclosure(title: String) {
        val collapsed = hasText(title) and SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Collapsed")
        if (compose.onAllNodes(collapsed).fetchSemanticsNodes().isNotEmpty()) {
            compose.onNode(collapsed).performScrollTo().performClick()
        }
    }

    private fun assertNarrative(text: String) {
        val scope = hasAnyAncestor(hasTestTag("guidance-${text.hashCode()}"))
        guidanceCopy(text, ReferenceData.guidanceSummaries(context)).bullets.forEach {
            compose.onAllNodes(hasText(it) and scope).assertCountEquals(1)
        }
    }

    /** Counts in the Detailed guidance "Your vineyard" card (2026-11-09 layout). */
    private fun assertDetectedCounts(monocots: String, dicots: String) {
        val basis = hasAnyAncestor(hasTestTag("guidance-basis"))
        compose.onNode(hasText("Monocot (grass)") and basis).performScrollTo().assertIsDisplayed()
        compose.onNode(hasText("Dicot (broadleaf)") and basis).assertIsDisplayed()
        compose.onAllNodes(hasText(monocots) and basis).onFirst().assertIsDisplayed()
        compose.onAllNodes(hasText(dicots) and basis).onFirst().assertIsDisplayed()
    }

    private fun hasTestTagStartingWith(prefix: String) = SemanticsMatcher("TestTag starts with $prefix") {
        androidx.compose.ui.semantics.SemanticsProperties.TestTag in it.config && it.config[androidx.compose.ui.semantics.SemanticsProperties.TestTag].startsWith(prefix)
    }

    private fun assertFontSize(matcher: SemanticsMatcher, expectedSp: Int) {
        val node = compose.onNode(matcher).fetchSemanticsNode()
        compose.runOnIdle {
            val layouts = mutableListOf<TextLayoutResult>()
            node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
            assertTrue(layouts.isNotEmpty())
            layouts.forEach { assertEquals(expectedSp.sp, it.layoutInput.style.fontSize) }
        }
    }

    @androidx.compose.runtime.Composable
    private fun Viewport(content: @androidx.compose.runtime.Composable () -> Unit) {
        val view = LocalView.current
        DisposableEffect(view) {
            val previous = view.keepScreenOn
            view.keepScreenOn = true
            onDispose { view.keepScreenOn = previous }
        }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalDensity provides Density(constraints.maxWidth / 414f, font)) {
                WeedScannerTheme {
                    androidx.compose.foundation.layout.Box(Modifier.width(width.dp).height(640.dp).testTag("recommendation")) {
                        content()
                    }
                }
            }
        }
    }

    private fun checkLayouts() {
        val nodes = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), true)
            .fetchSemanticsNodes()
        compose.runOnIdle {
            nodes.forEach { node ->
                val layouts = mutableListOf<TextLayoutResult>()
                node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
                layouts.forEach { layout ->
                    assertFalse(layout.layoutInput.text.text, layout.multiParagraph.height - layout.size.height > 2f)
                    assertFalse(layout.layoutInput.text.text, (0 until layout.lineCount).any {
                        layout.getLineRight(it) - layout.size.width > 2f || layout.getLineLeft(it) < -2f
                    })
                }
            }
        }
    }

    private fun screenshot(position: String) {
        val tag = if (position == "cover_target_dialog") "cover-target-dialog" else "recommendation"
        // Review pictures only; the test tool cannot capture dialogs before Android 9.
        if (tag == "cover-target-dialog" && android.os.Build.VERSION.SDK_INT < 28) return
        val bitmap = compose.onNodeWithTag(tag).captureToImage().asAndroidBitmap()
        testOutput("recommendation_${width}_${(font * 100).toInt()}_$position.png").outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
