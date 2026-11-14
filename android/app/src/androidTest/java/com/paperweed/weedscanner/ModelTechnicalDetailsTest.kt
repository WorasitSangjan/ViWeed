package com.paperweed.weedscanner

import android.graphics.Bitmap
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.paperweed.weedscanner.ui.ModelTechnicalDetailsSection
import com.paperweed.weedscanner.ui.theme.WeedScannerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import java.io.File

class ModelTechnicalDetailsTest {
    @get:Rule val compose = createComposeRule()

    @Test fun technicalDetailsAreGroupedReadableAndToggleWithoutChangingResults() {
        val args = InstrumentationRegistry.getArguments()
        val width = args.getString("widthDp")?.toInt() ?: 320
        val font = args.getString("fontScale")?.toFloat() ?: 1.5f
        val result = AnalysisResult(10, 6, 4, framesScanned = 50, videoDurationSeconds = 10,
            avgDetectionsPerFrame = 2.5f, countingMethod = "feature_motion_tracks_v19", scanQuality = "Standard",
            samplingRate = "5 fps", annotatedVideoPath = null, confidenceThreshold = 0.1f,
            modelInput = "[1, 3, 960, 960]", modelOutput = "[1, 18900, 6]",
            areaMethod = "Estimated green ground-projected area v2: exact projection",
            volumeMethod = "Estimated area times assumed weed height (not measured)")
        val original = result.copy()
        compose.setContent {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                CompositionLocalProvider(LocalDensity provides Density(constraints.maxWidth / 414f, font)) {
                    WeedScannerTheme {
                        var expanded by remember { mutableStateOf(false) }
                        Column(Modifier.width(width.dp).height(640.dp).testTag("details")
                            .verticalScroll(rememberScrollState()).padding(16.dp)) {
                            ModelTechnicalDetailsSection(result, expanded) { expanded = !expanded }
                        }
                    }
                }
            }
        }
        compose.onNodeWithText("Detection settings").assertDoesNotExist()
        compose.onNodeWithText("Show").performClick()
        checkTextLayouts()
        screenshot("top", width, font)
        compose.onNodeWithText("Possible boxes returned (output): 18,900 possible boxes per frame, before filtering; not a weed count.")
            .performScrollTo()
        checkTextLayouts()
        screenshot("bottom", width, font)
        compose.onNodeWithText("Hide").performScrollTo().performClick()
        compose.onNodeWithText("Model image and data").assertDoesNotExist()
        assertEquals(original, result)
    }

    private fun checkTextLayouts() {
        val nodes = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), true)
            .fetchSemanticsNodes()
        compose.runOnIdle {
            for (node in nodes) {
                val layouts = mutableListOf<TextLayoutResult>()
                node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
                for (layout in layouts) {
                    assertFalse(layout.layoutInput.text.text, layout.multiParagraph.height - layout.size.height > 2f)
                    assertFalse(layout.layoutInput.text.text, (0 until layout.lineCount).any {
                        layout.getLineRight(it) - layout.size.width > 2f
                    })
                }
            }
        }
    }

    private fun screenshot(position: String, width: Int, font: Float) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val bitmap = compose.onNodeWithTag("details").captureToImage().asAndroidBitmap()
        File(context.cacheDir, "model_details_${width}_${(font * 100).toInt()}_$position.png").outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
