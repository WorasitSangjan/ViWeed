package com.paperweed.weedscanner.ui

import com.paperweed.weedscanner.areaLowerBound
import com.paperweed.weedscanner.ResultText
import com.paperweed.weedscanner.ResultWording
import com.paperweed.weedscanner.measurementSentences
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.paperweed.weedscanner.AnalysisResult
import com.paperweed.weedscanner.AnalysisState
import com.paperweed.weedscanner.R
import com.paperweed.weedscanner.GrowerContext
import com.paperweed.weedscanner.historyGpsLine
import com.paperweed.weedscanner.ui.theme.WeedBackground
import com.paperweed.weedscanner.ui.theme.WeedError
import com.paperweed.weedscanner.ui.theme.WeedMutedText
import com.paperweed.weedscanner.ui.theme.WeedSecondary
import com.paperweed.weedscanner.ui.theme.WeedSurface
import com.paperweed.weedscanner.ui.theme.WeedText
import com.paperweed.weedscanner.SavedAnalysisRecord
import com.paperweed.weedscanner.SavedRowVideo
import com.paperweed.weedscanner.areaUnavailableExplanation
import com.paperweed.weedscanner.formatSavedTime
import com.paperweed.weedscanner.toDetectionModeLabel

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
        AppScreenTitle("Analysis", overline = "ViWeed")
        if (savedAnalyses.isEmpty()) {
            AppCard { ExplainerText("No analysis yet. Open Video and tap Detect on a saved row video.") }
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
        AlertDialog(
            onDismissRequest = { showDeleteDetectedDialog = false },
            title = { Text("Delete detected video?") },
            text = { Text("This removes the generated detection video. The original row video stays in Videos.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDetectedDialog = false
                        onDeleteDetectedVideo(detectedVideoPath)
                    },
                ) {
                    Text(
                        text = "Delete",
                        color = WeedError,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDetectedDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    AppScreen(Modifier.testTag("analysis-result-page")) {
        AppBackButton(onBackToAnalysis)
        AppScreenTitle("Analysis result")
        if (video == null) {
            AppCard { ExplainerText("Open an analysis record to view the result.") }
            return@AppScreen
        }

        // Same layout as a card on the Video and Analysis lists.
        AppCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.S),
                verticalAlignment = Alignment.Top) {
                Box(Modifier.weight(1f)) { MethodTitleRow(title = video.title, iconRes = R.drawable.ic_film_reel) }
                if (result != null) Text(result.scanQuality.toDetectionModeLabel(), color = WeedMutedText, style = AppText.sectionLabel)
            }
            Column(verticalArrangement = Arrangement.spacedBy(AppSpace.Xs)) {
                ScanDetailLine("GPS", video.metadata.historyGpsLine(LocalMeasurementUnits.current).removePrefix("GPS: "))
                ScanDetailLine("Detected video", detectedVideoPath?.substringAfterLast("/") ?: "Pending")
            }
            if (detectedVideoPath != null) {
                // Wraps to a second line on narrow phones with large text instead of clipping "Delete".
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.S),
                    verticalArrangement = Arrangement.spacedBy(AppSpace.S)) {
                    AppPillButton("View video", { onOpenDetectedVideo(detectedVideoPath) })
                    AppPillButton("Share", { onShareDetectedVideo(detectedVideoPath) })
                    AppPillButton("Delete", { showDeleteDetectedDialog = true }, color = WeedError)
                }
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
        if (result?.treatment == null) AppCard(title = "Detection summary") {

            AdaptivePair(first = {
                SummaryMetricBox("Total scanframe", result?.framesScanned?.toString() ?: "Pending", WeedMutedText, it)
            }, second = {
                SummaryMetricBox("Total weed", result?.weedCount?.toString() ?: "Pending",
                    if (result == null) WeedMutedText else WeedText, it)
            })

            AdaptivePair(first = {
                SummaryMetricBox("Monocot", result?.monocotCount?.toString() ?: "Pending", WeedText, it)
            }, second = {
                SummaryMetricBox("Dicot", result?.dicotCount?.toString() ?: "Pending", WeedText, it)
            })

            AdaptivePair(first = {
                EstimatedAreaMetric(result, it)
            }, second = {
                SummaryMetricBox("Est. Volume", result?.let { formatVolumeCm3(it.volumeCm3) } ?: "Pending",
                    if (result?.volumeCm3 == null) WeedMutedText else WeedText, it)
            })
            EstimatedAreaExplanation(result)
        }

        result?.treatment?.let {
            PreliminaryResultsCard(result, onDetailedGuidance = onDetailedGuidance,
                hasSavedGrowerContext = hasSavedGrowerContext, growerContext = growerContext,
                personalCoverTargetPercent = personalCoverTargetPercent, onSaveCoverTarget = onSaveCoverTarget)
        }
        if (result != null && result.treatment == null && onDetailedGuidance != null) {
            AppPrimaryButton(if (hasSavedGrowerContext) "View vineyard-specific guidance" else "Get vineyard-specific guidance",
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
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // A compact row: the toggle is a link, not a full-height button, so it adds no extra space.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppSpace.S),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Model technical details", Modifier.weight(1f), color = WeedText, style = AppText.body,
                fontWeight = FontWeight.SemiBold)
            Text(if (expanded) "Hide" else "Show", Modifier.clickable(role = Role.Button, onClick = onToggle)
                .padding(horizontal = AppSpace.S, vertical = AppSpace.Xs), color = AppLink, style = AppText.button)
        }
        if (expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ModelDetailGroup("Detection settings") {
                    ModelDetailBullet("Minimum detection score", "${result.confidenceThreshold} (keeps detections at or above this score).")
                    ModelDetailBullet("Frames checked", result.samplingRate.ifBlank { "Not recorded for this analysis." })
                    ModelDetailBullet("Weed counting", describeCountingMethod(result.countingMethod))
                    ModelDetailBullet("Average detections", describeAverageDetections(result.avgDetectionsPerFrame))
                }
                ModelDetailGroup("Measurement methods") {
                    ModelDetailBullet("Area", describeAreaMethod(result.areaMethod))
                    ModelDetailBullet("Volume", describeVolumeMethod(result.volumeMethod))
                }
                ModelDetailGroup("Model image and data") {
                    ModelDetailBullet("Image sent to model (input)", describeModelInput(result.modelInput))
                    ModelDetailBullet("Possible boxes returned (output)", describeModelOutput(result.modelOutput))
                }
            }
        }
    }
}

@Composable
private fun ModelDetailGroup(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, color = WeedText, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
        content()
    }
}

@Composable
private fun ModelDetailBullet(label: String, description: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
        Text("\u2022", color = WeedMutedText, style = MaterialTheme.typography.bodySmall)
        Text("$label: $description", modifier = Modifier.weight(1f),
            color = WeedMutedText, style = MaterialTheme.typography.bodySmall)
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
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete analysis?") },
            text = { Text("This removes this saved analysis record and its detected video.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete(record)
                    },
                ) {
                    Text(
                        text = "Delete",
                        color = WeedError,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    // Same layout as a video card on the Video page.
    AppCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.S),
            verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                MethodTitleRow(title = record.title, iconRes = R.drawable.ic_analysis_chart)
                Text(formatSavedTime(record.id), color = WeedMutedText, style = AppText.label)
            }
            Text(record.result.scanQuality.toDetectionModeLabel(), color = WeedMutedText, style = AppText.sectionLabel)
        }
        Column(verticalArrangement = Arrangement.spacedBy(AppSpace.Xs)) {
            ScanDetailLine("Weeds", "Monocot ${record.result.monocotCount} · Dicot ${record.result.dicotCount}")
            // Same "At least" values as the saved result, so list and detail agree.
            val areaFloor = record.result.areaLowerBound()
            ScanDetailLine("Weed area", if (record.result.areaM2 == null && areaFloor != null)
                ResultWording.text(ResultText.AreaAtLeast, "area" to formatAreaM2(areaFloor)) else formatAreaM2(record.result.areaM2),
                valueColor = if (areaFloor == null && record.result.areaUnavailableExplanation() != null) WeedError else WeedText)
            // Same value and wording as the saved result's cover row, so list and detail agree.
            record.result.measurementSentences(LocalMeasurementUnits.current).coverPercent?.let { ScanDetailLine("Weed cover", it) }
            ScanDetailLine("Weed volume", record.result.volumeCm3?.let { formatVolumeCm3(it) }
                ?: record.result.volumeLowerBoundCm3?.let { ResultWording.text(ResultText.VolumeAtLeast, "volume" to formatVolumeCm3(it)) }
                ?: ResultWording.text(ResultText.UnavailableLabel))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.S),
            verticalAlignment = Alignment.CenterVertically) {
            AppPillButton("Delete", { showDeleteDialog = true }, color = WeedError)
            Spacer(Modifier.weight(1f))
            Button(
                onClick = { onOpen(record) },
                modifier = Modifier.heightIn(min = AppSpace.MinTouch),
                shape = RoundedCornerShape(AppSpace.CardRadius),
                colors = ButtonDefaults.buttonColors(containerColor = WeedSecondary, contentColor = WeedSurface),
            ) { Text("Analysis", style = AppText.button) }
        }
    }
}

@Composable
internal fun EstimatedAreaMetric(result: AnalysisResult?, modifier: Modifier = Modifier) {
    val color = when {
        result == null -> WeedMutedText
        result.areaUnavailableExplanation() != null -> WeedError
        else -> WeedText
    }
    SummaryMetricBox("Est. Area", result?.let { formatAreaM2(it.areaM2) } ?: "Pending", color, modifier)
}

@Composable
internal fun EstimatedAreaExplanation(result: AnalysisResult?) {
    result?.areaUnavailableExplanation()?.let { explanation ->
        Text(text = explanation, color = WeedError, style = MaterialTheme.typography.bodyMedium)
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
            .background(WeedBackground, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Column {
            Text(text = label, color = WeedMutedText, style = MaterialTheme.typography.bodySmall)
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = valueColor,
            )
        }
    }
}
