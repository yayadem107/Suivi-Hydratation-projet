package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = ElegantCyanPrimary,
    secondary = ElegantCyanSecondary,
    tertiary = ElegantCyanTertiary,
    background = ElegantDarkBackground,
    surface = ElegantDarkSurface,
    onPrimary = Color(0xFF00363D),
    onSecondary = Color(0xFF003344),
    onTertiary = Color(0xFF00363D),
    onBackground = OnElegantDarkBackground,
    onSurface = OnElegantDarkSurface,
    surfaceVariant = ElegantDarkCard,
    onSurfaceVariant = ElegantMutedText,
    outline = ElegantBorderColor,
    error = ElegantRed
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Defaults to true for dark mode as requested
    dynamicColor: Boolean = false, // Disabled to guarantee beautiful turquoise colors
    content: @Composable () -> Unit,
) {
    // We strictly use the premium dark turquoise theme
    val colorScheme = DarkColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
