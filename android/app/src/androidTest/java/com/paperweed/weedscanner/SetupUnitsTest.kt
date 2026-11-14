package com.paperweed.weedscanner

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.paperweed.weedscanner.ui.FieldOfViewSetupFields
import com.paperweed.weedscanner.ui.LengthSetupField
import com.paperweed.weedscanner.ui.LocalChangeMeasurementUnits
import com.paperweed.weedscanner.ui.LocalMeasurementUnits
import com.paperweed.weedscanner.ui.MeasurementUnitSelector
import com.paperweed.weedscanner.ui.MountingSetupScreen
import com.paperweed.weedscanner.ui.ScanQualitySelector
import com.paperweed.weedscanner.ui.theme.WeedScannerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

class SetupUnitsTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun editVideoSavesItsFieldOfViewWithoutChangingOtherMetadata() {
        val original = RowMetadata(cameraHeightMeters = "1.2", tiltDegrees = "58", rowLengthMeters = "30",
            phoneModel = "Original recording phone", gpsLocation = "44, -120", gpsAccuracyMeters = 5f)
        val metadata = mutableStateOf(original)
        var saved: RowMetadata? = null
        compose.setContent {
            CompositionLocalProvider(LocalMeasurementUnits provides MeasurementUnits.US) {
                WeedScannerTheme {
                    MountingSetupScreen(metadata.value, { metadata.value = it }, {}, { saved = metadata.value },
                        continueLabel = "Save setup", videoName = "test-original.mp4")
                }
            }
        }
        compose.onNodeWithText("Horizontal (deg)").performScrollTo().performTextReplacement("62.5")
        compose.onNodeWithText("Vertical (deg)").performScrollTo().performTextReplacement("45.25")
        compose.onNodeWithText("Save setup").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(original.copy(horizontalFovDegrees = "62.5", verticalFovDegrees = "45.25",
                fovSource = "Manual input"), saved)
            val context = InstrumentationRegistry.getInstrumentation().context
            try {
                val store = VideoHistoryStore(context)
                store.save(listOf(SavedRowVideo(1, "test-original.mp4", saved!!, 10)))
                assertEquals(saved, store.load().single().metadata)
            } finally { context.getSharedPreferences("weedscanner_history", 0).edit().clear().commit() }
        }
    }

    @Test
    fun switchingUnitsDoesNotRewriteMeasurementsOrLoseDecimalInput() {
        val units = mutableStateOf(MeasurementUnits.US)
        val height = mutableStateOf("1.2")
        compose.setContent {
            CompositionLocalProvider(LocalMeasurementUnits provides units.value,
                LocalChangeMeasurementUnits provides { units.value = it }) {
                WeedScannerTheme {
                    Column(Modifier.padding(16.dp)) {
                        MeasurementUnitSelector()
                        LengthSetupField("Height", height.value, { height.value = it })
                    }
                }
            }
        }
        compose.onNodeWithText("Height (ft)").performTextReplacement("3.")
        compose.onNodeWithText("Height (ft)").assertTextContains("3.")
        compose.runOnIdle { assertEquals(0.9144, height.value.toDouble(), 1e-12) }
        compose.onNodeWithText("Metric").performClick()
        compose.onNodeWithText("Height (m)").assertTextContains("0.9144")
        compose.onNodeWithText("US").performClick()
        compose.runOnIdle { assertEquals(0.9144, height.value.toDouble(), 1e-12) }
    }

    @Test
    fun unitPreferenceDefaultsToUsAndPersists() {
        val context = InstrumentationRegistry.getInstrumentation().context
        val preferences = context.getSharedPreferences("viweed_measurement_units", 0)
        preferences.edit().clear().commit()
        try {
            assertEquals(MeasurementUnits.US, MeasurementUnitStore(context).load())
            MeasurementUnitStore(context).save(MeasurementUnits.Metric)
            assertEquals(MeasurementUnits.Metric, MeasurementUnitStore(context).load())
            MeasurementUnitStore(context).save(MeasurementUnits.US)
            assertEquals(MeasurementUnits.US, MeasurementUnitStore(context).load())
        } finally { preferences.edit().clear().commit() }
    }

    @Test
    fun qualitySelectorUsesCurrentRatesAndSelectsHigh() {
        val quality = mutableStateOf(ScanQuality.Standard)
        compose.setContent {
            WeedScannerTheme {
                Column(Modifier.padding(16.dp)) { ScanQualitySelector(quality.value, { quality.value = it }) }
            }
        }
        for (label in listOf("3 fps", "5 fps", "8 fps")) compose.onNodeWithText(label).assertExists()
        compose.onNodeWithText("Thorough check").performClick()
        compose.runOnIdle { assertEquals(ScanQuality.High, quality.value) }
        screenshot("quality_rates_review.png")
    }

    @Test
    fun fieldOfViewShowsInvalidValueAndUsResultsFit() {
        val metadata = mutableStateOf(RowMetadata(horizontalFovDegrees = "60", verticalFovDegrees = "45"))
        compose.setContent {
            CompositionLocalProvider(LocalMeasurementUnits provides MeasurementUnits.US) {
                WeedScannerTheme {
                    Column(Modifier.padding(16.dp)) {
                        FieldOfViewSetupFields(metadata.value, { metadata.value = it })
                        Text("Est. Area: ${MeasurementUnits.US.area(0.16144161216134825)}")
                        Text("Est. Volume: ${MeasurementUnits.US.volume(25_830L)}")
                    }
                }
            }
        }
        compose.onNodeWithText("Horizontal (deg)").performTextReplacement("200")
        compose.onNodeWithText("Enter each angle from 1 to 170 degrees.").assertExists()
        compose.runOnIdle { assertTrue(AreaUnavailableCause.FieldOfView in areaCalibrationIssues(metadata.value)) }
        compose.onNodeWithText("Horizontal (deg)").performTextReplacement("62.5")
        screenshot("fov_units_review.png")
    }

    private fun screenshot(name: String) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        File(context.cacheDir, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
