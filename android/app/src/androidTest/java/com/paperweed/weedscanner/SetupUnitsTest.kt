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
import com.paperweed.weedscanner.data.AppSettings
import com.paperweed.weedscanner.measure.*
import com.paperweed.weedscanner.ui.FieldOfViewSetupFields
import com.paperweed.weedscanner.ui.LengthSetupField
import com.paperweed.weedscanner.ui.LocalChangeMeasurementUnits
import com.paperweed.weedscanner.ui.LocalMeasurementUnits
import com.paperweed.weedscanner.ui.MeasurementUnitSelector
import com.paperweed.weedscanner.ui.MountingSetupScreen
import com.paperweed.weedscanner.ui.ScanQualitySelector
import com.paperweed.weedscanner.ui.theme.WeedScannerTheme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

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
            val storage = testStorage()
            storage.saveVideo(SavedRowVideo(1, "test-original.mp4", saved!!, 10))
            assertEquals(saved, storage.blocking { loadVideos() }.single().metadata)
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
        val target = InstrumentationRegistry.getInstrumentation().targetContext
        val tag = "settings_test_${System.nanoTime()}"
        val isolated = object : android.content.ContextWrapper(target) {
            override fun getSharedPreferences(name: String, mode: Int) = target.getSharedPreferences("${tag}_$name", mode)
        }
        try {
            assertEquals(MeasurementUnits.US, AppSettings(isolated).measurementUnits)
            AppSettings(isolated).measurementUnits = MeasurementUnits.Metric
            assertEquals(MeasurementUnits.Metric, AppSettings(isolated).measurementUnits)
            AppSettings(isolated).measurementUnits = MeasurementUnits.US
            assertEquals(MeasurementUnits.US, AppSettings(isolated).measurementUnits)
        } finally {
            listOf(AppSettings.FileName, "viweed_measurement_units", "viweed_under_vine_zone")
                .forEach { target.deleteSharedPreferences("${tag}_$it") }
        }
    }

    @Test
    fun oldSettingsFilesAreCopiedOnce() {
        val target = InstrumentationRegistry.getInstrumentation().targetContext
        val tag = "settings_test_${System.nanoTime()}"
        val isolated = object : android.content.ContextWrapper(target) {
            override fun getSharedPreferences(name: String, mode: Int) = target.getSharedPreferences("${tag}_$name", mode)
        }
        try {
            val zone = UnderVineZone(0.1f, 0.66f)
            isolated.getSharedPreferences("viweed_measurement_units", 0).edit().putString("units", "Metric").commit()
            isolated.getSharedPreferences("viweed_under_vine_zone", 0).edit().putString("zone", zone.encode()).commit()
            val settings = AppSettings(isolated)
            assertEquals(MeasurementUnits.Metric, settings.measurementUnits)
            assertEquals(zone.encode(), settings.underVineZone?.encode())
            // Later changes to the old files are not copied again.
            isolated.getSharedPreferences("viweed_measurement_units", 0).edit().putString("units", "US").commit()
            assertEquals(MeasurementUnits.Metric, AppSettings(isolated).measurementUnits)
        } finally {
            listOf(AppSettings.FileName, "viweed_measurement_units", "viweed_under_vine_zone")
                .forEach { target.deleteSharedPreferences("${tag}_$it") }
        }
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
        testOutput(name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
