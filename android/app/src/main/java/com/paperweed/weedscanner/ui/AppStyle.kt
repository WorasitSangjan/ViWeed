package com.paperweed.weedscanner.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import com.paperweed.weedscanner.ui.theme.WeedPrimary
import com.paperweed.weedscanner.ui.theme.WeedSecondary
import com.paperweed.weedscanner.ui.theme.WeedSelectedContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.paperweed.weedscanner.ui.theme.WeedError
import com.paperweed.weedscanner.ui.theme.WeedMutedText
import com.paperweed.weedscanner.ui.theme.WeedOutlineVariant
import com.paperweed.weedscanner.ui.theme.WeedSurface
import com.paperweed.weedscanner.ui.theme.WeedText

// One spacing scale for the whole app. Screens, blocks and cards use these instead of their own numbers.
internal object AppSpace {
    val Xs = 4.dp
    val S = 8.dp
    val M = 12.dp
    val L = 16.dp
    val Xl = 24.dp
    val CardRadius = 12.dp
    val MinTouch = 48.dp
}

// Colour rule: text is black (WeedText) or grey (WeedMutedText). Links and text buttons take the page's colour:
// green on the setup, capture and result pages, blue on the guidance pages that provide it.
internal val LocalAppLinkColor = staticCompositionLocalOf { WeedPrimary }
internal val AppLink: Color @Composable get() = LocalAppLinkColor.current

// Text roles: every screen picks one of these, so the same kind of text always looks the same.
internal object AppText {
    val screenTitle: TextStyle @Composable get() = MaterialTheme.typography.headlineMedium
    val blockTitle: TextStyle @Composable get() = MaterialTheme.typography.titleLarge
    // Titles of choices and steps: setup steps, capture methods, Record / Import Video.
    val itemTitle: TextStyle @Composable get() = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
    // Card titles and item titles are the same size, so headings of the same rank never differ by card.
    val cardTitle: TextStyle @Composable get() = itemTitle
    val body: TextStyle @Composable get() = MaterialTheme.typography.bodyMedium
    val value: TextStyle @Composable get() = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
    val label: TextStyle @Composable get() = MaterialTheme.typography.bodySmall
    val sectionLabel: TextStyle @Composable get() = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
    val button: TextStyle @Composable get() = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
}

// A scrolling screen with the standard side gutter and gap between blocks.
@Composable
internal fun AppScreen(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState())
        .padding(horizontal = AppSpace.L, vertical = AppSpace.S),
        verticalArrangement = Arrangement.spacedBy(AppSpace.L), content = content)
}

@Composable
internal fun AppScreenTitle(title: String, modifier: Modifier = Modifier, overline: String? = null) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        overline?.let { Text(it, color = WeedMutedText, style = AppText.sectionLabel) }
        Text(title, Modifier.semantics { heading() }, color = WeedText, style = AppText.screenTitle, fontWeight = FontWeight.Bold)
    }
}

// A white card on a block or screen; the optional title uses the card-title role. Items are 12dp apart;
// a helper sentence belongs with its field in an AppFieldGroup, 4dp under it.
@Composable
internal fun AppCard(modifier: Modifier = Modifier, title: String? = null, titleColor: Color = WeedText,
    onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(AppSpace.CardRadius)
    Column(modifier.fillMaxWidth().background(WeedSurface, shape).border(1.dp, WeedOutlineVariant, shape)
        .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
        .padding(horizontal = 14.dp, vertical = AppSpace.M), verticalArrangement = Arrangement.spacedBy(AppSpace.M)) {
        title?.let { Text(it, Modifier.semantics { heading() }, color = titleColor, style = AppText.cardTitle) }
        content()
    }
}

@Composable
internal fun AppFieldGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AppSpace.Xs), content = content)
}

// A softly tinted box for a group the page leads with (Capture options, Record Video guide).
@Composable
internal fun AppTintedBox(container: Color, modifier: Modifier = Modifier, title: String? = null,
    content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().background(container, RoundedCornerShape(AppSpace.CardRadius)).padding(AppSpace.L),
        verticalArrangement = Arrangement.spacedBy(AppSpace.L)) {
        title?.let { Text(it, Modifier.semantics { heading() }, color = WeedText, style = AppText.cardTitle) }
        content()
    }
}

// Small muted heading above a group inside a card.
@Composable
internal fun AppSectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, color = WeedMutedText, style = AppText.sectionLabel)
}

// Two short label-over-value pairs side by side.
@Composable
internal fun AppValuePairs(firstLabel: String, firstValue: String, secondLabel: String, secondValue: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.M)) {
        listOf(firstLabel to firstValue, secondLabel to secondValue).forEach { (label, value) ->
            Column(Modifier.weight(1f)) {
                Text(label, color = WeedMutedText, style = AppText.label)
                Text(value, color = WeedText, style = AppText.body, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
// Secondary actions (View, Share, Delete, Edit) everywhere; the main action on a card stays a filled button.
internal fun AppPillButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = AppLink) {
    OutlinedButton(onClick = onClick, modifier = modifier.heightIn(min = 36.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp), border = BorderStroke(1.dp, color)) {
        Text(label, color = color, style = AppText.button)
    }
}

// The one main action on a screen: full width, filled, same height and corners everywhere.
@Composable
internal fun AppPrimaryButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    container: Color = WeedSecondary, enabled: Boolean = true) {
    Button(onClick = onClick, enabled = enabled, modifier = modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = RoundedCornerShape(AppSpace.CardRadius),
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = WeedSurface)) {
        Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun AppBackButton(onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = AppLink) {
    TextButton(onClick = onClick, modifier = modifier.heightIn(min = AppSpace.MinTouch),
        contentPadding = PaddingValues(0.dp)) {
        Text("Back", color = color, style = AppText.button)
    }
}

// The round step number used on numbered result cards and setup steps.
@Composable
internal fun AppNumberBadge(number: Int, accent: Color = WeedPrimary, badge: Color = WeedSelectedContainer) {
    Box(Modifier.background(badge, CircleShape).sizeIn(minWidth = 22.dp, minHeight = 22.dp)
        .padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
        Text(number.toString(), color = accent, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
    }
}

// A compact Show/Hide link: no full-height button padding, so it never adds empty space to a card.
@Composable
internal fun AppToggleLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Text(text, modifier.clickable(role = Role.Button, onClick = onClick).padding(vertical = AppSpace.Xs),
        color = AppLink, style = AppText.button)
}

// One underlined line per source, packed tight so a list of sources reads as one group.
@Composable
internal fun AppSourceLink(title: String, url: String, modifier: Modifier = Modifier) {
    val handler = LocalUriHandler.current
    var failed by remember(url) { mutableStateOf(false) }
    Text(title, modifier.fillMaxWidth().heightIn(min = 32.dp)
        .clickable(role = Role.Button) { failed = runCatching { handler.openUri(url) }.isFailure }
        .padding(vertical = AppSpace.Xs),
        color = AppLink, style = AppText.body, textDecoration = TextDecoration.Underline)
    if (failed) Text("Could not open this source. Check your connection or try again.",
        color = WeedError, style = AppText.label)
}
