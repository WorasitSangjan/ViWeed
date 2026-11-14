package com.paperweed.weedscanner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.paperweed.weedscanner.MeasurementUnits
import com.paperweed.weedscanner.ui.theme.WeedPrimary
import com.paperweed.weedscanner.ui.theme.WeedSurface
import com.paperweed.weedscanner.ui.theme.WeedText

val LocalMeasurementUnits = staticCompositionLocalOf { MeasurementUnits.Metric }
val LocalChangeMeasurementUnits = staticCompositionLocalOf<(MeasurementUnits) -> Unit> { {} }

@Composable
internal fun MeasurementUnitSelector() {
    val current = LocalMeasurementUnits.current
    val change = LocalChangeMeasurementUnits.current
    BoxWithConstraints(Modifier.fillMaxWidth()) {
    val controlWidth = (maxWidth * 0.5f).coerceIn(156.dp, 180.dp)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text("Measurement units", Modifier.weight(1f), style = AppText.body, fontWeight = FontWeight.SemiBold,
            color = WeedText)
        SingleChoiceSegmentedButtonRow(Modifier.width(controlWidth)) {
            MeasurementUnits.entries.forEachIndexed { index, units ->
                SegmentedButton(
                    selected = current == units,
                    onClick = { change(units) },
                    shape = SegmentedButtonDefaults.itemShape(index, MeasurementUnits.entries.size, RoundedCornerShape(8.dp)),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = WeedPrimary,
                        activeContentColor = WeedSurface,
                        activeBorderColor = WeedPrimary,
                        inactiveContainerColor = WeedSurface,
                        inactiveContentColor = WeedText,
                        inactiveBorderColor = WeedPrimary,
                    ),
                    icon = {},
                ) { Text(units.label, style = MaterialTheme.typography.labelLarge) }
            }
        }
    }
    }
}

@Composable
internal fun LengthSetupField(
    label: String,
    meters: String,
    onMetersChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val units = LocalMeasurementUnits.current
    var input by remember(units) { mutableStateOf(units.lengthInput(meters)) }
    var lastEmitted by remember(units) { mutableStateOf(meters) }
    LaunchedEffect(meters, units) {
        if (meters != lastEmitted) {
            input = units.lengthInput(meters)
            lastEmitted = meters
        }
    }
    SetupField(
        label = "$label (${units.lengthSymbol})",
        value = input,
        keyboardType = KeyboardType.Decimal,
        onValueChange = {
            input = it
            lastEmitted = units.lengthToMeters(it)
            onMetersChange(lastEmitted)
        },
        modifier = modifier,
    )
}
