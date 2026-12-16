package com.jewelintory.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Dunkelgrün (primär) und helles Gold (sekundär). Gold auf Dunkelgrün hat 8,6:1 Kontrast (WCAG AAA),
 * dunkler Text auf Gold 10,6:1.
 */
val DeepGreen = Color(0xFF0B3326)
val Gold = Color(0xFFEBC85F)

private val LightColors = lightColorScheme(
    primary = DeepGreen,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCFE8DC),
    onPrimaryContainer = Color(0xFF062016),
    secondary = Gold,
    onSecondary = Color(0xFF241A00),
    secondaryContainer = Color(0xFFF7EBB9),
    onSecondaryContainer = Color(0xFF3A2E00),
    // Hintergrund etwas dunkler, damit sich die weißen Karten (surfaceContainerLow) deutlich abheben.
    background = Color(0xFFECE9E0),
    onBackground = Color(0xFF1B1C19),
    surface = Color(0xFFECE9E0),
    onSurface = Color(0xFF1B1C19),
    surfaceVariant = Color(0xFFE4E9E2),
    onSurfaceVariant = Color(0xFF414943),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFF1EFE8),
    outline = Color(0xFF717973),
    outlineVariant = Color(0xFFC9CEC6)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8CCFB0),
    onPrimary = Color(0xFF00382A),
    primaryContainer = DeepGreen,
    onPrimaryContainer = Color(0xFFCFE8DC),
    secondary = Gold,
    onSecondary = Color(0xFF241A00),
    secondaryContainer = Color(0xFF5A4800),
    onSecondaryContainer = Color(0xFFF4E7B0),
    background = Color(0xFF0A1712),
    onBackground = Color(0xFFE1E4DE),
    surface = Color(0xFF0A1712),
    onSurface = Color(0xFFE1E4DE),
    surfaceVariant = Color(0xFF2A3A33),
    onSurfaceVariant = Color(0xFFC0CBC4),
    // Karten deutlich heller als der Hintergrund (1,7:1), Text darauf 8,5:1.
    surfaceContainerLow = Color(0xFF2A4237),
    surfaceContainerHigh = Color(0xFF1C2D25),
    outline = Color(0xFF8A948E),
    outlineVariant = Color(0xFF3E5A4D)
)

@Composable
fun JewelintoryTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content
    )
}
