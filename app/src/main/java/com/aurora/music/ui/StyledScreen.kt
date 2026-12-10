package com.aurora.music.ui

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import com.aurora.music.ui.theme.LocalAuroraPalette

fun adjustTone(color: Color, tone: Float): Color =
    if (tone >= 0f) {
        lerp(color, Color.White, tone.coerceIn(0f, 1f))
    } else {
        lerp(color, Color.Black, (-tone).coerceIn(0f, 1f))
    }

fun fontWeightFor(level: Int): FontWeight = when (level) {
    1 -> FontWeight.SemiBold
    2 -> FontWeight.Black
    else -> FontWeight.Normal
}

private fun typographyFor(level: Int): Typography {
    val t = Typography()
    if (level == 0) return t
    val w = fontWeightFor(level)
    return t.copy(
        displayLarge = t.displayLarge.copy(fontWeight = w),
        displayMedium = t.displayMedium.copy(fontWeight = w),
        displaySmall = t.displaySmall.copy(fontWeight = w),
        headlineLarge = t.headlineLarge.copy(fontWeight = w),
        headlineMedium = t.headlineMedium.copy(fontWeight = w),
        headlineSmall = t.headlineSmall.copy(fontWeight = w),
        titleLarge = t.titleLarge.copy(fontWeight = w),
        titleMedium = t.titleMedium.copy(fontWeight = w),
        titleSmall = t.titleSmall.copy(fontWeight = w),
        bodyLarge = t.bodyLarge.copy(fontWeight = w),
        bodyMedium = t.bodyMedium.copy(fontWeight = w),
        bodySmall = t.bodySmall.copy(fontWeight = w),
        labelLarge = t.labelLarge.copy(fontWeight = w),
        labelMedium = t.labelMedium.copy(fontWeight = w),
        labelSmall = t.labelSmall.copy(fontWeight = w)
    )
}

@Composable
fun StyledScreen(scope: String, vm: PlayerViewModel, content: @Composable () -> Unit) {
    val base = vm.palette
    val setting = vm.styleFor(scope)
    val color = remember(base, setting.tone) { adjustTone(base.onBackground, setting.tone) }
    val typography = remember(setting.weight) { typographyFor(setting.weight) }
    val adjusted = remember(base, color) { base.copy(onBackground = color) }

    CompositionLocalProvider(
        LocalAuroraPalette provides adjusted,
        LocalContentColor provides color
    ) {
        MaterialTheme(
            colorScheme = MaterialTheme.colorScheme.copy(onBackground = color),
            typography = typography,
            content = content
        )
    }
}
