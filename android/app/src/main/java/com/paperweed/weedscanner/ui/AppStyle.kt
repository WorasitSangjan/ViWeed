package com.paperweed.weedscanner.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.paperweed.weedscanner.R
import com.paperweed.weedscanner.ui.theme.WeedError
import com.paperweed.weedscanner.ui.theme.WeedMutedText
import com.paperweed.weedscanner.ui.theme.WeedOutline
import com.paperweed.weedscanner.ui.theme.WeedOutlineVariant
import com.paperweed.weedscanner.ui.theme.WeedPrimary
import com.paperweed.weedscanner.ui.theme.WeedSecondary
import com.paperweed.weedscanner.ui.theme.WeedSelectedContainer
import com.paperweed.weedscanner.ui.theme.WeedSurface
import com.paperweed.weedscanner.ui.theme.WeedText
import com.paperweed.weedscanner.ui.theme.WeedVideoBackground

// One spacing scale for the whole app. Screens, blocks and cards use these instead of their own numbers.
//   Xxs  a label and its value, a title and its date            (one unit of text)
//   Xs   lines that belong together: detail lines, a field and its helper sentence
//   S    items inside a group: an icon and its title, buttons in a row, bullets
//   M    groups inside a card, cards inside a tinted block
//   L    blocks on a screen, the screen's side gutter, a tinted block's inset
//   Xl   a centred message on an empty or full-screen state
internal object AppSpace {
    val Xxs = 2.dp
    val Xs = 4.dp
    val S = 8.dp
    val M = 12.dp
    val L = 16.dp
    val Xl = 24.dp

    // Side inset of every white card (cards sit inside the 16dp gutter, so 14 keeps long lines from wrapping early).
    val CardInset = 14.dp

    // Corners: cards, tiles, filled buttons and overlays 12; boxes inside a card, pictures and segmented controls 8.
    val CardRadius = 12.dp
    val InnerRadius = 8.dp
    val MinTouch = 48.dp
    val Icon = 24.dp
}

// Colour rule: text is black (WeedText) or grey (WeedMutedText). Links and text buttons take the page's colour:
// green on the setup, capture and result pages, blue on the guidance pages that provide it.
internal val LocalAppLinkColor = staticCompositionLocalOf { WeedPrimary }
internal val AppLink: Color @Composable get() = LocalAppLinkColor.current

// Grey text takes its tint from the page too: green-grey on the white and green pages, blue-grey on the blue
// guidance pages, so explanations never look like a foreign grey on a tinted surface.
internal val LocalAppMutedColor = staticCompositionLocalOf { WeedMutedText }
internal val AppMuted: Color @Composable get() = LocalAppMutedColor.current

// Text roles: every screen picks one of these, so the same kind of text always looks the same.
internal object AppText {
    val screenTitle: TextStyle @Composable get() = MaterialTheme.typography.headlineMedium
    val blockTitle: TextStyle @Composable get() = MaterialTheme.typography.titleLarge

    // Titles of choices and steps: setup steps, capture methods, Record / Import Video.
    val itemTitle: TextStyle @Composable get() = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)

    // Card titles and item titles are the same size, so headings of the same rank never differ by card.
    val cardTitle: TextStyle @Composable get() = itemTitle

    // A heading inside a card: "Area to treat", "Before you spray". Body size in bold, so the scale keeps six sizes
    // (24, 21, 17, 16, 14, 13) and a heading never differs from its text by one point only.
    val subheading: TextStyle @Composable get() = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
    val body: TextStyle @Composable get() = MaterialTheme.typography.bodyMedium

    // Body text that names something: a status ("Label review needed"), a topic, a row title.
    val bodyStrong: TextStyle @Composable get() = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)

    // A name or figure that leads its row: an ingredient in a list, a key figure.
    val value: TextStyle @Composable get() = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)

    // Explanations, notes, dates and small labels. Grey (AppMuted) unless it is an error.
    val label: TextStyle @Composable get() = MaterialTheme.typography.bodySmall
    val sectionLabel: TextStyle @Composable get() = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)

    // Text buttons, pill buttons, links and tabs.
    val button: TextStyle @Composable get() = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)

    // Options in a segmented control.
    val control: TextStyle @Composable get() = MaterialTheme.typography.labelLarge

    // The one full-width action on a screen.
    val primaryButton: TextStyle @Composable get() = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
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
    Column(modifier, verticalArrangement = Arrangement.spacedBy(AppSpace.Xxs)) {
        overline?.let { Text(it, color = AppMuted, style = AppText.sectionLabel) }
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
        .padding(horizontal = AppSpace.CardInset, vertical = AppSpace.M), verticalArrangement = Arrangement.spacedBy(AppSpace.M)) {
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
    Text(text, modifier, color = AppMuted, style = AppText.sectionLabel)
}

// Two short label-over-value pairs side by side.
@Composable
internal fun AppValuePairs(firstLabel: String, firstValue: String, secondLabel: String, secondValue: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.M)) {
        listOf(firstLabel to firstValue, secondLabel to secondValue).forEach { (label, value) ->
            Column(Modifier.weight(1f)) {
                Text(label, color = AppMuted, style = AppText.label)
                Text(value, color = WeedText, style = AppText.bodyStrong)
            }
        }
    }
}

@Composable
// Secondary actions (View, Share, Delete, Edit) everywhere; the main action on a card stays a filled button.
internal fun AppPillButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = AppLink) {
    OutlinedButton(onClick = onClick, modifier = modifier.heightIn(min = 36.dp),
        contentPadding = PaddingValues(horizontal = AppSpace.CardInset, vertical = 0.dp), border = BorderStroke(1.dp, color)) {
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
        Text(label, style = AppText.primaryButton)
    }
}

// The main action of one card in a list ("Detect", "Analysis"): filled like the primary button, sized to its label.
@Composable
internal fun AppCardActionButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(onClick = onClick, modifier = modifier.heightIn(min = AppSpace.MinTouch),
        shape = RoundedCornerShape(AppSpace.CardRadius),
        colors = ButtonDefaults.buttonColors(containerColor = WeedSecondary, contentColor = WeedSurface)) {
        Text(label, style = AppText.button)
    }
}

// A whole-tile choice (capture method, detection mode): white with an outline, or filled deep green when chosen.
// The content gets its two text colours, so titles and details stay readable on either fill.
@Composable
internal fun AppChoiceTile(selected: Boolean, onSelect: () -> Unit, modifier: Modifier = Modifier,
    content: @Composable ColumnScope.(ink: Color, muted: Color) -> Unit) {
    val shape = RoundedCornerShape(AppSpace.CardRadius)
    Column(modifier.fillMaxWidth().clip(shape).background(if (selected) WeedPrimary else WeedSurface, shape)
        .border(1.dp, if (selected) WeedPrimary else WeedOutlineVariant, shape)
        .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect).padding(AppSpace.L),
        verticalArrangement = Arrangement.spacedBy(AppSpace.Xs)) {
        content(if (selected) WeedSurface else WeedText, if (selected) WeedSurface else AppMuted)
    }
}

// One of a pair or list of choices shown as buttons: the chosen one is tinted and outlined in the page colour.
@Composable
internal fun AppChoiceButton(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(onClick = onClick, modifier = modifier.heightIn(min = AppSpace.MinTouch),
        shape = RoundedCornerShape(AppSpace.CardRadius),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) AppLink else WeedOutlineVariant),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = if (selected) WeedSelectedContainer else WeedSurface, contentColor = WeedText),
        contentPadding = PaddingValues(horizontal = AppSpace.M, vertical = AppSpace.M)) {
        Text(label, style = AppText.button)
    }
}

// Every yes/no question in the app: white sheet, card-title heading, body text, text buttons in the page colour.
// A destructive confirm is red.
@Composable
internal fun AppConfirmDialog(title: String, text: String, confirmLabel: String, onConfirm: () -> Unit,
    onDismiss: () -> Unit, destructive: Boolean = false, dismissLabel: String = stringResource(R.string.personal_cover_interpretation_cancel)) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WeedSurface,
        title = { Text(title, color = WeedText, style = AppText.cardTitle) },
        text = { Text(text, color = WeedText, style = AppText.body) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, color = if (destructive) WeedError else AppLink, style = AppText.button)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(dismissLabel, color = AppLink, style = AppText.button) } },
    )
}

// A button drawn over video (Back, Analysis): dark translucent plate, white label, full touch height.
@Composable
internal fun AppOverlayButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    handlesSystemBack: Boolean = false) {
    if (handlesSystemBack) BackHandler(onBack = onClick)
    TextButton(onClick = onClick,
        modifier = modifier.heightIn(min = AppSpace.MinTouch)
            .background(WeedVideoBackground.copy(alpha = 0.62f), RoundedCornerShape(AppSpace.CardRadius)),
        contentPadding = PaddingValues(horizontal = AppSpace.L, vertical = AppSpace.S)) {
        Text(label, color = WeedSurface, style = AppText.button)
    }
}

// Two or three options that switch one setting (units, area to treat): the chosen one is filled in the page colour.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun <T> AppSegmentedChoice(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit,
    modifier: Modifier = Modifier, tag: (T) -> String? = { null }) {
    SingleChoiceSegmentedButtonRow(modifier) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option == selected,
                onClick = { onSelect(option) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size, RoundedCornerShape(AppSpace.InnerRadius)),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = AppLink,
                    activeContentColor = WeedSurface,
                    activeBorderColor = AppLink,
                    inactiveContainerColor = WeedSurface,
                    inactiveContentColor = WeedText,
                    inactiveBorderColor = AppLink,
                ),
                modifier = Modifier.heightIn(min = AppSpace.MinTouch).then(tag(option)?.let { Modifier.testTag(it) } ?: Modifier),
                icon = {},
            ) { Text(label(option), style = AppText.control, maxLines = 1) }
        }
    }
}

@Composable
internal fun AppBackButton(onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = AppLink) {
    // The phone's Back gesture and button do the same as this button, on every page that shows it.
    BackHandler(onBack = onClick)
    TextButton(onClick = onClick, modifier = modifier.heightIn(min = AppSpace.MinTouch),
        contentPadding = PaddingValues(0.dp)) {
        Text(stringResource(R.string.app_style_back), color = color, style = AppText.button)
    }
}

// The round step number used on numbered result cards and setup steps.
@Composable
internal fun AppNumberBadge(number: Int, accent: Color = WeedPrimary, badge: Color = WeedSelectedContainer) {
    Box(Modifier.background(badge, CircleShape).sizeIn(minWidth = 22.dp, minHeight = 22.dp)
        .padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
        Text(number.toString(), color = accent, style = AppText.sectionLabel)
    }
}

// Page dots under a swipeable picture guide: the current page is larger and in the page colour.
@Composable
internal fun AppPagerDots(count: Int, current: Int, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        repeat(count) { index ->
            Box(Modifier.padding(horizontal = AppSpace.Xs).size(if (current == index) 8.dp else 6.dp)
                .background(if (current == index) AppLink else WeedOutline, CircleShape))
        }
    }
}

// One look for every text field and drop-down: white fill, grey outline, the page colour when focused.
@Composable
internal fun appFieldColors(accent: Color = AppLink) = OutlinedTextFieldDefaults.colors(
    focusedTextColor = WeedText,
    unfocusedTextColor = WeedText,
    focusedLabelColor = accent,
    unfocusedLabelColor = AppMuted,
    focusedBorderColor = accent,
    unfocusedBorderColor = WeedOutline,
    cursorColor = accent,
    focusedContainerColor = WeedSurface,
    unfocusedContainerColor = WeedSurface,
)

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
    if (failed) Text(stringResource(R.string.app_style_could_not_open_this_source),
        color = WeedError, style = AppText.label)
}
