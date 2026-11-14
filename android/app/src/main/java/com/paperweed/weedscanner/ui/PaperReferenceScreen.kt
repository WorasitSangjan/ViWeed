package com.paperweed.weedscanner.ui

import com.paperweed.weedscanner.toFovSourceLabel
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.paperweed.weedscanner.A4Paper
import com.paperweed.weedscanner.GroundReferenceResult
import com.paperweed.weedscanner.ImagePoint
import com.paperweed.weedscanner.LetterPaper
import com.paperweed.weedscanner.ReferenceSize
import com.paperweed.weedscanner.SavedRowVideo
import com.paperweed.weedscanner.TiltTimeline
import com.paperweed.weedscanner.ml.PaperFinder
import com.paperweed.weedscanner.paperReference
import com.paperweed.weedscanner.recordedSensorTilt
import com.paperweed.weedscanner.sensorTiltNear
import com.paperweed.weedscanner.solveGroundReference
import com.paperweed.weedscanner.withPaperReference
import com.paperweed.weedscanner.withoutPaperReference
import com.paperweed.weedscanner.MeasurementUnits
import com.paperweed.weedscanner.ui.theme.WeedError
import com.paperweed.weedscanner.ui.theme.WeedMutedText
import com.paperweed.weedscanner.ui.theme.WeedOutlineVariant
import com.paperweed.weedscanner.ui.theme.WeedOverlayWarning
import com.paperweed.weedscanner.ui.theme.WeedPrimary
import com.paperweed.weedscanner.ui.theme.WeedSecondary
import com.paperweed.weedscanner.ui.theme.WeedText
import com.paperweed.weedscanner.ui.theme.WeedVideoBackground
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val StripMillis = 15_000L
private const val StripStepMillis = 500L
private const val CentimetersPerInch = 2.54

private enum class SizeChoice { Letter, A4, Custom }

@Composable
internal fun PaperReferenceScreen(
    video: SavedRowVideo?,
    onBack: () -> Unit,
    onSave: (SavedRowVideo) -> Unit,
    onEditSetup: (SavedRowVideo) -> Unit = {},
) {
    AppScreen {
        AppBackButton(onBack)
        AppScreenTitle("Paper reference")
        if (video == null) {
            AppCard { ExplainerText("Open Video and tap Detect on a saved row video.") }
            return@AppScreen
        }
        PaperReferenceContent(video, onSave, onEditSetup)
    }
}

@Composable
private fun PaperReferenceContent(video: SavedRowVideo, onSave: (SavedRowVideo) -> Unit, onEditSetup: (SavedRowVideo) -> Unit) {
    val units = LocalMeasurementUnits.current
    val existing = remember(video.id) { video.metadata.paperReference() }
    val thumbnails = remember(video.filePath) { mutableStateListOf<Pair<Long, ImageBitmap>>() }
    var stripError by remember(video.filePath) { mutableStateOf<String?>(null) }
    var selectedMillis by remember(video.id) { mutableStateOf(existing?.frameTimeMillis ?: 0L) }
    var frame by remember(video.filePath) { mutableStateOf<Bitmap?>(null) }
    val corners = remember(video.id) { mutableStateListOf<ImagePoint>().apply { existing?.corners?.let { addAll(it) } } }
    var restoredFrame by remember(video.id) { mutableStateOf(existing?.frameTimeMillis) }
    var sizeChoice by remember(video.id) {
        mutableStateOf(when (existing?.sizeName) {
            null, LetterPaper.name -> SizeChoice.Letter
            A4Paper.name -> SizeChoice.A4
            else -> SizeChoice.Custom
        })
    }
    var customShort by remember(video.id) {
        mutableStateOf(existing?.takeIf { sizeChoice == SizeChoice.Custom }?.shortSideMeters?.toInputLength(units).orEmpty())
    }
    var customLong by remember(video.id) {
        mutableStateOf(existing?.takeIf { sizeChoice == SizeChoice.Custom }?.longSideMeters?.toInputLength(units).orEmpty())
    }
    var sensorTiltAtFrame by remember(video.id) { mutableStateOf<Double?>(null) }
    // Paper found automatically: frame time -> corners. Corners came from the finder until the user edits them.
    val found = remember(video.filePath) { androidx.compose.runtime.mutableStateMapOf<Long, List<ImagePoint>>() }
    var searching by remember(video.filePath) { mutableStateOf(true) }
    var cornersFromFinder by remember(video.id) { mutableStateOf(false) }

    LaunchedEffect(video.filePath) {
        withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            val timeline = TiltTimeline.load(video.filePath)
            val hFovNow = video.metadata.horizontalFovDegrees.toDoubleOrNull()
            val vFovNow = video.metadata.verticalFovDegrees.toDoubleOrNull()
            val sizeNow = when (sizeChoice) { SizeChoice.A4 -> A4Paper; else -> LetterPaper }
            var bestMismatch = Double.MAX_VALUE
            var bestTime: Long? = null
            try {
                retriever.setDataSource(video.filePath)
                val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                var time = 0L
                while (time <= minOf(duration, StripMillis)) {
                    val bitmap = retriever.getFrameAtTime(time * 1000, MediaMetadataRetriever.OPTION_CLOSEST)
                    if (bitmap != null) {
                        // Keep a find only when it fits the paper size for this camera (same check as manual taps).
                        val candidate = PaperFinder.find(bitmap)
                        val fit = if (candidate != null && hFovNow != null && vFovNow != null) solveGroundReference(
                            candidate, bitmap.width, bitmap.height, hFovNow, vFovNow, sizeNow,
                            timeline?.tiltAt(time, windowMillis = 500L),
                        ) else null
                        if (candidate != null && fit != null && fit.shapeMismatchPercent <= 10.0) {
                            val at = time
                            withContext(Dispatchers.Main) { found[at] = candidate }
                            if (fit.shapeMismatchPercent < bestMismatch) {
                                bestMismatch = fit.shapeMismatchPercent
                                bestTime = at
                            }
                        }
                        val thumbHeight = 160
                        val thumbWidth = (thumbHeight * bitmap.width / bitmap.height.toFloat()).toInt().coerceAtLeast(1)
                        val thumb = Bitmap.createScaledBitmap(bitmap, thumbWidth, thumbHeight, true).asImageBitmap()
                        bitmap.recycle()
                        val at = time
                        withContext(Dispatchers.Main) { thumbnails += at to thumb }
                    }
                    time += StripStepMillis
                }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) { stripError = "Could not read this video's frames." }
            } finally {
                runCatching { retriever.release() }
            }
            withContext(Dispatchers.Main) {
                searching = false
                val at = bestTime
                // Pre-select the best find unless the user already has corners or a saved reference.
                if (at != null && existing == null && corners.isEmpty()) {
                    found[at]?.let {
                        restoredFrame = at
                        selectedMillis = at
                        corners.addAll(it)
                        cornersFromFinder = true
                    }
                }
            }
        }
    }
    LaunchedEffect(video.filePath, selectedMillis) {
        frame = null
        frame = withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(video.filePath)
                retriever.getFrameAtTime(selectedMillis * 1000, MediaMetadataRetriever.OPTION_CLOSEST)
            } catch (_: Exception) {
                null
            } finally {
                runCatching { retriever.release() }
            }
        }
        sensorTiltAtFrame = withContext(Dispatchers.IO) { sensorTiltNear(video.filePath, selectedMillis) }
            ?: video.metadata.recordedSensorTilt()?.measuredDegrees?.toDoubleOrNull()
    }

    AppCard(title = "1. Pick a frame") {
        ExplainerText("These are the first 15 seconds of the video, one frame every half second. Pick one where the paper lies flat and all 4 corners show.")
        when {
            stripError != null -> Text(stripError!!, color = WeedError, style = AppText.label)
            thumbnails.isEmpty() -> ExplainerText("Loading frames…")
            searching -> ExplainerText("Looking for the paper…")
            found.isNotEmpty() -> ExplainerText("Paper found in ${found.size} frame${if (found.size == 1) "" else "s"} (marked \u201cpaper\u201d).")
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(AppSpace.S)) {
            items(thumbnails, key = { it.first }) { (time, image) ->
                val selected = time == selectedMillis
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        image, contentDescription = "Frame at ${formatSeconds(time)}",
                        modifier = Modifier.height(96.dp).aspectRatio(image.width / image.height.toFloat())
                            .clip(RoundedCornerShape(6.dp))
                            .border(if (selected) 3.dp else 1.dp, if (selected) WeedSecondary else WeedOutlineVariant, RoundedCornerShape(6.dp))
                            .clickable(role = Role.Button) {
                                if (time != selectedMillis) {
                                    selectedMillis = time
                                    if (restoredFrame != time) {
                                        corners.clear()
                                        found[time]?.let { corners.addAll(it) }
                                        cornersFromFinder = found[time] != null
                                    }
                                }
                            },
                    )
                    Text(formatSeconds(time), color = if (selected) WeedText else WeedMutedText, style = AppText.label)
                    if (found.containsKey(time)) Text("paper", color = WeedSecondary, style = AppText.label, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    AppCard(title = "2. Tap the 4 corners") {
        ExplainerText("Tap each corner of the paper. Drag a point to adjust it; a magnifier shows while you drag.")
        val current = frame
        if (current == null) {
            ExplainerText("Loading frame…")
        } else {
            if (cornersFromFinder && corners.size == 4) {
                Text("Found automatically. Check each corner; drag any that are off.", color = WeedText, style = AppText.body)
            }
            CornerPicker(current, corners, onEdit = { restoredFrame = null; cornersFromFinder = false })
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Corners: ${corners.size} of 4", Modifier.weight(1f), color = WeedText, style = AppText.body)
                if (corners.isNotEmpty()) AppPillButton("Clear corners", { corners.clear(); restoredFrame = null; cornersFromFinder = false })
            }
        }
    }

    AppCard(title = "3. Paper size") {
        // Standard sheet sizes, shown in the units chosen in Setup.
        SizeChoiceRow(LetterPaper.labelIn(units), sizeChoice == SizeChoice.Letter) { sizeChoice = SizeChoice.Letter }
        SizeChoiceRow(A4Paper.labelIn(units), sizeChoice == SizeChoice.A4) { sizeChoice = SizeChoice.A4 }
        SizeChoiceRow("Other flat board", sizeChoice == SizeChoice.Custom) { sizeChoice = SizeChoice.Custom }
        if (sizeChoice == SizeChoice.Custom) {
            val unit = if (units == MeasurementUnits.US) "in" else "cm"
            AdaptivePair(first = { m ->
                SetupField("Short side ($unit)", customShort, { customShort = it }, m, KeyboardType.Decimal)
            }, second = { m ->
                SetupField("Long side ($unit)", customLong, { customLong = it }, m, KeyboardType.Decimal)
            })
        }
    }

    val size: ReferenceSize? = when (sizeChoice) {
        SizeChoice.Letter -> LetterPaper
        SizeChoice.A4 -> A4Paper
        SizeChoice.Custom -> {
            val a = customShort.toMetersOrNull(units)
            val b = customLong.toMetersOrNull(units)
            if (a != null && b != null) ReferenceSize("Board ${customShort.trim()} × ${customLong.trim()} ${if (units == MeasurementUnits.US) "in" else "cm"}",
                minOf(a, b), maxOf(a, b)) else null
        }
    }
    val hFov = video.metadata.horizontalFovDegrees.toDoubleOrNull()
    val vFov = video.metadata.verticalFovDegrees.toDoubleOrNull()
    val current = frame
    val result: GroundReferenceResult? = if (current != null && corners.size == 4 && size != null && hFov != null && vFov != null) {
        solveGroundReference(corners.toList(), current.width, current.height, hFov, vFov, size, sensorTiltAtFrame)
    } else null

    AppCard(title = "4. Result") {
        when {
            hFov == null || vFov == null -> {
                Text("This video has no camera field of view, which the measurement needs. Choose the phone model that recorded the video to set it.",
                    color = WeedError, style = AppText.body)
                AppPillButton("Choose phone model", { onEditSetup(video) })
            }
            corners.size < 4 -> ExplainerText("Tap all 4 corners to measure the camera height.")
            size == null -> Text("Enter both sides of the board.", color = WeedError, style = AppText.body)
            result == null -> Text("These corners do not fit a flat rectangle of this size. Check each corner and the paper size.", color = WeedError, style = AppText.body)
            else -> PaperResult(video, result, units)
        }
        // The result depends on the field of view, so show which one is used and let it be changed.
        if (hFov != null && vFov != null) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.S),
            verticalAlignment = Alignment.CenterVertically) {
            Text("Field of view: ${hFov.toInt()}° × ${vFov.toInt()}° (${video.metadata.fovSource.toFovSourceLabel()}), from the phone model that recorded the video",
                Modifier.weight(1f), color = WeedText, style = AppText.label)
            AppPillButton("Change", { onEditSetup(video) })
        }
    }

    AppPrimaryButton("Use for this video", enabled = result != null && current != null && size != null, onClick = {
        val r = result ?: return@AppPrimaryButton
        val f = current ?: return@AppPrimaryButton
        val s = size ?: return@AppPrimaryButton
        onSave(video.copy(metadata = video.metadata.withPaperReference(r, s, selectedMillis, corners.toList(), f.width, f.height)))
    })
    if (existing != null) {
        Text("Remove paper reference", Modifier.clickable(role = Role.Button) {
            onSave(video.copy(metadata = video.metadata.withoutPaperReference()))
        }.padding(vertical = AppSpace.Xs), color = WeedError, style = AppText.button)
    }
}

@Composable
private fun PaperResult(video: SavedRowVideo, result: GroundReferenceResult, units: MeasurementUnits) {
    Column(verticalArrangement = Arrangement.spacedBy(AppSpace.S)) {
        AppValuePairs(
            "Camera height", units.length(result.heightMeters),
            "Camera tilt", String.format(Locale.US, "%.1f°", result.tiltDegrees),
        )
        ExplainerText(
            if (result.tiltFromSensor) "Tilt from the phone sensor at this frame; height from the paper."
            else "Height and tilt from the paper. This video has no phone sensor tilt, so the tilt is less exact."
        )
        val previous = video.metadata.paperReference()?.let { it.previousHeightMeters to it.previousTiltDegrees }
            ?: (video.metadata.cameraHeightMeters to video.metadata.tiltDegrees)
        ExplainerText("Setup before: height ${units.length(previous.first.toDoubleOrNull())}, tilt ${previous.second.ifBlank { "not set" }}${if (previous.second.isBlank()) "" else "°"}.")
        if (result.shapeMismatchPercent > 10.0) {
            Text("The corners do not match the paper size well (up to ${result.shapeMismatchPercent.toInt()}% off). Check each corner and the paper size.",
                color = WeedError, style = AppText.body)
        }
        val paperTilt = result.paperTiltDegrees
        if (result.tiltFromSensor && paperTilt != null && abs(paperTilt - result.tiltDegrees) > 5.0) {
            Text("The paper suggests a tilt of ${paperTilt.toInt()}°, the phone sensor ${result.tiltDegrees.toInt()}°. Check the corners.",
                color = WeedError, style = AppText.body)
        }
    }
}

@Composable
private fun SizeChoiceRow(label: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(selected = selected, role = Role.RadioButton, onClick = onSelect),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = WeedSecondary))
        Text(label, Modifier.padding(start = AppSpace.S), color = WeedText, style = AppText.body)
    }
}

/** The selected frame with tappable, draggable corner points and a magnifier while dragging. */
@Composable
private fun CornerPicker(frame: Bitmap, corners: MutableList<ImagePoint>, onEdit: () -> Unit) {
    val image = remember(frame) { frame.asImageBitmap() }
    var viewSize by remember { mutableStateOf(IntSize.Zero) }
    var dragging by remember { mutableStateOf<Int?>(null) }
    val density = LocalDensity.current
    val grabRadius = with(density) { 36.dp.toPx() }
    val loupeSize = with(density) { 120.dp.toPx() }
    val scale = if (viewSize.width > 0) frame.width / viewSize.width.toFloat() else 1f

    Box(
        Modifier.fillMaxWidth().aspectRatio(frame.width / frame.height.toFloat())
            .clip(RoundedCornerShape(8.dp))
            .onSizeChanged { viewSize = it }
            .pointerInput(frame, corners.size, viewSize) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val nearest = corners.indices.minByOrNull {
                        hypot(corners[it].x / scale - down.position.x, corners[it].y / scale - down.position.y)
                    }?.takeIf {
                        hypot(corners[it].x / scale - down.position.x, corners[it].y / scale - down.position.y) <= grabRadius
                    }
                    if (nearest != null) {
                        down.consume()
                        dragging = nearest
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            val delta = change.positionChange()
                            change.consume()
                            val p = corners[nearest]
                            corners[nearest] = ImagePoint(
                                (p.x + delta.x * scale).coerceIn(0.0, frame.width.toDouble()),
                                (p.y + delta.y * scale).coerceIn(0.0, frame.height.toDouble()),
                            )
                            onEdit()
                        }
                        dragging = null
                    } else if (corners.size < 4) {
                        val up = waitForUpOrCancellation()
                        if (up != null) {
                            corners += ImagePoint(up.position.x * scale.toDouble(), up.position.y * scale.toDouble())
                            onEdit()
                        }
                    }
                }
            },
    ) {
        Image(image, contentDescription = "Selected frame", Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
        Canvas(Modifier.fillMaxSize()) {
            val points = corners.map { Offset((it.x / scale).toFloat(), (it.y / scale).toFloat()) }
            if (points.size >= 2) {
                val path = Path().apply {
                    moveTo(points[0].x, points[0].y)
                    ordered(points).forEach { lineTo(it.x, it.y) }
                    if (points.size == 4) close()
                }
                drawPath(path, WeedOverlayWarning, style = Stroke(width = 2.dp.toPx()))
            }
            points.forEachIndexed { i, p ->
                drawCircle(WeedVideoBackground, radius = 9.dp.toPx(), center = p)
                drawCircle(if (dragging == i) WeedOverlayWarning else WeedPrimary.copy(alpha = 1f), radius = 7.dp.toPx(), center = p)
                drawCircle(WeedOverlayWarning, radius = 1.5.dp.toPx(), center = p)
            }
            val active = dragging?.let { corners.getOrNull(it) }
            if (active != null) {
                // Magnifier: 3x of the full-resolution frame around the point, in the opposite top corner.
                val zoomSourceSize = (loupeSize * scale / 3f).toInt().coerceAtLeast(8)
                val srcX = (active.x - zoomSourceSize / 2).toInt().coerceIn(0, (frame.width - zoomSourceSize).coerceAtLeast(0))
                val srcY = (active.y - zoomSourceSize / 2).toInt().coerceIn(0, (frame.height - zoomSourceSize).coerceAtLeast(0))
                val onLeft = active.x / scale > size.width / 2
                val dst = Offset(if (onLeft) 8.dp.toPx() else size.width - loupeSize - 8.dp.toPx(), 8.dp.toPx())
                drawImage(image, IntOffset(srcX, srcY), IntSize(zoomSourceSize, zoomSourceSize),
                    IntOffset(dst.x.toInt(), dst.y.toInt()), IntSize(loupeSize.toInt(), loupeSize.toInt()))
                drawRect(WeedOverlayWarning, dst, Size(loupeSize, loupeSize), style = Stroke(width = 2.dp.toPx()))
                // Crosshair at the point's position inside the magnifier.
                val cx = dst.x + ((active.x - srcX) / zoomSourceSize * loupeSize).toFloat()
                val cy = dst.y + ((active.y - srcY) / zoomSourceSize * loupeSize).toFloat()
                drawLine(WeedOverlayWarning, Offset(cx - 12.dp.toPx(), cy), Offset(cx + 12.dp.toPx(), cy), 1.5.dp.toPx())
                drawLine(WeedOverlayWarning, Offset(cx, cy - 12.dp.toPx()), Offset(cx, cy + 12.dp.toPx()), 1.5.dp.toPx())
            }
        }
    }
}

/** Points after the first, in order around their centre so the outline does not cross itself. */
private fun ordered(points: List<Offset>): List<Offset> {
    val cx = points.map { it.x }.average().toFloat()
    val cy = points.map { it.y }.average().toFloat()
    val sorted = points.sortedBy { kotlin.math.atan2(it.y - cy, it.x - cx) }
    val start = sorted.indexOf(points[0])
    return List(sorted.size - 1) { sorted[(start + 1 + it) % sorted.size] }
}

private fun formatSeconds(millis: Long) = String.format(Locale.US, "%.1f s", millis / 1000.0)

private fun Double.toInputLength(units: MeasurementUnits): String {
    val value = if (units == MeasurementUnits.US) this * 100 / CentimetersPerInch else this * 100
    return String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
}

private fun String.toMetersOrNull(units: MeasurementUnits): Double? {
    val value = trim().toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 && it < 1000.0 } ?: return null
    return if (units == MeasurementUnits.US) value * CentimetersPerInch / 100 else value / 100
}

private fun com.paperweed.weedscanner.ReferenceSize.labelIn(units: MeasurementUnits): String {
    val paper = name.substringBefore(" (")
    return if (units == MeasurementUnits.US) String.format(Locale.US, "%s (%.1f × %.1f in)", paper,
        shortSideMeters * 100 / CentimetersPerInch, longSideMeters * 100 / CentimetersPerInch)
    else String.format(Locale.US, "%s (%.1f × %.1f cm)", paper, shortSideMeters * 100, longSideMeters * 100)
}
