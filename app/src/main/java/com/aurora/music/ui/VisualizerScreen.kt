package com.aurora.music.ui

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aurora.music.data.SPECTRUM_BANDS
import com.aurora.music.ui.theme.LocalAuroraPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private val modeNames = listOf("Espectro", "Ondas", "Circular")

private val vizColors = listOf(
    Color(0xFFFF4DA6) to Color(0xFFFF8A3D),
    Color(0xFF69F0AE) to Color(0xFFC6FF00),
    Color(0xFF40C4FF) to Color(0xFF2979FF),
    Color(0xFFFF5252) to Color(0xFFFFD740),
    Color(0xFFFFFFFF) to Color(0xFF9E9E9E)
)

@Composable
fun VisualizerScreen(vm: PlayerViewModel) {
    val p = LocalAuroraPalette.current
    val viz: VisualizerViewModel = viewModel()
    val settings = viz.settings
    var full by remember { mutableStateOf(false) }
    val canvasShape = RoundedCornerShape(20.dp)

    LaunchedEffect(vm.currentSong?.id) { viz.analyze(vm.currentSong) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader("Visualizador")

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                modeNames.forEachIndexed { index, name ->
                    FilterChip(
                        selected = settings.mode == index,
                        onClick = {
                            viz.update { it.copy(mode = index) }
                            viz.save()
                        },
                        label = { Text(name) }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .clip(canvasShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .neonBorder(canvasShape)
            ) {
                VisualizerCanvas(vm, viz, Modifier.fillMaxSize())
            }

            val status = when {
                vm.currentSong == null -> "Reproduce una canción para ver el visualizador."
                viz.analyzing -> "Analizando la canción…"
                viz.failed -> "No se pudo analizar esta canción. Se muestra una animación de ejemplo."
                else -> ""
            }
            if (status.isNotEmpty()) {
                Text(text = status, color = p.onBackground.copy(alpha = 0.8f), fontSize = 13.sp)
            }

            Text(text = "Colores", color = p.onBackground, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ColorDot(
                    brush = Brush.linearGradient(listOf(p.primary, p.secondary)),
                    selected = settings.colorIndex == 0
                ) {
                    viz.update { it.copy(colorIndex = 0) }
                    viz.save()
                }
                vizColors.forEachIndexed { index, (a, b) ->
                    ColorDot(
                        brush = Brush.linearGradient(listOf(a, b)),
                        selected = settings.colorIndex == index + 1
                    ) {
                        viz.update { it.copy(colorIndex = index + 1) }
                        viz.save()
                    }
                }
            }

            LabeledSeekBar("Sensibilidad", settings.sensitivity, {
                viz.update { s -> s.copy(sensitivity = it) }
            }, viz::save)
            LabeledSeekBar("Velocidad", settings.speed, {
                viz.update { s -> s.copy(speed = it) }
            }, viz::save)
            LabeledSeekBar("Brillo", settings.brightness, {
                viz.update { s -> s.copy(brightness = it) }
            }, viz::save)

            Button(
                onClick = { full = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Pantalla completa")
            }
        }
    }

    if (full) {
        Dialog(
            onDismissRequest = { full = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .pointerInput(Unit) { detectTapGestures { full = false } }
            ) {
                VisualizerCanvas(vm, viz, Modifier.fillMaxSize())
                Text(
                    text = "Toca para salir",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 12.sp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(24.dp)
                )
            }
        }
    }
}

@Composable
private fun LabeledSeekBar(
    label: String,
    value: Float,
    onChange: (Float) -> Unit,
    onFinished: () -> Unit
) {
    val p = LocalAuroraPalette.current
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, color = p.onBackground, fontWeight = FontWeight.Bold)
            Text(text = "${(value * 100).toInt()}%", color = p.onBackground.copy(alpha = 0.8f))
        }
        SeekBar(fraction = value, onChange = onChange, onFinished = onFinished)
    }
}

@Composable
private fun ColorDot(brush: Brush, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(brush)
            .border(
                if (selected) 3.dp else 1.dp,
                if (selected) Color.White else Color.White.copy(alpha = 0.3f),
                CircleShape
            )
            .clickable(onClick = onClick)
    )
}

private fun fallbackLevels(nowMs: Long, out: FloatArray) {
    for (b in out.indices) {
        out[b] = 0.25f + 0.2f * sin(nowMs / 260f + b * 0.6f)
    }
}

@Composable
private fun VisualizerCanvas(
    vm: PlayerViewModel,
    viz: VisualizerViewModel,
    modifier: Modifier
) {
    val p = LocalAuroraPalette.current
    val settings = viz.settings
    val spectrum = viz.spectrum
    val bandCount = spectrum?.bandCount ?: SPECTRUM_BANDS
    val levels = remember(bandCount) { FloatArray(bandCount) }
    val scratch = remember(bandCount) { FloatArray(bandCount) }
    var tick by remember { mutableLongStateOf(0L) }
    val currentSettings by rememberUpdatedState(settings)
    val currentSpectrum by rememberUpdatedState(spectrum)
    val analyzing = viz.analyzing

    LaunchedEffect(bandCount) {
        var lastVmPos = -1L
        var anchor = SystemClock.elapsedRealtime()
        while (true) {
            withFrameNanos { frameNanos ->
                val now = SystemClock.elapsedRealtime()
                val vmPos = vm.positionMs
                if (vmPos != lastVmPos) {
                    lastVmPos = vmPos
                    anchor = now
                }
                val playing = vm.playing
                val estimated = if (playing) vmPos + (now - anchor) else vmPos
                val s = currentSettings
                val sp = currentSpectrum

                if (playing && vm.currentSong != null) {
                    if (sp != null) {
                        sp.fill(estimated, scratch)
                    } else if (!viz.analyzing) {
                        fallbackLevels(now, scratch)
                    } else {
                        scratch.fill(0f)
                    }
                } else {
                    scratch.fill(0f)
                }

                val gain = 0.5f + s.sensitivity * 1.5f
                val attack = 0.35f + s.speed * 0.55f
                val release = 0.06f + s.speed * 0.4f
                for (i in 0 until bandCount) {
                    val target = (scratch[i] * gain).coerceIn(0f, 1f)
                    val current = levels[i]
                    levels[i] = current + (target - current) * (if (target > current) attack else release)
                }
                tick = frameNanos
            }
        }
    }

    val colors = if (settings.colorIndex == 0 || settings.colorIndex > vizColors.size) {
        p.primary to p.secondary
    } else {
        vizColors[settings.colorIndex - 1]
    }
    val alpha = 0.35f + 0.65f * settings.brightness
    val glow = settings.brightness

    BoxWithConstraints(modifier = modifier) {
        val minSide = minOf(maxWidth, maxHeight)
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (tick < 0L) return@Canvas
            when (settings.mode) {
                0 -> drawBars(levels, colors.first, colors.second, glow, alpha)
                1 -> drawWave(levels, colors.first, colors.second, alpha)
                else -> drawRing(levels, colors.first, colors.second, glow, alpha)
            }
        }
        if (settings.mode == 2) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(minSide * 0.46f)
            ) {
                SongCover(
                    song = vm.currentSong,
                    sizePx = 400,
                    modifier = Modifier.fillMaxSize(),
                    corner = 999.dp,
                    iconSize = 48.dp
                )
            }
        }
        if (analyzing && vm.currentSong != null) {
            Text(
                text = "Analizando…",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 12.sp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp)
            )
        }
    }
}

private fun DrawScope.drawBars(
    levels: FloatArray,
    c1: Color,
    c2: Color,
    glow: Float,
    alpha: Float
) {
    val n = levels.size
    if (n == 0) return
    val slot = size.width / n
    val barWidth = slot * 0.62f
    val maxHeight = size.height * 0.92f
    val minHeight = 3.dp.toPx()
    for (i in 0 until n) {
        val h = max(minHeight, levels[i] * maxHeight)
        val x = i * slot + (slot - barWidth) / 2f
        val top = size.height - h
        val color = lerp(c1, c2, if (n > 1) i / (n - 1f) else 0f)
        if (glow > 0.05f) {
            drawRoundRect(
                color = color.copy(alpha = 0.25f * glow * alpha),
                topLeft = Offset(x - barWidth * 0.3f, top - barWidth * 0.3f),
                size = Size(barWidth * 1.6f, h + barWidth * 0.6f),
                cornerRadius = CornerRadius(barWidth)
            )
        }
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(color.copy(alpha = alpha), color.copy(alpha = alpha * 0.55f)),
                startY = top,
                endY = size.height
            ),
            topLeft = Offset(x, top),
            size = Size(barWidth, h),
            cornerRadius = CornerRadius(barWidth / 2f)
        )
    }
}

private fun DrawScope.drawWave(
    levels: FloatArray,
    c1: Color,
    c2: Color,
    alpha: Float
) {
    val n = levels.size
    if (n < 2) return
    val cy = size.height / 2f
    val amp = size.height * 0.45f
    val dx = size.width / (n - 1)

    val path = Path()
    path.moveTo(0f, cy - levels[0] * amp)
    for (i in 1 until n) {
        val x0 = (i - 1) * dx
        val y0 = cy - levels[i - 1] * amp
        val x1 = i * dx
        val y1 = cy - levels[i] * amp
        path.quadraticTo(x0, y0, (x0 + x1) / 2f, (y0 + y1) / 2f)
    }
    path.lineTo((n - 1) * dx, cy - levels[n - 1] * amp)
    for (i in n - 1 downTo 1) {
        val x0 = i * dx
        val y0 = cy + levels[i] * amp
        val x1 = (i - 1) * dx
        val y1 = cy + levels[i - 1] * amp
        path.quadraticTo(x0, y0, (x0 + x1) / 2f, (y0 + y1) / 2f)
    }
    path.lineTo(0f, cy + levels[0] * amp)
    path.close()

    drawLine(
        color = c1.copy(alpha = 0.3f * alpha),
        start = Offset(0f, cy),
        end = Offset(size.width, cy),
        strokeWidth = 1.dp.toPx()
    )
    drawPath(
        path = path,
        brush = Brush.horizontalGradient(
            colors = listOf(c1.copy(alpha = 0.5f * alpha), c2.copy(alpha = 0.5f * alpha)),
            startX = 0f,
            endX = size.width
        )
    )
    drawPath(
        path = path,
        brush = Brush.horizontalGradient(
            colors = listOf(c1.copy(alpha = alpha), c2.copy(alpha = alpha)),
            startX = 0f,
            endX = size.width
        ),
        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawRing(
    levels: FloatArray,
    c1: Color,
    c2: Color,
    glow: Float,
    alpha: Float
) {
    val n = levels.size
    if (n == 0) return
    val cx = size.width / 2f
    val cy = size.height / 2f
    val minSide = min(size.width, size.height)
    val base = minSide * 0.25f
    val maxLength = minSide * 0.2f
    val count = n * 2
    val stroke = max(2.dp.toPx(), minSide * 0.012f)

    drawCircle(
        color = c1.copy(alpha = 0.5f * alpha),
        radius = base,
        center = Offset(cx, cy),
        style = Stroke(width = 2.dp.toPx())
    )
    for (k in 0 until count) {
        val index = if (k < n) k else count - 1 - k
        val angle = (2.0 * PI * k / count - PI / 2.0).toFloat()
        val length = max(2.dp.toPx(), levels[index] * maxLength)
        val cosA = cos(angle)
        val sinA = sin(angle)
        val start = Offset(cx + cosA * (base + stroke), cy + sinA * (base + stroke))
        val end = Offset(
            cx + cosA * (base + stroke + length),
            cy + sinA * (base + stroke + length)
        )
        val color = lerp(c1, c2, k.toFloat() / count)
        if (glow > 0.05f) {
            drawLine(
                color = color.copy(alpha = 0.25f * glow * alpha),
                start = start,
                end = end,
                strokeWidth = stroke * 2.2f,
                cap = StrokeCap.Round
            )
        }
        drawLine(
            color = color.copy(alpha = alpha),
            start = start,
            end = end,
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}
