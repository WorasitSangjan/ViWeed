package com.paperweed.weedscanner.ui.theme

import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = WeedPrimary,
    secondary = WeedSecondary,
    tertiary = WeedWarning,
    background = WeedBackground,
    surface = WeedSurface,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = WeedSurface,
    onBackground = WeedText,
    onSurface = WeedText,

    primaryContainer = WeedSelectedContainer,
    onPrimaryContainer = WeedPrimary,
    secondaryContainer = WeedSelectedContainer,
    onSecondaryContainer = WeedPrimary,
    tertiaryContainer = WeedWarningContainer,
    onTertiaryContainer = WeedWarning,
    surfaceVariant = WeedSurfaceVariant,
    onSurfaceVariant = WeedMutedText,
    surfaceTint = WeedPrimary,
    surfaceDim = WeedDisabledContainer,
    surfaceBright = WeedSurface,
    surfaceContainerLowest = WeedSurface,
    surfaceContainerLow = WeedBackground,
    surfaceContainer = WeedSurfaceVariant,
    surfaceContainerHigh = WeedSurfaceVariant,
    surfaceContainerHighest = WeedDisabledContainer,
    outline = WeedOutline,
    outlineVariant = WeedOutlineVariant,
    error = WeedError,
    onError = WeedSurface,
    errorContainer = WeedErrorContainer,
    onErrorContainer = WeedError,
    inverseSurface = WeedText,
    inverseOnSurface = WeedSurface,
    inversePrimary = WeedInversePrimary,
)

/** ViWeed runs light only: it is used outdoors in daylight (see DESIGN.md). */
@Composable
fun WeedScannerTheme(content: @Composable () -> Unit) {
    val colorScheme = LightColorScheme

    CompositionLocalProvider(
        LocalContentColor provides colorScheme.onSurface,
        LocalTextSelectionColors provides TextSelectionColors(
            handleColor = colorScheme.primary,
            backgroundColor = colorScheme.primary.copy(alpha = 0.18f),
        ),
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content,
        )
    }
}
