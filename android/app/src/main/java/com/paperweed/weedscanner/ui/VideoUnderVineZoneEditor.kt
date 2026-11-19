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
import androidx.compose.ui.res.stringResource
import com.paperweed.weedscanner.R
import com.paperweed.weedscanner.SavedRowVideo
import com.paperweed.weedscanner.measure.*
import com.paperweed.weedscanner.measure.UnderVineZone
import com.paperweed.weedscanner.measure.underVineZoneOrNull
import com.paperweed.weedscanner.ml.ZoneFollower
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
    Column(verticalArrangement = Arrangement.spacedBy(AppSpace.S)) {
        val current = draft
        ExplainerText(when {
            current == null -> stringResource(R.string.video_under_vine_zone_now_whole_picture_so_weeds)
            else -> stringResource(R.string.video_under_vine_zone_drag_the_yellow_lines_to)
        })
        if (current != null) {
            Text("Frame to draw on: ${formatClock((pickedShare * durationMs).toLong())}", color = WeedText,
                style = AppText.sectionLabel)
            Slider(pickedShare, { pickedShare = it }, onValueChangeFinished = { loadedShare = pickedShare },
                modifier = Modifier.testTag("under-vine-frame-slider"),
                colors = SliderDefaults.colors(thumbColor = AppLink, activeTrackColor = AppLink))
            ExplainerText(stringResource(R.string.video_under_vine_zone_pick_a_frame_inside_the))
        }
        val bitmap = frame
        if (bitmap == null) {
            ExplainerText(stringResource(R.string.video_under_vine_zone_loading_a_frame_of_this))
        } else {
            val aspect = bitmap.width.toFloat() / bitmap.height
            Box(Modifier.fillMaxWidth(0.75f).align(Alignment.CenterHorizontally).aspectRatio(aspect)
                .testTag("video-under-vine-zone")) {
                Image(bitmap.asImageBitmap(), contentDescription = stringResource(R.string.video_under_vine_zone_frame_of_this_video),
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
            Text(stringResource(R.string.video_under_vine_zone_check_across_the_whole_video), color = WeedText, style = AppText.sectionLabel)
            Row(Modifier.fillMaxWidth().testTag("under-vine-check-strip"), horizontalArrangement = Arrangement.spacedBy(AppSpace.Xs)) {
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
                null -> stringResource(R.string.video_under_vine_zone_checking_whether_the_lines_can)
                true -> stringResource(R.string.video_under_vine_zone_the_lines_follow_the_zone)
                false -> stringResource(R.string.video_under_vine_zone_the_zone_looks_too_similar)
            }, color = WeedText, style = AppText.label, modifier = Modifier.fillMaxWidth().testTag("under-vine-follow-note"))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.S),
            verticalAlignment = Alignment.CenterVertically) {
            if (current == null) AppPillButton(stringResource(R.string.video_under_vine_zone_set_lines), { draft = UnderVineZone.Default },
                Modifier.testTag("set-under-vine-lines"))
            else AppPrimaryButton(stringResource(R.string.video_under_vine_zone_save_lines), {
                // Keep the look of the frame the lines were drawn on, so the analysis can follow the zone.
                val drawn = frame
                onSave(if (drawn == null) current else current.copy(referenceProfile = ZoneFollower.encode(ZoneFollower.profile(drawn))))
            }, Modifier.weight(1f).testTag("save-under-vine-lines"))
            AppPillButton(stringResource(R.string.video_under_vine_zone_use_whole_picture), { onSave(null) }, Modifier.testTag("use-whole-picture"))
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
        AppScreenTitle(stringResource(R.string.video_under_vine_lines), overline = stringResource(R.string.paper_reference_prepare_this_video))
        if (video == null) {
            AppCard { ExplainerText(stringResource(R.string.video_open_video_and_tap_detect)) }
            return@AppScreen
        }
        AppCard { VideoUnderVineZoneEditor(video) { zone -> onSave(video, zone) } }
    }
}
