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
import com.paperweed.weedscanner.formatDuration
import com.paperweed.weedscanner.toFovSourceLabel
import kotlinx.coroutines.delay

@Composable
internal fun ScanScreen(
    rowMetadata: RowMetadata,
    activeScanMode: ScanMode?,
    onRecordRow: () -> Unit,
    onImportVideo: () -> Unit,
    onRefreshGps: ((GpsRefreshResult) -> Unit) -> Unit,
    onBackToMethods: () -> Unit,
    onOpenPhoneCamera: () -> Unit,
) {
    when {
        activeScanMode == null -> ScanMethodScreen(
            rowMetadata = rowMetadata,
            onRecordRow = onRecordRow,
            onImportVideo = onImportVideo,
        )

        // Recording happens in the phone's own camera app (Super Steady); ViWeed picks the saved video up afterwards.
        else -> RecordVideoPreflightScreen(
            rowMetadata = rowMetadata,
            onBackToMethods = onBackToMethods,
            onRefreshGps = onRefreshGps,
            onOpenPhoneCamera = onOpenPhoneCamera,
        )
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
