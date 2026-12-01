package com.example.kble.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val KbleDarkColorScheme = darkColorScheme(
    primary = KbleMint,
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF132D2E),
    onPrimaryContainer = Color.White,
    secondary = KbleOrange,
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF2B2118),
    onSecondaryContainer = Color.White,
    tertiary = KblePink,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF2E1428),
    onTertiaryContainer = Color.White,
    background = KbleBgDark,
    onBackground = Color.White,
    surface = KbleSurface,
    onSurface = Color.White,
    surfaceVariant = KbleInputBg,
    onSurfaceVariant = KbleTextMuted,
    outline = KbleInputBorder,
    error = Color(0xFFFF5277)
)

@Composable
fun KBLETheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KbleDarkColorScheme,
        typography = Typography,
        content = content
    )
}
