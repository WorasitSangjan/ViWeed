package com.paperweed.weedscanner.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.paperweed.weedscanner.measure.*
import com.paperweed.weedscanner.measure.UnderVineZone
import com.paperweed.weedscanner.reference.*
import com.paperweed.weedscanner.ui.theme.WeedOverlaySurface
import com.paperweed.weedscanner.ui.theme.WeedVideoBackground
import com.paperweed.weedscanner.ui.theme.WeedZoneLine
import com.paperweed.weedscanner.ui.theme.WeedZoneShade
import kotlin.math.abs

// The line yellow matches the lines drawn in the detected video (VideoFrameAnalyzer).
private val ZoneLine = WeedZoneLine
private val OutsideShade = WeedZoneShade

/**
 * The two under-vine lines over a portrait picture (live preview or a video frame) shown with crop-to-fill
 * ([cropToFill], like the camera preview) or fit ([cropToFill] = false, like a frame image with letterboxing).
 * [sourceAspect] = picture width / height (9:16 video = 0.5625). Lines are stored as shares of the PICTURE height,
 * so they mean the same rows in the recorded video whatever the screen shape.
 * Editable: drag either line (the nearer one moves). Shaded parts are what the analysis ignores.
 */
@Composable
internal fun UnderVineZoneOverlay(
    zone: UnderVineZone,
    modifier: Modifier = Modifier,
    editable: Boolean = false,
    shade: Boolean = true,
    cropToFill: Boolean = true,
    sourceAspect: Float = 9f / 16f,
    showLabels: Boolean = true,
    onZoneChange: (UnderVineZone) -> Unit = {},
) {
    val measurer = rememberTextMeasurer()
    val labelStyle = AppText.sectionLabel.copy(color = ZoneLine)
    val current by rememberUpdatedState(zone)
    val change by rememberUpdatedState(onZoneChange)
    BoxWithConstraints(modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val viewW = with(density) { maxWidth.toPx() }
        val viewH = with(density) { maxHeight.toPx() }
        // Where the picture's top and bottom edges land on screen.
        val pictureH = if (cropToFill) maxOf(viewH, viewW / sourceAspect) else minOf(viewH, viewW / sourceAspect)
        val pictureTop = (viewH - pictureH) / 2f
        fun toScreen(share: Float) = pictureTop + share * pictureH
        fun toShare(y: Float) = ((y - pictureTop) / pictureH).coerceIn(0f, 1f)
        var dragging by remember { mutableStateOf<Int?>(null) } // 0 = top line, 1 = bottom line
        val touch = Modifier.pointerInput(editable, pictureTop, pictureH) {
            if (!editable) return@pointerInput
            detectDragGestures(
                onDragStart = { start ->
                    val dTop = abs(start.y - toScreen(current.top))
                    val dBottom = abs(start.y - toScreen(current.bottom))
                    dragging = if (dTop <= dBottom) 0 else 1
                },
                onDragEnd = { dragging = null },
                onDragCancel = { dragging = null },
            ) { pointer, _ ->
                pointer.consume() // the page must not scroll while a line is dragged
                val share = toShare(pointer.position.y)
                val z = current
                val next = if (dragging == 0) z.copy(top = share.coerceAtMost(z.bottom - UnderVineZone.MinHeightShare))
                else z.copy(bottom = share.coerceAtLeast(z.top + UnderVineZone.MinHeightShare))
                if (next.isValid) change(next)
            }
        }
        Canvas(Modifier.fillMaxSize().then(touch).testTag(if (editable) "under-vine-zone-editor" else "under-vine-zone")) {
            val topY = toScreen(zone.top)
            val bottomY = toScreen(zone.bottom)
            if (shade) {
                drawRect(OutsideShade, Offset(0f, 0f), Size(size.width, topY.coerceAtLeast(0f)))
                drawRect(OutsideShade, Offset(0f, bottomY), Size(size.width, (size.height - bottomY).coerceAtLeast(0f)))
            }
            val stroke = if (editable) 4.dp.toPx() else 2.dp.toPx()
            val dash = if (editable) null else PathEffect.dashPathEffect(floatArrayOf(18f, 12f))
            listOf(topY to "Zone top", bottomY to "Zone bottom").forEachIndexed { index, (y, label) ->
                drawLine(ZoneLine, Offset(0f, y), Offset(size.width, y), stroke, pathEffect = dash)
                if (editable) {
                    val handle = 14.dp.toPx() * if (dragging == index) 1.3f else 1f
                    drawCircle(ZoneLine, handle, Offset(size.width - 40.dp.toPx(), y))
                    drawCircle(WeedVideoBackground, handle, Offset(size.width - 40.dp.toPx(), y), style = Stroke(2.dp.toPx()))
                }
                if (!showLabels) return@forEachIndexed
                // Yellow text straight on a picture is unreadable over straw and soil, so each label sits on a dark plate.
                val text = measurer.measure(label, labelStyle)
                val padX = AppSpace.S.toPx()
                val padY = AppSpace.Xxs.toPx()
                val plateH = text.size.height + 2 * padY
                val plateY = (if (index == 0) y - plateH - AppSpace.Xs.toPx() else y + AppSpace.Xs.toPx())
                    .coerceIn(0f, (size.height - plateH).coerceAtLeast(0f))
                drawRoundRect(WeedOverlaySurface, Offset(AppSpace.S.toPx(), plateY), Size(text.size.width + 2 * padX, plateH),
                    CornerRadius(AppSpace.Xs.toPx()))
                drawText(text, topLeft = Offset(AppSpace.S.toPx() + padX, plateY + padY))
            }
        }
    }
}
