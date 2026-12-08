package com.paperweed.weedscanner.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.paperweed.weedscanner.R
import com.paperweed.weedscanner.WeedRecord
import com.paperweed.weedscanner.measure.MeasurementUnits
import com.paperweed.weedscanner.measure.RowWeedMap
import com.paperweed.weedscanner.measure.RowWeedSection
import com.paperweed.weedscanner.ui.theme.WeedBackground
import com.paperweed.weedscanner.ui.theme.WeedCompositionBroadleaf
import com.paperweed.weedscanner.ui.theme.WeedCompositionGrass
import com.paperweed.weedscanner.ui.theme.WeedOutline
import com.paperweed.weedscanner.ui.theme.WeedOutlineVariant
import com.paperweed.weedscanner.ui.theme.WeedPrimary
import com.paperweed.weedscanner.ui.theme.WeedSelectedContainer
import com.paperweed.weedscanner.ui.theme.WeedText

@Composable
internal fun RowWeedMapSection(
    weeds: List<WeedRecord>,
    videoSeconds: Long,
    rowLengthMeters: Double?,
    modifier: Modifier = Modifier,
) {
    val map = remember(weeds, videoSeconds, rowLengthMeters) {
        RowWeedMap.from(weeds = weeds, videoSeconds = videoSeconds, rowLengthMeters = rowLengthMeters)
    } ?: return

    val units = LocalMeasurementUnits.current
    var selectedIndex by remember(map) { mutableIntStateOf(map.busiestSection.index) }
    val selectedSection = map.sections.getOrElse(selectedIndex) { map.busiestSection }

    Column(
        modifier = modifier.fillMaxWidth().testTag("row-weed-map-card"),
        verticalArrangement = Arrangement.spacedBy(AppSpace.S),
    ) {
        HorizontalDivider(color = WeedOutlineVariant)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.analysis_row_weed_map), color = WeedText, style = AppText.subheading)
            Row(
                horizontalArrangement = Arrangement.spacedBy(AppSpace.M),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LegendItem(color = WeedCompositionGrass, label = stringResource(R.string.analysis_row_weed_map_lane_grass))
                LegendItem(color = WeedCompositionBroadleaf, label = stringResource(R.string.analysis_row_weed_map_lane_broadleaf))
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(AppSpace.Xs)) {
            Row(
                modifier = Modifier.fillMaxWidth().height(92.dp),
                horizontalArrangement = Arrangement.spacedBy(AppSpace.S),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceAround,
                ) {
                    Text(stringResource(R.string.analysis_row_weed_map_lane_grass), color = AppMuted, style = AppText.label)
                    Text(stringResource(R.string.analysis_row_weed_map_lane_broadleaf), color = AppMuted, style = AppText.label)
                }
                RowStripCanvas(
                    map = map,
                    selectedSectionIndex = selectedSection.index,
                    onSelectSection = { selectedIndex = it },
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val startLabel = map.rowLengthMeters?.let {
                    "${stringResource(R.string.analysis_row_weed_map_start)} · 0 ${units.lengthSymbol}"
                } ?: "${stringResource(R.string.analysis_row_weed_map_start)} · 0:00"
                val endLabel = map.rowLengthMeters?.let {
                    "${stringResource(R.string.analysis_row_weed_map_end)} · ${units.length(it)}"
                } ?: "${stringResource(R.string.analysis_row_weed_map_end)} · ${RowWeedMap.formatTime(map.durationSeconds)}"
                Text(startLabel, color = AppMuted, style = AppText.label)
                Text(endLabel, color = AppMuted, style = AppText.label)
            }
        }

        SectionSummaryBox(section = selectedSection, units = units)
        ExplainerText(stringResource(R.string.analysis_row_weed_map_note))
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(AppSpace.Xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(AppSpace.S)
                .clip(CircleShape)
                .background(color),
        )
        Text(label, color = AppMuted, style = AppText.label)
    }
}

@Composable
private fun RowStripCanvas(
    map: RowWeedMap,
    selectedSectionIndex: Int,
    onSelectSection: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(AppSpace.InnerRadius)
    Box(
        modifier = modifier
            .height(92.dp)
            .clip(shape)
            .background(WeedBackground)
            .border(1.dp, WeedOutlineVariant, shape)
            .pointerInput(map.sections.size) {
                detectTapGestures { offset ->
                    val width = size.width.coerceAtLeast(1)
                    val tapped = ((offset.x / width) * map.sections.size)
                        .toInt()
                        .coerceIn(0, map.sections.size - 1)
                    onSelectSection(tapped)
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(92.dp)) {
            val sectionCount = map.sections.size.coerceAtLeast(1)
            val sectionWidth = size.width / sectionCount

            // Highlight selected section.
            drawRect(
                color = WeedSelectedContainer,
                topLeft = Offset(selectedSectionIndex * sectionWidth, 0f),
                size = Size(sectionWidth, size.height),
            )

            // Section dividers.
            for (i in 1 until sectionCount) {
                val x = i * sectionWidth
                drawLine(
                    color = WeedOutlineVariant,
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1.dp.toPx(),
                )
            }

            // Center vine-row line.
            val centerY = size.height / 2f
            drawLine(
                color = WeedOutline,
                start = Offset(0f, centerY),
                end = Offset(size.width, centerY),
                strokeWidth = 1.5.dp.toPx(),
            )

            // Selected section bottom indicator.
            drawLine(
                color = WeedPrimary,
                start = Offset(selectedSectionIndex * sectionWidth, size.height - 2.dp.toPx()),
                end = Offset((selectedSectionIndex + 1) * sectionWidth, size.height - 2.dp.toPx()),
                strokeWidth = 3.dp.toPx(),
            )

            // Plot one dot per counted weed: grass above the row line, broadleaf below.
            val padX = 8.dp.toPx()
            val usableWidth = (size.width - padX * 2f).coerceAtLeast(1f)
            val dotRadius = 4.5.dp.toPx()
            val laneOffsets = floatArrayOf(0.18f, 0.28f, 0.38f)

            for (dot in map.dots) {
                val x = padX + dot.fraction * usableWidth
                val lane = laneOffsets[kotlin.math.abs(dot.trackId) % laneOffsets.size]
                val (y, color) = when (dot.classIndex) {
                    1 -> (centerY - size.height * lane) to WeedCompositionGrass
                    0 -> (centerY + size.height * lane) to WeedCompositionBroadleaf
                    else -> centerY to WeedOutline
                }
                drawCircle(color = color, radius = dotRadius, center = Offset(x, y))
            }
        }
    }
}

@Composable
private fun SectionSummaryBox(section: RowWeedSection, units: MeasurementUnits) {
    val timeRange = "${RowWeedMap.formatTime(section.startSeconds)}–${RowWeedMap.formatTime(section.endSeconds)}"
    val distanceSuffix = if (section.startMeters != null && section.endMeters != null) {
        " · est. ${units.length(section.startMeters)}–${units.length(section.endMeters)}"
    } else {
        ""
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppSpace.InnerRadius))
            .background(WeedBackground)
            .padding(AppSpace.M),
        verticalArrangement = Arrangement.spacedBy(AppSpace.Xs),
    ) {
        Text(
            text = "Section ${section.index + 1} of ${section.totalSections} · $timeRange$distanceSuffix",
            color = WeedText,
            style = AppText.bodyStrong,
        )
        val countsLine = if (section.totalCount == 0) {
            stringResource(R.string.analysis_row_weed_map_no_weeds_in_section)
        } else {
            val base = "Monocot (grass): ${section.monocotCount} · Dicot (broadleaf): ${section.dicotCount}"
            if (section.unknownCount > 0) "$base · Other: ${section.unknownCount}" else base
        }
        Text(
            text = countsLine,
            color = if (section.totalCount == 0) AppMuted else WeedText,
            style = AppText.body,
        )
    }
}
