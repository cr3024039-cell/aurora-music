
package com.aurora.music.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aurora.music.data.Song
import com.aurora.music.ui.navigation.Screen
import com.aurora.music.ui.theme.LocalAuroraPalette

@Composable
fun HomeScreen(vm: PlayerViewModel, onOpen: (Screen) -> Unit) {
    val p = LocalAuroraPalette.current

    val albums = remember(vm.songs) {
        vm.songs.map { it.album }.distinct().size
    }

    val artists = remember(vm.songs) {
        vm.songs.map { it.artist }.distinct().size
    }

    val searchShape = RoundedCornerShape(28.dp)
    val cardShape = RoundedCornerShape(20.dp)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        // ENCABEZADO
        Row(
            modifier = Modifier.padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.MusicNote,
                contentDescription = null,
                tint = p.primary,
                modifier = Modifier.size(32.dp)
            )

            Spacer(Modifier.width(8.dp))

            Text(
                text = "AURORA MUSIC",
                color = p.onBackground,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        // BUSCADOR
        AuroraCard(
            vm = vm,
            key = "home_search",
            shape = searchShape,
            modifier = Modifier.fillMaxWidth(),
            onClick = { onOpen(Screen.Library) }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Filled.Search,
                    contentDescription = null,
                    tint = p.onBackground
                )

                Spacer(Modifier.width(12.dp))

                Text(
                    "Buscar música…",
                    color = p.onBackground.copy(alpha = 0.7f)
                )
            }
        }

        // RECOMENDADO
        AuroraCard(
            vm = vm,
            key = "home_recommended",
            shape = cardShape,
            modifier = Modifier.fillMaxWidth(),
            background = Brush.horizontalGradient(
                listOf(
                    p.primary.copy(alpha = 0.55f),
                    p.secondary.copy(alpha = 0.55f)
                )
            ),
            bordered = false,
            onClick = { vm.playShuffled() }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Recomendado para ti",
                        color = p.onBackground,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "Reproducción aleatoria de tu música",
                        color = p.onBackground.copy(alpha = 0.85f),
                        fontSize = 13.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(p.background.copy(alpha = 0.6f))
                        .neonBorder(CircleShape, 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.PlayArrow,
                        contentDescription = "Reproducir",
                        tint = p.onBackground,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }

        // TU COLECCIÓN
        SectionHeader("Tu colección")

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CollectionTile(
                vm,
                "home_songs",
                Icons.Filled.MusicNote,
                "Canciones",
                vm.songs.size.toString(),
                Modifier.weight(1f)
            ) {
                onOpen(Screen.Library)
            }

            CollectionTile(
                vm,
                "home_albums",
                Icons.Filled.Album,
                "Álbumes",
                albums.toString(),
                Modifier.weight(1f)
            ) {
                onOpen(Screen.Library)
            }

            CollectionTile(
                vm,
                "home_artists",
                Icons.Filled.Person,
                "Artistas",
                artists.toString(),
                Modifier.weight(1f)
            ) {
                onOpen(Screen.Library)
            }

            CollectionTile(
                vm,
                "home_lists",
                Icons.Filled.LibraryMusic,
                "Listas",
                vm.playlists.size.toString(),
                Modifier.weight(1f)
            ) {
                onOpen(Screen.Playlists)
            }
        }

        // LISTAS DE REPRODUCCIÓN
        SectionHeader(
            "Listas de reproducción",
            "Ver todo"
        ) {
            onOpen(Screen.Playlists)
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                PlaylistCard(
                    vm = vm,
                    key = "home_pl_favorites",
                    name = "Favoritas",
                    subtitle = "${vm.favorites.size} canciones",
                    icon = Icons.Filled.Favorite,
                    cover = vm.favoriteSongs.firstOrNull()
                ) {
                    onOpen(Screen.Playlists)
                }
            }

            items(
                vm.playlists,
                key = { it.id }
            ) { playlist ->

                PlaylistCard(
                    vm = vm,
                    key = "home_pl_${playlist.id}",
                    name = playlist.name,
                    subtitle = "${playlist.songIds.size} canciones",
                    icon = Icons.Filled.LibraryMusic,
                    cover = vm.songsOf(playlist).firstOrNull()
                ) {
                    onOpen(Screen.Playlists)
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    action: String? = null,
    onAction: () -> Unit = {}
) {
    val p = LocalAuroraPalette.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = p.onBackground,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )

        if (action != null) {
            Text(
                text = "$action ›",
                color = p.primary,
                fontSize = 13.sp,
                modifier = Modifier.clickable(onClick = onAction)
            )
        }
    }
}

@Composable
private fun CollectionTile(
    vm: PlayerViewModel,
    key: String,
    icon: ImageVector,
    label: String,
    count: String,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val p = LocalAuroraPalette.current

    AuroraCard(
        vm = vm,
        key = key,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = p.primary,
                modifier = Modifier.size(28.dp)
            )

            Spacer(Modifier.size(6.dp))

            Text(
                text = label,
                color = p.onBackground,
                fontSize = 12.sp,
                maxLines = 1,
                textAlign = TextAlign.Center
            )

            Text(
                text = count,
                color = p.onBackground.copy(alpha = 0.7f),
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun PlaylistCard(
    vm: PlayerViewModel,
    key: String,
    name: String,
    subtitle: String,
    icon: ImageVector,
    cover: Song?,
    onClick: () -> Unit
) {
    val p = LocalAuroraPalette.current

    val hasImage = (vm.cardImages[key] ?: 0L) != 0L

    Column(
        modifier = Modifier.width(120.dp)
    ) {
        AuroraCard(
            vm = vm,
            key = key,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.size(120.dp),
            background = Brush.linearGradient(
                listOf(
                    p.primary.copy(alpha = 0.6f),
                    p.secondary.copy(alpha = 0.4f),
                    p.surface
                )
            ),
            onClick = onClick
        ) {
            if (!hasImage) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    if (cover != null) {
                        SongCover(
                            cover,
                            300,
                            Modifier.fillMaxSize(),
                            corner = 16.dp
                        )
                    } else {
                        Icon(
                            icon,
                            contentDescription = null,
                            tint = p.onBackground,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.size(6.dp))

        Text(
            text = name,
            color = p.onBackground,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Text(
            text = subtitle,
            color = p.onBackground.copy(alpha = 0.7f),
            fontSize = 12.sp
        )
    }
}
