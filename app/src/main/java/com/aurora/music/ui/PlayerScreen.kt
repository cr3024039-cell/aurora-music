package com.aurora.music.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.aurora.music.ui.theme.AuroraColors

fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}

@Composable
fun PlayerScreen(vm: PlayerViewModel, onBack: () -> Unit) {
    val song = vm.currentSong
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = onBack) { Text("← Volver") }
        }
        Spacer(Modifier.height(8.dp))

        SongCover(
            song = song,
            sizePx = 700,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        )

        Spacer(Modifier.height(24.dp))

        Text(
            text = song?.title ?: "Elige una canción en la Biblioteca",
            color = AuroraColors.Purple,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = song?.artist ?: "",
            color = AuroraColors.OnDark.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(Modifier.height(16.dp))

        val duration = vm.durationMs.coerceAtLeast(1L).toFloat()
        val shown = if (dragging) dragValue else vm.positionMs.toFloat().coerceIn(0f, duration)
        Slider(
            value = shown,
            onValueChange = {
                dragging = true
                dragValue = it
            },
            onValueChangeFinished = {
                vm.seekTo(dragValue.toLong())
                dragging = false
            },
            valueRange = 0f..duration
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(formatTime(shown.toLong()), color = AuroraColors.OnDark, fontSize = 13.sp)
            Text(formatTime(vm.durationMs), color = AuroraColors.OnDark, fontSize = 13.sp)
        }

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = vm::toggleShuffle) {
                Text(
                    text = "🔀",
                    fontSize = 24.sp,
                    color = if (vm.shuffleEnabled) AuroraColors.Purple
                    else AuroraColors.OnDark.copy(alpha = 0.4f)
                )
            }
            TextButton(onClick = vm::previous) { Text("⏮", fontSize = 28.sp) }
            Button(onClick = vm::togglePlayPause) {
                Text(if (vm.playing) "⏸" else "▶", fontSize = 28.sp)
            }
            TextButton(onClick = vm::next) { Text("⏭", fontSize = 28.sp) }
            TextButton(onClick = vm::cycleRepeat) {
                Text(
                    text = if (vm.repeatMode == Player.REPEAT_MODE_ONE) "🔂" else "🔁",
                    fontSize = 24.sp,
                    color = if (vm.repeatMode == Player.REPEAT_MODE_OFF)
                        AuroraColors.OnDark.copy(alpha = 0.4f)
                    else AuroraColors.Purple
                )
            }
        }
    }
}
