package com.paperweed.weedscanner

import android.graphics.Bitmap
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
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
import com.paperweed.weedscanner.ui.ScanSetupScreen
import com.paperweed.weedscanner.ui.theme.WeedScannerTheme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DetectionModeCopyTest {
    @get:Rule val compose = createComposeRule()

    @Test fun namesAndSelectionsAtNormalSize() = checkModes(414, 1f)

    @Test fun namesAndSelectionsAtSmallSizeWithLargeText() = checkModes(320, 1.5f)

    private fun checkModes(width: Int, font: Float) {
        val video = SavedRowVideo(1, "test.mp4", RowMetadata(locationLabel = "North vineyard"), 300)
        val selected = mutableStateOf(ScanQuality.Standard)
        var startedWith: ScanQuality? = null
        compose.setContent {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                CompositionLocalProvider(LocalDensity provides Density(constraints.maxWidth / 414f, font)) {
                    WeedScannerTheme {
                        androidx.compose.foundation.layout.Box(Modifier.width(width.dp).height(640.dp).testTag("mode_page")) {
                            ScanSetupScreen(
                                video = video,
                                selectedQuality = selected.value,
                                onQualityChange = { selected.value = it },
                                onBackToHistory = {},
                                onEditSetup = {},
                                onRunAnalysis = { startedWith = selected.value },
                            )
                        }
                    }
                }
            }
        }
        // Detection setup has two pages since 2026-11; the mode choice is on page 2.
        compose.onNodeWithText("Next: Detection mode").performScrollTo().performClick()
        compose.onNodeWithText("Detection mode").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Choose detection quality").assertDoesNotExist()
        checkText()
        screenshot("mode_${width}_top.png")
        for (mode in ScanQuality.entries) {
            compose.onNodeWithText(mode.displayLabel).performScrollTo().performClick()
            compose.onNodeWithText(mode.definition).assertIsDisplayed()
            compose.onNodeWithText("${mode.fps} fps").assertIsDisplayed()
            compose.runOnIdle { assertEquals(mode, selected.value) }
            checkText()
        }
        screenshot("mode_${width}_bottom.png")
        compose.onNodeWithText("Start detection").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(ScanQuality.High, startedWith) }
    }

    private fun checkText() {
        val nodes = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), true)
            .fetchSemanticsNodes()
        compose.runOnIdle {
            nodes.filterNot { it.config.contains(SemanticsProperties.EditableText) }.forEach { node ->
                val layouts = mutableListOf<TextLayoutResult>()
                node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
                layouts.forEach { layout ->
                    val vertical = layout.multiParagraph.height - layout.size.height
                    val horizontal = (0 until layout.lineCount).any { layout.getLineRight(it) - layout.size.width > 2f }
                    assertTrue("Clipped: ${layout.layoutInput.text}", vertical <= 2f && !horizontal)
                }
            }
        }
    }

    private fun screenshot(name: String) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        testOutput(name).outputStream().use {
            compose.onNodeWithTag("mode_page").captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
