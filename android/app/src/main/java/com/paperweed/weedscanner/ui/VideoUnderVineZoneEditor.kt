package com.paperweed.weedscanner.ui

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.paperweed.weedscanner.SavedRowVideo
import com.paperweed.weedscanner.UnderVineZone
import com.paperweed.weedscanner.underVineZoneOrNull
import com.paperweed.weedscanner.ml.ZoneFollower
import com.paperweed.weedscanner.ui.theme.WeedMutedText
import com.paperweed.weedscanner.ui.theme.WeedPrimary
import com.paperweed.weedscanner.ui.theme.WeedText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val CheckFrames = 6

/**
 * Under-vine lines for one video (2026-11-13). The start and end of a drive often show posts or headland grass, so
 * the lines are drawn on a frame the operator picks (slider, starting mid-video), and a strip of frames from across
 * the whole video shows the same lines, to check they still frame the strip as the ATV moves.
 * Save: kept with this video and used for new videos too.
 */
@Composable
internal fun VideoUnderVineZoneEditor(video: SavedRowVideo, onSave: (UnderVineZone?) -> Unit) {
    val saved = video.metadata.underVineZoneOrNull
    // Opened to set lines, so show them straight away (the saved ones, or the starting position).
    var draft by remember(video.id, video.metadata.underVineZone) { mutableStateOf<UnderVineZone?>(saved ?: UnderVineZone.Default) }
    val durationMs = (video.durationSeconds * 1000L).coerceAtLeast(1000L)
    var pickedShare by remember(video.id) { mutableFloatStateOf(0.5f) }
    var loadedShare by remember(video.id) { mutableFloatStateOf(0.5f) }
    val frame by produceState<Bitmap?>(null, video.filePath, loadedShare) {
        value = withContext(Dispatchers.IO) { readFrame(video.filePath, (loadedShare * durationMs).toLong() * 1000L, 720) }
    }
    val strip by produceState<List<Bitmap?>>(emptyList(), video.filePath) {
        value = withContext(Dispatchers.IO) {
            (1..CheckFrames).map { i -> readFrame(video.filePath, durationMs * 1000L * i / (CheckFrames + 1), 160) }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val current = draft
        ExplainerText(when {
            current == null -> "Now: whole picture, so weeds in the driving lane are counted too. Tap Set lines to count under the vines only."
            else -> "Drag the yellow lines to the top and bottom edges of the under-vine zone. Then tap Save lines."
        })
        if (current != null) {
            Text("Frame to draw on: ${formatClock((pickedShare * durationMs).toLong())}", color = WeedText,
                style = AppText.label, fontWeight = FontWeight.SemiBold)
            Slider(pickedShare, { pickedShare = it }, onValueChangeFinished = { loadedShare = pickedShare },
                modifier = Modifier.testTag("under-vine-frame-slider"),
                colors = SliderDefaults.colors(thumbColor = WeedPrimary, activeTrackColor = WeedPrimary))
            ExplainerText("Pick a frame inside the row, not the start or end of the drive.")
        }
        val bitmap = frame
        if (bitmap == null) {
            ExplainerText("Loading a frame of this video...")
        } else {
            val aspect = bitmap.width.toFloat() / bitmap.height
            Box(Modifier.fillMaxWidth(0.75f).align(Alignment.CenterHorizontally).aspectRatio(aspect)
                .testTag("video-under-vine-zone")) {
                Image(bitmap.asImageBitmap(), contentDescription = "Frame of this video",
                    modifier = Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
                if (current != null) UnderVineZoneOverlay(current, editable = true, cropToFill = false,
                    sourceAspect = aspect, onZoneChange = { draft = it })
            }
        }
        // Where the lines would be in each check frame if they follow the zone (same rules as the analysis).
        val follow by produceState<List<ZoneFollower.Placement>?>(null, frame, strip) {
            val drawn = frame
            value = if (drawn == null || strip.isEmpty()) null else withContext(Dispatchers.Default) {
                val reference = ZoneFollower.profile(drawn)
                strip.map { thumb -> thumb?.let { ZoneFollower.align(reference, ZoneFollower.profile(it)) } ?: ZoneFollower.Placement.Drawn }
            }
        }
        val followsZone = follow?.map { it.score }?.sorted()?.let { it[it.size / 2] >= ZoneFollower.FollowVideoScore }
        if (current != null && strip.isNotEmpty()) {
            Text("Check across the whole video", color = WeedText, style = AppText.label, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth().testTag("under-vine-check-strip"), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                strip.forEachIndexed { index, thumb ->
                    val p = follow?.getOrNull(index)?.takeIf { followsZone == true && it.score >= ZoneFollower.MinFrameScore }
                    val shown = if (p == null) current else current.copy(top = p.move(current.top), bottom = p.move(current.bottom))
                    Box(Modifier.weight(1f).aspectRatio(thumb?.let { it.width.toFloat() / it.height } ?: (9f / 16f))) {
                        if (thumb != null) {
                            Image(thumb.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.FillBounds)
                            UnderVineZoneOverlay(shown, cropToFill = false,
                                sourceAspect = thumb.width.toFloat() / thumb.height, showLabels = false)
                        }
                    }
                }
            }
            Text(when (followsZone) {
                null -> "Checking whether the lines can follow the zone..."
                true -> "The lines follow the zone as the ATV moves, as shown above. If they leave the zone in several frames, move them and save again."
                false -> "The zone looks too similar across this video to follow, so the lines stay fixed. If the zone leaves the lines in several frames, widen them a little."
            }, color = WeedText, style = AppText.label, modifier = Modifier.fillMaxWidth().testTag("under-vine-follow-note"))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            if (current == null) AppPillButton("Set lines", { draft = UnderVineZone.Default },
                Modifier.testTag("set-under-vine-lines"))
            else AppPrimaryButton("Save lines", {
                // Keep the look of the frame the lines were drawn on, so the analysis can follow the zone.
                val drawn = frame
                onSave(if (drawn == null) current else current.copy(referenceProfile = ZoneFollower.encode(ZoneFollower.profile(drawn))))
            }, Modifier.weight(1f).testTag("save-under-vine-lines"))
            AppPillButton("Use whole picture", { onSave(null) }, Modifier.testTag("use-whole-picture"))
        }
    }
}

private fun readFrame(path: String, timeUs: Long, maxSide: Int): Bitmap? = runCatching {
    val retriever = MediaMetadataRetriever()
    try {
        retriever.setDataSource(path)
        val full = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC) ?: return null
        val scale = maxSide.toFloat() / maxOf(full.width, full.height)
        if (scale >= 1f) full else Bitmap.createScaledBitmap(full, (full.width * scale).toInt().coerceAtLeast(1),
            (full.height * scale).toInt().coerceAtLeast(1), true).also { if (it !== full) full.recycle() }
    } finally { retriever.release() }
}.getOrNull()

private fun formatClock(ms: Long): String = "%d:%02d".format(ms / 60_000, (ms / 1000) % 60)

/** Its own page (2026-11-13): set the lines, then Save lines or Use whole picture returns to Prepare this video. */
@Composable
internal fun UnderVineLinesScreen(video: SavedRowVideo?, onBack: () -> Unit, onSave: (SavedRowVideo, UnderVineZone?) -> Unit) {
    AppScreen {
        AppBackButton(onBack)
        AppScreenTitle("Under-vine lines", overline = "Prepare this video")
        if (video == null) {
            AppCard { ExplainerText("Open Video and tap Detect on a saved row video.") }
            return@AppScreen
        }
        AppCard { VideoUnderVineZoneEditor(video) { zone -> onSave(video, zone) } }
    }
}
