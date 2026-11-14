package com.paperweed.weedscanner

import android.graphics.Bitmap
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import androidx.test.espresso.Espresso
import com.paperweed.weedscanner.ui.GrowerQuestionsScreen
import com.paperweed.weedscanner.ui.WeedScannerApp
import com.paperweed.weedscanner.ui.theme.WeedScannerTheme
import com.paperweed.weedscanner.ui.theme.WeedBackground
import com.paperweed.weedscanner.ui.theme.WeedControlGuidanceContainer
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Before
import org.junit.Test

class GrowerQuestionsFlowTest {
    @get:Rule val compose = createComposeRule()

    @Before fun keepTestActivityAwake() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).forEach {
                it.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }
    private val metadata = RowMetadata(locationLabel = "North vineyard", fovSource = "Manual input")
    private val result = AnalysisResult(12, 7, 5, framesScanned = 20, videoDurationSeconds = 10,
        avgDetectionsPerFrame = 1f, countingMethod = "unchanged", scanQuality = "Standard", samplingRate = "5 fps",
        annotatedVideoPath = null, confidenceThreshold = 0.1f, modelInput = "input", modelOutput = "output")
    private fun record(id: Long) = SavedAnalysisRecord(id, 1, "same_source.mp4", 10, metadata, result)

    @Test fun answersSaveReopenAndStayWithTheirAnalysis() = checkFlow(414, 1f)
    @Test fun answersAndGuidanceFitSmallPhoneWithLargeText() = checkFlow(320, 1.5f)

    private fun checkFlow(width: Int, font: Float) {
        val context = InstrumentationRegistry.getInstrumentation().context
        val preferences = context.getSharedPreferences("weedscanner_analysis_history", 0)
        val store = AnalysisHistoryStore(context)
        val records = mutableStateOf(listOf(record(200), record(100)))
        val state = mutableStateOf(AnalysisState())
        try {
            store.save(records.value)
            compose.setContent {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    CompositionLocalProvider(LocalDensity provides Density(constraints.maxWidth / 414f, font)) {
                        WeedScannerTheme {
                            Box(Modifier.width(width.dp).height(640.dp).testTag("grower_page")) {
                                WeedScannerApp(
                                    cameraStatus = CameraStatus(), recordingState = RecordingState(),
                                    rowMetadata = RowMetadata(), savedVideos = emptyList(), savedAnalyses = records.value,
                                    analysisState = state.value, historyNavigationRequest = 0,
                                    onCameraReady = { _, _ -> }, onRowMetadataChange = {},
                                    onCheckPhoneCamera = { value, checked -> checked(value) },
                                    onRefreshGps = {}, onRecordToggle = {}, onPauseToggle = {}, onOpenPhoneCamera = {},
                                    onOpenVideo = {}, onShareVideo = {}, onOpenDetectedVideo = {}, onShareDetectedVideo = {},
                                    onDeleteDetectedVideo = {}, onOpenAnalysisRecord = { record ->
                                        state.value = AnalysisState(selectedVideoId = record.sourceVideoId,
                                            result = record.result, selectedAnalysisId = record.id)
                                    }, onDeleteAnalysisRecord = {}, onAnalyzeVideo = { _, _ -> }, onSaveVideoSetup = {},
                                    onDeleteVideo = {}, onImportVideo = {},
                                    onSaveGrowerContext = { record, answers ->
                                        val updated = store.saveGrowerContext(record.id, answers)
                                        if (updated != null) records.value = updated
                                        updated != null
                                    },
                                )
                            }
                        }
                    }
                }
            }
            compose.onNodeWithText("Analysis").performClick()
            compose.onAllNodes(hasText("Analysis") and hasClickAction())[1].performScrollTo().performClick()
            compose.onNodeWithText("Get vineyard-specific guidance").performScrollTo().performClick()
            compose.onNodeWithText("Enter current vineyard conditions for today's guidance.").assertDoesNotExist()
            compose.onNodeWithText("Use conditions now, not those in an older video.").assertDoesNotExist()
            // The form sits in the same blue area as Basic control guidance, with the same icon.
            compose.onNodeWithTag("guidance-heading-icon").assertExists()
            compose.onNodeWithText("Vineyard conditions").performScrollTo()
            val formHeading = compose.onNodeWithTag("guidance-page-heading").captureToImage().asAndroidBitmap()
            assertEquals(WeedControlGuidanceContainer.toArgb(), formHeading.getPixel(formHeading.width - 2, formHeading.height - 2))
            checkText()
            screenshot("grower_heading_$width.png")
            compose.onNodeWithText("Save & view guidance").performScrollTo().assertIsNotEnabled()
            choose("Vineyard location", "California")
            compose.onNodeWithContentDescription("Choose Vineyard location").performScrollTo()
            checkText()
            screenshot("grower_location_$width.png")
            choose("Vine age", "First year")
            choose("Vine growth stage", "Budbreak to flowering")
            choose("Harvest expected this season?", "Yes")
            compose.onNodeWithText("Save & view guidance").performScrollTo()
            checkText()
            screenshot("grower_form_$width.png")
            compose.onNodeWithText("Save & view guidance").performClick()
            compose.onNodeWithText("Detailed guidance").assertIsDisplayed()
            compose.onNodeWithTag("guidance-heading-icon").assertIsDisplayed()
            val resultHeading = compose.onNodeWithTag("guidance-page-heading").captureToImage().asAndroidBitmap()
            assertEquals(WeedControlGuidanceContainer.toArgb(), resultHeading.getPixel(resultHeading.width - 2, resultHeading.height - 2))
            // 2026-11-09 layout: "Your vineyard" is a compact card of label/value pairs, and the
            // vineyard checks, notes and sources sit in one "Sources and notes" fold.
            compose.onNodeWithText("Your vineyard").performScrollTo().assertIsDisplayed()
            compose.onAllNodesWithText("California")[0].performScrollTo().assertIsDisplayed()
            checkText()
            screenshot("grower_guidance_$width.png")
            compose.onNodeWithText("Sources and notes").performScrollTo().performClick()
            compose.onNodeWithText("Checks for your vineyard").performScrollTo().assertIsDisplayed()
            compose.onNodeWithTag("vineyard-check-Harvest").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("Not checked by this app").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("California DPR: Restricted-material notices").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("EPA: Endangered Species Protection Bulletins").performScrollTo().assertIsDisplayed()
            checkText()
            compose.onNodeWithText("Sources and notes").performScrollTo().performClick()
            compose.onNodeWithText("EPA: Endangered Species Protection Bulletins").assertDoesNotExist()
            compose.runOnIdle {
                val saved = AnalysisHistoryStore(context).load()
                assertEquals(VineAge.FirstYear, saved.single { it.id == 100L }.growerContext?.vineAge)
                assertEquals("United States", saved.single { it.id == 100L }.growerContext?.vineyardCountry)
                assertEquals("California", saved.single { it.id == 100L }.growerContext?.vineyardRegion)
                assertNull(saved.single { it.id == 200L }.growerContext)
                assertTrue(saved.all { it.result == result && it.metadata == metadata })
            }
            compose.onNodeWithText("Back").performScrollTo().performClick()
            compose.onNodeWithText("View vineyard-specific guidance").performScrollTo().performClick()
            compose.onNodeWithTag("edit-answers").performScrollTo().performClick()
            compose.onNodeWithText("Vineyard location").performScrollTo().assertTextContains("California")
            choose("Vineyard location", "Outside the US")
            choose("Vine age", "Mixed ages")
            compose.onNodeWithText("Back").performScrollTo().performClick()
            compose.runOnIdle {
                assertEquals(VineAge.FirstYear, records.value.single { it.id == 100L }.growerContext?.vineAge)
                assertEquals("United States", records.value.single { it.id == 100L }.growerContext?.vineyardCountry)
            }
            compose.onNodeWithText("Analysis").performClick()
            compose.onAllNodes(hasText("Analysis") and hasClickAction())[0].performScrollTo().performClick()
            compose.onNodeWithText("Get vineyard-specific guidance").performScrollTo().performClick()
            // A new analysis starts from the last saved stable answers, with no note about where they came from.
            compose.onNodeWithTag("carried-answers-note").assertDoesNotExist()
            compose.onNodeWithText("Vineyard location").performScrollTo().assertTextContains("California")
            choose("Vine age", "Not sure")
            choose("Vine growth stage", "Not sure")
            choose("Harvest expected this season?", "Not sure")
            compose.onNodeWithText("Save & view guidance").performScrollTo().performClick()
            compose.runOnIdle {
                val second = store.load().single { it.id == 200L }.growerContext!!
                assertEquals(VineAge.Unknown, second.vineAge)
                assertEquals(VineGrowthStage.Unknown, second.vineStage)
                assertEquals(HarvestExpectation.Unknown, second.harvest)
                assertEquals("United States", second.vineyardCountry)
                assertEquals("California", second.vineyardRegion)
                assertEquals(VineAge.FirstYear, store.load().single { it.id == 100L }.growerContext?.vineAge)
            }
        } finally { preferences.edit().clear().commit() }
    }

    @Test fun failedSaveKeepsAnswersAndShowsRecovery() {
        // Location is required since 2026-11-08; without it Save stays disabled and nothing fails.
        val existing = record(100).copy(growerContext = GrowerContext(VineAge.Mixed,
            VineGrowthStage.AfterHarvest, HarvestExpectation.No, 1000,
            vineyardCountry = "United States", vineyardRegion = "California"))
        compose.setContent { WeedScannerTheme { GrowerQuestionsScreen(existing, {}, onSave = { _, _ -> false }) } }
        compose.onNodeWithText("Save & view guidance").performScrollTo().performClick()
        compose.onNodeWithText("Could not save answers. Try again or return to Analysis.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Mixed ages").performScrollTo().assertIsDisplayed()
    }

    private fun choose(title: String, option: String) {
        compose.onNodeWithContentDescription("Choose $title").performScrollTo().performClick()
        compose.onAllNodes(hasText(option) and hasClickAction()).fetchSemanticsNodes().let {
            compose.onAllNodes(hasText(option) and hasClickAction())[it.lastIndex].performScrollTo().performClick()
        }
    }

    private fun checkText() {
        val nodes = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), true)
            .fetchSemanticsNodes()
        compose.runOnIdle {
            nodes.filterNot { it.config.contains(SemanticsProperties.EditableText) }.forEach { node ->
                val layouts = mutableListOf<TextLayoutResult>()
                node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
                layouts.forEach { layout ->
                    assertTrue("Clipped: ${layout.layoutInput.text}", layout.multiParagraph.height - layout.size.height <= 2f &&
                        (0 until layout.lineCount).none { layout.getLineRight(it) - layout.size.width > 2f })
                }
            }
        }
    }

    private fun screenshot(name: String) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        File(context.cacheDir, name).outputStream().use {
            compose.onNodeWithTag("grower_page").captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
