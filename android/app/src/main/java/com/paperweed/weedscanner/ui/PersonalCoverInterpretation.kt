package com.paperweed.weedscanner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.paperweed.weedscanner.AnalysisResult
import com.paperweed.weedscanner.R
import com.paperweed.weedscanner.guidance.*
import com.paperweed.weedscanner.guidance.CoverTargetState
import com.paperweed.weedscanner.guidance.ResultText
import com.paperweed.weedscanner.guidance.ResultWording.text
import com.paperweed.weedscanner.guidance.assessCoverTarget
import com.paperweed.weedscanner.guidance.formatCoverTargetNumber
import com.paperweed.weedscanner.guidance.formatTimesLimit
import com.paperweed.weedscanner.guidance.isValidCoverTarget
import com.paperweed.weedscanner.ui.theme.WeedError
import com.paperweed.weedscanner.ui.theme.WeedPrimary
import com.paperweed.weedscanner.ui.theme.WeedSelectedContainer
import com.paperweed.weedscanner.ui.theme.WeedSurface
import com.paperweed.weedscanner.ui.theme.WeedSurfaceVariant
import com.paperweed.weedscanner.ui.theme.WeedText
import com.paperweed.weedscanner.ui.theme.WeedWarning
import com.paperweed.weedscanner.ui.theme.WeedWarningContainer

@Composable
internal fun PersonalCoverInterpretation(result: AnalysisResult, targetPercent: Double?,
    onSaveTarget: ((Double?) -> Boolean)?) {
    val assessment = remember(result, targetPercent) { result.assessCoverTarget(targetPercent) }
    val units = LocalMeasurementUnits.current
    var editing by remember(result, targetPercent) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().testTag("preliminary-takeaway"), verticalArrangement = Arrangement.spacedBy(AppSpace.S)) {
        if (assessment.state == CoverTargetState.NotSet) {
            Column(Modifier.testTag("cover-target-invitation"), verticalArrangement = Arrangement.spacedBy(AppSpace.Xs)) {
                if (onSaveTarget != null) CoverTargetAction(ResultText.SetCoverTarget) { editing = true }
                ExplainerText(text(ResultText.CoverTargetUnset), Modifier.testTag("cover-target-invitation-text"))
            }
        } else {
            if (onSaveTarget != null) CoverTargetAction(ResultText.EditCoverTarget) { editing = true }
            ExplainerText(text(ResultText.CoverTargetScope), Modifier.testTag("cover-target-scope"))
            if (assessment.state == CoverTargetState.Unavailable) {
                Text(text(ResultText.CoverTargetUnavailable), color = WeedText, style = AppText.bodyStrong)
                ExplainerText(text(ResultText.CoverTargetNeedsMeasurements))
            } else {
                val title = when (assessment.state) {
                    CoverTargetState.Above -> ResultText.CoverTargetAbove
                    CoverTargetState.Below -> ResultText.CoverTargetBelow
                    else -> ResultText.CoverTargetAt
                }
                val (statusContainer, statusInk) = when (assessment.state) {
                    CoverTargetState.Above -> WeedWarningContainer to WeedWarning
                    CoverTargetState.Below -> WeedSelectedContainer to WeedPrimary
                    else -> WeedSurfaceVariant to WeedText
                }
                // The ratio sits in the status chip, so every row keeps a short label and a short value.
                val relative = assessment.differenceRelativeToTargetPercent
                val target = formatCoverTargetNumber(assessment.targetPercent!!)
                val ratio = when {
                    relative == null || assessment.state == CoverTargetState.At -> null
                    assessment.state == CoverTargetState.Above -> text(ResultText.CoverTargetTimes,
                        "times" to formatTimesLimit(1.0 + relative / 100.0))
                    else -> text(ResultText.CoverTargetLower, "relative" to formatCoverTargetNumber(relative))
                }
                Surface(color = statusContainer, shape = RoundedCornerShape(AppSpace.InnerRadius)) {
                    Text(if (ratio == null) text(title) else text(ResultText.CoverTargetStatusRatio, "status" to text(title), "ratio" to ratio),
                        modifier = Modifier.testTag("cover-target-status")
                            .padding(horizontal = AppSpace.S, vertical = AppSpace.Xs), color = statusInk,
                        style = AppText.sectionLabel)
                }
                Column(Modifier.fillMaxWidth().testTag("cover-target-comparison"), verticalArrangement = Arrangement.spacedBy(AppSpace.Xxs)) {
                    ResultValueRow(text(ResultText.CoverTargetLimitLabel), text(ResultText.CoverTargetPercent, "target" to target))
                    if (assessment.state != CoverTargetState.At) ResultValueRow(text(if (assessment.state == CoverTargetState.Above) ResultText.CoverTargetOverLabel
                    else ResultText.CoverTargetUnderLabel), units.area(kotlin.math.abs(assessment.differenceAreaM2!!)))
                    ExplainerText(text(ResultText.CoverTargetAreaNote, "target" to target,
                        "area" to units.area(assessment.targetAreaM2)), Modifier.testTag("cover-target-area-note"))
                }
            }
        }
    }
    if (editing && onSaveTarget != null) CoverTargetDialog(targetPercent, onSaveTarget, { editing = false })
}

@Composable
private fun CoverTargetAction(label: ResultText, onClick: () -> Unit) {
    AppPillButton(text(label), onClick, Modifier.testTag("edit-cover-target"))
}

@Composable
private fun CoverTargetDialog(current: Double?, onSave: (Double?) -> Boolean, onDismiss: () -> Unit) {
    var input by remember(current) { mutableStateOf(current?.toString().orEmpty()) }
    var failed by remember { mutableStateOf(false) }
    val parsed = input.trim().toDoubleOrNull()?.takeIf { it.isValidCoverTarget() }
    fun save(value: Double?) {
        failed = !onSave(value)
        if (!failed) onDismiss()
    }
    AlertDialog(onDismissRequest = onDismiss, modifier = Modifier.testTag("cover-target-dialog"),
        containerColor = WeedSurface,
        title = { Text(text(ResultText.PersonalCoverTarget), color = WeedText, style = AppText.cardTitle) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(AppSpace.M)) {
                Text(text(ResultText.WeedAreaLimitInputLabel), color = WeedText, style = AppText.body)
                OutlinedTextField(input, { input = it; failed = false },
                    modifier = Modifier.fillMaxWidth().testTag("cover-target-input"),
                    label = { Text(text(ResultText.WeedAreaLimitFieldLabel)) }, singleLine = true,
                    supportingText = { Text(text(ResultText.WeedAreaLimitRange)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = input.isNotBlank() && parsed == null, colors = appFieldColors())
                if (input.isNotBlank() && parsed == null) Text(stringResource(R.string.personal_cover_interpretation_enter_a_number_from_0), color = WeedError, style = AppText.label)
                ExplainerText(text(ResultText.CoverTargetScope))
                if (current != null) TextButton(onClick = { save(null) }, modifier = Modifier.testTag("remove-cover-target")) {
                    Text(text(ResultText.RemoveWeedAreaLimit), color = AppLink, style = AppText.button)
                }
                if (failed) Text(text(ResultText.WeedAreaLimitSaveFailed), color = WeedError, style = AppText.label)
            }
        },
        confirmButton = {
            // The same text-button pair as every other dialog; Save is simply disabled until the number is valid.
            TextButton(onClick = { parsed?.let(::save) }, enabled = parsed != null,
                modifier = Modifier.testTag("save-cover-target")) {
                Text(text(ResultText.SaveWeedAreaLimit), color = if (parsed != null) AppLink else AppMuted, style = AppText.button)
            }
        }, dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.personal_cover_interpretation_cancel), color = AppLink, style = AppText.button) } })
}
