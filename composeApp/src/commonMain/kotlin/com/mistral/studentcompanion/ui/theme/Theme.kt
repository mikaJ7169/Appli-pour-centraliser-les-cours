package com.mistral.studentcompanion.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Orange = Color(0xFFFF6900)

private val White = Color(0xFFF4F4F4)
private val LightGray = Color(0xFFC9C9C9)
private val MidGray = Color(0xFF8E8E8E)
private val DarkOutline = Color(0xFF333333)
private val DarkSurfaceVariant = Color(0xFF1D1D1D)
private val DarkSurface = Color(0xFF151515)
private val DarkBackground = Color(0xFF0A0A0A)

private fun scheme(accent: Color, accentDim: Color): ColorScheme = darkColorScheme(
    primary = accent,
    onPrimary = Color(0xFF0A0A0A),
    secondary = White,
    onSecondary = Color(0xFF0A0A0A),
    tertiary = accentDim,
    background = DarkBackground,
    onBackground = White,
    surface = DarkSurface,
    onSurface = White,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = LightGray,
    outline = DarkOutline,
    outlineVariant = MidGray,
    error = accent,
    onError = Color(0xFF0A0A0A)
)

val ThemeOptions = listOf(
    "orange" to "Orange",
    "mono" to "Mono",
    "ice" to "Ice"
)

private fun schemeFor(name: String): ColorScheme = when (name) {
    "mono" -> scheme(Color(0xFFF4F4F4), Color(0xFFC9C9C9))
    "ice" -> scheme(Color(0xFF9CC7FF), Color(0xFF5C8FC7))
    else -> scheme(Orange, Color(0xFFCC5300))
}

private val AppTypography = Typography(
    displayLarge = TextStyle(fontSize = 52.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1.5).sp),
    displayMedium = TextStyle(fontSize = 40.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp),
    displaySmall = TextStyle(fontSize = 32.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.SemiBold),
    headlineSmall = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Medium),
    titleSmall = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 2.5.sp),
    labelSmall = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Medium, letterSpacing = 2.sp)
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Composable
fun StudentCompanionTheme(themeName: String = "orange", content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = schemeFor(themeName),
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
