package com.paperweed.weedscanner

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.espresso.Espresso
import androidx.test.platform.app.InstrumentationRegistry
import com.paperweed.weedscanner.ui.RecordingIdentityFields
import com.paperweed.weedscanner.ui.ScanMethodScreen
import com.paperweed.weedscanner.ui.theme.WeedScannerTheme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RecordingIdentityLayoutTest {
    @get:Rule val compose = createComposeRule()
    private val metadata = mutableStateOf(RowMetadata())

    @Test fun optionalFieldsAtNormalSize() = checkFields(414, 1f)

    @Test fun optionalFieldsOnSmallPhoneWithLargeText() = checkFields(320, 1.5f)

    @Test fun captureMethodsAllowBlankIdentification() {
        var recorded = false
        var imported = false
        compose.setContent {
            WeedScannerTheme {
                ScanMethodScreen(RowMetadata(), { recorded = true }, { imported = true })
            }
        }
        compose.onNodeWithText("Record Video").performScrollTo().performClick()
        compose.onNodeWithText("Continue to Record Video").performScrollTo().performClick()
        compose.onNodeWithText("Import Video").performScrollTo().performClick()
        compose.onNodeWithText("Continue to Import Video").performScrollTo().performClick()
        compose.runOnIdle {
            assertTrue(recorded)
            assertTrue(imported)
        }
    }

    private fun checkFields(width: Int, font: Float) {
        compose.setContent {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                CompositionLocalProvider(LocalDensity provides Density(constraints.maxWidth / 414f, font)) {
                    WeedScannerTheme {
                        Column(Modifier.width(width.dp).background(Color.White).padding(18.dp)) {
                            RecordingIdentityFields(metadata.value) { metadata.value = it }
                        }
                    }
                }
            }
        }
        compose.onNodeWithText("Block").assertDoesNotExist()
        compose.onNodeWithText("Location / label (optional)").performTextReplacement("Near the gate")
        Espresso.closeSoftKeyboard()
        compose.onNodeWithText("Add Block / Row (optional)").performClick()
        compose.onNodeWithText("Block").performTextReplacement("West")
        compose.onNodeWithText("Row").performTextReplacement("12")
        Espresso.closeSoftKeyboard()
        compose.onNodeWithText("Location / label (optional)").assertIsDisplayed()
        compose.onNodeWithText("Block").assertIsDisplayed()
        compose.onNodeWithText("Row").assertIsDisplayed()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        File(context.cacheDir, "location_label_${width}.png").outputStream().use {
            compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        val textNodes = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult),
            useUnmergedTree = true).fetchSemanticsNodes()
        val issues = mutableListOf<String>()
        compose.runOnIdle {
            textNodes.filterNot { it.config.contains(SemanticsProperties.EditableText) }.forEach { node ->
                val layouts = mutableListOf<TextLayoutResult>()
                node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
                layouts.forEach { layout ->
                    // Match the existing layout audit's tolerance for subpixel font rounding.
                    val vertical = layout.multiParagraph.height - layout.size.height
                    val horizontal = (0 until layout.lineCount).maxOf { layout.getLineRight(it) - layout.size.width }
                    if (vertical > 2f || horizontal > 2f) {
                        issues += "${layout.layoutInput.text}: vertical=$vertical horizontal=$horizontal"
                    }
                }
            }
        }
        assertTrue("Clipped text: $issues", issues.isEmpty())
        compose.onNodeWithText("Hide Block / Row (optional)").performClick()
        compose.onNodeWithText("Block").assertDoesNotExist()
        compose.runOnIdle {
            assertEquals("Near the gate", metadata.value.title)
            assertEquals("West", metadata.value.block)
            assertEquals("12", metadata.value.row)
        }
    }
}
