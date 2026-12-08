package com.paperweed.weedscanner.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.paperweed.weedscanner.AnalysisResult
import com.paperweed.weedscanner.AnalysisState
import com.paperweed.weedscanner.R
import com.paperweed.weedscanner.SavedAnalysisRecord
import com.paperweed.weedscanner.SavedRowVideo
import com.paperweed.weedscanner.formatSavedTime
import com.paperweed.weedscanner.guidance.*
import com.paperweed.weedscanner.guidance.GrowerContext
import com.paperweed.weedscanner.guidance.ResultText
import com.paperweed.weedscanner.guidance.ResultWording
import com.paperweed.weedscanner.guidance.areaLowerBound
import com.paperweed.weedscanner.guidance.measurementSentences
import com.paperweed.weedscanner.measure.*
import com.paperweed.weedscanner.measure.areaUnavailableExplanation
import com.paperweed.weedscanner.measure.historyGpsLine
import com.paperweed.weedscanner.reference.*
import com.paperweed.weedscanner.toDetectionModeLabel
import com.paperweed.weedscanner.ui.theme.WeedBackground
import com.paperweed.weedscanner.ui.theme.WeedError
import com.paperweed.weedscanner.ui.theme.WeedText

@Composable
internal fun formatAreaM2(value: Double?): String = LocalMeasurementUnits.current.area(value)

@Composable
internal fun formatVolumeCm3(value: Long?): String = LocalMeasurementUnits.current.volume(value)

@Composable
internal fun AnalysisScreen(
    savedAnalyses: List<SavedAnalysisRecord>,
    onOpenAnalysisRecord: (SavedAnalysisRecord) -> Unit,
    onDeleteAnalysisRecord: (SavedAnalysisRecord) -> Unit,
) {
    AppScreen {
        AppScreenTitle(stringResource(R.string.analysis_analysis), overline = stringResource(R.string.analysis_viweed))
        if (savedAnalyses.isEmpty()) {
            AppCard { ExplainerText(stringResource(R.string.analysis_no_analysis_yet_open_video)) }
            return@AppScreen
        }
        savedAnalyses.forEach { record ->
            AnalysisRecordCard(record = record, onOpen = onOpenAnalysisRecord, onDelete = onDeleteAnalysisRecord)
        }
    }
}

@Composable
internal fun AnalysisResultScreen(
    video: SavedRowVideo?,
    analysisState: AnalysisState,
    onBackToAnalysis: () -> Unit,
    onOpenDetectedVideo: (String) -> Unit,
    onShareDetectedVideo: (String) -> Unit,
    onDeleteDetectedVideo: (String) -> Unit,
    onDetailedGuidance: (() -> Unit)? = null,
    hasSavedGrowerContext: Boolean = false,
    growerContext: GrowerContext? = null,
    personalCoverTargetPercent: Double? = null,
    onSaveCoverTarget: ((Double?) -> Boolean)? = null,
) {
    var showModelDetails by remember { mutableStateOf(false) }
    var showDeleteDetectedDialog by remember { mutableStateOf(false) }
    val result = video?.let { analysisState.result.takeIf { analysisState.selectedVideoId == video.id } }
    val detectedVideoPath = result?.annotatedVideoPath

    if (showDeleteDetectedDialog && detectedVideoPath != null) {
        AppConfirmDialog(
            title = stringResource(R.string.analysis_delete_detected_video),
            text = stringResource(R.string.analysis_this_removes_the_generated_detection),
            confirmLabel = stringResource(R.string.analysis_delete),
            onConfirm = {
                showDeleteDetectedDialog = false
                onDeleteDetectedVideo(detectedVideoPath)
            },
            onDismiss = { showDeleteDetectedDialog = false },
            destructive = true,
        )
    }

    AppScreen(Modifier.testTag("analysis-result-page")) {
        AppBackButton(onBackToAnalysis)
        AppScreenTitle(stringResource(R.string.analysis_analysis_result), overline = stringResource(R.string.analysis_analysis_step_1_of_2))
        if (video == null) {
            AppCard { ExplainerText(stringResource(R.string.analysis_open_an_analysis_record_to)) }
            return@AppScreen
        }

        // Same layout as a card on the Video and Analysis lists.
        AppCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.S),
                verticalAlignment = Alignment.Top) {
                Box(Modifier.weight(1f)) { MethodTitleRow(title = video.title, iconRes = R.drawable.ic_film_reel) }
                if (result != null) Text(result.scanQuality.toDetectionModeLabel(), color = AppMuted, style = AppText.sectionLabel)
            }
            Column(verticalArrangement = Arrangement.spacedBy(AppSpace.Xs)) {
                ScanDetailLine(stringResource(R.string.analysis_gps), video.metadata.historyGpsLine(LocalMeasurementUnits.current).removePrefix(stringResource(R.string.analysis_gps_2)))
                ScanDetailLine(stringResource(R.string.analysis_detected_video), detectedVideoPath?.substringAfterLast("/") ?: stringResource(R.string.analysis_pending))
            }
            if (detectedVideoPath != null) {
                // Wraps to a second line on narrow phones with large text instead of clipping "Delete".
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.S),
                    verticalArrangement = Arrangement.spacedBy(AppSpace.S)) {
                    AppPillButton(stringResource(R.string.analysis_view_video), { onOpenDetectedVideo(detectedVideoPath) })
                    AppPillButton(stringResource(R.string.analysis_share), { onShareDetectedVideo(detectedVideoPath) })
                    AppPillButton(stringResource(R.string.analysis_delete), { showDeleteDetectedDialog = true }, color = WeedError)
                }
            }
            if (result != null && result.weeds.isNotEmpty()) {
                RowWeedMapSection(
                    weeds = result.weeds,
                    videoSeconds = video.durationSeconds,
                    rowLengthMeters = video.metadata.rowLengthMeters.toDoubleOrNull(),
                )
            }
            if (result != null) {
                ModelTechnicalDetailsSection(
                    result = result,
                    expanded = showModelDetails,
                    onToggle = { showModelDetails = !showModelDetails },
                )
            }
        }

        // Results with guidance include these measurements in Detection Results.
        if (result?.treatment == null) AppCard(title = stringResource(R.string.analysis_detection_summary)) {
            AdaptivePair(first = {
                SummaryMetricBox(stringResource(R.string.analysis_total_scanframe), result?.framesScanned?.toString() ?: stringResource(R.string.analysis_pending), AppMuted, it)
            }, second = {
                SummaryMetricBox(stringResource(R.string.analysis_total_weed), result?.weedCount?.toString() ?: stringResource(R.string.analysis_pending),
                    if (result == null) AppMuted else WeedText, it)
            })

            AdaptivePair(first = {
                SummaryMetricBox(stringResource(R.string.analysis_monocot), result?.monocotCount?.toString() ?: stringResource(R.string.analysis_pending), WeedText, it)
            }, second = {
                SummaryMetricBox(stringResource(R.string.analysis_dicot), result?.dicotCount?.toString() ?: stringResource(R.string.analysis_pending), WeedText, it)
            })

            AdaptivePair(first = {
                EstimatedAreaMetric(result, it)
            }, second = {
                SummaryMetricBox(stringResource(R.string.analysis_est_volume), result?.let { formatVolumeCm3(it.volumeCm3) } ?: stringResource(R.string.analysis_pending),
                    if (result?.volumeCm3 == null) AppMuted else WeedText, it)
            })
            EstimatedAreaExplanation(result)
        }

        result?.treatment?.let {
            PreliminaryResultsCard(result, onDetailedGuidance = onDetailedGuidance,
                hasSavedGrowerContext = hasSavedGrowerContext, growerContext = growerContext,
                personalCoverTargetPercent = personalCoverTargetPercent, onSaveCoverTarget = onSaveCoverTarget)
        }
        if (result != null && result.treatment == null && onDetailedGuidance != null) {
            AppPrimaryButton(if (hasSavedGrowerContext) stringResource(R.string.analysis_view_vineyard_specific_guidance) else stringResource(R.string.analysis_get_vineyard_specific_guidance),
                onDetailedGuidance)
        }
    }
}

@Composable
internal fun ModelTechnicalDetailsSection(
    result: com.paperweed.weedscanner.AnalysisResult,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppSpace.S),
    ) {
        // A compact row: the toggle is a link, not a full-height button, so it adds no extra space.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppSpace.S),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.analysis_model_technical_details), Modifier.weight(1f), color = WeedText, style = AppText.bodyStrong)
            Text(if (expanded) stringResource(R.string.analysis_hide) else stringResource(R.string.analysis_show), Modifier.clickable(role = Role.Button, onClick = onToggle)
                .padding(horizontal = AppSpace.S, vertical = AppSpace.Xs), color = AppLink, style = AppText.button)
        }
        if (expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(AppSpace.M)) {
                ModelDetailGroup(stringResource(R.string.analysis_detection_settings)) {
                    ModelDetailBullet(stringResource(R.string.analysis_minimum_detection_score), "${result.confidenceThreshold} (keeps detections at or above this score).")
                    ModelDetailBullet(stringResource(R.string.analysis_frames_checked), result.samplingRate.ifBlank { stringResource(R.string.analysis_not_recorded_for_this_analysis) })
                    ModelDetailBullet(stringResource(R.string.analysis_weed_counting), describeCountingMethod(result.countingMethod))
                    ModelDetailBullet(stringResource(R.string.analysis_average_detections), describeAverageDetections(result.avgDetectionsPerFrame))
                }
                ModelDetailGroup(stringResource(R.string.analysis_model_image_and_data)) {
                    ModelDetailBullet(stringResource(R.string.analysis_image_sent_to_model_input), describeModelInput(result.modelInput))
                    ModelDetailBullet(stringResource(R.string.analysis_possible_boxes_returned_output), describeModelOutput(result.modelOutput))
                }
            }
        }
    }
}

@Composable
private fun ModelDetailGroup(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(AppSpace.Xs)) {
        Text(title, color = WeedText, style = AppText.sectionLabel)
        content()
    }
}

@Composable
private fun ModelDetailBullet(label: String, description: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(AppSpace.S), verticalAlignment = Alignment.Top) {
        Text("\u2022", color = AppMuted, style = AppText.label)
        Text("$label: $description", modifier = Modifier.weight(1f),
            color = AppMuted, style = AppText.label)
    }
}

@Composable
private fun AnalysisRecordCard(
    record: SavedAnalysisRecord,
    onOpen: (SavedAnalysisRecord) -> Unit,
    onDelete: (SavedAnalysisRecord) -> Unit,
) {
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        AppConfirmDialog(
            title = stringResource(R.string.analysis_delete_analysis),
            text = stringResource(R.string.analysis_this_removes_this_saved_analysis),
            confirmLabel = stringResource(R.string.analysis_delete),
            onConfirm = {
                showDeleteDialog = false
                onDelete(record)
            },
            onDismiss = { showDeleteDialog = false },
            destructive = true,
        )
    }

    // Same layout as a video card on the Video page.
    AppCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.S),
            verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(AppSpace.Xxs)) {
                MethodTitleRow(title = record.title, iconRes = R.drawable.ic_analysis_chart)
                Text(formatSavedTime(record.id), color = AppMuted, style = AppText.label)
            }
            Text(record.result.scanQuality.toDetectionModeLabel(), color = AppMuted, style = AppText.sectionLabel)
        }
        Column(verticalArrangement = Arrangement.spacedBy(AppSpace.Xs)) {
            ScanDetailLine(stringResource(R.string.analysis_weeds), "Monocot ${record.result.monocotCount} · Dicot ${record.result.dicotCount}")
            // Same "At least" values as the saved result, so list and detail agree.
            val areaFloor = record.result.areaLowerBound()
            ScanDetailLine(stringResource(R.string.analysis_weed_area), if (record.result.areaM2 == null && areaFloor != null)
                ResultWording.text(ResultText.AreaAtLeast, "area" to formatAreaM2(areaFloor)) else formatAreaM2(record.result.areaM2),
                valueColor = if (areaFloor == null && record.result.areaUnavailableExplanation() != null) WeedError else WeedText)
            // Same value and wording as the saved result's cover row, so list and detail agree.
            record.result.measurementSentences(LocalMeasurementUnits.current).coverPercent?.let { ScanDetailLine(stringResource(R.string.analysis_weed_cover), it) }
            ScanDetailLine(stringResource(R.string.analysis_weed_volume), record.result.volumeCm3?.let { formatVolumeCm3(it) }
                ?: record.result.volumeLowerBoundCm3?.let { ResultWording.text(ResultText.VolumeAtLeast, "volume" to formatVolumeCm3(it)) }
                ?: ResultWording.text(ResultText.UnavailableLabel))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.S),
            verticalAlignment = Alignment.CenterVertically) {
            AppPillButton(stringResource(R.string.analysis_delete), { showDeleteDialog = true }, color = WeedError)
            Spacer(Modifier.weight(1f))
            AppCardActionButton(stringResource(R.string.analysis_analysis), { onOpen(record) })
        }
    }
}

@Composable
internal fun EstimatedAreaMetric(result: AnalysisResult?, modifier: Modifier = Modifier) {
    val color = when {
        result == null -> AppMuted
        result.areaUnavailableExplanation() != null -> WeedError
        else -> WeedText
    }
    SummaryMetricBox(stringResource(R.string.analysis_est_area), result?.let { formatAreaM2(it.areaM2) } ?: stringResource(R.string.analysis_pending), color, modifier)
}

@Composable
internal fun EstimatedAreaExplanation(result: AnalysisResult?) {
    result?.areaUnavailableExplanation()?.let { explanation ->
        Text(text = explanation, color = WeedError, style = AppText.body)
    }
}

@Composable
private fun SummaryMetricBox(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .background(WeedBackground, RoundedCornerShape(AppSpace.CardRadius))
            .padding(AppSpace.M)
    ) {
        Column {
            Text(text = label, color = AppMuted, style = AppText.label)
            Text(text = value, style = AppText.itemTitle, color = valueColor)
        }
    }
}
