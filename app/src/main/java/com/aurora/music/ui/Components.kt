package com.aurora.music.ui

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aurora.music.data.BACKGROUND_FILE
import com.aurora.music.data.Song
import com.aurora.music.ui.navigation.Screen
import com.aurora.music.ui.theme.LocalAuroraPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}

@Composable
fun Modifier.neonBorder(
    shape: Shape = RoundedCornerShape(16.dp),
    width: Dp = 1.dp
): Modifier {
    val p = LocalAuroraPalette.current
    return this.border(
        width,
        Brush.linearGradient(
            listOf(p.primary.copy(alpha = 0.85f), p.secondary.copy(alpha = 0.85f))
        ),
        shape
    )
}

private suspend fun loadBackground(context: Context): ImageBitmap? =
    withContext(Dispatchers.IO) {
        val file = File(context.filesDir, BACKGROUND_FILE)
        if (!file.exists()) return@withContext null
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, bounds)
            var sample = 1
            while (bounds.outWidth / sample > 2000 || bounds.outHeight / sample > 2000) {
                sample *= 2
            }
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(file.path, options)?.asImageBitmap()
        } catch (e: Exception) {
            null
        }
    }

@Composable
fun AuroraBackground(
    backgroundVersion: Long,
    dim: Float,
    content: @Composable BoxScope.() -> Unit
) {
    val p = LocalAuroraPalette.current
    val context = LocalContext.current
    val image by produceState<ImageBitmap?>(null, backgroundVersion) {
        value = if (backgroundVersion == 0L) null else loadBackground(context)
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(p.gradientTop, p.background, p.background))
            )
    ) {
        val bg = image
        if (bg != null) {
            Image(
                bitmap = bg,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = (dim * 0.55f).coerceIn(0f, 1f)),
                                Color.Black.copy(alpha = (dim + 0.2f).coerceIn(0f, 0.97f))
                            )
                        )
                    )
            )
        }
        content()
    }
}

@Composable
fun SeekBar(
    fraction: Float,
    onChange: (Float) -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalAuroraPalette.current
    val latestOnChange by rememberUpdatedState(onChange)
    val latestOnFinished by rememberUpdatedState(onFinished)
    val value = fraction.coerceIn(0f, 1f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    latestOnChange((offset.x / size.width).coerceIn(0f, 1f))
                    latestOnFinished()
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        latestOnChange((offset.x / size.width).coerceIn(0f, 1f))
                    },
                    onDragEnd = { latestOnFinished() },
                    onDragCancel = { latestOnFinished() },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        latestOnChange((change.position.x / size.width).coerceIn(0f, 1f))
                    }
                )
            }
    ) {
        val centerY = size.height / 2f
        val trackHeight = 4.dp.toPx()
        val radius = 8.dp.toPx()
        val x = (size.width * value).coerceIn(radius, size.width - radius)

        drawRoundRect(
            color = p.onBackground.copy(alpha = 0.2f),
            topLeft = Offset(0f, centerY - trackHeight / 2f),
            size = Size(size.width, trackHeight),
            cornerRadius = CornerRadius(trackHeight / 2f)
        )
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(p.primary, p.secondary),
                startX = 0f,
                endX = size.width
            ),
            topLeft = Offset(0f, centerY - trackHeight / 2f),
            size = Size(size.width * value, trackHeight),
            cornerRadius = CornerRadius(trackHeight / 2f)
        )
        drawCircle(
            color = p.primary.copy(alpha = 0.35f),
            radius = radius * 1.6f,
            center = Offset(x, centerY)
        )
        drawCircle(
            color = p.primary,
            radius = radius,
            center = Offset(x, centerY)
        )
    }
}

private data class NavItem(val screen: Screen, val label: String, val icon: ImageVector)

@Composable
fun AuroraBottomBar(currentRoute: String?, onSelect: (Screen) -> Unit) {
    val p = LocalAuroraPalette.current
    val items = listOf(
        NavItem(Screen.Home, "Inicio", Icons.Filled.Home),
        NavItem(Screen.Library, "Biblioteca", Icons.Filled.LibraryMusic),
        NavItem(Screen.AuroraAi, "Aurora AI", Icons.Filled.AutoAwesome),
        NavItem(Screen.Visualizer, "Visualizador", Icons.Filled.GraphicEq),
        NavItem(Screen.Settings, "Ajustes", Icons.Filled.Settings)
    )
    NavigationBar(
        containerColor = p.surface.copy(alpha = 0.92f),
        contentColor = p.onBackground,
        windowInsets = WindowInsets(0, 0, 0, 0)
    ) {
        items.forEach { item ->
            NavigationBarItem(
                selected = currentRoute == item.screen.route,
                onClick = { onSelect(item.screen) },
                icon = { Icon(item.icon, contentDescription = item.label) },
                label = { Text(item.label, fontSize = 11.sp, maxLines = 1) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = p.primary,
                    selectedTextColor = p.primary,
                    indicatorColor = p.primary.copy(alpha = 0.18f),
                    unselectedIconColor = p.onBackground.copy(alpha = 0.6f),
                    unselectedTextColor = p.onBackground.copy(alpha = 0.6f)
                )
            )
        }
    }
}

@Composable
fun ScreenHeader(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val p = LocalAuroraPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Volver",
                    tint = p.onBackground
                )
            }
        } else {
            Spacer(Modifier.width(12.dp))
        }
        Text(
            text = title,
            color = p.primary,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        actions()
    }
}

@Composable
fun PlaceholderScreen(title: String, icon: ImageVector, onBack: (() -> Unit)? = null) {
    val p = LocalAuroraPalette.current
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title, onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = p.primary, modifier = Modifier.size(72.dp))
            Spacer(Modifier.size(12.dp))
            Text(
                text = "Próximamente",
                color = p.onBackground.copy(alpha = 0.8f),
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

@Composable
fun SongRow(
    song: Song,
    selected: Boolean,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit = {}
) {
    val p = LocalAuroraPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SongCover(song, 96, Modifier.size(48.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                color = if (selected) p.primary else p.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = song.artist,
                color = p.onBackground.copy(alpha = 0.6f),
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = formatTime(song.durationMs),
            color = p.onBackground.copy(alpha = 0.6f),
            fontSize = 13.sp
        )
        trailing()
    }
}

@Composable
fun MiniPlayer(
    song: Song,
    playing: Boolean,
    onPrevious: () -> Unit,
    onToggle: () -> Unit,
    onClick: () -> Unit
) {
    val p = LocalAuroraPalette.current
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(shape)
            .background(p.surface.copy(alpha = 0.95f))
            .neonBorder(shape)
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SongCover(song, 96, Modifier.size(44.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                color = p.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = song.artist,
                color = p.onBackground.copy(alpha = 0.6f),
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onPrevious) {
            Icon(Icons.Filled.SkipPrevious, contentDescription = "Anterior", tint = p.onBackground)
        }
        IconButton(onClick = onToggle) {
            Icon(
                if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = "Reproducir o pausar",
                tint = p.primary,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}
