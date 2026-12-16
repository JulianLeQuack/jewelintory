package com.jewelintory.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Dunkelgrün (primär) und Gold (sekundär). */
val DeepGreen = Color(0xFF1B4D3E)
val Gold = Color(0xFFC9A227)

private val LightColors = lightColorScheme(
    primary = DeepGreen,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCFE8DC),
    onPrimaryContainer = Color(0xFF062016),
    secondary = Gold,
    onSecondary = Color(0xFF241A00),
    secondaryContainer = Color(0xFFF4E7B0),
    onSecondaryContainer = Color(0xFF3A2E00),
    background = Color(0xFFFBF9F3),
    onBackground = Color(0xFF1B1C19),
    surface = Color(0xFFFBF9F3),
    onSurface = Color(0xFF1B1C19),
    surfaceVariant = Color(0xFFE4E9E2),
    onSurfaceVariant = Color(0xFF414943),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFF1EFE8),
    outline = Color(0xFF717973)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8CCFB0),
    onPrimary = Color(0xFF00382A),
    primaryContainer = DeepGreen,
    onPrimaryContainer = Color(0xFFCFE8DC),
    secondary = Color(0xFFE3C45A),
    onSecondary = Color(0xFF3A2E00),
    secondaryContainer = Color(0xFF5A4800),
    onSecondaryContainer = Color(0xFFF4E7B0),
    background = Color(0xFF0D1A15),
    onBackground = Color(0xFFE1E4DE),
    surface = Color(0xFF0D1A15),
    onSurface = Color(0xFFE1E4DE),
    surfaceVariant = Color(0xFF2A3A33),
    onSurfaceVariant = Color(0xFFC0CBC4),
    surfaceContainerLow = Color(0xFF14241D),
    surfaceContainerHigh = Color(0xFF1C2D25),
    outline = Color(0xFF8A948E)
)

@Composable
fun JewelintoryTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content
    )
}
