package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = OrganicPrimary,
    onPrimary = Color.White,
    primaryContainer = OrganicSecondary,
    onPrimaryContainer = Color.White,
    secondary = OrganicSecondary,
    onSecondary = Color.White,
    secondaryContainer = PaleSage,
    background = OrganicBackground,
    onBackground = OrganicTextDark,
    surface = OrganicSurface,
    onSurface = OrganicTextDark,
    surfaceVariant = OrganicBackground,
    onSurfaceVariant = OrganicTextMuted
)

private val DarkColorScheme = darkColorScheme(
    primary = OrganicTertiary,
    onPrimary = OrganicTextDark,
    primaryContainer = OrganicPrimary,
    onPrimaryContainer = Color.White,
    secondary = OrganicSecondary,
    onSecondary = Color.White,
    background = Color(0xFF0F1B18), // Rich pitch dark spruce
    onBackground = Color(0xFFF1FDFB),
    surface = Color(0xFF132420),
    onSurface = Color(0xFFF1FDFB),
    surfaceVariant = Color(0xFF1D322E),
    onSurfaceVariant = OrganicTextMuted
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
