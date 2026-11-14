package com.paperweed.weedscanner

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.SideEffect
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.ui.test.junit4.createComposeRule
import com.paperweed.weedscanner.ui.theme.*
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class VisualThemeTest {
    @get:Rule val compose = createComposeRule()

    @Test fun controlsDialogsAndSelectionUseTheAppPaletteInsteadOfMaterialDefaults() {
        var scheme: ColorScheme? = null
        var selection: TextSelectionColors? = null
        var defaultText: androidx.compose.ui.graphics.Color? = null
        compose.setContent {
            WeedScannerTheme {
                val colors = MaterialTheme.colorScheme
                val handles = LocalTextSelectionColors.current
                val textColor = LocalContentColor.current
                SideEffect { scheme = colors; selection = handles; defaultText = textColor }
                Column {
                    Text("Theme validation", style = MaterialTheme.typography.headlineLarge)
                    OutlinedTextField("", {}, label = { Text("Required field") }, isError = true)
                }
            }
        }
        compose.runOnIdle {
            assertEquals(WeedPrimary, scheme!!.primary)
            assertEquals(WeedSelectedContainer, scheme!!.primaryContainer)
            assertEquals(WeedMutedText, scheme!!.onSurfaceVariant)
            assertEquals(WeedSurfaceVariant, scheme!!.surfaceContainer)
            assertEquals(WeedOutline, scheme!!.outline)
            assertEquals(WeedError, scheme!!.error)
            assertEquals(WeedErrorContainer, scheme!!.errorContainer)
            assertEquals(WeedSurface, scheme!!.onTertiary)
            assertEquals(WeedPrimary, selection!!.handleColor)
            assertEquals(WeedText, defaultText)
        }
    }
}
