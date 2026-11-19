package com.paperweed.weedscanner.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.paperweed.weedscanner.CameraStatus
import com.paperweed.weedscanner.CommonPhoneCameraPresets
import com.paperweed.weedscanner.PhonePresetFovNote
import com.paperweed.weedscanner.R
import com.paperweed.weedscanner.RecordingVideoMode
import com.paperweed.weedscanner.RowMetadata
import com.paperweed.weedscanner.effectiveHorizontalFovDeg
import com.paperweed.weedscanner.effectiveVerticalFovDeg
import com.paperweed.weedscanner.measure.*
import com.paperweed.weedscanner.measure.formatFovDegrees
import com.paperweed.weedscanner.measure.rearCameraDownwardTiltDegrees
import com.paperweed.weedscanner.measure.withRecordingMode
import com.paperweed.weedscanner.toFovSourceLabel
import com.paperweed.weedscanner.ui.theme.WeedBackground
import com.paperweed.weedscanner.ui.theme.WeedError
import com.paperweed.weedscanner.ui.theme.WeedOutlineVariant
import com.paperweed.weedscanner.ui.theme.WeedSelectedContainer
import com.paperweed.weedscanner.ui.theme.WeedSurface
import com.paperweed.weedscanner.ui.theme.WeedText
import com.paperweed.weedscanner.ui.theme.WeedWarning
import kotlinx.coroutines.delay

// The setup photo guide (slides) and the tilt sketch viewer it opens. (split from SetupScreens.kt on 2026-11-17)

internal data class GuideSlide(
    val imageRes: Int,
    val title: String,
    val detail: String,
    val description: String,
)

@Composable
internal fun SetupGuideCarousel() {
    val slides = listOf(
        GuideSlide(
            imageRes = R.drawable.atv_phone_mount,
            title = stringResource(R.string.setup_atv_mount),
            detail = stringResource(R.string.setup_phone_fixed_on_the_rear),
            description = stringResource(R.string.setup_phone_mounted_on_rear_atv),
        ),
        GuideSlide(
            imageRes = R.drawable.atv_height_tilt,
            title = stringResource(R.string.setup_height_and_tilt),
            detail = stringResource(R.string.setup_height_is_lens_to_ground),
            description = stringResource(R.string.setup_camera_height_and_tilt_reference),
        ),
        GuideSlide(
            imageRes = R.drawable.camera_tilt_guide,
            title = stringResource(R.string.setup_camera_tilt),
            detail = stringResource(R.string.setup_the_downward_camera_angle_from),
            description = stringResource(R.string.setup_camera_tilt_sketch_level_reference),
        ),
    )
    val pagerState = rememberPagerState(pageCount = { slides.size })
    var showSketch by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(AppSpace.S)) {
        HorizontalPager(state = pagerState) { page ->
            val slide = slides[page]
            Card(
                shape = RoundedCornerShape(AppSpace.InnerRadius),
                colors = CardDefaults.cardColors(containerColor = WeedBackground),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                    Image(
                        painter = painterResource(slide.imageRes),
                        contentDescription = slide.description,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                            .then(if (slide.imageRes == R.drawable.camera_tilt_guide) {
                                Modifier.clickable(onClickLabel = stringResource(R.string.setup_open_tilt_sketch)) { showSketch = true }
                            } else Modifier),
                        contentScale = if (slide.imageRes == R.drawable.camera_tilt_guide) ContentScale.Fit
                        else ContentScale.FillBounds,
                    )
                    Column(
                        modifier = Modifier.padding(horizontal = AppSpace.M, vertical = AppSpace.S),
                        verticalArrangement = Arrangement.spacedBy(AppSpace.Xxs),
                    ) {
                        Text(
                            text = slide.title,
                            color = WeedText,
                            style = AppText.cardTitle,
                        )
                        Text(
                            text = slide.detail,
                            color = AppMuted,
                            style = AppText.label,
                        )
                    }
                }
            }
        }
        AppPagerDots(slides.size, pagerState.currentPage)
    }
    if (showSketch) TiltSketchViewer(onDismiss = { showSketch = false })
}

@Composable
private fun TiltSketchViewer(onDismiss: () -> Unit) {
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    val transform = rememberTransformableState { zoomChange, panChange, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 5f)
        val maxX = viewport.width * (scale - 1f) / 2f
        val maxY = viewport.height * (scale - 1f) / 2f
        val proposed = offset + panChange
        offset = Offset(proposed.x.coerceIn(-maxX, maxX), proposed.y.coerceIn(-maxY, maxY))
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(WeedSurface).statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = AppSpace.L),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.app_style_back), color = AppLink, style = AppText.button) }
                Text(stringResource(R.string.setup_camera_tilt), color = WeedText, style = AppText.cardTitle)
                TextButton(onClick = { scale = 1f; offset = Offset.Zero }) { Text(stringResource(R.string.setup_reset_zoom), color = AppLink, style = AppText.button) }
            }
            Box(Modifier.weight(1f).fillMaxWidth().clipToBounds().onSizeChanged { viewport = it }.transformable(transform)) {
                Image(
                    painterResource(R.drawable.camera_tilt_guide),
                    contentDescription = stringResource(R.string.setup_camera_tilt_sketch_pinch_to),
                    modifier = Modifier.fillMaxSize().graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    },
                    contentScale = ContentScale.Fit,
                )
            }
        }
    }
}
