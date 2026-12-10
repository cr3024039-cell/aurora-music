package com.aurora.music.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aurora.music.data.Song
import com.aurora.music.ui.theme.LocalAuroraPalette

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
fun PlaylistsScreen(vm: PlayerViewModel, onBack: () -> Unit) {
    val p = LocalAuroraPalette.current
    var openId by remember { mutableStateOf<String?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var deleteId by remember { mutableStateOf<String?>(null) }

    val isFavorites = openId == FAVORITES_ID
    val openList = vm.playlists.firstOrNull { it.id == openId }
    val detailSongs: List<Song>? = when {
        isFavorites -> vm.favoriteSongs
        openList != null -> vm.songsOf(openList)
        else -> null
    }
    val detailTitle = if (isFavorites) "Favoritas" else openList?.name
    val detailSource =
        if (isFavorites) SOURCE_FAVORITES else openList?.let { playlistSource(it.id) } ?: SOURCE_LIBRARY

    BackHandler(enabled = detailSongs != null) { openId = null }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = detailTitle ?: "Listas de reproducción",
            onBack = { if (detailSongs != null) openId = null else onBack() }
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (detailSongs == null) {
                LazyColumn {
                    item {
                        PlaylistRow(
                            name = "Favoritas",
                            subtitle = "${vm.favorites.size} canciones",
                            icon = Icons.Filled.Favorite,
                            onDelete = null,
                            onClick = { openId = FAVORITES_ID }
                        )
                    }
                    items(vm.playlists, key = { it.id }) { playlist ->
                        PlaylistRow(
                            name = playlist.name,
                            subtitle = "${playlist.songIds.size} canciones",
                            icon = Icons.Filled.LibraryMusic,
                            onDelete = { deleteId = playlist.id },
                            onClick = { openId = playlist.id }
                        )
                    }
                }
            } else if (detailSongs.isEmpty()) {
                Text(
                    text = if (isFavorites) {
                        "Aún no tienes favoritas. Toca el corazón en la Biblioteca."
                    } else {
                        "Esta lista está vacía. Añade canciones con el botón + de la Biblioteca."
                    },
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    textAlign = TextAlign.Center
                )
            } else {
                Column {
                    Button(
                        onClick = { vm.playSong(detailSongs.first(), detailSongs, detailSource) },
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Reproducir lista")
                    }
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(detailSongs, key = { it.id }) { song ->
                            SongRow(
                                song = song,
                                selected = song.id == vm.currentSong?.id,
                                onClick = { vm.playSong(song, detailSongs, detailSource) }
                            ) {
                                IconButton(onClick = {
                                    if (isFavorites) {
                                        vm.toggleFavorite(song)
                                    } else {
                                        openList?.let { vm.removeFromPlaylist(it.id, song.id) }
                                    }
                                }) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = "Quitar",
                                        tint = p.onBackground.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (detailSongs == null) {
            Button(
                onClick = { showCreate = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text("＋ Nueva lista")
            }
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

@Composable
private fun PlaylistRow(
    name: String,
    subtitle: String,
    icon: ImageVector,
    onDelete: (() -> Unit)?,
    onClick: () -> Unit
) {
    val p = LocalAuroraPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(p.primary.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = p.primary)
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                color = p.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = p.onBackground.copy(alpha = 0.6f),
                fontSize = 13.sp
            )
        }
        if (onDelete != null) {
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = "Borrar lista",
                    tint = p.onBackground.copy(alpha = 0.7f)
                )
            }
        }
    }
}
