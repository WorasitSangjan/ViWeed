package com.paperweed.weedscanner.ui.theme

import android.os.Build
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = WeedDarkPrimary,
    secondary = WeedDarkSecondary,
    tertiary = WeedDarkWarning,
    background = Color(0xFF101410),
    surface = Color(0xFF18201A),
    onPrimary = Color(0xFF101410),
    onSecondary = Color(0xFF101410),
    onTertiary = Color(0xFF101410),
    onBackground = Color(0xFFF4F7F1),
    onSurface = Color(0xFFF4F7F1),
)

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
    inversePrimary = WeedDarkPrimary,
)

@Composable
fun WeedScannerTheme(
    darkTheme: Boolean = false,
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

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
