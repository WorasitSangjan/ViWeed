package com.paperweed.weedscanner.ui

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.paperweed.weedscanner.R
import com.paperweed.weedscanner.RowMetadata
import com.paperweed.weedscanner.capture.*
import com.paperweed.weedscanner.capture.GpsRefreshResult
import com.paperweed.weedscanner.measure.*
import com.paperweed.weedscanner.measure.setupLine
import com.paperweed.weedscanner.toFovSourceLabel
import com.paperweed.weedscanner.ui.theme.WeedError
import com.paperweed.weedscanner.ui.theme.WeedSelectedContainer
import com.paperweed.weedscanner.ui.theme.WeedSurfaceVariant
import com.paperweed.weedscanner.ui.theme.WeedText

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
        AppScreenTitle(stringResource(R.string.capture_capture), overline = stringResource(R.string.analysis_viweed))
        // A compact summary: small label, the video name, then one tight line per detail.
        AppCard {
            Column(verticalArrangement = Arrangement.spacedBy(AppSpace.Xs)) {
                AppSectionLabel(stringResource(R.string.capture_current_capture_details))
                Text(rowMetadata.title, Modifier.padding(bottom = AppSpace.Xs), color = WeedText, style = AppText.itemTitle)
                ScanDetailLine(stringResource(R.string.capture_mount), rowMetadata.setupLine(LocalMeasurementUnits.current))
                ScanDetailLine(stringResource(R.string.setup_camera), "${rowMetadata.cameraPosition} · ${rowMetadata.zoomProfile} · ${rowMetadata.recordingMode}")
                ScanDetailLine(stringResource(R.string.video_view), if (!rowMetadata.hasFieldOfView) stringResource(R.string.capture_field_of_view_not_set)
                else "${rowMetadata.fieldOfViewLabel} effective field of view")
                ScanDetailLine(stringResource(R.string.capture_fov_source), rowMetadata.fovSource.toFovSourceLabel())
            }
        }
        // Works like Detection mode: tap to select (green), then the main button continues.
        // Record is pre-selected as the usual choice, so the common path is still one extra tap.
        var recordSelected by rememberSaveable { mutableStateOf(true) }
        AppTintedBox(WeedSelectedContainer, title = stringResource(R.string.capture_capture_options)) {
            CaptureMethodItem(1, stringResource(R.string.capture_record_video), stringResource(R.string.capture_record_a_video_with_the),
                R.drawable.ic_video_record, selected = recordSelected) { recordSelected = true }
            CaptureMethodItem(2, stringResource(R.string.capture_import_video), stringResource(R.string.capture_select_and_import_a_weed),
                R.drawable.ic_video_import, selected = !recordSelected) { recordSelected = false }
        }
        AppPrimaryButton(if (recordSelected) stringResource(R.string.capture_continue_to_record_video) else stringResource(R.string.capture_continue_to_import_video),
            { if (recordSelected) onRecordRow() else onImportVideo() })
    }
}

// A whole-tile choice, the same tile as the Detection mode choices.
@Composable
private fun CaptureMethodItem(option: Int, title: String, detail: String, iconRes: Int, selected: Boolean, onSelect: () -> Unit) {
    AppChoiceTile(selected, onSelect, Modifier.heightIn(min = 88.dp)) { ink, muted ->
        // Same grey label style as "Step 1" on Phone setup; "Option" marks a choice, not an order.
        Row(horizontalArrangement = Arrangement.spacedBy(AppSpace.S), verticalAlignment = Alignment.CenterVertically) {
            Text("Option $option", color = muted, style = AppText.bodyStrong)
            Icon(painterResource(iconRes), contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size(AppSpace.Icon))
            Text(title, color = ink, style = AppText.itemTitle)
        }
        Text(detail, color = muted, style = AppText.body)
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
        AppScreenTitle(stringResource(R.string.capture_record_video), overline = stringResource(R.string.capture_option_1))
        AppTintedBox(WeedSurfaceVariant) {
            AppFieldGroup {
                Text(stringResource(R.string.capture_expected_camera_field_of_view), Modifier.semantics { heading() }, color = WeedText, style = AppText.cardTitle)
                GuidanceBullets(listOf(
                    stringResource(R.string.capture_focus_on_the_under_vine),
                    stringResource(R.string.capture_keep_weeds_and_soil_visible),
                    stringResource(R.string.capture_include_the_black_irrigation_pipe),
                ), color = AppMuted, style = AppText.body)
            }
            RecordFieldOfViewCarousel()
        }
        AppFieldGroup {
            // ViWeed cannot set the phone camera app, so the settings to choose sit right above the button that opens it.
            ScanDetailLine(stringResource(R.string.capture_in_the_camera_app_set), "${rowMetadata.cameraPosition} · ${rowMetadata.zoomProfile} · ${rowMetadata.recordingMode}")
            AppPrimaryButton(
                label = if (refreshingGps) stringResource(R.string.capture_updating_gps) else stringResource(R.string.capture_update_gps_and_open_camera),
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
            if (refreshingGps) ExplainerText(stringResource(R.string.capture_waiting_for_an_accurate_location))
            gpsError?.let { error ->
                Text(error.message, color = WeedError, style = AppText.body)
                if (error.needsAppSettings) {
                    TextButton(onClick = {
                        context.startActivity(android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:${context.packageName}")))
                    }, contentPadding = PaddingValues(0.dp)) { Text(stringResource(R.string.capture_open_app_settings), color = AppLink, style = AppText.button) }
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
            title = stringResource(R.string.capture_phone_field_of_view),
            detail = stringResource(R.string.capture_keep_the_weed_zone_soil),
            description = stringResource(R.string.capture_portrait_under_vine_field_of),
        ),
        GuideSlide(
            imageRes = R.drawable.phone_field_view_vine_row,
            title = stringResource(R.string.capture_phone_field_of_view),
            detail = stringResource(R.string.capture_frame_the_vine_base_and),
            description = stringResource(R.string.capture_phone_field_of_view_showing),
        ),
        GuideSlide(
            imageRes = R.drawable.phone_field_view_pipe_row,
            title = stringResource(R.string.capture_phone_field_of_view),
            detail = stringResource(R.string.capture_use_a_stable_view_that),
            description = stringResource(R.string.capture_phone_field_of_view_showing_2),
        ),
    )
    val pagerState = rememberPagerState(pageCount = { slides.size })

    Column(verticalArrangement = Arrangement.spacedBy(AppSpace.S)) {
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
        AppPagerDots(slides.size, pagerState.currentPage)
    }
}

@Composable
internal fun ScanDetailLine(label: String, value: String, valueColor: Color = WeedText) {
    Row(horizontalArrangement = Arrangement.spacedBy(AppSpace.Xs)) {
        Text("$label:", color = AppMuted, style = AppText.sectionLabel)
        Text(value, Modifier.weight(1f), color = valueColor, style = AppText.label)
    }
}
