package com.paperweed.weedscanner.ui

import com.paperweed.weedscanner.ui.theme.WeedSurfaceVariant
import com.paperweed.weedscanner.ui.theme.WeedSelectedContainer
import com.paperweed.weedscanner.ui.theme.WeedDisabledContainer
import com.paperweed.weedscanner.ui.theme.WeedOutline
import com.paperweed.weedscanner.ui.theme.WeedOverlaySurface
import com.paperweed.weedscanner.ui.theme.WeedOverlaySuccess
import com.paperweed.weedscanner.ui.theme.WeedOverlayMuted
import com.paperweed.weedscanner.ui.theme.WeedOverlayError
import com.paperweed.weedscanner.ui.theme.WeedOverlayWarning
import com.paperweed.weedscanner.ui.theme.WeedOverlayLightSurface
import com.paperweed.weedscanner.ui.theme.WeedWarning
import com.paperweed.weedscanner.ui.theme.WeedOutlineVariant
import com.paperweed.weedscanner.ui.theme.WeedRecordingAccent
import com.paperweed.weedscanner.ui.theme.WeedErrorContainer
import com.paperweed.weedscanner.ui.theme.WeedWarningContainer
import android.net.Uri
import androidx.camera.core.Camera
import androidx.camera.video.Recorder
import androidx.camera.video.VideoCapture
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.paperweed.weedscanner.CameraStatus
import com.paperweed.weedscanner.CheckState
import com.paperweed.weedscanner.R
import com.paperweed.weedscanner.RecordingState
import com.paperweed.weedscanner.RowMetadata
import com.paperweed.weedscanner.UnderVineZone
import com.paperweed.weedscanner.underVineZoneOrNull
import androidx.compose.ui.platform.testTag
import com.paperweed.weedscanner.GpsRefreshResult
import com.paperweed.weedscanner.setupLine
import com.paperweed.weedscanner.ui.theme.WeedError
import com.paperweed.weedscanner.ui.theme.WeedMutedText
import com.paperweed.weedscanner.ui.theme.WeedPrimary
import com.paperweed.weedscanner.ui.theme.WeedSecondary
import com.paperweed.weedscanner.ui.theme.WeedSurface
import com.paperweed.weedscanner.ui.theme.WeedText
import com.paperweed.weedscanner.camera.CameraPreview
import com.paperweed.weedscanner.formatDuration
import com.paperweed.weedscanner.toFovSourceLabel
import kotlinx.coroutines.delay

@Composable
internal fun PermissionScreen(onRequestPermission: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "Camera and location permission required",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "ViWeed needs camera access for row video and location access to save fresh GPS with each capture.",
            color = WeedMutedText,
        )
        Spacer(modifier = Modifier.height(18.dp))
        Button(onClick = onRequestPermission) {
            Text("Allow Camera")
        }
    }
}

@Composable
internal fun ScanScreen(
    rowMetadata: RowMetadata,
    activeScanMode: ScanMode?,
    hasCameraPermission: Boolean,
    onRecordRow: () -> Unit,
    onImportVideo: () -> Unit,
    onRefreshGps: ((GpsRefreshResult) -> Unit) -> Unit,
    onBackToMethods: () -> Unit,
    onOpenPhoneCamera: () -> Unit,
    content: @Composable () -> Unit,
    permissionContent: @Composable () -> Unit,
) {
    when {
        activeScanMode == null -> ScanMethodScreen(
            rowMetadata = rowMetadata,
            onRecordRow = onRecordRow,
            onImportVideo = onImportVideo,
        )

        activeScanMode == ScanMode.Record -> RecordVideoPreflightScreen(
            rowMetadata = rowMetadata,
            onBackToMethods = onBackToMethods,
            onRefreshGps = onRefreshGps,
            onOpenPhoneCamera = onOpenPhoneCamera,
        )

        hasCameraPermission -> Box(modifier = Modifier.fillMaxSize()) { content() }

        else -> permissionContent()
    }
}

@Composable
internal fun ScanMethodScreen(
    rowMetadata: RowMetadata,
    onRecordRow: () -> Unit,
    onImportVideo: () -> Unit,
) {
    AppScreen {
        AppScreenTitle("Capture", overline = "ViWeed")
        // A compact summary: small label, the video name, then one tight line per detail.
        AppCard {
            Column(verticalArrangement = Arrangement.spacedBy(AppSpace.Xs)) {
                AppSectionLabel("Current capture details")
                Text(rowMetadata.title, Modifier.padding(bottom = AppSpace.Xs), color = WeedText, style = AppText.itemTitle)
                ScanDetailLine("Mount", rowMetadata.setupLine(LocalMeasurementUnits.current))
                ScanDetailLine("Camera", "${rowMetadata.cameraPosition} · ${rowMetadata.zoomProfile} · ${rowMetadata.recordingMode}")
                ScanDetailLine("View", if (!rowMetadata.hasFieldOfView) "Field of view: Not set"
                    else "${rowMetadata.fieldOfViewLabel} effective field of view")
                ScanDetailLine("FOV source", rowMetadata.fovSource.toFovSourceLabel())
            }
        }
        // Works like Detection mode: tap to select (green), then the main button continues.
        // Record is pre-selected as the usual choice, so the common path is still one extra tap.
        var recordSelected by rememberSaveable { mutableStateOf(true) }
        AppTintedBox(WeedSelectedContainer, title = "Capture options") {
            CaptureMethodItem(1, "Record Video", "Record a video with the input metadata and detect weeds later after the pass.",
                R.drawable.ic_video_record, selected = recordSelected) { recordSelected = true }
            CaptureMethodItem(2, "Import Video", "Select and import a weed/row video with the input metadata for detection.",
                R.drawable.ic_video_import, selected = !recordSelected) { recordSelected = false }
        }
        AppPrimaryButton(if (recordSelected) "Continue to Record Video" else "Continue to Import Video",
            { if (recordSelected) onRecordRow() else onImportVideo() })
    }
}

// A whole-tile choice like the Detection mode tiles: white, or filled green with white text when selected.
@Composable
private fun CaptureMethodItem(option: Int, title: String, detail: String, iconRes: Int, selected: Boolean, onSelect: () -> Unit) {
    val shape = RoundedCornerShape(AppSpace.CardRadius)
    val content = if (selected) WeedSurface else WeedText
    val secondary = if (selected) WeedSurface else WeedMutedText
    Column(Modifier.fillMaxWidth().heightIn(min = 88.dp).clip(shape).background(if (selected) WeedPrimary else WeedSurface, shape)
        .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect).padding(AppSpace.L),
        verticalArrangement = Arrangement.spacedBy(AppSpace.Xs)) {
        // Same grey label style as "Step 1" on Phone setup; "Option" marks a choice, not an order.
        Row(horizontalArrangement = Arrangement.spacedBy(AppSpace.S), verticalAlignment = Alignment.CenterVertically) {
            Text("Option $option", color = secondary, style = AppText.body, fontWeight = FontWeight.SemiBold)
            Icon(painterResource(iconRes), contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size(24.dp))
            Text(title, color = content, style = AppText.itemTitle)
        }
        Text(detail, color = secondary, style = AppText.body)
    }
}

@Composable
internal fun RecordVideoPreflightScreen(
    rowMetadata: RowMetadata,
    onBackToMethods: () -> Unit,
    onRefreshGps: ((GpsRefreshResult) -> Unit) -> Unit,
    onOpenPhoneCamera: () -> Unit,
) {
    val context = LocalContext.current
    var refreshingGps by remember { mutableStateOf(false) }
    var gpsError by remember { mutableStateOf<GpsRefreshResult.Error?>(null) }
    var gpsRequest by remember { mutableLongStateOf(0L) }
    var isActive by remember { mutableStateOf(true) }
    DisposableEffect(Unit) {
        onDispose { isActive = false }
    }
    AppScreen {
        AppBackButton(onBackToMethods)
        // Same label as the Option 1 tile on Capture, the way setup pages show their step.
        AppScreenTitle("Record Video", overline = "Option 1")
        AppTintedBox(WeedSurfaceVariant) {
            AppFieldGroup {
                Text("Expected camera field of view", Modifier.semantics { heading() }, color = WeedText, style = AppText.cardTitle)
                GuidanceBullets(listOf(
                    "Focus on the under-vine area",
                    "Keep weeds and soil visible",
                    "Include the black irrigation pipe if possible",
                ), color = WeedMutedText, style = AppText.body)
            }
            RecordFieldOfViewCarousel()
        }
        AppFieldGroup {
            // ViWeed cannot set the phone camera app, so the settings to choose sit right above the button that opens it.
            ScanDetailLine("In the camera app, set", "${rowMetadata.cameraPosition} · ${rowMetadata.zoomProfile} · ${rowMetadata.recordingMode}")
            AppPrimaryButton(
                label = if (refreshingGps) "Updating GPS\u2026" else "Update GPS and open camera",
                onClick = {
                    gpsError = null
                    refreshingGps = true
                    val request = ++gpsRequest
                    onRefreshGps { result ->
                        if (isActive && refreshingGps && gpsRequest == request) {
                            refreshingGps = false
                            when (result) {
                                GpsRefreshResult.Ready -> onOpenPhoneCamera()
                                is GpsRefreshResult.Error -> gpsError = result
                            }
                        }
                    }
                },
                enabled = !refreshingGps,
            )
            if (refreshingGps) ExplainerText("Waiting for an accurate location. This may take up to 30 seconds.")
            gpsError?.let { error ->
                Text(error.message, color = WeedError, style = AppText.body)
                if (error.needsAppSettings) {
                    TextButton(onClick = {
                        context.startActivity(android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:${context.packageName}")))
                    }, contentPadding = PaddingValues(0.dp)) { Text("Open app settings", color = AppLink, style = AppText.button) }
                }
            }
        }
    }
}

@Composable
private fun RecordFieldOfViewCarousel() {
    val slides = listOf(
        GuideSlide(
            imageRes = R.drawable.fov_portrait_row,
            title = "Phone field of view",
            detail = "Keep the weed zone, soil surface, and row structure visible.",
            description = "Portrait under-vine field of view example",
        ),
        GuideSlide(
            imageRes = R.drawable.phone_field_view_vine_row,
            title = "Phone field of view",
            detail = "Frame the vine base and under-vine floor without cutting off the weed area.",
            description = "Phone field of view showing vine base and under-vine floor",
        ),
        GuideSlide(
            imageRes = R.drawable.phone_field_view_pipe_row,
            title = "Phone field of view",
            detail = "Use a stable view that keeps the pipe, vine base, and weed zone in frame.",
            description = "Phone field of view showing pipe and weed zone",
        ),
    )
    val pagerState = rememberPagerState(pageCount = { slides.size })

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        HorizontalPager(state = pagerState) { page ->
            val slide = slides[page]
            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                Image(
                    painter = painterResource(slide.imageRes),
                    contentDescription = slide.description,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(410.dp),
                    contentScale = ContentScale.Fit,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(slides.size) { index ->
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(if (pagerState.currentPage == index) 9.dp else 7.dp)
                        .background(
                            color = if (pagerState.currentPage == index) {
                                WeedPrimary
                            } else {
                                WeedOutline
                            },
                            shape = CircleShape,
                        )
                )
            }
        }
    }
}

@Composable
internal fun ScanDetailLine(label: String, value: String, valueColor: Color = WeedText) {
    Row(horizontalArrangement = Arrangement.spacedBy(AppSpace.Xs)) {
        Text("$label:", color = WeedMutedText, style = AppText.sectionLabel)
        Text(value, Modifier.weight(1f), color = valueColor, style = AppText.label)
    }
}

@Composable
internal fun CameraWorkspaceScreen(
    cameraStatus: CameraStatus,
    recordingState: RecordingState,
    rowMetadata: RowMetadata,
    onBackToMethods: () -> Unit,
    onCameraReady: (Camera, VideoCapture<Recorder>) -> Unit,
    onRecordToggle: () -> Unit,
    onPauseToggle: () -> Unit,
    onOpenPhoneCamera: () -> Unit,
    onUnderVineZoneChange: (UnderVineZone?) -> Unit = {},
) {
    var steadyQualityConfirmed by remember(cameraStatus.stabilization) { mutableStateOf(false) }
    val steadyNeedsConfirmation = cameraStatus.stabilization != "Steady: checking"
    val savedZone = rowMetadata.underVineZoneOrNull
    // Lines being dragged; saved on Done (null = not editing).
    var editingZone by remember { mutableStateOf<UnderVineZone?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        CameraPreview(
            modifier = Modifier.fillMaxSize(),
            onCameraReady = onCameraReady,
        )
        val shownZone = editingZone ?: savedZone
        if (shownZone != null) UnderVineZoneOverlay(
            zone = shownZone,
            editable = editingZone != null && !recordingState.isRecording,
            shade = editingZone != null || recordingState.isRecording,
            onZoneChange = { editingZone = it },
        )

        val zoneDraft = editingZone
        if (zoneDraft != null && !recordingState.isRecording) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 42.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "Drag the lines: top at the vine / drip line, bottom where the driving lane starts. " +
                        "Only weeds rooted between them are counted.",
                    color = WeedSurface, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.background(WeedOverlaySurface, RoundedCornerShape(12.dp)).padding(12.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onUnderVineZoneChange(null); editingZone = null },
                        colors = ButtonDefaults.buttonColors(containerColor = WeedOverlayLightSurface, contentColor = WeedText)) {
                        Text("Use whole picture")
                    }
                    Spacer(Modifier.weight(1f))
                    Button(onClick = { onUnderVineZoneChange(zoneDraft); editingZone = null },
                        modifier = Modifier.testTag("under-vine-zone-done")) { Text("Done") }
                }
            }
            return@Box
        }

        if (!recordingState.isRecording) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 36.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TextButton(
                    onClick = onBackToMethods,
                    modifier = Modifier.align(Alignment.Start),
                ) {
                    Text("Back", color = WeedSurface, fontWeight = FontWeight.Bold)
                }
                HeaderPanel(rowMetadata, recordingState)
                Button(
                    onClick = { editingZone = savedZone ?: UnderVineZone.Default },
                    modifier = Modifier.testTag("under-vine-zone-button"),
                    colors = ButtonDefaults.buttonColors(containerColor = WeedOverlayLightSurface, contentColor = WeedText),
                ) {
                    Text(if (savedZone == null) "Set under-vine lines (now: whole picture)"
                        else "Under-vine lines: ${savedZone.percentText} · Adjust")
                }
                CameraReadinessStrip(cameraStatus)
                CameraSettingsPanel(
                    cameraStatus = cameraStatus,
                    onOpenPhoneCamera = onOpenPhoneCamera,
                )
            }
        }

        RecordDock(
            recordingState = recordingState,
            steadyNeedsConfirmation = steadyNeedsConfirmation,
            steadyQualityConfirmed = steadyQualityConfirmed,
            steadyStatus = cameraStatus.stabilization,
            onSteadyQualityConfirmedChange = { steadyQualityConfirmed = it },
            onRecordToggle = onRecordToggle,
            onPauseToggle = onPauseToggle,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 42.dp),
        )
    }
}

@Composable
private fun HeaderPanel(
    rowMetadata: RowMetadata,
    recordingState: RecordingState,
) {
    val gpsErrorMessage = recordingState.message.takeIf {
        it.startsWith("GPS required") ||
            it.startsWith("GPS is old") ||
            it.startsWith("GPS accuracy") ||
            it.startsWith("GPS unavailable") ||
            it.startsWith("Location permission")
    }
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = WeedOverlaySurface),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Current row setup",
                    color = WeedOverlaySuccess,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = rowMetadata.title,
                    color = WeedSurface,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (recordingState.isRecording) "Recording row video" else rowMetadata.setupLine(LocalMeasurementUnits.current),
                    color = WeedOverlayMuted,
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (!recordingState.isRecording) {
                    Text(
                        text = gpsErrorMessage ?: "GPS: ${rowMetadata.gpsStatusLine(LocalMeasurementUnits.current)}",
                        color = if (gpsErrorMessage != null) {
                            WeedOverlayError
                        } else if (rowMetadata.hasFreshGps()) {
                            WeedOverlaySuccess
                        } else {
                            WeedOverlayWarning
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            RecordingBadge(recordingState)
        }
    }
}

@Composable
private fun CameraSettingsPanel(
    cameraStatus: CameraStatus,
    onOpenPhoneCamera: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = WeedOverlayLightSurface),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Camera setup",
                color = WeedPrimary,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                CheckPill("Rear", cameraStatus.rearCamera == CheckState.Confirmed)
                CheckPill(cameraStatus.zoom, cameraStatus.zoom.endsWith("set"))
                CheckPill("Auto focus", true)
            }
            Text(
                text = "The app uses rear camera, 1x zoom, and auto focus for row recording.",
                color = WeedMutedText,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
            )
            Button(
                onClick = onOpenPhoneCamera,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = WeedText,
                    contentColor = WeedSurface,
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Text(
                    text = "Open Phone Camera to Check Steady",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = "Some phone steady modes are controlled by the phone camera app. Return here and confirm steady/mount setup before Start.",
                color = WeedWarning,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun CameraReadinessStrip(status: CameraStatus) {
    val steadySupported = status.stabilization == "Steady: supported" ||
        status.stabilization == "OIS: supported"
    val steadyMessage = when (status.stabilization) {
        "Steady: supported" -> "Supported by this camera. Confirm steady/mount setup before recording."
        "OIS: supported" -> "Optical stabilization is supported. Confirm steady/mount setup before recording."
        "Steady: unavailable" -> "Steady video is not available on this camera. Detection quality may be lower; keep the ATV slow and steady."
        "Steady: not confirmed" -> "Steady support could not be confirmed. Check the phone camera steady setting before recording."
        "Steady: checking" -> "Checking camera steady support."
        else -> null
    }
    val steadyMessageColor = when (status.stabilization) {
        "Steady: unavailable" -> WeedError
        "Steady: not confirmed" -> WeedWarning
        "Steady: checking" -> WeedMutedText
        else -> WeedSecondary
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = WeedOverlayLightSurface),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                CheckPill("Rear", status.rearCamera == CheckState.Confirmed)
                CheckPill(status.zoom, status.zoom.endsWith("set"))
                CheckPill("Auto focus", true)
                CheckPill(status.stabilization, steadySupported)
            }
            if (steadyMessage != null) {
                Text(
                    text = steadyMessage,
                    color = steadyMessageColor,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun CheckPill(label: String, confirmed: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(
                    color = if (confirmed) WeedSecondary else WeedOutlineVariant,
                    shape = CircleShape,
                )
        )
        Spacer(modifier = Modifier.size(6.dp))
        Text(
            text = label,
            color = WeedText,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun RecordDock(
    recordingState: RecordingState,
    steadyNeedsConfirmation: Boolean,
    steadyQualityConfirmed: Boolean,
    steadyStatus: String,
    onSteadyQualityConfirmedChange: (Boolean) -> Unit,
    onRecordToggle: () -> Unit,
    onPauseToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(recordingState.isRecording, recordingState.isPaused) {
        while (recordingState.isRecording && !recordingState.isPaused) {
            nowMillis = System.currentTimeMillis()
            delay(500)
        }
    }

    val startedAt = recordingState.startedAtMillis
    val elapsedSeconds = if (recordingState.isRecording && startedAt != null) {
        ((nowMillis - startedAt) / 1000).coerceAtLeast(0)
    } else {
        0
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (recordingState.isRecording) {
            Box(
                modifier = Modifier
                    .background(
                        color = if (recordingState.isPaused) WeedOverlaySurface else WeedRecordingAccent,
                        shape = RoundedCornerShape(999.dp),
                    )
                    .padding(horizontal = 16.dp, vertical = 7.dp),
            ) {
                Text(
                    text = if (recordingState.isPaused) {
                        "Paused ${formatDuration(elapsedSeconds)}"
                    } else {
                        "Recording ${formatDuration(elapsedSeconds)}"
                    },
                    color = WeedSurface,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onPauseToggle,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (recordingState.isPaused) WeedSecondary else WeedOverlayLightSurface,
                        contentColor = if (recordingState.isPaused) WeedSurface else WeedText,
                    ),
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 17.dp),
                ) {
                    Text(
                        text = if (recordingState.isPaused) "Resume" else "Pause",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Button(
                    onClick = onRecordToggle,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WeedError,
                        contentColor = WeedSurface,
                    ),
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 17.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .background(
                                    color = WeedSurface,
                                    shape = RoundedCornerShape(5.dp),
                                )
                        )
                        Spacer(modifier = Modifier.size(10.dp))
                        Text(
                            text = "Stop Row",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        } else {
            if (steadyNeedsConfirmation) {
                val isUnavailable = steadyStatus == "Steady: unavailable"
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isUnavailable) WeedErrorContainer else WeedWarningContainer,
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = steadyQualityConfirmed,
                            onCheckedChange = onSteadyQualityConfirmedChange,
                            colors = CheckboxDefaults.colors(
                                checkedColor = WeedSecondary,
                                uncheckedColor = if (isUnavailable) WeedError else WeedWarning,
                            ),
                        )
                        Text(
                            text = if (isUnavailable) {
                                "I will drive slow and use a stable mount."
                            } else {
                                "I checked steady mode or the mount is stable."
                            },
                            color = if (isUnavailable) WeedError else WeedWarning,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            if (recordingState.lastSavedPath != null) {
                Box(
                    modifier = Modifier
                        .background(
                            color = WeedOverlayLightSurface,
                            shape = RoundedCornerShape(999.dp),
                        )
                        .padding(horizontal = 16.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = "Saved to history",
                        color = WeedPrimary,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Button(
                onClick = onRecordToggle,
                enabled = !steadyNeedsConfirmation || steadyQualityConfirmed,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = WeedSecondary,
                    contentColor = WeedSurface,
                    disabledContainerColor = WeedDisabledContainer,
                    disabledContentColor = WeedSurface,
                ),
                contentPadding = PaddingValues(horizontal = 30.dp, vertical = 18.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .background(
                                color = WeedRecordingAccent,
                                shape = CircleShape,
                            )
                    )
                    Spacer(modifier = Modifier.size(12.dp))
                    Text(
                        text = "Start Row",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun RecordingBadge(recordingState: RecordingState) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(recordingState.isRecording, recordingState.isPaused) {
        while (recordingState.isRecording && !recordingState.isPaused) {
            nowMillis = System.currentTimeMillis()
            delay(500)
        }
    }

    val startedAt = recordingState.startedAtMillis
    val elapsedSeconds = if (recordingState.isRecording && startedAt != null) {
        ((nowMillis - startedAt) / 1000).coerceAtLeast(0)
    } else {
        0
    }

    Box(
        modifier = Modifier
            .background(
                color = if (recordingState.isRecording) WeedRecordingAccent else WeedSecondary,
                shape = RoundedCornerShape(999.dp),
            )
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        Text(
            text = if (recordingState.isRecording) formatDuration(elapsedSeconds) else "Ready",
            color = WeedSurface,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}
