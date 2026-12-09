package com.paperweed.weedscanner.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.paperweed.weedscanner.AnalysisResult
import com.paperweed.weedscanner.R
import com.paperweed.weedscanner.guidance.*
import com.paperweed.weedscanner.guidance.CompositionBasis
import com.paperweed.weedscanner.guidance.ResultText
import com.paperweed.weedscanner.guidance.ResultWording
import com.paperweed.weedscanner.guidance.WeedComposition
import com.paperweed.weedscanner.guidance.areaLowerBound
import com.paperweed.weedscanner.guidance.detectionGuidanceEvidence
import com.paperweed.weedscanner.guidance.detectionHeadline
import com.paperweed.weedscanner.guidance.measurementSentences
import com.paperweed.weedscanner.guidance.weedComposition
import com.paperweed.weedscanner.guidance.weedsPer100Area
import com.paperweed.weedscanner.measure.*
import com.paperweed.weedscanner.measure.areaUnavailableExplanation
import com.paperweed.weedscanner.reference.*
import com.paperweed.weedscanner.ui.theme.WeedCompositionBroadleaf
import com.paperweed.weedscanner.ui.theme.WeedCompositionGrass
import com.paperweed.weedscanner.ui.theme.WeedDetectionResultsContainer
import com.paperweed.weedscanner.ui.theme.WeedError
import com.paperweed.weedscanner.ui.theme.WeedOutlineVariant
import com.paperweed.weedscanner.ui.theme.WeedSelectedContainer
import com.paperweed.weedscanner.ui.theme.WeedSurface
import com.paperweed.weedscanner.ui.theme.WeedText

// Tight inside a group, generous between groups; hairlines carry the separation, not nested containers.
private val RowGap = AppSpace.Xxs
private val GroupGap = AppSpace.M

@Composable
internal fun DetectionGuidanceSection(result: AnalysisResult, modifier: Modifier = Modifier,
    personalCoverTargetPercent: Double? = null, onSaveCoverTarget: ((Double?) -> Boolean)? = null) {
    val evidence = remember(result) { result.detectionGuidanceEvidence() }
    val units = LocalMeasurementUnits.current
    val sentences = remember(result, units) { result.measurementSentences(units) }
    val composition = remember(result) { result.weedComposition() }
    val areaProblem = if (evidence.estimatedWeedAreaM2 == null && result.areaUnavailableCauses.isNotEmpty())
        result.areaUnavailableExplanation() ?: sentences.areaWarning else sentences.areaWarning
    val areaLabel = ResultWording.text(ResultText.WeedAreaLabel)
    val areaValue = sentences.values.singleOrNull { it.label == areaLabel }?.value
    val groundLabel = ResultWording.text(ResultText.GroundAreaLabel)
    val groundValue = sentences.values.singleOrNull { it.label == groundLabel }?.value
    val unavailable = ResultWording.text(ResultText.UnavailableLabel)
    val detectionHeadline = remember(result, units) { result.detectionHeadline(units, includeCover = false) }
    val weedDensity = remember(result, units) { result.weedsPer100Area(units) }
    val areaNotCalculated = evidence.countsConsistent && areaValue == null && groundValue == null &&
        sentences.coverPercent == null
    Column(modifier.testTag("detection-guidance-basis"), verticalArrangement = Arrangement.spacedBy(AppSpace.M)) {
        Column(Modifier.fillMaxWidth().testTag("preliminary-detection-summary")
            .background(WeedDetectionResultsContainer, RoundedCornerShape(AppSpace.CardRadius)).padding(AppSpace.L),
            verticalArrangement = Arrangement.spacedBy(GroupGap)) {
            Row(horizontalArrangement = Arrangement.spacedBy(AppSpace.S), verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_treatment_recommendation), contentDescription = null,
                    tint = Color.Unspecified, modifier = Modifier.size(AppSpace.Icon))
                Text(stringResource(R.string.detection_guidance_detection_results), Modifier.semantics { heading() }, style = AppText.blockTitle, color = WeedText)
            }
            // The four figures a grower looks for first. Every value here is an estimate from the video.
            Column(Modifier.testTag("key-figures"), verticalArrangement = Arrangement.spacedBy(AppSpace.S)) {
                Text(ResultWording.text(ResultText.KeyFiguresHeading), color = AppMuted,
                    style = AppText.sectionLabel)
                Row(horizontalArrangement = Arrangement.spacedBy(AppSpace.S)) {
                    KeyFigureTile(ResultWording.text(ResultText.TotalCountLabel),
                        if (evidence.countsConsistent) result.weedCount.toString() else null, evidence.summary, Modifier.weight(1f))
                    KeyFigureTile(ResultWording.text(ResultText.GroundCoverLabel),
                        sentences.coverPercent.takeIf { evidence.countsConsistent },
                        if (!evidence.countsConsistent) evidence.summary else areaProblem ?: ResultWording.text(ResultText.GroundMissing),
                        Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(AppSpace.S)) {
                    KeyFigureTile(ResultWording.text(ResultText.WeedAreaShortLabel), areaValue,
                        if (!evidence.countsConsistent) evidence.summary else areaProblem ?: ResultWording.text(ResultText.AreaMissing),
                        Modifier.weight(1f))
                    KeyFigureTile(ResultWording.text(ResultText.WeedVolumeShortLabel),
                        sentences.volumeValue.takeIf { !areaNotCalculated },
                        if (areaNotCalculated) areaProblem ?: ResultWording.text(ResultText.AreaMissing) else sentences.volumeExplanation,
                        Modifier.weight(1f))
                }
                detectionHeadline?.let { ExplainerText(it, Modifier.testTag("detection-headline")) }
            }
            Column(Modifier.testTag("detected-weed-values"), verticalArrangement = Arrangement.spacedBy(GroupGap)) {
                ResultCard(1, ResultText.WeedTypesSubsection, Modifier.testTag("measurement-detection")) {
                    if (!evidence.countsConsistent) ResultValueRow(ResultWording.text(ResultText.TotalCountLabel), unavailable,
                        unavailableExplanation = evidence.summary)
                    ResultValueRow(ResultWording.text(ResultText.MonocotCountLabel), if (evidence.countsConsistent) result.monocotCount.toString() else unavailable,
                        unavailableExplanation = if (evidence.countsConsistent) null else evidence.summary)
                    ResultValueRow(ResultWording.text(ResultText.DicotCountLabel), if (evidence.countsConsistent) result.dicotCount.toString() else unavailable,
                        unavailableExplanation = if (evidence.countsConsistent) null else evidence.summary)
                    weedDensity?.let { ExplainerText(it, Modifier.testTag("weed-density")) }
                    // Same monocot/dicot split as the counts above, shown as a share, so it belongs to this card.
                    if (evidence.countsConsistent && composition != null) {
                        Column(Modifier.padding(top = AppSpace.S)) { WeedCompositionSection(composition) }
                    }
                }
                ResultCard(2, ResultText.AreaSubsection, Modifier.testTag("measurement-area")) {
                    if (areaNotCalculated) {
                        Text(ResultWording.text(ResultText.AreaNotCalculated), Modifier.testTag("area-not-calculated"),
                            color = WeedText, style = AppText.body)
                        ExplainerText(areaProblem ?: ResultWording.text(ResultText.AreaMissing))
                    } else {
                        ResultValueRow(groundLabel, groundValue ?: unavailable,
                            unavailableExplanation = if (groundValue != null) null else when {
                                !evidence.countsConsistent -> evidence.summary
                                evidence.measurementsInconsistent -> sentences.areaWarning ?: ResultWording.text(ResultText.GroundMissing)
                                else -> ResultWording.text(ResultText.GroundMissing)
                            })
                        listOf(ResultText.GrassAreaLabel, ResultText.BroadleafAreaLabel).forEach { key ->
                            val label = ResultWording.text(key)
                            val value = sentences.groupValues.singleOrNull { it.label == label }?.value
                            ResultValueRow(label, value ?: unavailable, unavailableExplanation = if (value != null) null else if (!evidence.countsConsistent) evidence.summary else
                                areaProblem ?: ResultWording.text(ResultText.GroupAreaMissing))
                        }
                        if (sentences.coverPercent != null) ExplainerText(ResultWording.text(ResultText.CoverBasis))
                        ExplainerText(ResultWording.text(ResultText.AreaVariationNote))
                    }
                }
                // Volume by weed type, kept apart from area so the two kinds of figure are not mixed.
                if (sentences.groupVolumes.isNotEmpty()) ResultCard(3, ResultText.VolumeSubsection,
                    Modifier.testTag("measurement-volume")) {
                    sentences.groupVolumes.forEach { ResultValueRow(it.label, it.value) }
                    ExplainerText(ResultWording.text(if (result.volumeMethod.contains("assumed", ignoreCase = true)) ResultText.VolumeTileAssumed
                    else ResultText.VolumeTileUnconfirmed), Modifier.testTag("preliminary-volume-basis"))
                }
                ResultCard(if (sentences.groupVolumes.isNotEmpty()) 4 else 3, ResultText.TakeawayHeading,
                    Modifier.testTag("measurement-limit")) {
                    PersonalCoverInterpretation(result, personalCoverTargetPercent, onSaveCoverTarget)
                }
            }
            DetectionMeasurementNotes(result)
        }
        if (evidence.countsConsistent && !evidence.savedCategoryMatches) Text(
            ResultWording.text(ResultText.CategoryMismatch),
            modifier = Modifier.padding(horizontal = AppSpace.L),
            color = WeedError, style = AppText.body)
    }
}

// A missing figure reads "Unavailable" and, like the result rows, opens its own reason when tapped.
@Composable
private fun KeyFigureTile(label: String, value: String?, unavailableReason: String?, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(AppSpace.CardRadius)
    var showReason by remember(label, value, unavailableReason) { mutableStateOf(false) }
    Column(modifier.background(WeedSurface, shape).border(1.dp, WeedOutlineVariant, shape).padding(AppSpace.M)
        .testTag("result-value-$label"), verticalArrangement = Arrangement.spacedBy(AppSpace.Xxs)) {
        Text(label, color = AppMuted, style = AppText.label)
        if (value != null) Text(value, color = WeedText,
            style = AppText.itemTitle.copy(fontFeatureSettings = "tnum"))
        else {
            val action = if (unavailableReason == null) Modifier else Modifier
                .semantics { stateDescription = if (showReason) "Expanded" else "Collapsed" }
                .clickable(role = Role.Button, onClickLabel = ResultWording.text(if (showReason) ResultText.HideUnavailableReason else ResultText.ShowUnavailableReason, "label" to label)) {
                    showReason = !showReason
                }.padding(vertical = AppSpace.S)
            Text(ResultWording.text(ResultText.UnavailableLabel), action, color = WeedError,
                textDecoration = TextDecoration.Underline, style = AppText.body)
            if (showReason && unavailableReason != null) Text(unavailableReason,
                Modifier.testTag("result-unavailable-reason-$label").semantics { liveRegion = LiveRegionMode.Polite },
                color = WeedError, style = AppText.label)
        }
    }
}

// One white card per group on the green block, with a numbered heading so the order is easy to follow.
@Composable
private fun ResultCard(number: Int, title: ResultText, modifier: Modifier = Modifier, content: @Composable () -> Unit) =
    NumberedResultCard(number, ResultWording.text(title), modifier, content = content)

@Composable
internal fun NumberedResultCard(number: Int, title: String, modifier: Modifier = Modifier,
    accent: Color = AppLink, badge: Color = WeedSelectedContainer, gap: Dp = RowGap,
    content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(AppSpace.CardRadius)
    Column(modifier.fillMaxWidth().background(WeedSurface, shape).border(1.dp, WeedOutlineVariant, shape)
        .padding(horizontal = AppSpace.CardInset, vertical = AppSpace.M), verticalArrangement = Arrangement.spacedBy(gap)) {
        Row(Modifier.padding(bottom = AppSpace.Xs), horizontalArrangement = Arrangement.spacedBy(AppSpace.S),
            verticalAlignment = Alignment.CenterVertically) {
            AppNumberBadge(number, accent, badge)
            // Titles are always black; the accent colour marks only the badge, links and buttons.
            Text(title, Modifier.semantics { heading() }, color = WeedText, style = AppText.cardTitle)
        }
        content()
    }
}

// One role for every sentence that explains a result: small, muted and plain (not italic, 2026-11-14), set directly
// under what it explains.
@Composable
internal fun explainerStyle(): TextStyle = AppText.label

@Composable
internal fun ExplainerText(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, color = AppMuted, style = explainerStyle())
}

@Composable
internal fun DetectionMeasurementNotes(result: AnalysisResult) {
    val units = LocalMeasurementUnits.current
    val sentences = remember(result, units) { result.measurementSentences(units) }
    val groups = remember(result, sentences) { measurementNoteGroups(result, sentences) }
    Column(Modifier.fillMaxWidth().testTag("preliminary-measurement-notes")) {
        GuidanceDisclosure(ResultWording.text(ResultText.MeasurementsAndNotes)) {
            // Grouped in the order the results are shown: count, area, cover, volume, then what applies to all.
            groups.forEach { (title, bullets) ->
                Column(verticalArrangement = Arrangement.spacedBy(AppSpace.Xs)) {
                    Text(title, Modifier.semantics { heading() }, color = WeedText, style = AppText.subheading)
                    GuidanceBullets(bullets, color = WeedText, style = AppText.label)
                }
            }
        }
    }
}

private fun measurementNoteGroups(result: AnalysisResult, sentences: com.paperweed.weedscanner.guidance.MeasurementSentences): List<Pair<String, List<String>>> {
    fun t(key: ResultText, vararg values: Pair<String, String>) = ResultWording.text(key, *values)
    fun topic(key: ResultText, text: String) = t(key) + ": " + text

    // A group with one bullet already has its heading, so the bullet drops its own "Topic:" lead-in.
    fun single(list: List<String>) = if (list.size == 1) list.map { line ->
        line.substringAfter(": ", line).replaceFirstChar { it.uppercase() } } else list
    val zone = com.paperweed.weedscanner.measure.UnderVineZone.parse(result.underVineZone)
    val count = buildList {
        add(topic(ResultText.TopicWeedCount, if (zone != null) t(ResultText.CountedZone, "range" to zone.percentText) + " " +
            t(if (result.underVineZoneFollowed) ResultText.CountedZoneFollowed else ResultText.CountedZoneFixed)
        else t(ResultText.CountedWholePicture)))
        if (result.weedCount == 0) add(t(ResultText.NoWeedsNote))
    }
    val area = buildList {
        add(t(ResultText.EstimateGroundMethod))
        // This video's area method (views used, tilt per frame, outline model) when recorded; else the general one.
        add(if (result.areaMethod.startsWith("Estimated green ground-projected area v3:"))
            t(ResultText.GroupArea) + ": " + describeAreaMethod(result.areaMethod).replaceFirstChar { it.lowercase() }
        else t(ResultText.EstimateAreaMethod))
        if (result.weedCount > 0) {
            // Only worth saying when paper measured the height; otherwise it is simply the setup value.
            if (result.areaMethod.contains("camera height from paper reference"))
                add(topic(ResultText.TopicCameraHeight, t(ResultText.AreaHeightFromPaper)))
            when {
                result.areaFilledWeeds > 0 -> add(topic(ResultText.TopicEdgeWeeds, t(ResultText.AreaFilledNote,
                    "count" to result.areaFilledWeeds.toString(), "total" to result.weedCount.toString())))
                result.areaLowerBound() != null -> add(topic(ResultText.TopicEdgeWeeds, t(ResultText.AreaEdgeUnknown,
                    "count" to result.unmeasuredWeedCount.toString())))
            }
            val error = result.areaErrorPercent
            val hasArea = result.areaM2 != null && sentences.values.any { it.label == t(ResultText.WeedAreaLabel) }
            if (hasArea && error != null && error.isFinite()) add(topic(ResultText.TopicAreaAccuracy, t(ResultText.AreaError,
                "percent" to kotlin.math.max(1, kotlin.math.ceil(error).toInt()).toString()) + " " + t(ResultText.AreaErrorBasis)))
        }
        add(t(ResultText.AreaDisplayRounding))
    }
    val volume = if (sentences.volumeValue == null) emptyList() else listOf(t(when {
        result.volumeMethod.contains("similar-weed heights") -> ResultText.EstimateVolumeMotionFilledMethod
        result.volumeMethod.contains("ATV motion") -> ResultText.EstimateVolumeMotionMethod
        result.volumeMethod.contains("assumed", ignoreCase = true) -> ResultText.EstimateVolumeAssumedMethod
        else -> ResultText.EstimateVolumeUnknownMethod
    }))
    return listOf(
        t(ResultText.GroupCount) to single(count),
        t(ResultText.GroupArea) to area,
        t(ResultText.GroupCover) to single(listOf(t(ResultText.EstimateCoverMethod))),
        t(ResultText.GroupVolume) to single(volume),
        t(ResultText.GroupGeneral) to single(listOf(t(ResultText.EstimatesNote))),
    ).filter { it.second.isNotEmpty() }
}

@Composable
internal fun ResultValueRow(label: String, value: String, valueColor: Color = WeedText,
    unavailableExplanation: String? = null, labelColor: Color = AppMuted, secondary: Boolean = false,
    emphasized: Boolean = false) {
    var showReason by remember(label, value, unavailableExplanation) { mutableStateOf(false) }
    // Same 14pt body size as label/value lines on every other page; values are bold.
    val bodyStyle = AppText.body
    // Tabular numerals keep the value column aligned from row to row; the two answer rows step up to the section-title role.
    val valueStyle = (if (emphasized) AppText.itemTitle else bodyStyle)
        .copy(fontWeight = if (secondary) FontWeight.Medium else FontWeight.SemiBold, fontFeatureSettings = "tnum")
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val rowGapPx = with(density) { AppSpace.M.roundToPx() }
    val requiredWidth = measurer.measure(value, style = valueStyle, softWrap = false).size.width
    val labelWidth = measurer.measure(label, style = bodyStyle, softWrap = false).size.width
    val reasonAction = if (unavailableExplanation != null) Modifier
        .semantics { stateDescription = if (showReason) "Expanded" else "Collapsed" }
        .clickable(role = Role.Button, onClickLabel = ResultWording.text(if (showReason) ResultText.HideUnavailableReason else ResultText.ShowUnavailableReason, "label" to label)) {
            showReason = !showReason
        }.padding(vertical = AppSpace.M) else Modifier
    Column(Modifier.fillMaxWidth().testTag("result-value-$label").padding(vertical = AppSpace.Xxs),
        verticalArrangement = Arrangement.spacedBy(AppSpace.Xs)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            // A value may take more than its usual share when the label is short and both fit on one line;
            // the row stacks only when they really do not fit.
            val fitsOnOneLine = labelWidth + requiredWidth + rowGapPx <= constraints.maxWidth
            val shareWidth = ((constraints.maxWidth - rowGapPx) * 0.45f).toInt()
            val valueWidth = with(density) {
                (if (fitsOnOneLine) requiredWidth + 1 else minOf(requiredWidth + 1, shareWidth)).toDp()
            }
            val availableValueWidth = (constraints.maxWidth - rowGapPx) * if (unavailableExplanation != null) 0.5f else 0.45f
            if (requiredWidth > availableValueWidth && !fitsOnOneLine) {
                Column(Modifier.fillMaxWidth()) {
                    Text(label, color = labelColor, style = bodyStyle)
                    Text(value, Modifier.align(Alignment.End).then(reasonAction),
                        color = if (unavailableExplanation != null) WeedError else valueColor,
                        textDecoration = if (unavailableExplanation != null) TextDecoration.Underline else null, style = valueStyle)
                }
            } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.M)) {
                Text(label, Modifier.weight(1f).alignByBaseline(), color = labelColor,
                    style = bodyStyle)
                val valueLayout = if (unavailableExplanation != null) Modifier.weight(1f) else Modifier.width(valueWidth)
                Text(value, valueLayout.alignByBaseline().then(reasonAction),
                    color = if (unavailableExplanation != null) WeedError else valueColor,
                    textDecoration = if (unavailableExplanation != null) TextDecoration.Underline else null,
                    style = valueStyle, textAlign = TextAlign.End)
            }
        }
        if (showReason && unavailableExplanation != null) Text(unavailableExplanation,
            modifier = Modifier.testTag("result-unavailable-reason-$label").semantics { liveRegion = LiveRegionMode.Polite },
            color = WeedError, style = AppText.body)
    }
}

@Composable
private fun WeedCompositionSection(composition: WeedComposition) {
    val basis = ResultWording.text(if (composition.basis == CompositionBasis.WeedArea)
        ResultText.CompositionAreaBasis else ResultText.CompositionCountBasis)
    val description = ResultWording.text(ResultText.CompositionAccessible,
        "grass" to composition.grassPercent, "broadleaf" to composition.broadleafPercent, "basis" to basis)
    Column(Modifier.testTag("weed-composition"), verticalArrangement = Arrangement.spacedBy(AppSpace.Xs)) {
        Column(verticalArrangement = Arrangement.spacedBy(AppSpace.Xxs)) {
            Text(ResultWording.text(ResultText.CompositionLabel), color = WeedText, style = AppText.bodyStrong)
            ExplainerText(basis)
        }
        Canvas(Modifier.fillMaxWidth().height(AppSpace.M).clip(RoundedCornerShape(AppSpace.Xs)).testTag("weed-composition-bar")
            .semantics { contentDescription = description }) {
            val split = size.width * composition.grassFraction.toFloat()
            drawRect(WeedCompositionGrass, size = Size(split, size.height))
            drawRect(WeedCompositionBroadleaf, topLeft = Offset(split, 0f),
                size = Size(size.width - split, size.height))
        }
        Column(verticalArrangement = Arrangement.spacedBy(AppSpace.Xxs)) {
            CompositionLegend(ResultText.MonocotLabel, composition.grassPercent, WeedCompositionGrass)
            CompositionLegend(ResultText.DicotLabel, composition.broadleafPercent, WeedCompositionBroadleaf)
        }
    }
}

@Composable
private fun CompositionLegend(label: ResultText, percent: String, swatch: Color, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.S), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(AppSpace.M).background(swatch, RoundedCornerShape(AppSpace.Xxs)))
        Text(ResultWording.text(label), Modifier.weight(1f), color = AppMuted, style = AppText.body)
        Text(percent, color = WeedText, style = AppText.bodyStrong)
    }
}
