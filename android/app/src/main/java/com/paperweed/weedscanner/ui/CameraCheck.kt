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

// Camera check on Camera settings: phone model, lens, field of view and recording mode. (split from SetupScreens.kt on 2026-11-17)

@Composable
internal fun CameraSpecCheckBlock(
    cameraStatus: CameraStatus,
    rowMetadata: RowMetadata,
    onCheckPhoneCamera: () -> Unit,
    onRowMetadataChange: (RowMetadata) -> Unit,
    editingVideo: Boolean = false,
    phoneModelModifier: Modifier = Modifier,
) {
    val selectedMode = RecordingVideoMode.fromLabel(rowMetadata.recordingMode)
    var manualPhoneModel by remember { mutableStateOf(false) }
    var showAutoPhoneModel by remember { mutableStateOf(false) }
    var showManualPhoneEntry by remember { mutableStateOf(false) }
    var confirmRecordingPhone by remember { mutableStateOf(false) }

    fun autoCheck() {
        manualPhoneModel = false
        showAutoPhoneModel = true
        showManualPhoneEntry = false
        onCheckPhoneCamera()
    }
    if (confirmRecordingPhone) {
        AppConfirmDialog(
            title = stringResource(R.string.setup_recording_phone),
            text = stringResource(R.string.setup_use_auto_check_only_if),
            confirmLabel = stringResource(R.string.setup_check_this_phone),
            onConfirm = { confirmRecordingPhone = false; autoCheck() },
            onDismiss = { confirmRecordingPhone = false },
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(AppSpace.M)) {
        AppCard(title = stringResource(R.string.setup_camera_and_stabilizer)) {
            AppFieldGroup {
                Text(
                    text = if (editingVideo) stringResource(R.string.setup_settings_used_for_this_video) else stringResource(R.string.setup_in_case_using_this_phone),
                    color = AppMuted,
                    style = explainerStyle(),
                )
                if (!editingVideo) Text(
                    text = stringResource(R.string.setup_strongly_recommend_rear_camera_1x),
                    color = WeedWarning,
                    style = AppText.sectionLabel,
                )
            }
            val cameraField: @Composable (Modifier) -> Unit = { fieldModifier ->
                SelectableOptionGroup(
                    title = stringResource(R.string.setup_camera),
                    options = listOf(stringResource(R.string.setup_rear_camera), stringResource(R.string.setup_other_unknown)),
                    selected = rowMetadata.cameraPosition,
                    modifier = fieldModifier,
                    onSelected = { camera ->
                        if (camera != rowMetadata.cameraPosition) onRowMetadataChange(
                            rowMetadata.copy(
                                cameraPosition = camera,
                                lensProfile = camera.toLensProfileLabel(),
                                horizontalFovDegrees = "",
                                verticalFovDegrees = "",
                                fovSource = "Manual input",
                            )
                        )
                    },
                )
            }
            val zoomField: @Composable (Modifier) -> Unit = { fieldModifier ->
                SelectableOptionGroup(
                    title = stringResource(R.string.setup_zoom),
                    options = listOf("0.5x", "1x", "3x", stringResource(R.string.setup_other)),
                    selected = rowMetadata.zoomProfile,
                    modifier = fieldModifier,
                    onSelected = { zoom ->
                        if (zoom != rowMetadata.zoomProfile) onRowMetadataChange(
                            rowMetadata.copy(
                                zoomProfile = zoom,
                                horizontalFovDegrees = "",
                                verticalFovDegrees = "",
                                fovSource = "Manual input",
                            )
                        )
                    },
                )
            }
            AdaptivePair(cameraField, zoomField)
            if (rowMetadata.cameraPosition != "Rear camera" || rowMetadata.zoomProfile != "1x") {
                Text(
                    text = stringResource(R.string.setup_fov_warning_use_manual_field),
                    color = WeedError,
                    style = AppText.sectionLabel,
                )
            }

            SelectableOptionGroup(
                title = stringResource(R.string.setup_stabilizer),
                options = RecordingVideoMode.entries.map { it.label },
                selected = selectedMode.label,
                onSelected = { modeLabel ->
                    val mode = RecordingVideoMode.fromLabel(modeLabel)
                    onRowMetadataChange(rowMetadata.withRecordingMode(mode, cameraStatus))
                },
            )
            AppFieldGroup {
                Text(
                    text = stringResource(R.string.setup_stabilizer_means_the_video_stabilization),
                    color = AppMuted,
                    style = explainerStyle(),
                )
                if (!editingVideo) Text(
                    text = stringResource(R.string.setup_use_high_super_steady_if),
                    color = WeedWarning,
                    style = AppText.sectionLabel,
                )
            }
        }

        AppCard(phoneModelModifier, title = stringResource(R.string.setup_phone_model)) {
            Text(
                text = stringResource(R.string.setup_phone_and_camera_details_help),
                color = AppMuted,
                style = explainerStyle(),
            )
            // Two ways to give the phone model, shown as one pair of choices: the chosen one is tinted and outlined.
            AdaptivePair(first = { fieldModifier ->
                AppChoiceButton(stringResource(R.string.setup_auto_check), selected = showAutoPhoneModel && !manualPhoneModel,
                    onClick = { if (editingVideo) confirmRecordingPhone = true else autoCheck() }, modifier = fieldModifier)
            }, second = { fieldModifier ->
                AppChoiceButton(stringResource(R.string.setup_manual), selected = manualPhoneModel,
                    onClick = {
                        manualPhoneModel = true
                        showAutoPhoneModel = false
                    }, modifier = fieldModifier)
            })
            if (showAutoPhoneModel && !manualPhoneModel) {
                ReadOnlySetupField(
                    label = stringResource(R.string.setup_detected_phone_model),
                    value = (rowMetadata.phoneModel.ifBlank { cameraStatus.phoneModel }).ifBlank { stringResource(R.string.setup_checking) },
                )
                Text(
                    text = if (editingVideo) stringResource(R.string.setup_camera_check_estimates_the_view)
                    else stringResource(R.string.setup_use_auto_check_when_this),
                    color = AppMuted,
                    style = explainerStyle(),
                )
            }
            if (manualPhoneModel) {
                val selectedPreset = CommonPhoneCameraPresets
                    .firstOrNull { it.modelName == rowMetadata.phoneModel }
                SelectableOptionGroup(
                    title = stringResource(R.string.setup_common_phone_model),
                    options = listOf(stringResource(R.string.setup_manual_not_listed)) + CommonPhoneCameraPresets.map { it.dropdownLabel },
                    selected = if (showManualPhoneEntry) {
                        stringResource(R.string.setup_manual_not_listed)
                    } else {
                        selectedPreset?.dropdownLabel ?: rowMetadata.phoneModel.ifBlank { stringResource(R.string.setup_manual_not_listed) }
                    },
                    onSelected = { modelLabel ->
                        if (modelLabel == "Manual / not listed") {
                            showManualPhoneEntry = true
                            onRowMetadataChange(
                                rowMetadata.copy(
                                    phoneModel = "",
                                    horizontalFovDegrees = "",
                                    verticalFovDegrees = "",
                                    fovSource = "Manual input",
                                )
                            )
                        } else {
                            showManualPhoneEntry = false
                            val mode = RecordingVideoMode.fromLabel(rowMetadata.recordingMode)
                            val preset = CommonPhoneCameraPresets.firstOrNull { it.modelName == modelLabel }
                            val primaryCamera = rowMetadata.cameraPosition == "Rear camera" && rowMetadata.zoomProfile == "1x"
                            onRowMetadataChange(
                                rowMetadata.copy(
                                    phoneModel = preset?.modelName ?: modelLabel,
                                    horizontalFovDegrees = preset?.takeIf { primaryCamera }
                                        ?.effectiveHorizontalFovDeg(mode)
                                        ?.let(::formatFovDegrees).orEmpty(),
                                    verticalFovDegrees = preset?.takeIf { primaryCamera }
                                        ?.effectiveVerticalFovDeg(mode)
                                        ?.let(::formatFovDegrees).orEmpty(),
                                    fovSource = preset?.takeIf { primaryCamera }?.sourceLabel ?: "Manual input",
                                )
                            )
                        }
                    },
                )
                Text(
                    text = PhonePresetFovNote,
                    color = AppMuted,
                    style = explainerStyle(),
                )
                if (selectedPreset != null && !showManualPhoneEntry) {
                    Text(
                        text = if (rowMetadata.hasFieldOfView) {
                            "FOV: ${rowMetadata.horizontalFovDegrees}° horizontal · Source: ${rowMetadata.fovSource.toFovSourceLabel()}"
                        } else stringResource(R.string.capture_field_of_view_not_set),
                        color = AppMuted,
                        style = AppText.sectionLabel,
                    )
                }
                if (showManualPhoneEntry || rowMetadata.cameraPosition == "Other / unknown" ||
                    rowMetadata.zoomProfile != "1x" || rowMetadata.fovSource == "Manual input") {
                    if (showManualPhoneEntry) {
                        SetupField(
                            label = stringResource(R.string.setup_manual_model_if_not_listed),
                            value = rowMetadata.phoneModel,
                            onValueChange = {
                                onRowMetadataChange(rowMetadata.copy(phoneModel = it, fovSource = "Manual input"))
                            },
                        )
                    }
                    FieldOfViewSetupFields(rowMetadata, onRowMetadataChange)
                }
            }

            Text(
                text = "View used for area/volume: ${rowMetadata.fieldOfViewLabel}",
                color = AppMuted,
                style = AppText.sectionLabel,
            )
            if (editingVideo && !manualPhoneModel && !showAutoPhoneModel) {
                Text(stringResource(R.string.setup_recorded_with_this_phone_use),
                    color = AppMuted, style = explainerStyle())
            }
            if (showAutoPhoneModel && (!rowMetadata.hasFieldOfView || rowMetadata.fovSource == "Auto check unavailable")) {
                Text(stringResource(R.string.setup_camera_check_could_not_fill),
                    color = WeedError, style = AppText.label)
            }
        }
    }
}

private fun String.toLensProfileLabel(): String = when (this) {
    "Ultra-wide rear" -> "Rear ultra-wide"
    "Rear camera" -> "Rear wide 1x"
    "Other / unknown" -> "Unknown camera"
    "Other/unknown" -> "Unknown camera"
    else -> this
}

@Composable
private fun ReadOnlySetupField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        modifier = modifier.fillMaxWidth(),
        value = value,
        onValueChange = {},
        label = { Text(label) },
        singleLine = false,
        maxLines = 3,
        readOnly = true,
        colors = appFieldColors(),
    )
}
