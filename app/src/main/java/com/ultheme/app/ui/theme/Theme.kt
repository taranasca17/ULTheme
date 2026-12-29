package com.ultheme.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BgBlack = Color(0xFF0A0A0F)
val SurfaceDark = Color(0xFF14141C)
val SurfaceElevated = Color(0xFF1E1E2A)
val AccentPurple = Color(0xFF7C4DFF)
val AccentOrange = Color(0xFFFF7A2F)
val TextPrimary = Color(0xFFF3F3F8)
val TextSecondary = Color(0xFF9C9CB2)

fun parseHexColor(hex: String, fallback: Color = BgBlack): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(fallback)
}

private val DarkColors = darkColorScheme(
    primary = AccentPurple,
    secondary = AccentOrange,
    background = BgBlack,
    surface = SurfaceDark,
    surfaceVariant = SurfaceElevated,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    onSurfaceVariant = TextSecondary
)

@Composable
fun ULThemeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        content = content
    )
}
