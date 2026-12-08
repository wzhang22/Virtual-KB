package com.pocketkb.keyboard.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val PocketKbDarkColors = darkColorScheme(
    primary = Color(0xFF8AB4F8),
    onPrimary = Color(0xFF0A2A57),
    primaryContainer = Color(0xFF27476F),
    onPrimaryContainer = Color(0xFFD6E3FF),
    secondary = Color(0xFF9FD2BE),
    onSecondary = Color(0xFF0C3327),
    secondaryContainer = Color(0xFF2C4A40),
    onSecondaryContainer = Color(0xFFB8E6D6),
    tertiary = Color(0xFFF0C674),
    onTertiary = Color(0xFF3B2A05),
    tertiaryContainer = Color(0xFF564112),
    onTertiaryContainer = Color(0xFFFFE3A8),
    background = Color(0xFF0F1217),
    onBackground = Color(0xFFE2E5EB),
    surface = Color(0xFF161A20),
    onSurface = Color(0xFFE2E5EB),
    surfaceVariant = Color(0xFF2B3039),
    onSurfaceVariant = Color(0xFFC3C7D0),
    surfaceContainerLowest = Color(0xFF0B0E12),
    surfaceContainerLow = Color(0xFF151920),
    surfaceContainer = Color(0xFF1C2027),
    surfaceContainerHigh = Color(0xFF262A32),
    surfaceContainerHighest = Color(0xFF31353E),
    surfaceDim = Color(0xFF12151A),
    surfaceBright = Color(0xFF3A3E47),
    outline = Color(0xFF8D9199),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
)

/** The dark theme of the app. */
@Composable
fun PocketKbTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PocketKbDarkColors,
        content = content,
    )
}
