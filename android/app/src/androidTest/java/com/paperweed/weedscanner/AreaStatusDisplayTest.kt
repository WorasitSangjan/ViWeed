package com.paperweed.weedscanner

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.paperweed.weedscanner.ui.EstimatedAreaExplanation
import com.paperweed.weedscanner.ui.EstimatedAreaMetric
import com.paperweed.weedscanner.ui.theme.WeedScannerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

class AreaStatusDisplayTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun missingAreaIsRedWithVisibleReason() {
        val result = result().copy(areaUnavailableCauses = setOf(AreaUnavailableCause.NearHorizon))
        show(result)
        compose.onNodeWithText(result.areaUnavailableExplanation()!!).assertIsDisplayed()
        assertTextColor("Unavailable", red = true)
        screenshot("area_reason_review.png")
    }

    @Test
    fun zeroAreaIsAResultNotUnavailable() {
        // Results use normal ink and red is reserved for problems, so a measured zero must not be red.
        show(result().copy(areaM2 = 0.0))
        compose.onNodeWithText("Unavailable").assertDoesNotExist()
        assertNoRedText("0 m\u00b2")
    }

    @Test
    fun edgeOnlyAreaIsRedWithVisibleReason() {
        val result = result().copy(areaUnavailableCauses = setOf(AreaUnavailableCause.IncompleteView))
        show(result, fontScale = 1.3f)
        compose.onNodeWithText(result.areaUnavailableExplanation()!!).assertIsDisplayed()
        assertTextColor("Unavailable", red = true)
        screenshot("area_edge_reason_20261017.png")
    }

    @Test
    fun allMissingInputsFitAtLargerTextSize() {
        val result = result().copy(areaUnavailableCauses = setOf(
            AreaUnavailableCause.CameraHeight, AreaUnavailableCause.CameraTilt, AreaUnavailableCause.FieldOfView,
        ))
        show(result, fontScale = 1.3f)
        compose.onNodeWithText(result.areaUnavailableExplanation()!!).assertIsDisplayed()
        assertTextColor("Unavailable", red = true)
        screenshot("area_reason_large_text.png")
    }

    @Test
    fun reasonsRoundTripAndOldHistoryStillLoads() {
        // The test package has its own preferences; never replace the user's history.
        val context = InstrumentationRegistry.getInstrumentation().context
        val preferences = context.getSharedPreferences("weedscanner_analysis_history", 0)
        try {
            val store = AnalysisHistoryStore(context)
            val result = result().copy(areaUnavailableCauses = setOf(
                AreaUnavailableCause.CameraHeight, AreaUnavailableCause.NearHorizon, AreaUnavailableCause.IncompleteView,
            ))
            store.save(listOf(SavedAnalysisRecord(1L, 2L, "test.mp4", 1L, RowMetadata(), result)))
            assertEquals(result.areaUnavailableCauses, store.load().single().result.areaUnavailableCauses)
            val raw = preferences.getString("saved_analysis_records", "")!!
            preferences.edit().putString("saved_analysis_records", raw.split('\u001F').take(61).joinToString("\u001F")).commit()
            val old = store.load().single().result
            assertTrue(old.areaUnavailableCauses.isEmpty())
            assertTrue(old.areaUnavailableExplanation()!!.contains("no recorded area failure reason"))
        } finally {
            preferences.edit().clear().commit()
        }
    }

    private fun show(result: AnalysisResult, fontScale: Float = 1f) {
        compose.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale)) {
                WeedScannerTheme {
                    Column(Modifier.fillMaxWidth().background(Color.White).padding(20.dp)) {
                        Text("Detection summary", style = MaterialTheme.typography.titleMedium)
                        EstimatedAreaMetric(result)
                        EstimatedAreaExplanation(result)
                    }
                }
            }
        }
        compose.waitUntil(timeoutMillis = 5_000) {
            compose.onAllNodesWithText("Est. Area").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun assertTextColor(text: String, red: Boolean) {
        val pixels = compose.onNodeWithText(text).captureToImage().toPixelMap()
        var found = false
        for (y in 0 until pixels.height) for (x in 0 until pixels.width) {
            val color = pixels[x, y]
            if (if (red) color.red > 0.6f && color.green < 0.4f && color.blue < 0.4f
                else color.green > 0.45f && color.red < 0.3f && color.blue < 0.45f) found = true
        }
        assertTrue("Expected ${if (red) "red" else "green"} text: $text", found)
    }

    private fun assertNoRedText(text: String) {
        val pixels = compose.onNodeWithText(text).captureToImage().toPixelMap()
        for (y in 0 until pixels.height) for (x in 0 until pixels.width) {
            val color = pixels[x, y]
            assertTrue("Unexpected red text: $text", !(color.red > 0.6f && color.green < 0.4f && color.blue < 0.4f))
        }
    }

    private fun screenshot(name: String) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        File(context.cacheDir, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun result() = AnalysisResult(
        weedCount = 1, monocotCount = 1, dicotCount = 0, framesScanned = 2, videoDurationSeconds = 1,
        avgDetectionsPerFrame = 1f, countingMethod = "test", scanQuality = "Standard", samplingRate = "3 fps",
        annotatedVideoPath = null, confidenceThreshold = 0.1f, modelInput = "", modelOutput = "",
    )
}
