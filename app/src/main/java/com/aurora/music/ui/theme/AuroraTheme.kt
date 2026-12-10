package com.aurora.music.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class AuroraPalette(
    val id: String,
    val name: String,
    val background: Color,
    val surface: Color,
    val primary: Color,
    val secondary: Color,
    val onBackground: Color,
    val gradientTop: Color
)

val AuroraPalettes = listOf(
    AuroraPalette(
        "aurora", "Aurora Pro",
        Color(0xFF07040F), Color(0xFF130B24), Color(0xFFB388FF),
        Color(0xFF448AFF), Color(0xFFEDE7F6), Color(0xFF2A1060)
    ),
    AuroraPalette(
        "neon", "Neón",
        Color(0xFF0A0510), Color(0xFF1A0A1E), Color(0xFFFF4DA6),
        Color(0xFFFF8A3D), Color(0xFFFFE6F2), Color(0xFF4A0F3A)
    ),
    AuroraPalette(
        "galaxia", "Galaxia",
        Color(0xFF030614), Color(0xFF0B1230), Color(0xFF5C8DFF),
        Color(0xFF9C6BFF), Color(0xFFE8EEFF), Color(0xFF0F2A6B)
    ),
    AuroraPalette(
        "minimalista", "Minimalista",
        Color(0xFF000000), Color(0xFF111111), Color(0xFFFFFFFF),
        Color(0xFF9E9E9E), Color(0xFFEEEEEE), Color(0xFF1C1C1C)
    ),
    AuroraPalette(
        "cristal", "Cristal",
        Color(0xFF04101A), Color(0xFF0A2231), Color(0xFF4DD0E1),
        Color(0xFF80DEEA), Color(0xFFE0F7FA), Color(0xFF0B4A63)
    ),
    AuroraPalette(
        "anime", "Anime",
        Color(0xFF0F0716), Color(0xFF211033), Color(0xFFFF7BD0),
        Color(0xFF7BE0FF), Color(0xFFFFEAF7), Color(0xFF4B1A6E)
    ),
    AuroraPalette(
        "naturaleza", "Naturaleza",
        Color(0xFF04100A), Color(0xFF0B2216), Color(0xFF69F0AE),
        Color(0xFFC6FF00), Color(0xFFE8F5E9), Color(0xFF0F4A2A)
    ),
    AuroraPalette(
        "fuego", "Fuego",
        Color(0xFF100503), Color(0xFF2A0F08), Color(0xFFFF7043),
        Color(0xFFFFC107), Color(0xFFFFEDE5), Color(0xFF6B1A0A)
    ),
    AuroraPalette(
        "oceano", "Océano",
        Color(0xFF020B16), Color(0xFF08213A), Color(0xFF40C4FF),
        Color(0xFF2979FF), Color(0xFFE1F5FE), Color(0xFF0A3A70)
    )
)

fun paletteById(id: String?): AuroraPalette =
    AuroraPalettes.firstOrNull { it.id == id } ?: AuroraPalettes.first()

val LocalAuroraPalette = staticCompositionLocalOf { AuroraPalettes.first() }

@Composable
fun AuroraTheme(palette: AuroraPalette, content: @Composable () -> Unit) {
    val scheme = darkColorScheme(
        primary = palette.primary,
        onPrimary = Color.Black,
        secondary = palette.secondary,
        onSecondary = Color.Black,
        background = palette.background,
        onBackground = palette.onBackground,
        surface = palette.surface,
        onSurface = palette.onBackground,
        surfaceVariant = palette.surface,
        onSurfaceVariant = palette.onBackground.copy(alpha = 0.7f),
        outline = palette.primary.copy(alpha = 0.5f)
    )
    CompositionLocalProvider(LocalAuroraPalette provides palette) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
