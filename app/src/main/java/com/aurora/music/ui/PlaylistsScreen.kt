package com.aurora.music.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.aurora.music.ui.theme.AuroraColors

@Composable
fun NameDialog(
    title: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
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
                Text("Crear")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun PlaylistsScreen(
    vm: PlayerViewModel,
    onOpenPlayer: () -> Unit,
    onBack: () -> Unit
) {
    var openId by remember { mutableStateOf<String?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var deleteId by remember { mutableStateOf<String?>(null) }
    val openList = vm.playlists.firstOrNull { it.id == openId }

    BackHandler(enabled = openList != null) { openId = null }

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
            TextButton(onClick = { if (openList != null) openId = null else onBack() }) {
                Text(if (openList != null) "← Listas" else "← Inicio")
            }
            Text(
                text = openList?.name ?: "Listas de reproducción",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (openList == null) {
                if (vm.playlists.isEmpty()) {
                    Text(
                        text = "Aún no tienes listas. Crea la primera.",
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        textAlign = TextAlign.Center
                    )
                } else {
                    LazyColumn {
                        items(vm.playlists, key = { it.id }) { playlist ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { openId = playlist.id }
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = playlist.name,
                                        color = AuroraColors.OnDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${playlist.songIds.size} canciones",
                                        color = AuroraColors.OnDark.copy(alpha = 0.6f),
                                        fontSize = 13.sp
                                    )
                                }
                                TextButton(onClick = { deleteId = playlist.id }) {
                                    Text("🗑", fontSize = 20.sp)
                                }
                            }
                        }
                    }
                }
            } else {
                val listSongs = vm.songsOf(openList)
                if (listSongs.isEmpty()) {
                    Text(
                        text = "Esta lista está vacía. Añade canciones con el botón ＋ de la Biblioteca.",
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        textAlign = TextAlign.Center
                    )
                } else {
                    val source = playlistSource(openList.id)
                    Column {
                        Button(
                            onClick = { vm.playSong(listSongs.first(), listSongs, source) },
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text("▶ Reproducir lista")
                        }
                        LazyColumn(modifier = Modifier.weight(1f)) {
                            items(listSongs, key = { it.id }) { song ->
                                SongRow(
                                    song = song,
                                    selected = song.id == vm.currentSong?.id,
                                    onClick = { vm.playSong(song, listSongs, source) }
                                ) {
                                    TextButton(onClick = {
                                        vm.removeFromPlaylist(openList.id, song.id)
                                    }) {
                                        Text("✕", fontSize = 18.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (openList == null) {
            Button(
                onClick = { showCreate = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text("＋ Nueva lista")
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

    if (showCreate) {
        NameDialog(
            title = "Nueva lista",
            onConfirm = { name ->
                vm.createPlaylist(name)
                showCreate = false
            },
            onDismiss = { showCreate = false }
        )
    }

    deleteId?.let { id ->
        AlertDialog(
            onDismissRequest = { deleteId = null },
            title = { Text("¿Borrar esta lista?") },
            text = { Text("Las canciones no se borran del teléfono, solo la lista.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.deletePlaylist(id)
                    deleteId = null
                }) {
                    Text("Borrar")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteId = null }) { Text("Cancelar") }
            }
        )
    }
}
