package com.aurora.music.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object AuroraColors {
    val Black = Color(0xFF000000)
    val Surface = Color(0xFF0D0D12)
    val Purple = Color(0xFFB388FF)
    val Blue = Color(0xFF448AFF)
    val OnDark = Color(0xFFEDE7F6)
}

private val AmoledColorScheme = darkColorScheme(
    primary = AuroraColors.Purple,
    secondary = AuroraColors.Blue,
    background = AuroraColors.Black,
    surface = AuroraColors.Surface,
    onPrimary = AuroraColors.Black,
    onSecondary = AuroraColors.Black,
    onBackground = AuroraColors.OnDark,
    onSurface = AuroraColors.OnDark
)

@Composable
fun AuroraTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = AmoledColorScheme, content = content)
}
