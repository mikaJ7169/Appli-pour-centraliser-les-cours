package com.mistral.studentcompanion.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val White = Color(0xFFF4F4F4)
private val LightGray = Color(0xFFC9C9C9)
private val MidGray = Color(0xFF8E8E8E)
private val DarkOutline = Color(0xFF333333)
private val DarkSurfaceVariant = Color(0xFF1D1D1D)
private val DarkSurface = Color(0xFF151515)
private val DarkBackground = Color(0xFF0A0A0A)

private val MonoColors = darkColorScheme(
    primary = White,
    onPrimary = Color(0xFF0A0A0A),
    secondary = LightGray,
    onSecondary = Color(0xFF0A0A0A),
    background = DarkBackground,
    onBackground = White,
    surface = DarkSurface,
    onSurface = White,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = LightGray,
    outline = DarkOutline,
    outlineVariant = MidGray,
    error = Color(0xFFD9D9D9),
    onError = Color(0xFF0A0A0A)
)

@Composable
fun StudentCompanionTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MonoColors,
        content = content
    )
}
