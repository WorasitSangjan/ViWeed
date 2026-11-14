package com.paperweed.weedscanner

import android.content.ContextWrapper
import android.content.pm.PackageManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.paperweed.weedscanner.ui.RecordVideoPreflightScreen
import com.paperweed.weedscanner.ui.ScanMethodScreen
import com.paperweed.weedscanner.ui.WeedScannerApp
import com.paperweed.weedscanner.ui.theme.WeedScannerTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class RecordVideoFlowTest {
    @get:Rule val compose = createComposeRule()
    private val recordPage = mutableStateOf(false)
    private val callbacks = mutableListOf<(GpsRefreshResult) -> Unit>()
    private var openedCamera = 0

    private fun show(startAtRecord: Boolean = true) {
        recordPage.value = startAtRecord
        val args = InstrumentationRegistry.getArguments()
        val width = args.getString("widthDp")?.toInt() ?: 414
        val font = args.getString("fontScale")?.toFloat() ?: 1f
        compose.setContent {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                CompositionLocalProvider(LocalDensity provides Density(constraints.maxWidth.toFloat() / maxOf(414, width), font)) {
                    WeedScannerTheme {
                        Box(Modifier.width(width.dp).height(640.dp)) {
                            if (recordPage.value) RecordVideoPreflightScreen(
                                RowMetadata(), { recordPage.value = false },
                                { callbacks += it }, { openedCamera++ },
                            ) else ScanMethodScreen(RowMetadata(), { recordPage.value = true }, {})
                        }
                    }
                }
            }
        }
    }

    private fun tapCamera() = compose.onNodeWithText("Update GPS and open camera").performScrollTo().performClick()

    @Test fun recordTileAlwaysOpensPreflightWithoutWaitingForGps() {
        compose.setContent {
            val context = LocalContext.current
            val deniedContext = object : ContextWrapper(context) {
                override fun checkPermission(permission: String, pid: Int, uid: Int) = PackageManager.PERMISSION_DENIED
            }
            CompositionLocalProvider(LocalContext provides deniedContext) {
                WeedScannerTheme {
                    WeedScannerApp(
                        cameraStatus = CameraStatus(), recordingState = RecordingState(), rowMetadata = RowMetadata(),
                        savedVideos = emptyList(), savedAnalyses = emptyList(), analysisState = AnalysisState(),
                        historyNavigationRequest = 0L, onCameraReady = { _, _ -> }, onRowMetadataChange = {},
                        onCheckPhoneCamera = { _, _ -> }, onRefreshGps = { callbacks += it },
                        onRecordToggle = {}, onPauseToggle = {}, onOpenPhoneCamera = { openedCamera++ },
                        onOpenVideo = {}, onShareVideo = {}, onOpenDetectedVideo = {}, onShareDetectedVideo = {},
                        onDeleteDetectedVideo = {}, onOpenAnalysisRecord = {}, onDeleteAnalysisRecord = {},
                        onAnalyzeVideo = { _, _ -> }, onSaveVideoSetup = {}, onDeleteVideo = {}, onImportVideo = {},
                    )
                }
            }
        }
        compose.onNodeWithText("Capture").performClick()
        compose.onNodeWithText("Record Video").performScrollTo().performClick()
        compose.onNodeWithText("Continue to Record Video").performScrollTo().performClick()
        compose.onNodeWithText("Expected camera field of view").assertIsDisplayed()
        compose.onNodeWithText("Update GPS and open camera").performScrollTo().assertIsEnabled()
        compose.runOnIdle { assertEquals(0, callbacks.size) }
    }

    @Test fun showsProgressAndOpensOnlyOnceAfterSuccessAndRefreshesEveryTap() {
        show()
        tapCamera()
        compose.onNodeWithText("Updating GPS…").performScrollTo().assertIsNotEnabled()
        compose.runOnIdle {
            assertEquals(0, openedCamera)
            callbacks.single()(GpsRefreshResult.Ready)
            callbacks.single()(GpsRefreshResult.Ready)
            assertEquals(1, openedCamera)
        }
        tapCamera()
        compose.runOnIdle {
            assertEquals(2, callbacks.size)
            callbacks[0](GpsRefreshResult.Ready)
            assertEquals(1, openedCamera)
            callbacks[1](GpsRefreshResult.Ready)
            assertEquals(2, openedCamera)
        }
    }

    @Test fun timeoutShowsRedRecoveryAndAllowsRetry() {
        show()
        tapCamera()
        val message = "No fresh GPS fix. Move outdoors and try again."
        compose.runOnIdle { callbacks.single()(GpsRefreshResult.Error(message)) }
        compose.onNodeWithText(message).performScrollTo().assertIsDisplayed()
        val node = compose.onNodeWithText(message).fetchSemanticsNode()
        val text = node.config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult]
        val layouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        text.action!!.invoke(layouts)
        assertEquals(com.paperweed.weedscanner.ui.theme.WeedError, layouts.single().layoutInput.style.color)
        tapCamera()
        compose.onNodeWithText(message).assertDoesNotExist()
        compose.runOnIdle { assertEquals(0, openedCamera); assertEquals(2, callbacks.size) }
    }

    @Test fun deniedPermissionProvidesSettingsRecovery() {
        show()
        tapCamera()
        compose.runOnIdle {
            callbacks.single()(GpsRefreshResult.Error("Allow precise location in app settings, then try again.", true))
        }
        compose.onNodeWithText("Open app settings").performScrollTo().assertIsDisplayed()
        compose.runOnIdle { assertEquals(0, openedCamera) }
    }

    @Test fun leavingPreflightNeverLaunchesCameraFromLateFix() {
        show()
        tapCamera()
        compose.onNodeWithText("Back").performScrollTo().performClick()
        compose.runOnIdle { callbacks.single()(GpsRefreshResult.Ready); assertEquals(0, openedCamera) }
        compose.onNodeWithText("Capture options").assertIsDisplayed()
    }
}
