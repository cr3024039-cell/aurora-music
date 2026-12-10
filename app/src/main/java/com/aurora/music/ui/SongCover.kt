package com.aurora.music.ui

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aurora.music.data.CoverResolver
import com.aurora.music.data.CoverState
import com.aurora.music.data.Song
import com.aurora.music.ui.theme.LocalAuroraPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ArtworkLoader {
    suspend fun load(context: Context, song: Song, sizePx: Int): ImageBitmap? =
        withContext(Dispatchers.IO) {
            CoverResolver.resolve(context, song.id, sizePx)?.asImageBitmap()
        }
}

@Composable
fun SongCover(
    song: Song?,
    sizePx: Int,
    modifier: Modifier = Modifier,
    corner: Dp = 12.dp,
    iconSize: Dp = 24.dp
) {
    val p = LocalAuroraPalette.current
    val context = LocalContext.current
    val tick = CoverState.tick
    val bitmap by produceState<ImageBitmap?>(null, song?.id, tick) {
        value = null
        value = if (song == null) null else ArtworkLoader.load(context, song, sizePx)
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(corner))
            .background(
                Brush.linearGradient(
                    listOf(
                        p.primary.copy(alpha = 0.45f),
                        p.secondary.copy(alpha = 0.35f),
                        p.surface
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        val image = bitmap
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        } else {
            Icon(
                Icons.Filled.MusicNote,
                contentDescription = null,
                tint = p.onBackground.copy(alpha = 0.85f),
                modifier = Modifier.size(iconSize)
            )
        }
    }
}
