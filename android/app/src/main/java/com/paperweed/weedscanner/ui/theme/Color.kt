package com.paperweed.weedscanner.ui.theme

import androidx.compose.ui.graphics.Color

// ---- Brand greens. Deep green is ink: links, text buttons, selected states. Mid green fills action buttons.
val WeedPrimary = Color(0xFF17633D)
val WeedSecondary = Color(0xFF237B45)

// ---- Text. Body text is near-black with a green cast; grey text is tinted to its page (see AppMuted).
val WeedText = Color(0xFF16231B)
val WeedMutedText = Color(0xFF59665D)

// ---- Surfaces and lines.
val WeedBackground = Color(0xFFF7F9F7)
val WeedSurface = Color.White
val WeedSurfaceVariant = Color(0xFFEDF2EE)
val WeedSelectedContainer = Color(0xFFE1EFE5)
val WeedDisabledContainer = Color(0xFFDEE5DF)
val WeedOutline = Color(0xFF748277)
val WeedOutlineVariant = Color(0xFFD4DDD6)

// ---- Meaning. Amber = check before relying on it; red = problem or destructive action.
val WeedWarning = Color(0xFF805000)
val WeedWarningContainer = Color(0xFFFFF4DE)
val WeedError = Color(0xFFC43B2F)
val WeedErrorContainer = Color(0xFFFCEAE7)

// ---- Results (green block) and guidance (blue block). The blue pages use blue for links and blue-grey for notes.
val WeedDetectionResultsContainer = Color(0xFFF1F6F2)
val WeedCompositionGrass = Color(0xFF3B8860)
val WeedCompositionBroadleaf = Color(0xFF5187B5)
val WeedControlGuidanceContainer = Color(0xFFEDF4FC)
val WeedControlGuidanceMutedText = Color(0xFF4C6170)
val WeedInfoText = Color(0xFF164C76)

// ---- Over video and pictures: their own contrast roles, independent of the light app chrome.
val WeedVideoBackground = Color.Black
val WeedOverlaySurface = Color(0xDD101410)
val WeedOverlayError = Color(0xFFFFB4A9)
val WeedOverlayWarning = Color(0xFFFFD18A)
val WeedZoneLine = Color(0xFFFFC828)
val WeedZoneShade = Color(0x8C000000)

// Light green for links on dark surfaces (Material inversePrimary). The app has no dark theme.
val WeedInversePrimary = Color(0xFF7DE0A4)
