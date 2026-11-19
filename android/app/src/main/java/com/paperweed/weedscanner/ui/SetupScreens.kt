package com.paperweed.weedscanner.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.paperweed.weedscanner.CameraStatus
import com.paperweed.weedscanner.CommonPhoneCameraPresets
import com.paperweed.weedscanner.PhonePresetFovNote
import com.paperweed.weedscanner.R
import com.paperweed.weedscanner.RecordingVideoMode
import com.paperweed.weedscanner.RowMetadata
import com.paperweed.weedscanner.effectiveHorizontalFovDeg
import com.paperweed.weedscanner.effectiveVerticalFovDeg
import com.paperweed.weedscanner.measure.*
import com.paperweed.weedscanner.measure.formatFovDegrees
import com.paperweed.weedscanner.measure.rearCameraDownwardTiltDegrees
import com.paperweed.weedscanner.measure.withRecordingMode
import com.paperweed.weedscanner.toFovSourceLabel
import com.paperweed.weedscanner.ui.theme.WeedBackground
import com.paperweed.weedscanner.ui.theme.WeedError
import com.paperweed.weedscanner.ui.theme.WeedOutlineVariant
import com.paperweed.weedscanner.ui.theme.WeedSelectedContainer
import com.paperweed.weedscanner.ui.theme.WeedSurface
import com.paperweed.weedscanner.ui.theme.WeedText
import com.paperweed.weedscanner.ui.theme.WeedWarning
import kotlinx.coroutines.delay

// Setup pages: Setup, Mounting setup, Camera settings, and the blocks they share (mount, recording identity). (split from SetupScreens.kt on 2026-11-17)

@Composable
internal fun SetupScreen(
    onOpenMountingSetup: () -> Unit,
) {
    AppScreen {
        AppScreenTitle(stringResource(R.string.setup_phone_setup), overline = stringResource(R.string.analysis_viweed))
        MeasurementUnitSelector()
        SetupFlowCard(onOpenMountingSetup = onOpenMountingSetup)
    }
}

@Composable
internal fun MountingSetupScreen(
    rowMetadata: RowMetadata,
    onRowMetadataChange: (RowMetadata) -> Unit,
    onBackToSetup: () -> Unit,
    onOpenCameraSettings: () -> Unit,
    continueLabel: String = stringResource(R.string.setup_next_camera_settings),
    videoName: String? = null,
    editingCameraStatus: CameraStatus? = null,
    onCheckEditingCamera: () -> Unit = {},
    videoPath: String? = null,
    /** Open scrolled to the phone model (field of view), e.g. from the paper reference result. */
    scrollToPhoneModel: Boolean = false,
) {
    val phoneModel = remember { BringIntoViewRequester() }
    LaunchedEffect(scrollToPhoneModel) {
        if (scrollToPhoneModel) { delay(150); phoneModel.bringIntoView() }
    }
    AppScreen {
        AppBackButton(onBackToSetup)
        AppScreenTitle(if (videoName == null) stringResource(R.string.setup_mounting_setup) else stringResource(R.string.setup_edit_video_setup),
            overline = if (videoName == null) stringResource(R.string.setup_step_1_of_2) else null)
        if (videoName != null) {
            Text("Video: $videoName", color = AppMuted, style = AppText.label)
            MeasurementUnitSelector()
        }
        MountingSetupBlock(
            rowMetadata = rowMetadata,
            onRowMetadataChange = onRowMetadataChange,
        )
        if (videoName != null) {
            if (editingCameraStatus == null) Column(Modifier.bringIntoViewRequester(phoneModel)) {
                FieldOfViewSetupFields(rowMetadata, onRowMetadataChange)
            }
            else CameraSpecCheckBlock(editingCameraStatus, rowMetadata, onCheckEditingCamera,
                onRowMetadataChange, editingVideo = true, phoneModelModifier = Modifier.bringIntoViewRequester(phoneModel))
        }
        AppPrimaryButton(continueLabel, onOpenCameraSettings)
    }
}

@Composable
private fun SetupFlowCard(
    onOpenMountingSetup: () -> Unit,
) {
    AppCard(onClick = onOpenMountingSetup) {
        SetupFlowStep(1, stringResource(R.string.setup_mounting_setup), stringResource(R.string.setup_location_camera_height_tilt_and),
            R.drawable.ic_mount_setup, R.drawable.fov_wide_row, stringResource(R.string.setup_wide_under_vine_camera_field))
        SetupFlowStep(2, stringResource(R.string.setup_camera_settings), stringResource(R.string.setup_camera_zoom_stabilizer_phone_model),
            R.drawable.ic_camera_settings, R.drawable.phone_field_view_pipe_row, stringResource(R.string.setup_phone_camera_field_of_view))
        AppPrimaryButton(stringResource(R.string.setup_start_setup), onOpenMountingSetup)
    }
}

@Composable
private fun SetupFlowStep(
    step: Int,
    title: String,
    detail: String,
    iconRes: Int,
    imageRes: Int,
    imageDescription: String,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AppSpace.Xs)) {
        if (step > 1) HorizontalDivider(Modifier.padding(vertical = AppSpace.S), color = WeedOutlineVariant)
        // Same "Step N" wording as the label above each setup page's title, on the title's line.
        Row(horizontalArrangement = Arrangement.spacedBy(AppSpace.S),
            verticalAlignment = Alignment.CenterVertically) {
            Text("Step $step", color = AppMuted, style = AppText.bodyStrong)
            Icon(painterResource(iconRes), contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size(AppSpace.Icon))
            Text(title, color = WeedText, style = AppText.itemTitle)
        }
        Text(detail, color = AppMuted, style = AppText.body)
        Image(
            painter = painterResource(imageRes),
            contentDescription = imageDescription,
            modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(AppSpace.InnerRadius)),
            contentScale = ContentScale.Crop,
        )
    }
}

@Composable
internal fun CameraSettingsScreen(
    cameraStatus: CameraStatus,
    rowMetadata: RowMetadata,
    onRowMetadataChange: (RowMetadata) -> Unit,
    onCheckPhoneCamera: () -> Unit,
    onBackToSetup: () -> Unit,
    onGoToCapture: () -> Unit,
) {
    AppScreen {
        AppBackButton(onBackToSetup)
        AppScreenTitle(stringResource(R.string.setup_camera_settings), overline = stringResource(R.string.setup_step_2_of_2))
        CameraSpecCheckBlock(
            cameraStatus = cameraStatus,
            rowMetadata = rowMetadata,
            onCheckPhoneCamera = onCheckPhoneCamera,
            onRowMetadataChange = onRowMetadataChange,
        )
        AppPrimaryButton(stringResource(R.string.setup_save_settings_go_to_capture), onGoToCapture)
    }
}

@Composable
internal fun MountingSetupBlock(
    rowMetadata: RowMetadata,
    onRowMetadataChange: (RowMetadata) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AppSpace.M)) {
        AppCard(title = stringResource(R.string.setup_mount_the_phone)) {
            ExplainerText(stringResource(R.string.setup_mount_the_phone_in_a))
            SetupGuideCarousel()
        }
        AppCard(title = stringResource(R.string.setup_recording_details)) {
            RecordingIdentityFields(rowMetadata, onRowMetadataChange)
            AppFieldGroup {
                AdaptivePair(first = { fieldModifier ->
                    LengthSetupField(
                        label = stringResource(R.string.setup_height),
                        meters = rowMetadata.cameraHeightMeters,
                        onMetersChange = { onRowMetadataChange(rowMetadata.copy(cameraHeightMeters = it)) },
                        modifier = fieldModifier,
                    )
                }, second = { fieldModifier ->
                    CameraTiltField(
                        cameraTilt = rowMetadata.tiltDegrees,
                        onCameraTiltChange = { onRowMetadataChange(rowMetadata.copy(tiltDegrees = it, tiltSource = "")) },
                        modifier = fieldModifier,
                    )
                })
                LivePhoneTiltLine()
                ExplainerText(stringResource(R.string.setup_mount_the_phone_then_enter))
            }
            AppFieldGroup {
                LengthSetupField(
                    label = stringResource(R.string.setup_row_length_scanned),
                    meters = rowMetadata.rowLengthMeters,
                    onMetersChange = { onRowMetadataChange(rowMetadata.copy(rowLengthMeters = it)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                ExplainerText(stringResource(R.string.setup_enter_the_distance_covered_in))
            }
        }
    }
}

@Composable
internal fun RecordingIdentityFields(
    rowMetadata: RowMetadata,
    onRowMetadataChange: (RowMetadata) -> Unit,
) {
    var showBlockAndRow by remember {
        mutableStateOf(rowMetadata.block.isNotBlank() || rowMetadata.row.isNotBlank())
    }
    AppFieldGroup {
        SetupField(
            label = stringResource(R.string.setup_location_label_optional),
            value = rowMetadata.locationLabel,
            onValueChange = { onRowMetadataChange(rowMetadata.copy(locationLabel = it)) },
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = if (showBlockAndRow) stringResource(R.string.setup_hide_block_row_optional) else stringResource(R.string.setup_add_block_row_optional),
            modifier = Modifier.clickable(role = Role.Button) { showBlockAndRow = !showBlockAndRow }
                .padding(top = AppSpace.Xs, bottom = AppSpace.Xs),
            color = AppLink,
            style = AppText.button,
        )
    }
    if (showBlockAndRow) {
        AdaptivePair(first = { fieldModifier ->
            SetupField(
                label = stringResource(R.string.setup_block),
                value = rowMetadata.block,
                onValueChange = { onRowMetadataChange(rowMetadata.copy(block = it)) },
                modifier = fieldModifier,
            )
        }, second = { fieldModifier ->
            SetupField(
                label = stringResource(R.string.setup_row),
                value = rowMetadata.row,
                onValueChange = { onRowMetadataChange(rowMetadata.copy(row = it)) },
                modifier = fieldModifier,
            )
        })
    }
}
