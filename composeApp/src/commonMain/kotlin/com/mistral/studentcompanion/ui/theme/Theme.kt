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

private val White = Color(0xFFF4F4F4)
private val LightGray = Color(0xFFC9C9C9)
private val MidGray = Color(0xFF8E8E8E)
private val DarkOutline = Color(0xFF333333)
private val DarkSurfaceVariant = Color(0xFF1D1D1D)
private val DarkSurface = Color(0xFF151515)
private val DarkBackground = Color(0xFF0A0A0A)

private fun blend(base: Color, tint: Color, ratio: Float): Color = Color(
    red = base.red * (1 - ratio) + tint.red * ratio,
    green = base.green * (1 - ratio) + tint.green * ratio,
    blue = base.blue * (1 - ratio) + tint.blue * ratio,
    alpha = 1f
)

private fun scheme(accent: Color, tint: Color = Color(0xFF000000)): ColorScheme = darkColorScheme(
    primary = accent,
    onPrimary = Color(0xFF0A0A0A),
    primaryContainer = blend(DarkSurfaceVariant, accent, 0.30f),
    onPrimaryContainer = accent,
    secondary = White,
    onSecondary = Color(0xFF0A0A0A),
    secondaryContainer = blend(DarkSurfaceVariant, tint, 0.30f),
    onSecondaryContainer = White,
    tertiary = accent,
    background = blend(DarkBackground, tint, 0.10f),
    onBackground = White,
    surface = blend(DarkSurface, tint, 0.12f),
    onSurface = White,
    surfaceVariant = blend(DarkSurfaceVariant, tint, 0.14f),
    onSurfaceVariant = LightGray,
    outline = DarkOutline,
    outlineVariant = MidGray,
    error = accent,
    onError = Color(0xFF0A0A0A)
)

val ThemeOptions: List<Pair<String, String>> = listOf(
    "orange" to "Orange",
    "mono" to "Mono",
    "ocean" to "Océan",
    "foret" to "Forêt",
    "coucher" to "Coucher de soleil",
    "galaxie" to "Galaxie",
    "framboise" to "Framboise",
    "or" to "Or",
    "ice" to "Ice",
    "menthe" to "Menthe",
    "violet" to "Violet",
    "magenta" to "Magenta",
    "ciel" to "Ciel",
    "corail" to "Corail",
    "ambre" to "Ambre",
    "rouge" to "Rouge"
)

private fun schemeFor(name: String): ColorScheme = when (name) {
    "ocean" -> scheme(Color(0xFF4FC3F7), Color(0xFF0A3D62))
    "foret" -> scheme(Color(0xFF81C784), Color(0xFF1B5E20))
    "coucher" -> scheme(Color(0xFFFFB86B), Color(0xFF6E2B4F))
    "galaxie" -> scheme(Color(0xFFB388FF), Color(0xFF24146B))
    "framboise" -> scheme(Color(0xFFFF80AB), Color(0xFF7A1038))
    "or" -> scheme(Color(0xFFFFD54F), Color(0xFF6B4E00))
    "mono" -> scheme(Color(0xFFF4F4F4))
    "ice" -> scheme(Color(0xFF9CC7FF))
    "menthe" -> scheme(Color(0xFF66E2B3))
    "violet" -> scheme(Color(0xFFB79CFF))
    "magenta" -> scheme(Color(0xFFFF6FC8))
    "ciel" -> scheme(Color(0xFF6FE3F0))
    "corail" -> scheme(Color(0xFFFF8D7A))
    "ambre" -> scheme(Color(0xFFFFD166))
    "rouge" -> scheme(Color(0xFFFF4D4D))
    else -> scheme(Color(0xFFFF6900))
}

private val AppTypography = Typography(
    displayLarge = TextStyle(
        fontSize = 64.sp, fontWeight = FontWeight.Black, letterSpacing = (-2.5).sp,
        lineHeight = 66.sp
    ),
    displayMedium = TextStyle(
        fontSize = 44.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1.5).sp,
        lineHeight = 48.sp
    ),
    displaySmall = TextStyle(
        fontSize = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.75).sp,
        lineHeight = 38.sp
    ),
    headlineLarge = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.Bold, lineHeight = 34.sp),
    headlineMedium = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.SemiBold, lineHeight = 30.sp),
    headlineSmall = TextStyle(fontSize = 21.sp, fontWeight = FontWeight.SemiBold, lineHeight = 26.sp),
    titleLarge = TextStyle(
        fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.25).sp, lineHeight = 27.sp
    ),
    titleMedium = TextStyle(
        fontSize = 18.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp, lineHeight = 23.sp
    ),
    titleSmall = TextStyle(
        fontSize = 15.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.1.sp, lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontSize = 16.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.2.sp, lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.15.sp, lineHeight = 21.sp
    ),
    bodySmall = TextStyle(
        fontSize = 12.5.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.2.sp, lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.4.sp, lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.5.sp, lineHeight = 14.sp
    ),
    labelSmall = TextStyle(
        fontSize = 10.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.5.sp, lineHeight = 13.sp
    )
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(14.dp),
    small = RoundedCornerShape(20.dp),
    medium = RoundedCornerShape(26.dp),
    large = RoundedCornerShape(32.dp),
    extraLarge = RoundedCornerShape(40.dp)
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
