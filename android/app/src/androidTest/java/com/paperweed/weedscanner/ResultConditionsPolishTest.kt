package com.paperweed.weedscanner

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.platform.app.InstrumentationRegistry
import com.paperweed.weedscanner.guidance.*
import com.paperweed.weedscanner.measure.*
import com.paperweed.weedscanner.reference.*
import com.paperweed.weedscanner.ui.AnalysisResultScreen
import com.paperweed.weedscanner.ui.FieldGuidanceScreen
import com.paperweed.weedscanner.ui.GrowerQuestionsScreen
import com.paperweed.weedscanner.ui.LocalMeasurementUnits
import com.paperweed.weedscanner.ui.theme.*
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ResultConditionsPolishTest {
    @get:Rule val compose = createComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun normalPhone() = checkPages(414, 780, 1f)

    @Test fun narrowPhoneWithLargeText() = checkPages(320, 640, 1.5f)

    @Test fun landscape() = checkPages(640, 360, 1f)

    private fun checkPages(width: Int, height: Int, font: Float) {
        val metadata = RowMetadata(locationLabel = "North vineyard west row 124",
            gpsLocation = "44.123456, -120.123456", gpsAccuracyMeters = 5f)
        val video = SavedRowVideo(1, "/fixture/import_north_vineyard_row_124.mp4", metadata, 300)
        val treatment = ReferenceData.herbicideMatrix(context).recommend(2, 3, 5, 100.0, 4.0, 1.0, 3.0)
        val result = AnalysisResult(5, 2, 3, areaM2 = 4.0, volumeCm3 = 600_000,
            framesScanned = 1500, videoDurationSeconds = 300, avgDetectionsPerFrame = 2f,
            countingMethod = "feature_motion_tracks_v19", scanQuality = "Standard", samplingRate = "5 fps",
            annotatedVideoPath = "/fixture/detected_north_vineyard_row_124.mp4", confidenceThreshold = 0.1f,
            modelInput = "[1, 960, 960, 3]", modelOutput = "[1, 300, 6]", treatment = treatment,
            volumeMethod = "Estimated area times assumed weed height (not measured)")
        val record = mutableStateOf(SavedAnalysisRecord(1792045015240, 1, video.filePath, 300, metadata, result))
        val screen = mutableStateOf("results")
        val allowSave = mutableStateOf(false)
        var opened = 0
        var shared = 0
        var deleted = 0
        compose.setContent {
            val view = LocalView.current
            DisposableEffect(view) {
                val previous = view.keepScreenOn
                view.keepScreenOn = true
                onDispose { view.keepScreenOn = previous }
            }
            BoxWithConstraints(Modifier.fillMaxSize()) {
                CompositionLocalProvider(LocalDensity provides Density(constraints.maxWidth.toFloat() / maxOf(414, width), font),
                    LocalMeasurementUnits provides MeasurementUnits.Metric) {
                    WeedScannerTheme {
                        Box(Modifier.width(width.dp).height(height.dp).background(WeedBackground).testTag("polished-pages")) {
                            when (screen.value) {
                                "conditions" -> GrowerQuestionsScreen(record.value, { screen.value = "results" }) { current, answers ->
                                    if (allowSave.value) {
                                        record.value = current.copy(growerContext = answers)
                                        screen.value = "guidance"
                                        true
                                    } else false
                                }
                                "guidance" -> FieldGuidanceScreen(record.value, { screen.value = "results" }, { screen.value = "conditions" })
                                else -> AnalysisResultScreen(video, AnalysisState(selectedVideoId = 1, result = result), {},
                                    { opened++ }, { shared++ }, { deleted++ },
                                    onDetailedGuidance = { screen.value = if (record.value.growerContext == null) "conditions" else "guidance" },
                                    hasSavedGrowerContext = record.value.growerContext != null,
                                    growerContext = record.value.growerContext)
                            }
                        }
                    }
                }
            }
        }
        fun capture(name: String) {
            checkText()
            testOutput("polish_${width}_${height}_${(font * 100).toInt()}_$name.png").outputStream().use {
                compose.onNodeWithTag("polished-pages").captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        }
        // Sizes since the 2026-11-10 restyle: screen title 24, block title 21, body 14.
        assertRole(hasText("Analysis result"), 24, WeedText)
        assertRole(hasText("Back"), 14, WeedPrimary)
        assertRole(hasText("View video"), 14, WeedPrimary) // green pill button since the restyle
        compose.onNodeWithText("Analysis result").performScrollTo()
        capture("result_header")
        compose.onNodeWithText("View video").performScrollTo().performClick()
        compose.onNodeWithText("Share").performScrollTo().performClick()
        compose.onNodeWithText("Delete").performScrollTo().performClick()
        compose.onNodeWithText("Delete detected video?").assertIsDisplayed()
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithText("Show").performScrollTo().performClick()
        assertRole(hasText("Detection settings"), 13, WeedText)
        compose.onNodeWithText("Detection settings").performScrollTo()
        capture("technical_details")
        compose.onNodeWithText("Hide").performScrollTo().performClick()
        assertRole(hasText("Detection results"), 21, WeedText)
        assertRole(hasText("Area"), 17, WeedText) // titles are black since the restyle
        assertRole(hasText("Monocot (grass-type) weeds"), 14, WeedMutedText) // labels are grey since the restyle
        assertRole(hasText("4.00 m\u00b2") and hasAnyAncestor(hasTestTag("result-value-Weed area")), 17, WeedText) // key-figure tile
        compose.onNodeWithText("Detection results").performScrollTo()
        capture("detection_results")
        assertRole(hasText("Basic control guidance"), 21, WeedText)
        compose.onNodeWithText("Add vineyard conditions").performScrollTo()
        capture("control_guidance")
        compose.onNodeWithText("Add vineyard conditions").performClick()
        // Same blue title and size as Basic control guidance.
        assertRole(hasText("Vineyard conditions"), 24, WeedText)
        assertRole(hasText("Back"), 14, WeedInfoText)
        assertRole(hasTestTag("vineyard-analysis-context"), 14, WeedControlGuidanceMutedText) // grey on blue pages (DESIGN.md)
        // Vineyard location is a required question since 2026-11-08 (chosen below).
        compose.onNodeWithText("Vineyard conditions").performScrollTo()
        capture("conditions_header")
        compose.onNodeWithText("Save & view guidance").performScrollTo().assertIsNotEnabled()
        for ((title, value) in listOf("Vineyard location" to "Oregon", "Vine age" to "2 years", "Vine growth stage" to "After harvest",
            "Harvest expected this season?" to "No")) {
            compose.onNodeWithContentDescription("Choose $title").performScrollTo().performClick()
            capture("menu_${title.hashCode()}")
            compose.onNodeWithText(value).performScrollTo().performClick()
        }
        compose.onNodeWithText("Save & view guidance").performScrollTo().performClick()
        assertRole(hasText("Could not save answers. Try again or return to Analysis."), 14, WeedError)
        compose.onNodeWithText("Could not save answers. Try again or return to Analysis.").performScrollTo()
        capture("save_error")
        compose.runOnIdle { allowSave.value = true }
        compose.onNodeWithText("Save & view guidance").performScrollTo().performClick()
        compose.onNodeWithText("Detailed guidance").assertExists()
        compose.onNodeWithText("Back").performScrollTo().performClick()
        compose.onNodeWithText("View detailed guidance").performScrollTo().assertIsDisplayed()
        compose.runOnIdle {
            assertEquals(1, opened)
            assertEquals(1, shared)
            assertEquals(0, deleted)
            assertEquals(result, record.value.result)
            assertEquals(metadata, record.value.metadata)
            assertEquals(VineAge.TwoYears, record.value.growerContext?.vineAge)
        }
    }

    private fun assertRole(matcher: SemanticsMatcher, size: Int, color: Color) {
        val node = compose.onNode(matcher).fetchSemanticsNode()
        compose.runOnIdle {
            val layouts = mutableListOf<TextLayoutResult>()
            node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
            assertTrue("No text layout for $matcher", layouts.isNotEmpty())
            layouts.forEach {
                assertEquals(size.sp, it.layoutInput.style.fontSize)
                assertEquals(color, it.layoutInput.style.color)
                assertEquals(0.sp, it.layoutInput.style.letterSpacing)
            }
        }
    }

    private fun checkText() {
        val nodes = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), true).fetchSemanticsNodes()
        compose.runOnIdle { nodes.forEach { node ->
            val layouts = mutableListOf<TextLayoutResult>()
            node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
            layouts.forEach { layout ->
                assertTrue("Clipped: ${layout.layoutInput.text}", layout.multiParagraph.height - layout.size.height <= 2f &&
                    (0 until layout.lineCount).none { layout.getLineRight(it) - layout.size.width > 2f })
            }
        } }
    }
}
