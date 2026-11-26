package com.example.subtracker.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

// primary is the same AccentBlue in both light and dark mode (see docs/DECISIONS.md,
// "Standardized primary blue across light/dark mode") - one consistent brand blue instead of
// switching to a lighter tone in dark mode, which had drifted out of sync with the badge/chart
// palette (BadgeHues[0] was always AccentBlue) and with every hand-built HTML mockup. onPrimary
// is set explicitly rather than left to Material3's baseline default: the default assumes a
// light-toned primary in dark mode (pairing it with a dark onPrimary), which would make
// white-on-primary text/icons like the Save button illegible against this darker, more
// saturated blue if left unset.
private val DarkColorScheme = darkColorScheme(
    primary = AccentBlue,
    onPrimary = Color.White,
    primaryContainer = AccentBlueContainerDark,
    secondary = AccentBlueLight,
    secondaryContainer = AccentBlueContainerDark,
    tertiary = WarningAmber,
    tertiaryContainer = WarningAmberContainerDark,
    background = Color(0xFF0F0F14),
    surface = Color(0xFF1A1A22)
)

private val LightColorScheme = lightColorScheme(
    primary = AccentBlue,
    onPrimary = Color.White,
    primaryContainer = AccentBlueContainerLight,
    secondary = AccentBlueLight,
    secondaryContainer = AccentBlueContainerLight,
    tertiary = WarningAmber,
    tertiaryContainer = WarningAmberContainerLight,
    background = AppBackground
)

// Bigger corner radii on the roomier shape tokens - the "expressive" contrasting-shapes look,
// kept from the earlier theme since it's independent of color choice.
private val AppShapes = Shapes(
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SubTrackerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Defaults to false on purpose: a wallpaper-derived dynamic palette would drown out the
    // Minimal Trust palette's deliberate "mostly monochrome, one exception color" contrast.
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

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
