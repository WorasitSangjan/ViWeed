package com.paperweed.weedscanner.ui

import com.paperweed.weedscanner.ui.theme.WeedSelectedContainer
import com.paperweed.weedscanner.ui.theme.WeedOverlayError
import com.paperweed.weedscanner.ui.theme.WeedVideoBackground
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.platform.testTag
import com.paperweed.weedscanner.ui.theme.WeedOutlineVariant
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import com.paperweed.weedscanner.underVineZoneOrNull
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.paperweed.weedscanner.AnalysisState
import com.paperweed.weedscanner.R
import com.paperweed.weedscanner.ScanQuality
import com.paperweed.weedscanner.setupLine
import com.paperweed.weedscanner.paperReference
import com.paperweed.weedscanner.usesPaperReference
import com.paperweed.weedscanner.historyGpsLine
import com.paperweed.weedscanner.ui.theme.WeedError
import com.paperweed.weedscanner.ui.theme.WeedMutedText
import com.paperweed.weedscanner.ui.theme.WeedPrimary
import com.paperweed.weedscanner.ui.theme.WeedSecondary
import com.paperweed.weedscanner.ui.theme.WeedSurface
import com.paperweed.weedscanner.ui.theme.WeedText
import com.paperweed.weedscanner.SavedRowVideo
import com.paperweed.weedscanner.formatDuration
import com.paperweed.weedscanner.formatSavedTime

private data class DetectionPlayerState(
    var videoPath: String? = null,
    var mediaPlayer: MediaPlayer? = null,
)

@Composable
internal fun HistoryScreen(
    savedVideos: List<SavedRowVideo>,
    onOpenVideo: (SavedRowVideo) -> Unit,
    onShareVideo: (SavedRowVideo) -> Unit,
    onDeleteVideo: (SavedRowVideo) -> Unit,
    onAnalyzeVideo: (SavedRowVideo) -> Unit,
) {
    AppScreen {
        AppScreenTitle("Videos", overline = "ViWeed")
        if (savedVideos.isEmpty()) {
            AppCard { ExplainerText("No row videos yet. Record or import a row video and it will appear here.") }
        } else {
            savedVideos.forEach { video ->
                HistoryCard(
                    video = video,
                    onOpenVideo = onOpenVideo,
                    onShareVideo = onShareVideo,
                    onDeleteVideo = onDeleteVideo,
                    onAnalyzeVideo = onAnalyzeVideo,
                )
            }
        }
    }
}

@Composable
internal fun ScanQualitySelector(
    selectedQuality: ScanQuality,
    onQualityChange: (ScanQuality) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AppSpace.M)) {
        ScanQuality.entries.forEach { quality ->
            val selected = quality == selectedQuality
            val iconRes = when (quality) {
                ScanQuality.Fast -> R.drawable.ic_quality_fast
                ScanQuality.Standard -> R.drawable.ic_quality_standard
                ScanQuality.High -> R.drawable.ic_quality_high
            }
            // Same tile shape as the Capture options; the chosen mode is filled green.
            Button(
                onClick = { onQualityChange(quality) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(AppSpace.CardRadius),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selected) WeedPrimary else WeedSurface,
                    contentColor = if (selected) WeedSurface else WeedText,
                ),
                contentPadding = PaddingValues(AppSpace.L),
            ) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AppSpace.Xs)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.S),
                        verticalAlignment = Alignment.CenterVertically) {
                        Icon(painterResource(iconRes), contentDescription = null, tint = Color.Unspecified,
                            modifier = Modifier.size(24.dp))
                        Text(quality.displayLabel, Modifier.weight(1f), style = AppText.itemTitle)
                        Text("${quality.fps} fps", style = AppText.sectionLabel,
                            color = if (selected) WeedSurface else WeedMutedText)
                    }
                    Text(quality.definition, style = AppText.body,
                        color = if (selected) WeedSurface else WeedMutedText)
                }
            }
        }
    }
}

@Composable
private fun HistoryCard(
    video: SavedRowVideo,
    onOpenVideo: (SavedRowVideo) -> Unit,
    onShareVideo: (SavedRowVideo) -> Unit,
    onDeleteVideo: (SavedRowVideo) -> Unit,
    onAnalyzeVideo: (SavedRowVideo) -> Unit,
) {
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete recording?") },
            text = { Text("This removes the history record and saved video file.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteVideo(video)
                    },
                ) {
                    Text(
                        text = "Delete",
                        color = WeedError,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    AppCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.S),
            verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                MethodTitleRow(title = video.title, iconRes = R.drawable.ic_film_reel)
                Text(formatSavedTime(video.id), color = WeedMutedText, style = AppText.label)
            }
            Text(formatDuration(video.durationSeconds), color = WeedText, style = AppText.body, fontWeight = FontWeight.Bold)
        }
        // Same compact "Label: value" lines as Current capture details on Capture.
        Column(verticalArrangement = Arrangement.spacedBy(AppSpace.Xs)) {
            val units = LocalMeasurementUnits.current
            ScanDetailLine("Mount", video.metadata.setupLine(units))
            ScanDetailLine("GPS", video.metadata.historyGpsLine(units).removePrefix("GPS: "))
            ScanDetailLine("File", video.fileName)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.S),
            verticalAlignment = Alignment.CenterVertically) {
            AppPillButton("View", { onOpenVideo(video) })
            AppPillButton("Share", { onShareVideo(video) })
            AppPillButton("Delete", { showDeleteDialog = true }, color = WeedError)
            Spacer(Modifier.weight(1f))
            Button(
                onClick = { onAnalyzeVideo(video) },
                modifier = Modifier.heightIn(min = AppSpace.MinTouch),
                shape = RoundedCornerShape(AppSpace.CardRadius),
                colors = ButtonDefaults.buttonColors(containerColor = WeedSecondary, contentColor = WeedSurface),
            ) { Text("Detect", style = AppText.button) }
        }
    }
}

@Composable
internal fun ScanSetupScreen(
    video: SavedRowVideo?,
    selectedQuality: ScanQuality,
    onQualityChange: (ScanQuality) -> Unit,
    onBackToHistory: () -> Unit,
    onEditSetup: (SavedRowVideo) -> Unit,
    onRunAnalysis: (SavedRowVideo) -> Unit,
    onOpenPaperReference: () -> Unit = {},
    onOpenUnderVineLines: () -> Unit = {},
) {
    // Two pages, like Mounting setup: Step 1 prepare the video (what to count), Step 2 detection mode (how closely).
    var step by rememberSaveable(video?.id) { mutableIntStateOf(1) }
    AppScreen {
        AppBackButton(if (step == 2) ({ step = 1 }) else onBackToHistory)
        AppScreenTitle(if (step == 1) "Prepare this video" else "Detection mode", overline = "Detection setup · Step $step of 2")
        if (video == null) {
            AppCard { ExplainerText("Open Video and tap Detect on a saved row video.") }
            return@AppScreen
        }
        if (step == 1) {
            // Same layout as the video card on Analysis result.
            AppCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.S),
                    verticalAlignment = Alignment.Top) {
                    Box(Modifier.weight(1f)) { MethodTitleRow(title = video.title, iconRes = R.drawable.ic_film_reel) }
                    Text(formatDuration(video.durationSeconds), color = WeedMutedText, style = AppText.sectionLabel)
                }
                Column(verticalArrangement = Arrangement.spacedBy(AppSpace.Xs)) {
                    val units = LocalMeasurementUnits.current
                    ScanDetailLine("Mount", video.metadata.setupLine(units))
                    ScanDetailLine("GPS", video.metadata.historyGpsLine(units).removePrefix("GPS: "))
                    ScanDetailLine("File", video.fileName)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.S),
                    verticalAlignment = Alignment.CenterVertically) {
                    AppPillButton("Edit setup", { onEditSetup(video) })
                }
            }
            // Short summaries; each opens its own page and comes back here.
            NumberedResultCard(1, "Under-vine lines", Modifier.testTag("detection-step-lines"), gap = 8.dp) {
                val zone = video.metadata.underVineZoneOrNull
                SetupStepText("Two lines mark the under-vine zone. Only weeds inside the zone are counted, " +
                    "not weeds in the driving lane or beyond the row.")
                SetupStatusRow(if (zone != null) "Between the lines" else "Whole picture",
                    if (zone != null) "Adjust lines" else "Set lines", onOpenUnderVineLines, "open-under-vine-lines")
            }
            NumberedResultCard(2, "Paper reference (optional)", Modifier.testTag("detection-step-paper"), gap = 8.dp) {
                SetupStepText("A Letter or A4 sheet on the ground at the start of the row gives the app a known size, " +
                    "so it can check the ground scale used for weed area and volume.")
                SetupStatusRow(if (video.metadata.usesPaperReference()) "Used" else "Not used",
                    if (video.metadata.paperReference() != null) "Change" else "Mark paper", onOpenPaperReference,
                    "open-paper-reference")
            }
            AppPrimaryButton("Next: Detection mode", { step = 2 })
        } else {
            // What step 1 decided, so the operator can confirm before starting.
            AppCard {
                ExplainerText("More frames give closer coverage and take longer. For videos over 5 minutes, the frame limit lowers the sampling rate. Slower phone? Start with Quick check.")
                ScanQualitySelector(selectedQuality = selectedQuality, onQualityChange = onQualityChange)
            }
            AppPrimaryButton("Start detection", { onRunAnalysis(video) })
        }
    }
}

@Composable
internal fun ScanningVideoScreen(
    video: SavedRowVideo?,
    analysisState: AnalysisState,
    onBackToSetup: () -> Unit,
    onContinueToAnalysis: () -> Unit,
) {
    val result = analysisState.result.takeIf { video != null && analysisState.selectedVideoId == video.id }
    val detectedVideoPath = result?.annotatedVideoPath
    var showAnalysisAction by remember(detectedVideoPath) { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WeedVideoBackground),
    ) {
        if (video == null) {
            Text(
                modifier = Modifier.align(Alignment.Center),
                text = "Open Video and tap Detect on a saved row video.",
                color = WeedSurface,
            )
            return
        }
        when {
            analysisState.isRunning -> Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CircularProgressIndicator(color = WeedSurface)
                Text(
                    text = "Detection Running...",
                    color = WeedSurface,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }

            detectedVideoPath != null -> {
                DetectionVideoPlayer(
                    videoPath = detectedVideoPath,
                    modifier = Modifier.fillMaxSize(),
                    onCompleted = { showAnalysisAction = true },
                )
                if (showAnalysisAction) {
                    TextButton(
                        onClick = onContinueToAnalysis,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(start = 14.dp, top = 14.dp, end = 14.dp, bottom = 8.dp)
                            .background(WeedVideoBackground.copy(alpha = 0.62f), RoundedCornerShape(14.dp)),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = "Analysis",
                            color = WeedSurface,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            else -> Text(
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 18.dp),
                text = analysisState.message,
                color = WeedOverlayError,
                fontWeight = FontWeight.Bold,
            )
        }
        TextButton(
            onClick = onBackToSetup,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 12.dp, top = 20.dp, end = 12.dp, bottom = 12.dp)
                .background(WeedVideoBackground.copy(alpha = 0.62f), RoundedCornerShape(14.dp)),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        ) {
            Text("Back", color = WeedSurface, fontWeight = FontWeight.Bold)
        }
    }
}


@Composable
private fun DetectionVideoPlayer(
    videoPath: String,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(280.dp),
    onCompleted: () -> Unit = {},
) {
    fun TextureView.startDetectedVideo(path: String, completed: () -> Unit) {
        val state = tag as DetectionPlayerState
        if (state.videoPath == path && state.mediaPlayer != null) return

        state.mediaPlayer?.release()
        state.mediaPlayer = null
        state.videoPath = path

        val texture = surfaceTexture ?: return
        val surface = android.view.Surface(texture)
        state.mediaPlayer = MediaPlayer().apply {
            setDataSource(path)
            setSurface(surface)
            isLooping = false
            setOnPreparedListener { player -> player.start() }
            setOnCompletionListener { completed() }
            setOnErrorListener { _, _, _ ->
                completed()
                false
            }
            prepareAsync()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            TextureView(context).apply {
                tag = DetectionPlayerState()
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                        startDetectedVideo(videoPath, onCompleted)
                    }

                    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) = Unit

                    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                        val state = tag as DetectionPlayerState
                        state.mediaPlayer?.release()
                        state.mediaPlayer = null
                        return true
                    }

                    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
                }
            }
        },
        update = { view ->
            view.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                    view.startDetectedVideo(videoPath, onCompleted)
                }

                override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) = Unit

                override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                    val state = view.tag as DetectionPlayerState
                    state.mediaPlayer?.release()
                    state.mediaPlayer = null
                    return true
                }

                override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
            }
            if (view.isAvailable) {
                view.startDetectedVideo(videoPath, onCompleted)
            }
        },
    )
}

@Composable
private fun SetupSubheading(text: String) {
    Text(text, color = WeedText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
}

// Plain (not italic) text that says what a setup step is.
@Composable
private fun SetupStepText(text: String) {
    Text(text, color = WeedText, style = MaterialTheme.typography.bodyMedium)
}

// "Now: <setting>" with the step's button on the same row, to keep Prepare this video on one screen.
@Composable
private fun SetupStatusRow(status: String, button: String, onClick: () -> Unit, tag: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.S),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { ScanDetailLine("Now", status) }
        AppPillButton(button, onClick, Modifier.testTag(tag))
    }
}
