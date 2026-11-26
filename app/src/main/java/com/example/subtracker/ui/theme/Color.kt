package com.example.subtracker.ui.theme

import androidx.compose.ui.graphics.Color

// "Minimal Trust" palette - user-selected from 5 psychology-driven options (see
// docs/DECISIONS.md). Near-monochrome + a single accent hue reads as restrained/serious
// (the same instinct behind minimalist fintech UIs), so the two deliberate exceptions -
// the warning amber and the alert red - carry far more weight than they would in a busier
// palette. dynamicColor still defaults to false in Theme.kt for the same reason as before:
// a wallpaper-derived palette would drown out that contrast.

// Primary accent - a single blue hue, used at different shades for different roles
// instead of many separate brand colors.
val AccentBlue = Color(0xFF2563EB)
val AccentBlueLight = Color(0xFF60A5FA)
val AccentBlueDark = Color(0xFF1E40AF)
val AccentBlueContainerLight = Color(0xFFDCE7FC)
val AccentBlueContainerDark = Color(0xFF1E3A8A)

// The one deliberate warm exception - reserved for "this needs attention" (a yearly
// renewal spike in the Money Leak chart), never used as a generic brand color.
val WarningAmber = Color(0xFFD97706)
val WarningAmberContainerLight = Color(0xFFFEF3C7)
val WarningAmberContainerDark = Color(0xFF92400E)

// The other deliberate exception - the universal "stop/cancel" signal (a cancelled
// subscription's marker line in the Money Leak chart).
val AlertRed = Color(0xFFE11D48)

// Success green for the savings badge ("$X/yr saved") - kept a true green since that's a
// near-universal "money/positive outcome" signal, distinct from the blue brand accent.
val SuccessGreenContainer = Color(0xFFDCFCE7)
val SuccessGreenText = Color(0xFF15803D)

// Near-black, used only for the Dashboard hero card's gradient end - the "premium
// restraint" look, not a general-purpose surface color.
val HeroGradientEnd = Color(0xFF14141F)

val AppBackground = Color(0xFFFAFAF8)

// Per-subscription badge/chart colors. Deliberately a full qualitative (categorical)
// palette, not shades of one hue: telling subscriptions apart in the Money Leak stacked
// bars and the Breakdown donut is a data-legibility need, separate from the app's overall
// "Minimal Trust" chrome (buttons/hero/FAB, which do stay on the single AccentBlue - see
// Theme.kt). User feedback: fewer colors here actively hurt the chart's usefulness once
// there were more than a couple of subscriptions to distinguish.
val BadgeHues = listOf(
    AccentBlue,        // blue
    Color(0xFF059669), // emerald
    WarningAmber,      // amber
    Color(0xFFDB2777), // pink
    Color(0xFF7C3AED), // violet
    Color(0xFF0891B2), // cyan
    Color(0xFF65A30D), // lime
    Color(0xFF0D9488)  // teal
)
