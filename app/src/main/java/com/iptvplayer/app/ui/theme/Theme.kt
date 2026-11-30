package com.iptvplayer.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme

private val TvColors = darkColorScheme(
    primary = Amber,
    onPrimary = Cabinet,
    primaryContainer = PanelHigh,
    onPrimaryContainer = Cream,
    secondary = Phosphor,
    onSecondary = Cabinet,
    background = Cabinet,
    onBackground = Cream,
    surface = Panel,
    onSurface = Cream,
    surfaceVariant = PanelHigh,
    onSurfaceVariant = Muted,
    error = LedRed,
    onError = Cream,
)

// Mobile Material3 components (OutlinedTextField, progress indicators) read their own
// theme, not the TV one — without this they fall back to light defaults (dark text on walnut).
private val MobileColors = androidx.compose.material3.darkColorScheme(
    primary = Amber,
    onPrimary = Cabinet,
    secondary = Phosphor,
    background = Cabinet,
    onBackground = Cream,
    surface = Panel,
    onSurface = Cream,
    surfaceVariant = PanelHigh,
    onSurfaceVariant = Muted,
    outline = WoodTrim,
    error = LedRed,
    onError = Cream,
)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun IptvTheme(content: @Composable () -> Unit) {
    androidx.compose.material3.MaterialTheme(colorScheme = MobileColors) {
        MaterialTheme(
            colorScheme = TvColors,
            typography = IptvTypography,
            content = content,
        )
    }
}
