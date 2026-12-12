package com.aurora.music.ui

import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aurora.music.ui.theme.LocalAuroraPalette
import kotlinx.coroutines.delay
import kotlin.math.abs

private const val OFFSET_STEP_MS = 250L

@Composable
fun LyricsScreen(vm: PlayerViewModel, onBack: () -> Unit) {
    val p = LocalAuroraPalette.current
    val lyricsVm: LyricsViewModel = viewModel()
    val song = vm.currentSong
    val lyrics = lyricsVm.lyrics
    val scale = lyricsVm.fontScale
    var autoFollow by remember { mutableStateOf(true) }
    var showPaste by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val cardShape = RoundedCornerShape(20.dp)

    LaunchedEffect(song?.id) { lyricsVm.load(song) }

    val importPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        val target = vm.currentSong
        if (uri != null && target != null) lyricsVm.importFile(target, uri)
    }

    val position by produceState(0L) {
        var lastVmPosition = -1L
        var anchor = SystemClock.elapsedRealtime()
        while (true) {
            val now = SystemClock.elapsedRealtime()
            val vmPosition = vm.positionMs
            if (vmPosition != lastVmPosition) {
                lastVmPosition = vmPosition
                anchor = now
            }
            value = if (vm.playing) vmPosition + (now - anchor) else vmPosition
            delay(80)
        }
    }

    val offset = song?.let { lyricsVm.offsetFor(it.id) } ?: 0L

    val currentIndex = remember(lyrics, position, offset) {
        val data = lyrics
        if (data == null || !data.synced) {
            -1
        } else {
            val target = position - offset
            var low = 0
            var high = data.lines.size - 1
            var answer = -1
            while (low <= high) {
                val mid = (low + high) / 2
                if (data.lines[mid].timeMs <= target) {
                    answer = mid
                    low = mid + 1
                } else {
                    high = mid - 1
                }
            }
            answer
        }
    }

    LaunchedEffect(lyrics) { listState.scrollToItem(0) }
    LaunchedEffect(currentIndex, autoFollow) {
        if (autoFollow && currentIndex >= 0) listState.animateScrollToItem(currentIndex)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader("Letras", onBack) {
            TextButton(onClick = { lyricsVm.adjustFont(-0.1f) }) {
                Text("A−", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = { lyricsVm.adjustFont(0.1f) }) {
                Text("A+", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val edge = maxHeight / 2
            when {
                song == null -> CenterText("Reproduce una canción para ver su letra.")
                lyricsVm.loading -> CenterText("Cargando…")
                lyrics == null -> CenterText(
                    "No hay letra para esta canción.\nBúscala en Internet, impórtala o pégala."
                )
                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = edge,
                        bottom = edge,
                        start = 24.dp,
                        end = 24.dp
                    ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    itemsIndexed(lyrics.lines) { index, line ->
                        if (line.text.isEmpty()) {
                            Spacer(Modifier.height(14.dp))
                        } else {
                            val isCurrent = index == currentIndex
                            val color = when {
                                !lyrics.synced -> p.onBackground.copy(alpha = 0.9f)
                                isCurrent -> p.primary
                                else -> p.onBackground.copy(alpha = 0.55f)
                            }
                            Text(
                                text = line.text,
                                color = color,
                                fontSize = ((if (isCurrent) 22f else 18f) * scale).sp,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (lyrics.synced) {
                                            Modifier.clickable {
                                                vm.seekTo(line.timeMs + offset)
                                            }
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .padding(vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 300.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clip(cardShape)
                .background(p.surface.copy(alpha = 0.92f))
                .neonBorder(cardShape)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (lyrics != null && !lyrics.synced) {
                Text(
                    text = "Esta letra no está sincronizada: se muestra completa, sin seguir la canción.",
                    color = p.onBackground.copy(alpha = 0.8f),
                    fontSize = 12.sp
                )
            }

            if (lyrics?.synced == true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Sincronización",
                        color = p.onBackground,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (offset == 0L) "0 s" else "%+.2f s".format(offset / 1000f),
                        color = p.onBackground.copy(alpha = 0.85f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { song?.let { lyricsVm.setOffset(it.id, offset - OFFSET_STEP_MS) } },
                        modifier = Modifier.weight(1f)
                    ) { Text("− 0.25 s", fontSize = 13.sp) }
                    OutlinedButton(
                        onClick = { song?.let { lyricsVm.setOffset(it.id, offset + OFFSET_STEP_MS) } },
                        modifier = Modifier.weight(1f)
                    ) { Text("+ 0.25 s", fontSize = 13.sp) }
                    OutlinedButton(
                        onClick = { song?.let { lyricsVm.setOffset(it.id, 0L) } },
                        modifier = Modifier.weight(1f)
                    ) { Text("Reiniciar", fontSize = 13.sp) }
                }
                Text(
                    text = "Si la letra sale tarde, usa −. Si sale pronto, usa +.",
                    color = p.onBackground.copy(alpha = 0.7f),
                    fontSize = 12.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Seguir la letra automáticamente",
                        color = p.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = autoFollow, onCheckedChange = { autoFollow = it })
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { song?.let { lyricsVm.searchOnline(it) } },
                    enabled = song != null && !lyricsVm.searching,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        if (lyricsVm.searching) "Buscando…" else "Buscar en Internet",
                        fontSize = 13.sp
                    )
                }
                OutlinedButton(
                    onClick = { importPicker.launch(arrayOf("*/*")) },
                    enabled = song != null,
                    modifier = Modifier.weight(1f)
                ) { Text("Importar .lrc", fontSize = 13.sp) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { showPaste = true },
                    enabled = song != null,
                    modifier = Modifier.weight(1f)
                ) { Text("Pegar letra", fontSize = 13.sp) }
                OutlinedButton(
                    onClick = { song?.let { lyricsVm.remove(it) } },
                    enabled = song != null && lyrics != null,
                    modifier = Modifier.weight(1f)
                ) { Text("Quitar letra", fontSize = 13.sp) }
            }

            lyricsVm.message?.let {
                Text(text = it, color = p.primary, fontSize = 13.sp)
            }
            Text(
                text = "La búsqueda envía el título, el artista, el álbum y la duración a lrclib.net. Las letras se guardan solo en tu teléfono.",
                color = p.onBackground.copy(alpha = 0.6f),
                fontSize = 11.sp
            )
        }
    }

    if (showPaste) {
        PasteDialog(
            onConfirm = { text ->
                song?.let { lyricsVm.saveText(it, text) }
                showPaste = false
            },
            onDismiss = { showPaste = false }
        )
    }
}

@Composable
private fun CenterText(text: String) {
    val p = LocalAuroraPalette.current
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = text,
            color = p.onBackground.copy(alpha = 0.8f),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(24.dp)
        )
    }
}

@Composable
private fun PasteDialog(onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pegar letra") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                minLines = 6,
                maxLines = 10,
                label = { Text("Letra (con o sin tiempos LRC)") }
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text) }, enabled = text.isNotBlank()) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
