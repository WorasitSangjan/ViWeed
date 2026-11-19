package com.paperweed.weedscanner

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.paperweed.weedscanner.ui.theme.*
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VisualStandardsTest {
    private fun contrast(foreground: Color, background: Color): Double {
        val first = foreground.compositeOver(background).luminance().toDouble()
        val second = background.luminance().toDouble()
        return (maxOf(first, second) + 0.05) / (minOf(first, second) + 0.05)
    }

    @Test fun bodyAndStatusTextHaveReadableContrastOnTheirSurfaces() {
        val pairs = listOf(
            WeedText to WeedBackground, WeedText to WeedSurface,
            WeedMutedText to WeedBackground, WeedMutedText to WeedSurfaceVariant,
            WeedMutedText to WeedWarningContainer,
            WeedPrimary to WeedSelectedContainer, WeedError to WeedErrorContainer,
            WeedError to WeedWarningContainer,
            WeedWarning to WeedWarningContainer,
            WeedMutedText to WeedSurface, WeedMutedText to WeedSelectedContainer,
            WeedWarning to WeedSurface, WeedWarning to WeedControlGuidanceContainer,
            // Blue guidance pages: grey text is the blue-grey, on the blue block and on its white cards.
            WeedControlGuidanceMutedText to WeedSurface,
            WeedInfoText to WeedSurface,
            WeedText to WeedDetectionResultsContainer,
            WeedMutedText to WeedDetectionResultsContainer,
            WeedPrimary to WeedDetectionResultsContainer,
            WeedError to WeedDetectionResultsContainer,
            WeedText to WeedControlGuidanceContainer,
            WeedControlGuidanceMutedText to WeedControlGuidanceContainer,
            WeedError to WeedControlGuidanceContainer,
            WeedInfoText to WeedControlGuidanceContainer,
            WeedInfoText to WeedBackground,
            WeedError to WeedBackground,
        )
        pairs.forEach { (foreground, background) ->
            assertTrue("Contrast ${contrast(foreground, background)}: $foreground on $background",
                contrast(foreground, background) >= 4.5)
        }
    }

    @Test fun filledActionsAndControlOutlinesMeetContrastTargets() {
        for (background in listOf(WeedPrimary, WeedSecondary, WeedWarning, WeedError, WeedInfoText)) {
            assertTrue("White action text on $background", contrast(WeedSurface, background) >= 4.5)
        }
        assertTrue(contrast(WeedOutline, WeedSurface) >= 3.0)
        assertTrue(contrast(WeedOutline, WeedBackground) >= 3.0)
    }

    @Test fun videoTextKeepsContrastAgainstTheBrightestPossibleBackdrop() {
        val dark = WeedOverlaySurface.compositeOver(WeedSurface)
        for (text in listOf(WeedSurface, WeedOverlayError, WeedOverlayWarning, WeedZoneLine)) {
            assertTrue(contrast(text, dark) >= 4.5)
        }
        // Overlay buttons (Back, Analysis) sit on a 62% black plate over any frame, including a white one.
        assertTrue(contrast(WeedSurface, WeedVideoBackground.copy(alpha = 0.62f).compositeOver(WeedSurface)) >= 4.5)
    }

    @Test fun typographyHasStableRolesAndRespectsNativeFontScaling() {
        assertEquals(28f, Typography.headlineLarge.fontSize.value)
        assertEquals(21f, Typography.titleLarge.fontSize.value)
        assertEquals(17f, Typography.titleMedium.fontSize.value)
        assertEquals(16f, Typography.bodyLarge.fontSize.value)
        assertEquals(14f, Typography.bodyMedium.fontSize.value)
        assertEquals(13f, Typography.bodySmall.fontSize.value)
        assertEquals(FontWeight.Bold, Typography.headlineLarge.fontWeight)
        assertEquals(FontFamily.Default, Typography.bodyLarge.fontFamily)
        for (style in listOf(Typography.headlineLarge, Typography.titleLarge, Typography.titleMedium,
            Typography.bodyLarge, Typography.bodyMedium, Typography.bodySmall)) {
            assertTrue(style.fontSize.isSp)
            assertTrue(style.lineHeight.value > style.fontSize.value)
            assertEquals(0f, style.letterSpacing.value)
        }
    }

    @Test fun screenFilesUseSharedColorAndTextSizeTokens() {
        val roots = listOf(File("src/main/java/com/paperweed/weedscanner/ui"),
            File("app/src/main/java/com/paperweed/weedscanner/ui"))
        val root = roots.first { it.isDirectory }
        root.walkTopDown().filter { it.extension == "kt" && it.parentFile?.name != "theme" }.forEach { file ->
            val source = file.readText()
            assertTrue("Inline hex color in ${file.name}", !Regex("Color\\(0x").containsMatchIn(source))
            assertTrue("Inline type size in ${file.name}", !Regex("(fontSize|lineHeight)\\s*=").containsMatchIn(source))
        }
    }

    // The standard set on 2026-11-16: screens take text roles from AppText and gaps and corners from AppSpace.
    @Test fun screenFilesUseSharedTextRolesSpacingAndCorners() {
        val roots = listOf(File("src/main/java/com/paperweed/weedscanner/ui"),
            File("app/src/main/java/com/paperweed/weedscanner/ui"))
        val root = roots.first { it.isDirectory }
        root.walkTopDown().filter { it.extension == "kt" && it.parentFile?.name != "theme" && it.name != "AppStyle.kt" }.forEach { file ->
            val source = file.readText()
            assertTrue("Direct Material text style in ${file.name}: use an AppText role",
                !source.contains("MaterialTheme.typography"))
            assertTrue("Font weight set beside a style in ${file.name}: use the AppText role with that weight",
                !Regex("fontWeight = FontWeight\\.(Bold|SemiBold)").containsMatchIn(source))
            assertTrue("Off-scale gap in ${file.name}: use AppSpace",
                !Regex("spacedBy\\((?!0\\.dp)\\d+\\.dp\\)").containsMatchIn(source))
            assertTrue("Raw corner radius in ${file.name}: use AppSpace.CardRadius or InnerRadius",
                !Regex("RoundedCornerShape\\(\\d+\\.dp\\)").containsMatchIn(source))
        }
    }
}
