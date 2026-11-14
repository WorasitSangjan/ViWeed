package com.paperweed.weedscanner

import android.app.Activity
import android.graphics.Bitmap
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.paperweed.weedscanner.ml.copyVideoSection
import com.paperweed.weedscanner.ui.ScanningVideoScreen
import com.paperweed.weedscanner.ui.theme.WeedScannerTheme
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

class ResponsiveVideoPlayerTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun actualVideoRendersAndAnalysisAppearsOnlyAfterCompletion() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val clip = File(context.cacheDir, "responsive_player_fixture.mp4")
        val source = File(context.getExternalFilesDir(null), "row_videos/import_20260831_231130.mp4")
        assertTrue("Existing recording needed for real decoder check", source.isFile)
        copyVideoSection(source, clip, 0L, 2_000_000L)
        val video = SavedRowVideo(999, clip.path, RowMetadata(), 2)
        val state = AnalysisState(selectedVideoId = video.id,
            result = AnalysisResult(0, 0, 0, framesScanned = 0, videoDurationSeconds = 2,
                avgDetectionsPerFrame = 0f, countingMethod = "UI fixture", scanQuality = "Standard",
                samplingRate = "5 fps", confidenceThreshold = 0.1f, modelInput = "fixture", modelOutput = "fixture",
                annotatedVideoPath = clip.path))
        var openedAnalysis = false
        compose.setContent {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                CompositionLocalProvider(LocalDensity provides Density(constraints.maxWidth / 414f, 1.5f)) {
                    WeedScannerTheme {
                        androidx.compose.foundation.layout.Box(Modifier.width(320.dp).height(520.dp)) {
                            ScanningVideoScreen(video, state, {}, { openedAnalysis = true })
                        }
                    }
                }
            }
        }
        compose.onNodeWithText("Analysis").assertDoesNotExist()
        var rendered: Bitmap? = null
        compose.waitUntil(15_000) {
            compose.runOnIdle {
                val activity = contextFromViewActivity()
                rendered = activity?.window?.decorView?.let(::findTexture)?.bitmap
                    ?.takeIf(::hasVideoPixels)
            }
            rendered != null
        }
        File(context.cacheDir, "responsive_player_frame.png").outputStream().use {
            rendered!!.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        compose.waitUntil(15_000) {
            compose.onAllNodes(androidx.compose.ui.test.hasText("Analysis")).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Analysis").assertIsDisplayed().performClick()
        compose.runOnIdle { assertTrue(openedAnalysis) }
        val report = JSONObject().put("realDecoderPixels", true).put("analysisAfterCompletion", true)
            .put("analysisClickWorks", openedAnalysis).put("fixture", "2-second original-video remux; no detection run")
        File(context.filesDir, "responsive_player.json").writeText(report.toString(2))
        clip.delete()
    }

    private fun contextFromViewActivity(): Activity? {
        return androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry.getInstance()
            .getActivitiesInStage(androidx.test.runner.lifecycle.Stage.RESUMED).firstOrNull()
    }

    private fun findTexture(view: View): TextureView? {
        if (view is TextureView) return view
        if (view is ViewGroup) for (index in 0 until view.childCount) {
            findTexture(view.getChildAt(index))?.let { return it }
        }
        return null
    }

    private fun hasVideoPixels(bitmap: Bitmap): Boolean {
        val colors = (1..8).flatMap { x -> (1..8).map { y ->
            bitmap.getPixel(bitmap.width * x / 9, bitmap.height * y / 9) and 0xffffff
        } }
        return colors.distinct().size > 16 && colors.any { it > 0x202020 }
    }
}
