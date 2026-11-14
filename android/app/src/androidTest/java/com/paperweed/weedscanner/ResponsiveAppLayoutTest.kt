package com.paperweed.weedscanner

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.paperweed.weedscanner.ui.*
import com.paperweed.weedscanner.ui.theme.WeedScannerTheme
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

class ResponsiveAppLayoutTest {
    @get:Rule val compose = createComposeRule()
    private val page = mutableStateOf("Setup")
    private val original = RowMetadata(block = "North vineyard west", row = "124", cameraHeightMeters = "1.25",
        tiltDegrees = "58", rowLengthMeters = "150", horizontalFovDegrees = "75.7", verticalFovDegrees = "60.5",
        phoneModel = "Samsung Galaxy S25 Ultra", fovSource = "Camera FV-5", gpsLocation = "44.123456, -120.123456",
        gpsAccuracyMeters = 5f, gpsUpdatedAtMillis = System.currentTimeMillis())
    private val metadata = mutableStateOf(original)
    private val video = SavedRowVideo(1, "/fixture/import_north_vineyard_row_124_20261014.mp4", original, 300)
    private val result = AnalysisResult(226, 137, 89, areaM2 = null, volumeCm3 = null,
        framesScanned = 1500, videoDurationSeconds = 300, avgDetectionsPerFrame = 2f,
        countingMethod = "feature_motion_tracks_v19", scanQuality = "Standard", samplingRate = "5 fps",
        annotatedVideoPath = "/fixture/detected_row_124.mp4", confidenceThreshold = 0.1f,
        modelInput = "[1, 960, 960, 3]", modelOutput = "[1, 300, 6]",
        areaUnavailableCauses = setOf(AreaUnavailableCause.CameraHeight, AreaUnavailableCause.FieldOfView),
        treatment = TreatmentRecommendation(weedProfile = "mixed", pressure = "Not classified",
            category = "Preliminary category guidance", outputWording = "Review detection and local field conditions before treatment.",
            activeIngredients = emptyList(), safetyGate = "Confirm the current product label before use.",
            globalSafetyNote = "Preliminary guidance only.", requiredInputsBeforeProductOrRate = listOf("Original camera and mounting data")))
    private val record = SavedAnalysisRecord(2, video.id, video.filePath, video.durationSeconds, original, result)

    @Test
    fun auditMainSurfaces() {
        val args = InstrumentationRegistry.getArguments()
        val width = args.getString("widthDp")?.toInt() ?: 320
        val height = args.getString("heightDp")?.toInt() ?: 640
        val font = args.getString("fontScale")?.toFloat() ?: 1.5f
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val key = "${width}_${height}_${(font * 100).toInt()}"
        val reports = JSONArray()
        val images = mutableListOf<Pair<String, Bitmap>>()
        val issues = mutableListOf<String>()
        val state = AnalysisState(selectedVideoId = video.id, result = result)
        compose.setContent {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val density = constraints.maxWidth.toFloat() / maxOf(414, width)
                CompositionLocalProvider(LocalDensity provides Density(density, font),
                    LocalMeasurementUnits provides MeasurementUnits.US) {
                    WeedScannerTheme {
                        Column(Modifier.width(width.dp).height(height.dp).background(androidx.compose.ui.graphics.Color.White)
                            .testTag("viewport").statusBarsPadding().imePadding()) {
                            Box(Modifier.weight(1f).fillMaxWidth()) {
                                when (page.value) {
                                    "Setup" -> SetupScreen({})
                                    "Mounting" -> MountingSetupScreen(metadata.value, { metadata.value = it }, {}, {})
                                    "Camera" -> CameraSettingsScreen(CameraStatus(), metadata.value, { metadata.value = it }, {}, {}, {})
                                    "Capture" -> ScanMethodScreen(metadata.value, {}, {})
                                    "Record" -> RecordVideoPreflightScreen(metadata.value, {}, {}, {})
                                    "Video" -> HistoryScreen(listOf(video), {}, {}, {}, {})
                                    "Video empty" -> HistoryScreen(emptyList(), {}, {}, {}, {})
                                    "Quality" -> ScanSetupScreen(video, ScanQuality.Standard, {}, {}, {}, {})
                                    "Detecting" -> ScanningVideoScreen(video, state.copy(isRunning = true), {}, {})
                                    "Detection error" -> ScanningVideoScreen(video, state.copy(result = null,
                                        message = "Video could not be read. Return to Videos and check the original recording."), {}, {})
                                    "Analysis" -> AnalysisScreen(listOf(record), {}, {})
                                    "Analysis empty" -> AnalysisScreen(emptyList(), {}, {})
                                    "Results" -> AnalysisResultScreen(video, state, {}, {}, {}, {})
                                }
                            }
                            BottomTabs(AppTab.Setup) {}
                        }
                    }
                }
            }
        }
        val surfaces = linkedMapOf(
            "Setup" to listOf("Start Setup"),
            "Mounting" to listOf("Block", "Height (ft)", "Next: Camera settings"),
            "Camera" to listOf("Camera", "Auto check", "Save Settings & Go to Capture"),
            "Capture" to listOf("Record Video", "Import Video"),
            "Record" to listOf("Update GPS and open camera"),
            "Video" to listOf("Detect"), "Video empty" to emptyList(),
            "Quality" to listOf("Thorough check", "Start detection"),
            "Detecting" to emptyList(), "Detection error" to emptyList(),
            "Analysis" to emptyList(), "Analysis empty" to emptyList(),
            "Results" to listOf("View video", "Est. Area"),
        )
        for ((surface, anchors) in surfaces) {
            compose.runOnIdle { page.value = surface }
            compose.waitForIdle()
            inspect(surface, "top", reports, issues)
            for (anchor in anchors) {
                try {
                    compose.onNodeWithText(anchor).performScrollTo().assertIsDisplayed()
                    inspect(surface, anchor, reports, issues)
                } catch (error: AssertionError) {
                    issues += "$surface: unreachable $anchor: ${error.message?.lineSequence()?.firstOrNull()}"
                }
            }
            val bitmap = compose.onNodeWithTag("viewport").captureToImage().asAndroidBitmap()
            val name = "responsive_${key}_${surface.replace(' ', '_')}.png"
            File(context.cacheDir, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            images += surface to bitmap
        }
        val contact = Bitmap.createBitmap(960, ((images.size + 2) / 3) * 670, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(contact)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textSize = 17f }
        images.forEachIndexed { index, (name, bitmap) ->
            val x = (index % 3) * 320f
            val y = (index / 3) * 670f
            canvas.drawText(name, x + 6, y + 20, paint)
            val scale = minOf(320f / bitmap.width, 640f / bitmap.height)
            val preview = Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt(),
                (bitmap.height * scale).toInt(), true)
            canvas.drawBitmap(preview, x + (320 - preview.width) / 2f, y + 28, null)
            preview.recycle()
        }
        File(context.cacheDir, "responsive_${key}_contact.png").outputStream().use { contact.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val report = JSONObject().put("widthDp", width).put("heightDp", height).put("fontScale", font)
            .put("observations", reports).put("issues", JSONArray(issues.distinct()))
        File(context.filesDir, "responsive_${key}.json").writeText(report.toString(2))
        if (args.getString("enforce") == "true") assertTrue("Responsive issues: $issues", issues.isEmpty())
    }

    private fun inspect(surface: String, position: String, reports: JSONArray, issues: MutableList<String>) {
        val nodes = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult),
            useUnmergedTree = true).fetchSemanticsNodes()
        compose.runOnIdle {
            for (node in nodes) {
                val results = mutableListOf<TextLayoutResult>()
                node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
                for (layout in results) {
                    val verticalOverflow = layout.multiParagraph.height - layout.size.height > 2f
                    val horizontalOverflow = (0 until layout.lineCount).any {
                        layout.getLineRight(it) - layout.size.width > 2f
                    }
                    // Native editable fields intentionally scroll horizontally while typing.
                    if ((verticalOverflow || horizontalOverflow) && !node.config.contains(SemanticsProperties.EditableText) &&
                        node.boundsInRoot.width > 0 && node.boundsInRoot.height > 0) {
                        issues += "$surface/$position: text clipped: ${layout.layoutInput.text.text}"
                    }
                    if (layout.layoutInput.text.text in listOf("Setup", "Capture", "Video", "Analysis") &&
                        layout.lineCount > 1) issues += "$surface/$position: navigation label broken across lines"
                }
            }
        }
        reports.put(JSONObject().put("surface", surface).put("position", position).put("textNodes", nodes.size))
    }
}
