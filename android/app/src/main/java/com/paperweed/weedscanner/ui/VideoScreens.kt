package com.paperweed.weedscanner.ui

import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.paperweed.weedscanner.AnalysisState
import com.paperweed.weedscanner.R
import com.paperweed.weedscanner.SavedRowVideo
import com.paperweed.weedscanner.ScanQuality
import com.paperweed.weedscanner.formatDuration
import com.paperweed.weedscanner.formatSavedTime
import com.paperweed.weedscanner.measure.*
import com.paperweed.weedscanner.measure.historyGpsLine
import com.paperweed.weedscanner.measure.paperReference
import com.paperweed.weedscanner.measure.setupLine
import com.paperweed.weedscanner.measure.underVineZoneOrNull
import com.paperweed.weedscanner.measure.usesPaperReference
import com.paperweed.weedscanner.ui.theme.WeedError
import com.paperweed.weedscanner.ui.theme.WeedOverlayError
import com.paperweed.weedscanner.ui.theme.WeedSurface
import com.paperweed.weedscanner.ui.theme.WeedText
import com.paperweed.weedscanner.ui.theme.WeedVideoBackground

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
        AppScreenTitle(stringResource(R.string.video_videos), overline = stringResource(R.string.analysis_viweed))
        if (savedVideos.isEmpty()) {
            AppCard { ExplainerText(stringResource(R.string.video_no_row_videos_yet_record)) }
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
            // The same tile as the Capture options; the chosen mode is filled green.
            AppChoiceTile(selected, { onQualityChange(quality) }) { ink, muted ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.S),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(iconRes), contentDescription = null, tint = Color.Unspecified,
                        modifier = Modifier.size(AppSpace.Icon))
                    Text(quality.displayLabel, Modifier.weight(1f), color = ink, style = AppText.itemTitle)
                    Text("${quality.fps} fps", color = muted, style = AppText.sectionLabel)
                }
                Text(quality.definition, color = muted, style = AppText.body)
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
        AppConfirmDialog(
            title = stringResource(R.string.video_delete_recording),
            text = stringResource(R.string.video_this_removes_the_history_record),
            confirmLabel = stringResource(R.string.analysis_delete),
            onConfirm = {
                showDeleteDialog = false
                onDeleteVideo(video)
            },
            onDismiss = { showDeleteDialog = false },
            destructive = true,
        )
    }

    AppCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.S),
            verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(AppSpace.Xxs)) {
                MethodTitleRow(title = video.title, iconRes = R.drawable.ic_film_reel)
                Text(formatSavedTime(video.id), color = AppMuted, style = AppText.label)
            }
            Text(formatDuration(video.durationSeconds), color = AppMuted, style = AppText.sectionLabel)
        }
        // Same compact "Label: value" lines as Current capture details on Capture.
        Column(verticalArrangement = Arrangement.spacedBy(AppSpace.Xs)) {
            val units = LocalMeasurementUnits.current
            ScanDetailLine(stringResource(R.string.capture_mount), video.metadata.setupLine(units))
            ScanDetailLine(stringResource(R.string.analysis_gps), video.metadata.historyGpsLine(units).removePrefix(stringResource(R.string.analysis_gps_2)))
            ScanDetailLine(stringResource(R.string.video_file), video.fileName)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.S),
            verticalAlignment = Alignment.CenterVertically) {
            AppPillButton(stringResource(R.string.video_view), { onOpenVideo(video) })
            AppPillButton(stringResource(R.string.analysis_share), { onShareVideo(video) })
            AppPillButton(stringResource(R.string.analysis_delete), { showDeleteDialog = true }, color = WeedError)
            Spacer(Modifier.weight(1f))
            AppCardActionButton(stringResource(R.string.video_detect), { onAnalyzeVideo(video) })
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
        AppScreenTitle(if (step == 1) stringResource(R.string.paper_reference_prepare_this_video) else stringResource(R.string.video_detection_mode), overline = "Detection setup · Step $step of 2")
        if (video == null) {
            AppCard { ExplainerText(stringResource(R.string.video_open_video_and_tap_detect)) }
            return@AppScreen
        }
        if (step == 1) {
            // Same layout as the video card on Analysis result.
            AppCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.S),
                    verticalAlignment = Alignment.Top) {
                    Box(Modifier.weight(1f)) { MethodTitleRow(title = video.title, iconRes = R.drawable.ic_film_reel) }
                    Text(formatDuration(video.durationSeconds), color = AppMuted, style = AppText.sectionLabel)
                }
                Column(verticalArrangement = Arrangement.spacedBy(AppSpace.Xs)) {
                    val units = LocalMeasurementUnits.current
                    ScanDetailLine(stringResource(R.string.capture_mount), video.metadata.setupLine(units))
                    ScanDetailLine(stringResource(R.string.analysis_gps), video.metadata.historyGpsLine(units).removePrefix(stringResource(R.string.analysis_gps_2)))
                    ScanDetailLine(stringResource(R.string.video_file), video.fileName)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.S),
                    verticalAlignment = Alignment.CenterVertically) {
                    AppPillButton(stringResource(R.string.video_edit_setup), { onEditSetup(video) })
                }
            }
            // Short summaries; each opens its own page and comes back here.
            NumberedResultCard(1, stringResource(R.string.video_under_vine_lines), Modifier.testTag("detection-step-lines"), gap = AppSpace.S) {
                val zone = video.metadata.underVineZoneOrNull
                SetupStepText(stringResource(R.string.video_two_lines_mark_the_under) +
                    "not weeds in the driving lane or beyond the row.")
                SetupStatusRow(if (zone != null) stringResource(R.string.video_between_the_lines) else stringResource(R.string.video_whole_picture),
                    if (zone != null) stringResource(R.string.video_adjust_lines) else stringResource(R.string.video_under_vine_zone_set_lines), onOpenUnderVineLines, "open-under-vine-lines")
            }
            NumberedResultCard(2, stringResource(R.string.video_paper_reference_optional), Modifier.testTag("detection-step-paper"), gap = AppSpace.S) {
                SetupStepText(stringResource(R.string.video_a_letter_or_a4_sheet) +
                    "so it can check the ground scale used for weed area and volume.")
                SetupStatusRow(if (video.metadata.usesPaperReference()) stringResource(R.string.video_used) else stringResource(R.string.video_not_used),
                    if (video.metadata.paperReference() != null) stringResource(R.string.paper_reference_change) else stringResource(R.string.video_mark_paper), onOpenPaperReference,
                    "open-paper-reference")
            }
            AppPrimaryButton(stringResource(R.string.video_next_detection_mode), { step = 2 })
        } else {
            AppCard {
                ExplainerText(stringResource(R.string.video_more_frames_give_closer_coverage))
                ScanQualitySelector(selectedQuality = selectedQuality, onQualityChange = onQualityChange)
            }
            AppPrimaryButton(stringResource(R.string.video_start_detection), { onRunAnalysis(video) })
        }
    }
}

@Composable
internal fun ScanningVideoScreen(
    video: SavedRowVideo?,
    analysisState: AnalysisState,
    onBackToSetup: () -> Unit,
    onContinueToAnalysis: () -> Unit,
    onStopAnalysis: () -> Unit = {},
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
                modifier = Modifier.align(Alignment.Center).padding(horizontal = AppSpace.Xl),
                text = stringResource(R.string.video_open_video_and_tap_detect),
                color = WeedSurface,
                style = AppText.body,
            )
            return
        }
        when {
            analysisState.isRunning && analysisState.selectedVideoId != video.id -> Text(
                modifier = Modifier.align(Alignment.Center).padding(horizontal = AppSpace.Xl),
                text = stringResource(R.string.video_another_video_is_being_checked),
                color = WeedSurface,
                style = AppText.body,
            )

            analysisState.isRunning -> Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(AppSpace.Xl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AppSpace.M),
            ) {
                CircularProgressIndicator(color = WeedSurface)
                Text(
                    text = "Detection Running... ${analysisState.progressPercent ?: 0}%",
                    color = WeedSurface,
                    style = AppText.blockTitle,
                )
                Text(
                    text = stringResource(R.string.video_you_can_lock_the_phone),
                    color = WeedSurface,
                    style = AppText.body,
                    textAlign = TextAlign.Center,
                )
                AppOverlayButton(stringResource(R.string.video_stop), onStopAnalysis)
            }

            detectedVideoPath != null -> {
                DetectionVideoPlayer(
                    videoPath = detectedVideoPath,
                    modifier = Modifier.fillMaxSize(),
                    onCompleted = { showAnalysisAction = true },
                )
                if (showAnalysisAction) {
                    AppOverlayButton(stringResource(R.string.analysis_analysis), onContinueToAnalysis,
                        Modifier.align(Alignment.BottomEnd).padding(AppSpace.M))
                }
            }

            else -> Text(
                modifier = Modifier.align(Alignment.Center).padding(horizontal = AppSpace.Xl),
                text = analysisState.message,
                color = WeedOverlayError,
                style = AppText.bodyStrong,
            )
        }
        AppOverlayButton(stringResource(R.string.app_style_back), onBackToSetup,
            Modifier.align(Alignment.TopStart).padding(AppSpace.M), handlesSystemBack = true)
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

// Plain text that says what a setup step is.
@Composable
private fun SetupStepText(text: String) {
    Text(text, color = WeedText, style = AppText.body)
}

// "Now: <setting>" with the step's button on the same row, to keep Prepare this video on one screen.
@Composable
private fun SetupStatusRow(status: String, button: String, onClick: () -> Unit, tag: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.S),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { ScanDetailLine(stringResource(R.string.video_now), status) }
        AppPillButton(button, onClick, Modifier.testTag(tag))
    }
}
