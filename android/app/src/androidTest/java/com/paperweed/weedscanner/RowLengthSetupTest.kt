package com.paperweed.weedscanner

import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.Density
import androidx.test.espresso.Espresso
import androidx.test.platform.app.InstrumentationRegistry
import com.paperweed.weedscanner.data.ViWeedStorage
import com.paperweed.weedscanner.ui.WeedScannerApp
import com.paperweed.weedscanner.ui.theme.WeedScannerTheme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class RowLengthSetupTest {
    @get:Rule val compose = createComposeRule()
    private val setup = mutableStateOf(RowMetadata(rowLengthMeters = "999"))
    private val videos = mutableStateOf(listOf(
        SavedRowVideo(1L, "/test/import_one.mp4", RowMetadata(rowLengthMeters = "100"), 30L),
        SavedRowVideo(2L, "/test/import_two.mp4", RowMetadata(rowLengthMeters = "200"), 30L),
    ))
    private var analyzed: SavedRowVideo? = null

    @Test fun oneFieldUpdatesOnlySelectedVideoAndDetectionUsesSavedLength() {
        val store = testStorage()
        run {
            videos.value.forEach(store::saveVideo)
            show(store)
            openFirstVideo()
            compose.onNodeWithText("Row length scanned (m)").assertDoesNotExist()
            screenshot("row_length_detection_setup.png")
            compose.onNodeWithText("Edit setup").performClick()
            compose.onNodeWithText("Location / label (optional)").performScrollTo().performTextReplacement("Near the gate")
            compose.onNodeWithText("Row length scanned (m)").performScrollTo().performTextReplacement("25")
            Espresso.closeSoftKeyboard()
            compose.onNodeWithText("Save setup").performScrollTo()
            compose.onNodeWithText("Enter the distance covered in this video. For imports, use the original recording distance.").assertIsDisplayed()
            screenshot("row_length_mounting_setup.png")
            compose.onNodeWithText("Save setup").performClick()
            compose.runOnIdle {
                assertEquals("25", videos.value.first().metadata.rowLengthMeters)
                assertEquals("Near the gate", videos.value.first().metadata.locationLabel)
                assertEquals("", videos.value.last().metadata.locationLabel)
                assertEquals("", setup.value.locationLabel)
                assertEquals("Near the gate", store.blocking { loadVideos() }.single { it.id == 1L }.title)
                assertEquals("200", videos.value.last().metadata.rowLengthMeters)
                assertEquals("999", setup.value.rowLengthMeters)
                assertEquals("25", store.blocking { loadVideos() }.single { it.id == 1L }.metadata.rowLengthMeters)
                assertEquals("200", store.blocking { loadVideos() }.single { it.id == 2L }.metadata.rowLengthMeters)
            }
            compose.onNodeWithText("Row length scanned (m)").assertDoesNotExist()
            // Detection setup has two pages since 2026-11: prepare the video, then the detection mode.
            compose.onNodeWithText("Next: Detection mode").performScrollTo().performClick()
            compose.onNodeWithText("Start detection").performScrollTo().performClick()
            compose.runOnIdle {
                assertEquals("25", analyzed?.metadata?.rowLengthMeters)
                assertEquals("Near the gate", analyzed?.metadata?.locationLabel)
            }
        }
    }

    @Test fun backDiscardsUnsavedVideoChangesAtLargeTextSize() {
        show(fontScale = 1.3f)
        openFirstVideo()
        compose.onNodeWithText("Edit setup").performClick()
        compose.onNodeWithText("Row length scanned (m)").performScrollTo().performTextReplacement("75")
        Espresso.closeSoftKeyboard()
        compose.onNodeWithText("Save setup").performScrollTo()
        screenshot("row_length_large_text.png")
        compose.onNodeWithText("Back").performScrollTo().performClick()
        compose.onNodeWithText("Detection setup · Step 1 of 2").assertIsDisplayed()
        compose.runOnIdle {
            assertEquals("100", videos.value.first().metadata.rowLengthMeters)
            assertEquals("999", setup.value.rowLengthMeters)
        }
    }

    private fun show(store: ViWeedStorage? = null, fontScale: Float = 1f) {
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                WeedScannerTheme {
                    WeedScannerApp(
                        cameraStatus = CameraStatus(),
                        rowMetadata = setup.value, savedVideos = videos.value, savedAnalyses = emptyList(),
                        analysisState = AnalysisState(), historyNavigationRequest = 0L,
                        onRowMetadataChange = { setup.value = it },
                        onCheckPhoneCamera = { metadata, onChecked -> onChecked(metadata) },
                        onRefreshGps = {},
                        onOpenPhoneCamera = {}, onOpenVideo = {}, onShareVideo = {}, onOpenDetectedVideo = {},
                        onShareDetectedVideo = {}, onDeleteDetectedVideo = {}, onOpenAnalysisRecord = {},
                        onDeleteAnalysisRecord = {}, onAnalyzeVideo = { video, _ -> analyzed = video },
                        onSaveVideoSetup = { video ->
                            videos.value = videos.value.map { if (it.id == video.id) it.copy(metadata = video.metadata) else it }
                            videos.value.firstOrNull { it.id == video.id }?.let { store?.saveVideo(it) }
                        },
                        onDeleteVideo = {}, onImportVideo = {},
                    )
                }
            }
        }
    }

    private fun openFirstVideo() {
        compose.onNodeWithText("Video", ignoreCase = false).performClick()
        compose.onAllNodesWithText("Detect")[0].performScrollTo().performClick()
    }

    private fun screenshot(name: String) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        testOutput(name).outputStream().use {
            compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
