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

// Shared setup inputs: title row, option group, text field and field-of-view fields. (split from SetupScreens.kt on 2026-11-17)

@Composable
internal fun MethodTitleRow(
    title: String,
    iconRes: Int,
    style: TextStyle = AppText.itemTitle,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(AppSpace.S),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier.size(AppSpace.Icon),
        )
        Text(
            text = title,
            style = style,
            color = WeedText,
        )
    }
}

@Composable
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
internal fun SelectableOptionGroup(
    title: String,
    options: List<String>,
    selected: String,
    modifier: Modifier = Modifier,
    accentColor: Color = AppLink,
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
            colors = appFieldColors(accentColor),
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
                            style = if (selected == option) AppText.bodyStrong else AppText.body,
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

@Composable
internal fun SetupField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    isError: Boolean = false,
    accentColor: Color = AppLink,
) {
    OutlinedTextField(
        modifier = modifier,
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        isError = isError,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = appFieldColors(accentColor),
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
    Column(verticalArrangement = Arrangement.spacedBy(AppSpace.S)) {
        Text(stringResource(R.string.setup_camera_field_of_view), color = WeedText, style = AppText.cardTitle)
        Text(
            stringResource(R.string.setup_use_the_recording_video_s),
            color = AppMuted,
            style = AppText.label,
        )
        AdaptivePair(first = { fieldModifier ->
            SetupField(stringResource(R.string.setup_horizontal_deg), metadata.horizontalFovDegrees,
                { onMetadataChange(metadata.copy(horizontalFovDegrees = it, fovSource = "Manual input")) },
                fieldModifier, KeyboardType.Decimal, horizontalInvalid)
        }, second = { fieldModifier ->
            SetupField(stringResource(R.string.setup_vertical_deg), metadata.verticalFovDegrees,
                { onMetadataChange(metadata.copy(verticalFovDegrees = it, fovSource = "Manual input")) },
                fieldModifier, KeyboardType.Decimal, verticalInvalid)
        })
        if (horizontalInvalid || verticalInvalid) {
            Text(stringResource(R.string.setup_enter_each_angle_from_1), color = WeedError, style = AppText.label)
        }
    }
}
