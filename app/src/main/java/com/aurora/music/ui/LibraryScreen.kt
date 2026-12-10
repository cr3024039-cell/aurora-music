package com.aurora.music.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aurora.music.data.Song
import com.aurora.music.ui.theme.AuroraColors

@Composable
fun LibraryScreen(
    vm: PlayerViewModel,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    onOpenPlayer: () -> Unit,
    onBack: () -> Unit
) {
    var songToAdd by remember { mutableStateOf<Song?>(null) }
    var creatingFor by remember { mutableStateOf<Song?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text("← Inicio") }
            Text(
                text = "Biblioteca (${vm.songs.size})",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleLarge
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                !hasPermission -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Necesito permiso para leer la música de tu teléfono.",
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.size(12.dp))
                        Button(onClick = onRequestPermission) { Text("Dar permiso") }
                        Spacer(Modifier.size(12.dp))
                        Text(
                            text = "Si no aparece la ventana, actívalo en Ajustes del teléfono > Apps > AURORA MUSIC > Permisos.",
                            textAlign = TextAlign.Center,
                            fontSize = 13.sp
                        )
                    }
                }

                vm.isLoading -> Text(
                    text = "Buscando música…",
                    modifier = Modifier.align(Alignment.Center)
                )

                vm.songs.isEmpty() -> Text(
                    text = "No se encontró música en el teléfono.",
                    modifier = Modifier.align(Alignment.Center)
                )

                else -> LazyColumn {
                    items(vm.songs, key = { it.id }) { song ->
                        SongRow(
                            song = song,
                            selected = song.id == vm.currentSong?.id,
                            onClick = { vm.playSong(song) }
                        ) {
                            TextButton(onClick = { songToAdd = song }) {
                                Text("＋", fontSize = 20.sp)
                            }
                        }
                    }
                }
            }
        }

        vm.currentSong?.let { song ->
            MiniPlayer(
                song = song,
                playing = vm.playing,
                onToggle = vm::togglePlayPause,
                onClick = onOpenPlayer
            )
        }
    }

    songToAdd?.let { song ->
        AlertDialog(
            onDismissRequest = { songToAdd = null },
            title = { Text("Añadir a lista") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    if (vm.playlists.isEmpty()) {
                        Text("Aún no tienes listas.")
                    }
                    vm.playlists.forEach { playlist ->
                        TextButton(onClick = {
                            vm.addToPlaylist(playlist.id, song)
                            songToAdd = null
                        }) {
                            Text(playlist.name)
                        }
                    }
                    TextButton(onClick = {
                        creatingFor = song
                        songToAdd = null
                    }) {
                        Text("＋ Nueva lista…")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { songToAdd = null }) { Text("Cancelar") }
            }
        )
    }

    creatingFor?.let { song ->
        NameDialog(
            title = "Nueva lista",
            onConfirm = { name ->
                vm.createPlaylist(name, song)
                creatingFor = null
            },
            onDismiss = { creatingFor = null }
        )
    }
}

@Composable
fun SongRow(
    song: Song,
    selected: Boolean,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SongCover(song, 96, Modifier.size(48.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                color = if (selected) AuroraColors.Purple else AuroraColors.OnDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = song.artist,
                color = AuroraColors.OnDark.copy(alpha = 0.6f),
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = formatTime(song.durationMs),
            color = AuroraColors.OnDark.copy(alpha = 0.6f),
            fontSize = 13.sp
        )
        trailing()
    }
}

@Composable
fun MiniPlayer(
    song: Song,
    playing: Boolean,
    onToggle: () -> Unit,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(AuroraColors.Surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SongCover(song, 96, Modifier.size(44.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                color = AuroraColors.OnDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = song.artist,
                color = AuroraColors.OnDark.copy(alpha = 0.6f),
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        TextButton(onClick = onToggle) {
            Text(if (playing) "⏸" else "▶", fontSize = 24.sp)
        }
    }
}
