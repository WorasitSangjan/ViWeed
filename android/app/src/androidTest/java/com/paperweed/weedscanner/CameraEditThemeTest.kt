package com.paperweed.weedscanner

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.paperweed.weedscanner.measure.*
import com.paperweed.weedscanner.reference.*
import com.paperweed.weedscanner.ui.CameraSpecCheckBlock
import com.paperweed.weedscanner.ui.LocalChangeMeasurementUnits
import com.paperweed.weedscanner.ui.LocalMeasurementUnits
import com.paperweed.weedscanner.ui.MeasurementUnitSelector
import com.paperweed.weedscanner.ui.MountingSetupScreen
import com.paperweed.weedscanner.ui.theme.WeedScannerTheme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CameraEditThemeTest {
    @get:Rule val compose = createComposeRule()
    private val camera = CameraStatus(phoneModel = "This phone", lensProfiles = listOf(LensProfile("Rear wide 1x", "0", 4f, 80f, 60f)))

    @Test
    fun phoneModelExplainsWhyFieldOfViewIsNeededBeforeSelection() {
        compose.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, 1.5f)) {
                WeedScannerTheme {
                    Column(Modifier.width(320.dp).verticalScroll(rememberScrollState())) {
                        CameraSpecCheckBlock(camera, RowMetadata(), {}, {})
                    }
                }
            }
        }
        val explanation = "Phone and camera details help estimate the field of view (how much the camera sees) for weed-area calculations."
        compose.onNodeWithText(explanation).performScrollTo()
        compose.onNodeWithText("Auto check").performScrollTo()
        val node = compose.onNodeWithText(explanation).fetchSemanticsNode()
        val auto = compose.onNodeWithText("Auto check").fetchSemanticsNode()
        assertTrue("Explain the purpose before selecting a phone", node.boundsInRoot.bottom <= auto.boundsInRoot.top)
        compose.runOnIdle {
            val layouts = mutableListOf<TextLayoutResult>()
            node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
            assertTrue(layouts.isNotEmpty())
            layouts.forEach { layout ->
                assertTrue(layout.multiParagraph.height - layout.size.height <= 2f)
                assertTrue((0 until layout.lineCount).all { layout.getLineRight(it) <= layout.size.width + 2f })
            }
        }
        screenshot("phone_model_fov_why.png")
    }

    @Test
    fun compactUnitsAreInlineAndGreenAtLargeFontSize() {
        val units = mutableStateOf(MeasurementUnits.US)
        compose.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, 1.3f),
                LocalMeasurementUnits provides units.value,
                LocalChangeMeasurementUnits provides { units.value = it }) {
                WeedScannerTheme { Column(Modifier.padding(16.dp)) { MeasurementUnitSelector() } }
            }
        }
        val label = compose.onNodeWithText("Measurement units").fetchSemanticsNode().boundsInRoot
        val button = compose.onNodeWithText("US").fetchSemanticsNode().boundsInRoot
        assertTrue("Units must be beside the label", label.right <= button.left)
        assertTrue("Units and label must share one row", label.center.y in button.top..button.bottom)
        val pixels = compose.onNodeWithText("US").captureToImage().toPixelMap()
        assertTrue((0 until pixels.height).any { y -> (0 until pixels.width).any { x ->
            val color = pixels[x, y]
            color.green > color.red + 0.15f && color.green > color.blue + 0.1f
        } })
        screenshot("units_inline_green.png")
        compose.onNodeWithText("Metric").performClick()
        compose.runOnIdle { assertEquals(MeasurementUnits.Metric, units.value) }
    }

    @Test
    fun unitsControlUsesRoomOnWideScreensAndFitsSmallScreens() {
        val availableWidth = mutableStateOf(378.dp)
        compose.setContent {
            WeedScannerTheme {
                Column(Modifier.width(availableWidth.value)) { MeasurementUnitSelector() }
            }
        }
        val wideUs = compose.onNodeWithText("US").fetchSemanticsNode().boundsInRoot
        val wideMetric = compose.onNodeWithText("Metric").fetchSemanticsNode().boundsInRoot
        screenshot("units_wider_review.png")
        compose.runOnIdle { availableWidth.value = 288.dp }
        val narrowUs = compose.onNodeWithText("US").fetchSemanticsNode().boundsInRoot
        val narrowMetric = compose.onNodeWithText("Metric").fetchSemanticsNode().boundsInRoot
        val label = compose.onNodeWithText("Measurement units").fetchSemanticsNode().boundsInRoot
        assertTrue("Control should be wider when there is room", wideMetric.center.x - wideUs.center.x >
            narrowMetric.center.x - narrowUs.center.x)
        assertTrue("Small-screen label must not overlap control", label.right <= narrowUs.left)
        screenshot("units_small_screen_review.png")
    }

    @Test
    fun savedVideoAutoCheckRequiresConfirmationAndSavesOnlyItsSetup() {
        val original = RowMetadata(cameraHeightMeters = "1.2", tiltDegrees = "58", rowLengthMeters = "30",
            horizontalFovDegrees = "62", verticalFovDegrees = "45", phoneModel = "Recording phone",
            gpsLocation = "44, -120", recordingMode = RecordingVideoMode.Normal.label, fovSource = "Manual input")
        val edit = mutableStateOf(original)
        val capture = original.copy(block = "Unrelated capture", cameraHeightMeters = "2")
        var checks = 0
        var saved: RowMetadata? = null
        compose.setContent {
            WeedScannerTheme {
                MountingSetupScreen(edit.value, { edit.value = it }, {}, { saved = edit.value },
                    continueLabel = "Save setup", videoName = "test.mp4", editingCameraStatus = camera,
                    onCheckEditingCamera = { checks++; edit.value = edit.value.withAutoCheckedCamera(camera) })
            }
        }
        compose.onNodeWithText("Auto check").performScrollTo().performClick()
        compose.onNodeWithText("Cancel").performClick()
        compose.runOnIdle { assertEquals(0, checks); assertEquals(original, edit.value) }
        compose.onNodeWithText("Auto check").performClick()
        compose.onNodeWithText("Check this phone").performClick()
        compose.onNodeWithText("Save setup").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(1, checks)
            assertEquals(original.withAutoCheckedCamera(camera), saved)
            assertEquals("Unrelated capture", capture.block)
            assertEquals("2", capture.cameraHeightMeters)
        }
    }

    @Test
    fun originalPhonePresetFillsFovAndDropdownUsesGreenSelection() {
        val originalPreset = CommonPhoneCameraPresets.first { it.modelName == "Samsung Galaxy S25 Ultra" }
        val metadata = mutableStateOf(RowMetadata(cameraHeightMeters = "1.2", tiltDegrees = "58",
            phoneModel = originalPreset.modelName, recordingMode = RecordingVideoMode.Normal.label,
            fovSource = originalPreset.sourceLabel))
        var autoChecks = 0
        compose.setContent {
            WeedScannerTheme {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
                    CameraSpecCheckBlock(camera, metadata.value, { autoChecks++ }, { metadata.value = it }, editingVideo = true)
                }
            }
        }
        compose.onNodeWithText("Manual").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Choose Common phone model").performScrollTo().performClick()
        val popup = compose.onNode(isPopup()).captureToImage()
        saveImage("phone_dropdown_green.png", popup.asAndroidBitmap())
        compose.onNodeWithText("Google Pixel 9").performScrollTo().performClick()
        compose.runOnIdle {
            val preset = CommonPhoneCameraPresets.first { it.modelName == "Google Pixel 9" }
            assertEquals(preset.modelName, metadata.value.phoneModel)
            assertEquals(formatFovDegrees(preset.effectiveHorizontalFovDeg(RecordingVideoMode.Normal)), metadata.value.horizontalFovDegrees)
            assertEquals(formatFovDegrees(preset.effectiveVerticalFovDeg(RecordingVideoMode.Normal)), metadata.value.verticalFovDegrees)
            assertEquals("1.2", metadata.value.cameraHeightMeters)
            assertEquals(0, autoChecks)
        }
        screenshot("edit_phone_preset.png")
    }

    private fun screenshot(name: String) = saveImage(name, compose.onRoot().captureToImage().asAndroidBitmap())

    private fun saveImage(name: String, bitmap: Bitmap) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        testOutput(name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
