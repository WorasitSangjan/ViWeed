package com.paperweed.weedscanner

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.paperweed.weedscanner.ui.WeedScannerApp
import com.paperweed.weedscanner.ui.theme.WeedScannerTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * ViWeed reopens on the same page after Android closes it in the background (2026-11-17), and a tapped
 * "Detection finished" notice opens that result.
 */
class PageRestoreTest {
    @get:Rule val compose = createComposeRule()

    private val video = SavedRowVideo(7L, "/test/import_seven.mp4", RowMetadata(block = "North"), 60L)
    private val record = SavedAnalysisRecord(
        id = 70L, sourceVideoId = 7L, sourceVideoPath = video.filePath, sourceVideoDurationSeconds = 60L,
        metadata = video.metadata,
        result = AnalysisResult(
            12, 4, 8, framesScanned = 100, videoDurationSeconds = 60, avgDetectionsPerFrame = 1f,
            countingMethod = "feature_motion_tracks_v19", scanQuality = "Standard", samplingRate = "5 fps",
            annotatedVideoPath = null, confidenceThreshold = 0.1f, modelInput = "input", modelOutput = "output",
        ),
    )
    private val state = mutableStateOf(AnalysisState())
    private val request = mutableStateOf<ResultNavigationRequest?>(null)
    private var opened: SavedAnalysisRecord? = null

    @Composable
    private fun app() {
        WeedScannerTheme {
            WeedScannerApp(
                cameraStatus = CameraStatus(), rowMetadata = RowMetadata(), savedVideos = listOf(video),
                savedAnalyses = listOf(record), analysisState = state.value, historyNavigationRequest = 0L,
                resultNavigationRequest = request.value,
                onRowMetadataChange = {}, onCheckPhoneCamera = { m, done -> done(m) }, onRefreshGps = {},
                onOpenPhoneCamera = {}, onOpenVideo = {}, onShareVideo = {}, onOpenDetectedVideo = {},
                onShareDetectedVideo = {}, onDeleteDetectedVideo = {},
                onOpenAnalysisRecord = { r ->
                    opened = r
                    state.value = AnalysisState(selectedVideoId = r.sourceVideoId, result = r.result, selectedAnalysisId = r.id)
                },
                onDeleteAnalysisRecord = {}, onAnalyzeVideo = { _, _ -> }, onSaveVideoSetup = {}, onDeleteVideo = {},
                onImportVideo = {},
            )
        }
    }

    @Test fun reopensOnTheSamePageWithTheSameVideo() {
        val restore = StateRestorationTester(compose)
        restore.setContent { app() }
        compose.onNodeWithText("Video", ignoreCase = false).performClick()
        compose.onAllNodesWithText("Detect")[0].performScrollTo().performClick()
        compose.onNodeWithText("Detection setup · Step 1 of 2").assertIsDisplayed()

        restore.emulateSavedInstanceStateRestore()

        compose.onNodeWithText("Detection setup · Step 1 of 2").assertIsDisplayed()
        compose.onNodeWithText(video.title, substring = true).assertIsDisplayed()
    }

    @Test fun reopensASavedResultAfterAFreshStart() {
        val restore = StateRestorationTester(compose)
        restore.setContent { app() }
        compose.onNodeWithText("Analysis", ignoreCase = false).performClick()
        // The saved-result card's open button ("Analysis") comes before the tab of the same name.
        compose.onAllNodes(hasText("Analysis") and hasClickAction())[0].performScrollTo().performClick()
        compose.onNodeWithText("Analysis result").assertIsDisplayed()

        // Android closed the app: the screen state is gone, only the saved page and ids come back.
        state.value = AnalysisState()
        opened = null
        restore.emulateSavedInstanceStateRestore()

        compose.onNodeWithText("Analysis result").assertIsDisplayed()
        compose.runOnIdle { assertEquals(record.id, opened?.id) }
    }

    @Test fun finishedNoticeOpensItsResult() {
        compose.setContent { app() }
        compose.onNodeWithText("Setup", ignoreCase = false).assertIsDisplayed()

        compose.runOnIdle { request.value = ResultNavigationRequest(record.id) }

        compose.onNodeWithText("Analysis result").assertIsDisplayed()
        compose.runOnIdle { assertEquals(record.id, opened?.id) }
    }
}
