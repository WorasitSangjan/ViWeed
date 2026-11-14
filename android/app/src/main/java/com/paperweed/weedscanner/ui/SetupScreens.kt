package com.paperweed.weedscanner.ui

import com.paperweed.weedscanner.ui.theme.WeedSelectedContainer
import com.paperweed.weedscanner.ui.theme.WeedOutline
import com.paperweed.weedscanner.ui.theme.WeedOutlineVariant
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import com.paperweed.weedscanner.UnderVineZone
import com.paperweed.weedscanner.underVineZoneOrNull
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import com.paperweed.weedscanner.rearCameraDownwardTiltDegrees
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.clip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.paperweed.weedscanner.CameraStatus
import com.paperweed.weedscanner.CommonPhoneCameraPresets
import com.paperweed.weedscanner.R
import com.paperweed.weedscanner.PhonePresetFovNote
import com.paperweed.weedscanner.RowMetadata
import com.paperweed.weedscanner.ui.theme.WeedBackground
import com.paperweed.weedscanner.ui.theme.WeedError
import com.paperweed.weedscanner.ui.theme.WeedMutedText
import com.paperweed.weedscanner.ui.theme.WeedPrimary
import com.paperweed.weedscanner.ui.theme.WeedSecondary
import com.paperweed.weedscanner.ui.theme.WeedSurface
import com.paperweed.weedscanner.ui.theme.WeedText
import com.paperweed.weedscanner.RecordingVideoMode
import com.paperweed.weedscanner.withRecordingMode
import com.paperweed.weedscanner.formatFovDegrees
import com.paperweed.weedscanner.effectiveHorizontalFovDeg
import com.paperweed.weedscanner.effectiveVerticalFovDeg
import com.paperweed.weedscanner.toFovSourceLabel

internal data class GuideSlide(
    val imageRes: Int,
    val title: String,
    val detail: String,
    val description: String,
)

@Composable
internal fun SetupScreen(
    onOpenMountingSetup: () -> Unit,
) {
    AppScreen {
        AppScreenTitle("Phone setup", overline = "ViWeed")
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
    continueLabel: String = "Next: Camera settings",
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
        AppScreenTitle(if (videoName == null) "Mounting setup" else "Edit video setup",
            overline = if (videoName == null) "Step 1 of 2" else null)
        if (videoName != null) {
            Text("Video: $videoName", color = WeedMutedText, style = AppText.label)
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
        SetupFlowStep(1, "Mounting setup", "Location, camera height, tilt, and ATV mounting guide.",
            R.drawable.ic_mount_setup, R.drawable.fov_wide_row, "Wide under-vine camera field of view example")
        SetupFlowStep(2, "Camera settings", "Camera, zoom, stabilizer, phone model, and field of view.",
            R.drawable.ic_camera_settings, R.drawable.phone_field_view_pipe_row, "Phone camera field of view example")
        AppPrimaryButton("Start setup", onOpenMountingSetup)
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
            Text("Step $step", color = WeedMutedText, style = AppText.body, fontWeight = FontWeight.SemiBold)
            Icon(painterResource(iconRes), contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size(24.dp))
            Text(title, color = WeedText, style = AppText.itemTitle)
        }
        Text(detail, color = WeedMutedText, style = AppText.body)
        Image(
            painter = painterResource(imageRes),
            contentDescription = imageDescription,
            modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(8.dp)),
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
        AppScreenTitle("Camera settings", overline = "Step 2 of 2")
        CameraSpecCheckBlock(
            cameraStatus = cameraStatus,
            rowMetadata = rowMetadata,
            onCheckPhoneCamera = onCheckPhoneCamera,
            onRowMetadataChange = onRowMetadataChange,
        )
        AppPrimaryButton("Save settings & go to capture", onGoToCapture)
    }
}

@Composable
internal fun MethodTitleRow(
    title: String,
    iconRes: Int,
    style: TextStyle = AppText.itemTitle,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier.size(24.dp),
        )
        Text(
            text = title,
            style = style,
            fontWeight = FontWeight.Bold,
            color = WeedText,
        )
    }
}

@Composable
internal fun MountingSetupBlock(
    rowMetadata: RowMetadata,
    onRowMetadataChange: (RowMetadata) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AppSpace.M)) {
        AppCard(title = "Mount the phone") {
            ExplainerText("Mount the phone in a fixed ATV position.")
            SetupGuideCarousel()
        }
        AppCard(title = "Recording details") {
            RecordingIdentityFields(rowMetadata, onRowMetadataChange)
            AppFieldGroup {
            AdaptivePair(first = { fieldModifier ->
                LengthSetupField(
                    label = "Height",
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
            ExplainerText("Mount the phone, then enter the Phone tilt now number.")
            }
            AppFieldGroup {
            LengthSetupField(
                label = "Row length scanned",
                meters = rowMetadata.rowLengthMeters,
                onMetersChange = { onRowMetadataChange(rowMetadata.copy(rowLengthMeters = it)) },
                modifier = Modifier.fillMaxWidth(),
            )
            ExplainerText("Enter the distance covered in this video. For imports, use the original recording distance.")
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
            label = "Location / label (optional)",
            value = rowMetadata.locationLabel,
            onValueChange = { onRowMetadataChange(rowMetadata.copy(locationLabel = it)) },
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = if (showBlockAndRow) "Hide Block / Row (optional)" else "Add Block / Row (optional)",
            modifier = Modifier.clickable(role = Role.Button) { showBlockAndRow = !showBlockAndRow }
                .padding(top = AppSpace.Xs, bottom = AppSpace.Xs),
            color = AppLink,
            style = AppText.button,
        )
    }
    if (showBlockAndRow) {
        AdaptivePair(first = { fieldModifier ->
            SetupField(
                label = "Block",
                value = rowMetadata.block,
                onValueChange = { onRowMetadataChange(rowMetadata.copy(block = it)) },
                modifier = fieldModifier,
            )
        }, second = { fieldModifier ->
            SetupField(
                label = "Row",
                value = rowMetadata.row,
                onValueChange = { onRowMetadataChange(rowMetadata.copy(row = it)) },
                modifier = fieldModifier,
            )
        })
    }
}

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
        AlertDialog(
            onDismissRequest = { confirmRecordingPhone = false },
            containerColor = WeedSurface,
            title = { Text("Recording phone") },
            text = { Text("Use Auto check only if this phone recorded the video. Otherwise choose Manual and select the recording phone.") },
            confirmButton = {
                TextButton(onClick = { confirmRecordingPhone = false; autoCheck() }) { Text("Check this phone") }
            },
            dismissButton = {
                TextButton(onClick = { confirmRecordingPhone = false }) { Text("Cancel") }
            },
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(AppSpace.M)) {
        AppCard(title = "Camera and stabilizer") {
            AppFieldGroup {
                Text(
                    text = if (editingVideo) "Settings used for this video:" else "In case using this phone to record the row:",
                    color = WeedMutedText,
                    style = explainerStyle(),
                )
                if (!editingVideo) Text(
                    text = "Strongly recommend rear camera, 1x zoom, and High/Super Steady stabilization.",
                    color = WeedError,
                    style = AppText.label,
                    fontWeight = FontWeight.Bold,
                )
            }
            val cameraField: @Composable (Modifier) -> Unit = { fieldModifier ->
                SelectableOptionGroup(
                    title = "Camera",
                    options = listOf("Rear camera", "Other / unknown"),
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
                    title = "Zoom",
                    options = listOf("0.5x", "1x", "3x", "Other"),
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
                    text = "FOV warning: use manual field of view for this camera/zoom before trusting area or volume.",
                    color = WeedError,
                    style = AppText.label,
                    fontWeight = FontWeight.Bold,
                )
            }

            SelectableOptionGroup(
                title = "Stabilizer",
                options = RecordingVideoMode.entries.map { it.label },
                selected = selectedMode.label,
                onSelected = { modeLabel ->
                    val mode = RecordingVideoMode.fromLabel(modeLabel)
                    onRowMetadataChange(rowMetadata.withRecordingMode(mode, cameraStatus))
                },
            )
            AppFieldGroup {
                Text(
                    text = "Stabilizer means the video stabilization mode used while recording.",
                    color = WeedMutedText,
                    style = explainerStyle(),
                )
                if (!editingVideo) Text(
                    text = "Use High/Super Steady if your phone has it.",
                    color = WeedError,
                    style = AppText.label,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        AppCard(phoneModelModifier, title = "Phone model") {
            Text(
                text = "Phone and camera details help estimate the field of view (how much the camera sees) for weed-area calculations.",
                color = WeedMutedText,
                style = explainerStyle(),
            )
            AdaptivePair(first = { fieldModifier ->
                Button(
                    onClick = {
                        if (editingVideo) confirmRecordingPhone = true else autoCheck()
                    },
                    modifier = fieldModifier,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WeedPrimary,
                        contentColor = WeedSurface,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                ) {
                    Text("Auto check", fontWeight = FontWeight.Bold)
                }
            }, second = { fieldModifier ->
                Button(
                    onClick = {
                        manualPhoneModel = true
                        showAutoPhoneModel = false
                    },
                    modifier = fieldModifier,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (manualPhoneModel) WeedSelectedContainer else WeedBackground,
                        contentColor = WeedText,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                ) {
                    Text("Manual", fontWeight = FontWeight.Bold)
                }
            })
            if (showAutoPhoneModel && !manualPhoneModel) {
                ReadOnlySetupField(
                    label = "Detected phone model",
                    value = (rowMetadata.phoneModel.ifBlank { cameraStatus.phoneModel }).ifBlank { "Checking..." },
                )
                Text(
                    text = if (editingVideo) "Camera check estimates the view; the recording's crop can differ."
                        else "Use Auto check when this phone will record the video.",
                    color = WeedMutedText,
                    style = explainerStyle(),
                )
            }
            if (manualPhoneModel) {
                val selectedPreset = CommonPhoneCameraPresets
                    .firstOrNull { it.modelName == rowMetadata.phoneModel }
                SelectableOptionGroup(
                    title = "Common phone model",
                    options = listOf("Manual / not listed") + CommonPhoneCameraPresets.map { it.dropdownLabel },
                    selected = if (showManualPhoneEntry) {
                        "Manual / not listed"
                    } else {
                        selectedPreset?.dropdownLabel ?: rowMetadata.phoneModel.ifBlank { "Manual / not listed" }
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
                    color = WeedMutedText,
                    style = explainerStyle(),
                )
                if (selectedPreset != null && !showManualPhoneEntry) {
                    Text(
                        text = if (rowMetadata.hasFieldOfView) {
                            "FOV: ${rowMetadata.horizontalFovDegrees}° horizontal · Source: ${rowMetadata.fovSource.toFovSourceLabel()}"
                        } else "Field of view: Not set",
                        color = WeedMutedText,
                        style = explainerStyle(),
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (showManualPhoneEntry || rowMetadata.cameraPosition == "Other / unknown" ||
                    rowMetadata.zoomProfile != "1x" || rowMetadata.fovSource == "Manual input") {
                    if (showManualPhoneEntry) {
                        SetupField(
                            label = "Manual model if not listed",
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
                color = WeedMutedText,
                style = explainerStyle(),
                fontWeight = FontWeight.Bold,
            )
            if (editingVideo && !manualPhoneModel && !showAutoPhoneModel) {
                Text("Recorded with this phone? Use Auto check. Another phone? Choose Manual.",
                    color = WeedMutedText, style = explainerStyle())
            }
            if (showAutoPhoneModel && (!rowMetadata.hasFieldOfView || rowMetadata.fovSource == "Auto check unavailable")) {
                Text("Camera check could not fill this field of view. Choose Manual to select a phone or enter the values.",
                    color = WeedError, style = AppText.label)
            }
        }
    }
}

@Composable
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
internal fun SelectableOptionGroup(
    title: String,
    options: List<String>,
    selected: String,
    modifier: Modifier = Modifier,
    accentColor: Color = WeedPrimary,
    selectedContainerColor: Color = WeedSelectedContainer,
    onSelected: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = selected,
            onValueChange = {},
            label = { Text(title) },
            singleLine = false,
            maxLines = 3,
            readOnly = true,
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded)
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = WeedText,
                unfocusedTextColor = WeedText,
                focusedLabelColor = accentColor,
                unfocusedLabelColor = WeedMutedText,
                focusedBorderColor = if (accentColor == WeedPrimary) WeedSecondary else accentColor,
                unfocusedBorderColor = WeedOutline,
                cursorColor = accentColor,
                focusedContainerColor = WeedSurface,
                unfocusedContainerColor = WeedSurface,
            ),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .semantics { contentDescription = "Choose $title" }
                .clickable { expanded = true },
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.fillMaxWidth(),
            containerColor = WeedSurface,
            tonalElevation = 0.dp,
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option,
                            fontWeight = if (selected == option) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected == option) accentColor else WeedText,
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelected(option)
                    },
                    modifier = Modifier
                        .background(if (selected == option) selectedContainerColor else WeedSurface)
                        .semantics { this.selected = selected == option },
                )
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
internal fun SetupGuideCarousel() {
    val slides = listOf(
        GuideSlide(
            imageRes = R.drawable.atv_phone_mount,
            title = "ATV mount",
            detail = "Phone fixed on the rear frame, pointing down toward the under-vine row.",
            description = "Phone mounted on rear ATV frame",
        ),
        GuideSlide(
            imageRes = R.drawable.atv_height_tilt,
            title = "Height and tilt",
            detail = "Height is lens-to-ground distance. Tilt is the downward camera angle.",
            description = "Camera height and tilt reference",
        ),
        GuideSlide(
            imageRes = R.drawable.camera_tilt_guide,
            title = "Camera tilt",
            detail = "The downward camera angle from level. The phone measures it.",
            description = "Camera tilt sketch: level reference and downward viewing direction",
        ),
    )
    val pagerState = rememberPagerState(pageCount = { slides.size })
    var showSketch by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        HorizontalPager(state = pagerState) { page ->
            val slide = slides[page]
            Card(
                shape = RoundedCornerShape(0.dp),
                colors = CardDefaults.cardColors(containerColor = WeedBackground),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                    Image(
                        painter = painterResource(slide.imageRes),
                        contentDescription = slide.description,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                            .then(if (slide.imageRes == R.drawable.camera_tilt_guide) {
                                Modifier.clickable(onClickLabel = "Open tilt sketch") { showSketch = true }
                            } else Modifier),
                        contentScale = if (slide.imageRes == R.drawable.camera_tilt_guide) ContentScale.Fit
                            else ContentScale.FillBounds,
                    )
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = slide.title,
                            color = WeedText,
                            style = AppText.cardTitle,
                        )
                        Text(
                            text = slide.detail,
                            color = WeedMutedText,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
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
    if (showSketch) TiltSketchViewer(onDismiss = { showSketch = false })
}

@Composable
private fun TiltSketchViewer(onDismiss: () -> Unit) {
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    val transform = rememberTransformableState { zoomChange, panChange, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 5f)
        val maxX = viewport.width * (scale - 1f) / 2f
        val maxY = viewport.height * (scale - 1f) / 2f
        val proposed = offset + panChange
        offset = Offset(proposed.x.coerceIn(-maxX, maxX), proposed.y.coerceIn(-maxY, maxY))
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(WeedSurface).statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDismiss) { Text("Back", color = WeedPrimary) }
                Text("Camera tilt", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                TextButton(onClick = { scale = 1f; offset = Offset.Zero }) { Text("Reset zoom", color = WeedPrimary) }
            }
            Box(Modifier.weight(1f).fillMaxWidth().clipToBounds().onSizeChanged { viewport = it }.transformable(transform)) {
                Image(
                    painterResource(R.drawable.camera_tilt_guide),
                    contentDescription = "Camera tilt sketch: pinch to zoom",
                    modifier = Modifier.fillMaxSize().graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    },
                    contentScale = ContentScale.Fit,
                )
            }
        }
    }
}

@Composable
internal fun SetupField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    isError: Boolean = false,
    accentColor: Color = WeedPrimary,
) {
    OutlinedTextField(
        modifier = modifier,
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        isError = isError,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = WeedText,
            unfocusedTextColor = WeedText,
            focusedLabelColor = accentColor,
            unfocusedLabelColor = WeedMutedText,
            focusedBorderColor = if (accentColor == WeedPrimary) WeedSecondary else accentColor,
            unfocusedBorderColor = WeedOutline,
            cursorColor = accentColor,
            focusedContainerColor = WeedSurface,
            unfocusedContainerColor = WeedSurface,
        ),
    )
}

@Composable
internal fun FieldOfViewSetupFields(
    metadata: RowMetadata,
    onMetadataChange: (RowMetadata) -> Unit,
) {
    fun invalid(value: String): Boolean = value.isNotBlank() &&
        (value.toDoubleOrNull()?.let { it.isFinite() && it in 1.0..170.0 } != true)
    val horizontalInvalid = invalid(metadata.horizontalFovDegrees)
    val verticalInvalid = invalid(metadata.verticalFovDegrees)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Camera field of view", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
            "Use the recording video's field of view, including its zoom and stabilization crop.",
            color = WeedMutedText,
            style = MaterialTheme.typography.bodySmall,
        )
        AdaptivePair(first = { fieldModifier ->
            SetupField("Horizontal (deg)", metadata.horizontalFovDegrees,
                { onMetadataChange(metadata.copy(horizontalFovDegrees = it, fovSource = "Manual input")) },
                fieldModifier, KeyboardType.Decimal, horizontalInvalid)
        }, second = { fieldModifier ->
            SetupField("Vertical (deg)", metadata.verticalFovDegrees,
                { onMetadataChange(metadata.copy(verticalFovDegrees = it, fovSource = "Manual input")) },
                fieldModifier, KeyboardType.Decimal, verticalInvalid)
        })
        if (horizontalInvalid || verticalInvalid) {
            Text("Enter each angle from 1 to 170 degrees.", color = WeedError, style = MaterialTheme.typography.bodySmall)
        }
    }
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
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = WeedText,
            unfocusedTextColor = WeedText,
            focusedLabelColor = WeedPrimary,
            unfocusedLabelColor = WeedMutedText,
            focusedBorderColor = WeedSecondary,
            unfocusedBorderColor = WeedOutline,
            cursorColor = WeedPrimary,
            focusedContainerColor = WeedSurface,
            unfocusedContainerColor = WeedSurface,
        ),
    )
}


/** Live rear-camera tilt from the phone's own sensor, lightly smoothed. Null value = still reading. */
@Composable
private fun rememberLivePhoneTilt(): Pair<Boolean, Double?> {
    val context = LocalContext.current
    var tilt by remember { mutableStateOf<Double?>(null) }
    var available by remember { mutableStateOf(true) }
    DisposableEffect(context) {
        val manager = context.getSystemService(android.content.Context.SENSOR_SERVICE) as? android.hardware.SensorManager
        val sensor = manager?.getDefaultSensor(android.hardware.Sensor.TYPE_GRAVITY)
            ?: manager?.getDefaultSensor(android.hardware.Sensor.TYPE_ACCELEROMETER)
        val listener = object : android.hardware.SensorEventListener {
            private var smoothed: Double? = null
            override fun onSensorChanged(event: android.hardware.SensorEvent) {
                val reading = rearCameraDownwardTiltDegrees(event.values[0], event.values[1], event.values[2]) ?: return
                val next = smoothed?.let { it + (reading - it) * 0.1 } ?: reading
                smoothed = next
                tilt = next
            }
            override fun onAccuracyChanged(sensor: android.hardware.Sensor?, accuracy: Int) = Unit
        }
        available = sensor != null &&
            manager?.registerListener(listener, sensor, android.hardware.SensorManager.SENSOR_DELAY_UI) == true
        onDispose { manager?.unregisterListener(listener) }
    }
    return available to tilt
}

/** Camera tilt in degrees, typed by the user (0 = level, 90 = straight down). */
@Composable
internal fun CameraTiltField(
    cameraTilt: String,
    onCameraTiltChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val value = cameraTilt.trim().toDoubleOrNull()
    val invalid = cameraTilt.isNotBlank() && (value == null || !value.isFinite() || value !in 0.0..90.0)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SetupField(
            label = "Camera tilt (deg)",
            value = cameraTilt,
            onValueChange = onCameraTiltChange,
            modifier = Modifier.fillMaxWidth(),
            keyboardType = KeyboardType.Decimal,
            isError = invalid,
        )
        Text(
            if (invalid) "Enter 0 to 90\u00b0." else "0\u00b0 level, 90\u00b0 straight down.",
            color = if (invalid) WeedError else WeedMutedText,
            style = AppText.label,
        )
    }
}

/** Live phone tilt that moves with the phone, for the user to read and enter. */
@Composable
internal fun LivePhoneTiltLine() {
    val (sensorAvailable, liveTilt) = rememberLivePhoneTilt()
    val text = when {
        !sensorAvailable -> "Phone tilt now: no tilt sensor on this phone."
        liveTilt == null || !liveTilt.isFinite() -> "Phone tilt now: reading\u2026"
        liveTilt < 0.0 -> "Phone tilt now: camera points up. Point it down at the row."
        else -> "Phone tilt now: ${kotlin.math.round(liveTilt).toInt()}\u00b0"
    }
    Text(text, color = WeedText, style = AppText.body, fontWeight = FontWeight.Bold)
}
