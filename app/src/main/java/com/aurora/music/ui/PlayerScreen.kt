package com.aurora.music.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.aurora.music.data.AudioInfo
import com.aurora.music.data.AudioInfoReader
import com.aurora.music.data.QualityLevel
import com.aurora.music.data.Song
import com.aurora.music.data.qualityOf
import com.aurora.music.data.summaryOf
import com.aurora.music.ui.navigation.Screen
import com.aurora.music.ui.theme.LocalAuroraPalette

@Composable
fun PlayerScreen(
    vm: PlayerViewModel,
    onBack: () -> Unit,
    onOpen: (Screen) -> Unit
) {
    val p = LocalAuroraPalette.current
    val context = LocalContext.current
    val song = vm.currentSong
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var showCoverMenu by remember { mutableStateOf(false) }
    var coverTarget by remember { mutableStateOf<Song?>(null) }
    val coverShape = RoundedCornerShape(24.dp)

    val info by produceState<AudioInfo?>(null, song?.id) {
        value = null
        value = if (song == null) null else AudioInfoReader.read(context, song)
    }

    val coverPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val target = coverTarget
        if (uri != null && target != null) vm.setSongCover(target, uri)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Volver",
                    tint = p.onBackground
                )
            }
            Spacer(Modifier.weight(1f))
            if (song != null) {
                val isFavorite = song.id in vm.favorites
                IconButton(onClick = { vm.toggleFavorite(song) }) {
                    Icon(
                        if (isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                        contentDescription = "Favorita",
                        tint = if (isFavorite) p.primary else p.onBackground
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .aspectRatio(1f)
                .pointerInput(song?.id) {
                    detectTapGestures(onLongPress = {
                        if (song != null) {
                            coverTarget = song
                            showCoverMenu = true
                        }
                    })
                }
        ) {
            SongCover(
                song = song,
                sizePx = 700,
                modifier = Modifier
                    .fillMaxSize()
                    .neonBorder(coverShape, 2.dp),
                corner = 24.dp,
                iconSize = 96.dp
            )
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = "Mantén pulsada la portada para cambiarla",
            color = p.onBackground.copy(alpha = 0.6f),
            fontSize = 12.sp
        )

        Spacer(Modifier.height(14.dp))

        Text(
            text = song?.title ?: "Elige una canción en la Biblioteca",
            color = p.onBackground,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = song?.artist ?: "",
            color = p.onBackground.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (song != null) {
            Spacer(Modifier.height(8.dp))
            val level = info?.let { qualityOf(it) } ?: QualityLevel.UNKNOWN
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FormatBadge(song.format)
                if (level != QualityLevel.UNKNOWN) QualityBadge(level)
            }
            val summary = info?.let { summaryOf(it) }.orEmpty()
            if (summary.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = summary,
                    color = p.onBackground.copy(alpha = 0.7f),
                    fontSize = 12.sp
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        val duration = vm.durationMs.coerceAtLeast(1L).toFloat()
        val fraction = if (dragging) dragFraction else vm.positionMs.toFloat() / duration
        SeekBar(
            fraction = fraction,
            onChange = {
                dragging = true
                dragFraction = it
            },
            onFinished = {
                vm.seekTo((dragFraction * duration).toLong())
                dragging = false
            }
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                formatTime((fraction.coerceIn(0f, 1f) * duration).toLong()),
                color = p.onBackground,
                fontSize = 13.sp
            )
            Text(formatTime(vm.durationMs), color = p.onBackground, fontSize = 13.sp)
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = vm::toggleShuffle) {
                Icon(
                    Icons.Filled.Shuffle,
                    contentDescription = "Aleatorio",
                    tint = if (vm.shuffleEnabled) p.primary else p.onBackground.copy(alpha = 0.5f)
                )
            }
            IconButton(onClick = vm::previous) {
                Icon(
                    Icons.Filled.SkipPrevious,
                    contentDescription = "Anterior",
                    tint = p.onBackground,
                    modifier = Modifier.size(36.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(p.primary.copy(alpha = 0.18f))
                    .border(
                        2.dp,
                        Brush.linearGradient(listOf(p.primary, p.secondary)),
                        CircleShape
                    )
                    .clickable(onClick = vm::togglePlayPause),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (vm.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = "Reproducir o pausar",
                    tint = p.onBackground,
                    modifier = Modifier.size(40.dp)
                )
            }
            IconButton(onClick = vm::next) {
                Icon(
                    Icons.Filled.SkipNext,
                    contentDescription = "Siguiente",
                    tint = p.onBackground,
                    modifier = Modifier.size(36.dp)
                )
            }
            IconButton(onClick = vm::cycleRepeat) {
                Icon(
                    if (vm.repeatMode == Player.REPEAT_MODE_ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                    contentDescription = "Repetir",
                    tint = if (vm.repeatMode == Player.REPEAT_MODE_OFF) {
                        p.onBackground.copy(alpha = 0.5f)
                    } else {
                        p.primary
                    }
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            ActionItem(Icons.Filled.MusicNote, "Letras") { onOpen(Screen.Lyrics) }
            ActionItem(Icons.Filled.Equalizer, "Ecualizador") { onOpen(Screen.Equalizer) }
            ActionItem(Icons.Filled.GraphicEq, "Visualizador") { onOpen(Screen.Visualizer) }
        }

        Spacer(Modifier.height(24.dp))
    }

    if (showCoverMenu) {
        val target = coverTarget
        AlertDialog(
            onDismissRequest = { showCoverMenu = false },
            title = { Text("Portada de la canción") },
            text = {
                Text(
                    "La imagen que elijas se usa en el reproductor, en el panel de notificaciones y en la pantalla de bloqueo."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showCoverMenu = false
                    coverPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }) {
                    Text("Elegir imagen")
                }
            },
            dismissButton = {
                Row {
                    if (target != null && vm.hasSongCover(target.id)) {
                        TextButton(onClick = {
                            vm.clearSongCover(target)
                            showCoverMenu = false
                        }) {
                            Text("Quitar")
                        }
                    }
                    TextButton(onClick = { showCoverMenu = false }) { Text("Cerrar") }
                }
            }
        )
    }
}

@Composable
private fun FormatBadge(text: String) {
    val p = LocalAuroraPalette.current
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .border(1.dp, p.secondary, shape)
            .padding(horizontal = 12.dp, vertical = 3.dp)
    ) {
        Text(text, color = p.secondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun QualityBadge(level: QualityLevel) {
    val p = LocalAuroraPalette.current
    val color = when (level) {
        QualityLevel.LOSSLESS, QualityLevel.HIGH -> p.primary
        QualityLevel.GOOD -> p.secondary
        QualityLevel.MEDIUM -> p.onBackground.copy(alpha = 0.85f)
        QualityLevel.LOW -> Color(0xFFFFB74D)
        QualityLevel.UNKNOWN -> p.onBackground
    }
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .border(1.dp, color, shape)
            .padding(horizontal = 12.dp, vertical = 3.dp)
    ) {
        Text(level.label, color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ActionItem(icon: ImageVector, label: String, onClick: () -> Unit) {
    val p = LocalAuroraPalette.current
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = p.onBackground)
        Spacer(Modifier.height(4.dp))
        Text(label, color = p.onBackground.copy(alpha = 0.8f), fontSize = 12.sp)
    }
}
