package com.aurora.music.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aurora.music.data.Song
import com.aurora.music.ui.theme.LocalAuroraPalette

@Composable
fun LibraryScreen(
    vm: PlayerViewModel,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit
) {
    val p = LocalAuroraPalette.current
    var query by remember { mutableStateOf("") }
    var songToAdd by remember { mutableStateOf<Song?>(null) }
    var creatingFor by remember { mutableStateOf<Song?>(null) }

    val visible = remember(vm.songs, query) {
        val q = query.trim()
        if (q.isEmpty()) {
            vm.songs
        } else {
            vm.songs.filter {
                it.title.contains(q, true) ||
                    it.artist.contains(q, true) ||
                    it.album.contains(q, true)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader("Biblioteca (${vm.songs.size})")

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            placeholder = { Text("Buscar música…") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            shape = RoundedCornerShape(28.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = p.primary,
                unfocusedBorderColor = p.primary.copy(alpha = 0.4f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        )
        Spacer(Modifier.size(8.dp))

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

                visible.isEmpty() -> Text(
                    text = "Sin resultados.",
                    modifier = Modifier.align(Alignment.Center)
                )

                else -> LazyColumn {
                    items(visible, key = { it.id }) { song ->
                        val isFavorite = song.id in vm.favorites
                        SongRow(
                            song = song,
                            selected = song.id == vm.currentSong?.id,
                            onClick = { vm.playSong(song) }
                        ) {
                            IconButton(onClick = { vm.toggleFavorite(song) }) {
                                Icon(
                                    if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = "Favorita",
                                    tint = if (isFavorite) p.primary else p.onBackground.copy(alpha = 0.6f)
                                )
                            }
                            IconButton(onClick = { songToAdd = song }) {
                                Icon(
                                    Icons.Filled.Add,
                                    contentDescription = "Añadir a lista",
                                    tint = p.onBackground.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }
            }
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
