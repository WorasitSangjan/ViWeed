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

// Camera tilt input and the live phone-tilt reading. (split from SetupScreens.kt on 2026-11-17)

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
                // Only what is shown (whole degrees; any negative = "points up"), so the screen redraws when the
                // number changes, not on every sensor event (about 60 a second).
                tilt = if (next < 0.0) -1.0 else kotlin.math.round(next)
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
    Column(modifier, verticalArrangement = Arrangement.spacedBy(AppSpace.Xs)) {
        SetupField(
            label = stringResource(R.string.setup_camera_tilt_deg),
            value = cameraTilt,
            onValueChange = onCameraTiltChange,
            modifier = Modifier.fillMaxWidth(),
            keyboardType = KeyboardType.Decimal,
            isError = invalid,
        )
        Text(
            if (invalid) stringResource(R.string.setup_enter_0_to_90) else stringResource(R.string.setup_tilt_range_meaning),
            color = if (invalid) WeedError else AppMuted,
            style = AppText.label,
        )
    }
}

/** Live phone tilt that moves with the phone, for the user to read and enter. */
@Composable
internal fun LivePhoneTiltLine() {
    val (sensorAvailable, liveTilt) = rememberLivePhoneTilt()
    val text = when {
        !sensorAvailable -> stringResource(R.string.setup_phone_tilt_now_no_tilt)
        liveTilt == null || !liveTilt.isFinite() -> stringResource(R.string.setup_phone_tilt_now_reading)
        liveTilt < 0.0 -> stringResource(R.string.setup_phone_tilt_now_camera_points)
        else -> "Phone tilt now: ${kotlin.math.round(liveTilt).toInt()}\u00b0"
    }
    Text(text, color = WeedText, style = AppText.bodyStrong)
}
