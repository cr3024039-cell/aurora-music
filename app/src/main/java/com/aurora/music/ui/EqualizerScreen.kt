package com.aurora.music.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aurora.music.ui.theme.LocalAuroraPalette
import kotlin.math.abs
import kotlin.math.round

private const val EQ_MIN = -12f
private const val EQ_MAX = 12f
private const val TONE_RANGE = 9f
private const val CROSSFADE_MAX = 12

private fun formatDb(db: Float): String =
    if (abs(db) < 0.05f) "0 dB" else "%+.1f dB".format(db)

private fun formatToneDb(db: Float): String =
    if (abs(db) < 0.5f) "0 dB" else "%+.0f dB".format(db)

private fun formatFreq(hz: Int): String {
    if (hz < 1000) return "$hz Hz"
    val k = hz / 1000f
    return if (k % 1f == 0f) "${k.toInt()} kHz" else "${(k * 10).toInt() / 10f} kHz"
}

@Composable
fun EqualizerScreen(vm: PlayerViewModel, onBack: () -> Unit) {
    val p = LocalAuroraPalette.current
    val audio = vm.audio
    val levels = vm.bandLevels
    val freqs = vm.eqBandFreqs
    var menuOpen by remember { mutableStateOf(false) }
    var showSave by remember { mutableStateOf(false) }
    val currentName = vm.allPresets.firstOrNull { it.id == audio.presetId }?.name ?: "Personalizado"
    val cardShape = RoundedCornerShape(20.dp)

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader("Ecualizador", onBack) {
            Switch(checked = audio.eqEnabled, onCheckedChange = { vm.setEqEnabled(it) })
            Spacer(Modifier.width(8.dp))
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { menuOpen = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(currentName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        vm.allPresets.forEach { preset ->
                            if (preset.builtIn) {
                                DropdownMenuItem(
                                    text = { Text(preset.name) },
                                    onClick = {
                                        vm.applyPreset(preset)
                                        menuOpen = false
                                    }
                                )
                            } else {
                                DropdownMenuItem(
                                    text = { Text(preset.name) },
                                    onClick = {
                                        vm.applyPreset(preset)
                                        menuOpen = false
                                    },
                                    trailingIcon = {
                                        Icon(
                                            Icons.Filled.Close,
                                            contentDescription = "Borrar preajuste",
                                            modifier = Modifier.clickable {
                                                vm.deleteCustomPreset(preset.id)
                                            }
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
                OutlinedButton(onClick = { vm.resetEq() }) { Text("Restablecer") }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(p.surface.copy(alpha = 0.9f))
                    .neonBorder(cardShape)
                    .padding(vertical = 12.dp, horizontal = 4.dp)
            ) {
                levels.forEachIndexed { i, db ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = formatDb(db),
                            color = p.onBackground,
                            fontSize = 10.sp,
                            maxLines = 1
                        )
                        VerticalSlider(
                            value = db,
                            enabled = audio.eqEnabled,
                            onChange = { vm.setBandLevel(i, it) },
                            modifier = Modifier.height(190.dp)
                        )
                        Text(
                            text = formatFreq(freqs.getOrNull(i) ?: 0),
                            color = p.onBackground.copy(alpha = 0.8f),
                            fontSize = 10.sp,
                            maxLines = 1
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(p.surface.copy(alpha = 0.9f))
                    .neonBorder(cardShape)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ToneSlider("Graves", audio.bassTone) { vm.setBassTone(it) }
                ToneSlider("Agudos", audio.trebleTone) { vm.setTrebleTone(it) }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(p.surface.copy(alpha = 0.9f))
                    .neonBorder(cardShape)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Equalizer,
                        contentDescription = null,
                        tint = p.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Mejora de sonido",
                            color = p.onBackground,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Realza graves y brillo. Ayuda con archivos de baja calidad, pero no recupera el detalle perdido.",
                            color = p.onBackground.copy(alpha = 0.75f),
                            fontSize = 12.sp
                        )
                    }
                    Switch(
                        checked = audio.enhance,
                        onCheckedChange = { vm.setEnhance(it) }
                    )
                }
                if (audio.enhance) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Intensidad",
                            color = p.onBackground,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${(audio.enhanceLevel * 100).toInt()}%",
                            color = p.onBackground.copy(alpha = 0.85f)
                        )
                    }
                    SeekBar(
                        fraction = audio.enhanceLevel,
                        onChange = { vm.setEnhanceLevel(it) },
                        onFinished = {}
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(p.surface.copy(alpha = 0.9f))
                    .neonBorder(cardShape)
                    .padding(vertical = 4.dp)
            ) {
                EffectRow(
                    Icons.Filled.GraphicEq,
                    "Bass Boost",
                    audio.bassBoost
                ) { vm.setBassBoost(it) }
                EffectRow(
                    Icons.Filled.AutoAwesome,
                    "Sonido 3D",
                    audio.virtualizer
                ) { vm.setVirtualizer(it) }
                EffectRow(
                    Icons.AutoMirrored.Filled.VolumeUp,
                    "Refuerzo de volumen",
                    audio.loudness
                ) { vm.setLoudness(it) }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(p.surface.copy(alpha = 0.9f))
                    .neonBorder(cardShape)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Tune,
                        contentDescription = null,
                        tint = p.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Crossfade (beta)",
                            color = p.onBackground,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Mezcla el final de una canción con el inicio de la siguiente.",
                            color = p.onBackground.copy(alpha = 0.75f),
                            fontSize = 12.sp
                        )
                    }
                    Text(
                        text = if (audio.crossfadeSeconds == 0) "Apagado" else "${audio.crossfadeSeconds} s",
                        color = p.onBackground.copy(alpha = 0.9f),
                        fontWeight = FontWeight.Bold
                    )
                }
                SeekBar(
                    fraction = audio.crossfadeSeconds / CROSSFADE_MAX.toFloat(),
                    onChange = { vm.setCrossfade(round(it * CROSSFADE_MAX).toInt()) },
                    onFinished = {}
                )
            }

            Button(
                onClick = { showSave = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Guardar preajuste")
            }

            Text(
                text = "Los efectos dependen de tu teléfono: en algunos modelos se notan más que en otros.",
                color = p.onBackground.copy(alpha = 0.7f),
                fontSize = 12.sp
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showSave) {
        EqNameDialog(
            onConfirm = { name ->
                vm.saveCustomPreset(name)
                showSave = false
            },
            onDismiss = { showSave = false }
        )
    }
}

@Composable
private fun EqNameDialog(onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Guardar preajuste") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                label = { Text("Nombre") }
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name) }, enabled = name.isNotBlank()) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun ToneSlider(label: String, value: Float, onChange: (Float) -> Unit) {
    val p = LocalAuroraPalette.current
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, color = p.onBackground, fontWeight = FontWeight.Bold)
            Text(text = formatToneDb(value), color = p.onBackground.copy(alpha = 0.85f))
        }
        SeekBar(
            fraction = (value + TONE_RANGE) / (TONE_RANGE * 2f),
            onChange = { f ->
                onChange(round(-TONE_RANGE + f * TONE_RANGE * 2f))
            },
            onFinished = {}
        )
    }
}

@Composable
private fun EffectRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    val p = LocalAuroraPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = p.primary, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(14.dp))
        Text(
            text = title,
            color = p.onBackground,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

private fun valueAt(y: Float, height: Float, pad: Float): Float {
    val usable = (height - 2f * pad).coerceAtLeast(1f)
    val frac = 1f - ((y - pad) / usable).coerceIn(0f, 1f)
    val raw = EQ_MIN + frac * (EQ_MAX - EQ_MIN)
    return (round(raw * 2f) / 2f).coerceIn(EQ_MIN, EQ_MAX)
}

@Composable
private fun VerticalSlider(
    value: Float,
    enabled: Boolean,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalAuroraPalette.current
    val latestOnChange by rememberUpdatedState(onChange)

    Canvas(
        modifier = modifier
            .width(44.dp)
            .pointerInput(enabled) {
                if (enabled) {
                    detectTapGestures { offset ->
                        val pad = 12.dp.toPx()
                        latestOnChange(valueAt(offset.y, size.height.toFloat(), pad))
                    }
                }
            }
            .pointerInput(enabled) {
                if (enabled) {
                    detectVerticalDragGestures(
                        onDragStart = { offset ->
                            val pad = 12.dp.toPx()
                            latestOnChange(valueAt(offset.y, size.height.toFloat(), pad))
                        }
                    ) { change, _ ->
                        change.consume()
                        val pad = 12.dp.toPx()
                        latestOnChange(valueAt(change.position.y, size.height.toFloat(), pad))
                    }
                }
            }
    ) {
        val alpha = if (enabled) 1f else 0.4f
        val pad = 12.dp.toPx()
        val usable = size.height - 2f * pad
        val cx = size.width / 2f
        val frac = ((value - EQ_MIN) / (EQ_MAX - EQ_MIN)).coerceIn(0f, 1f)
        val thumbY = pad + (1f - frac) * usable
        val zeroY = pad + 0.5f * usable
        val stroke = 4.dp.toPx()

        drawLine(
            color = p.onBackground.copy(alpha = 0.2f * alpha),
            start = Offset(cx, pad),
            end = Offset(cx, size.height - pad),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = p.onBackground.copy(alpha = 0.35f * alpha),
            start = Offset(cx - 9.dp.toPx(), zeroY),
            end = Offset(cx + 9.dp.toPx(), zeroY),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = p.primary.copy(alpha = alpha),
            start = Offset(cx, zeroY),
            end = Offset(cx, thumbY),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = p.primary.copy(alpha = 0.3f * alpha),
            radius = 14.dp.toPx(),
            center = Offset(cx, thumbY)
        )
        drawCircle(
            color = p.primary.copy(alpha = alpha),
            radius = 8.dp.toPx(),
            center = Offset(cx, thumbY)
        )
    }
}
