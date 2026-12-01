package com.mistral.studentcompanion.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Accent = Color(0xFF66BB8A)
private val DarkSurface = Color(0xFF15181B)
private val DarkBackground = Color(0xFF0E1113)
private val DarkSurfaceVariant = Color(0xFF1E2428)
private val DarkOutline = Color(0xFF394248)

private val DarkColors = darkColorScheme(
    primary = Accent,
    onPrimary = Color(0xFF07130C),
    secondary = Color(0xFF7FD5F5),
    background = DarkBackground,
    onBackground = Color(0xFFE8ECEB),
    surface = DarkSurface,
    onSurface = Color(0xFFE8ECEB),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFAEB8BB),
    outline = DarkOutline,
    error = Color(0xFFE57373)
)

@Composable
fun StudentCompanionTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        content = content
    )
}
