package com.aurora.music.ui

import android.app.Application
import android.content.ComponentName
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.aurora.music.data.MusicRepository
import com.aurora.music.data.Song
import com.aurora.music.playback.PlaybackService
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = MusicRepository(application)
    private var controller: MediaController? = null
    private var queueSignature = 0
    private var cleared = false

    var songs by mutableStateOf<List<Song>>(emptyList())
        private set
    var isLoading by mutableStateOf(false)
        private set
    var currentSong by mutableStateOf<Song?>(null)
        private set
    var playing by mutableStateOf(false)
        private set
    var positionMs by mutableLongStateOf(0L)
        private set
    var durationMs by mutableLongStateOf(0L)
        private set
    var shuffleEnabled by mutableStateOf(false)
        private set
    var repeatMode by mutableIntStateOf(Player.REPEAT_MODE_OFF)
        private set

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            playing = isPlaying
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            updateCurrentSong()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            shuffleEnabled = shuffleModeEnabled
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            this@PlayerViewModel.repeatMode = repeatMode
        }
    }

    init {
        val app: Application = application
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        future.addListener({
            try {
                val c = future.get()
                if (cleared) {
                    c.release()
                } else {
                    controller = c
                    c.addListener(playerListener)
                    shuffleEnabled = c.shuffleModeEnabled
                    repeatMode = c.repeatMode
                    playing = c.isPlaying
                    updateCurrentSong()
                }
            } catch (e: Exception) {
                // Si falla la conexión, la app sigue mostrando la biblioteca.
            }
        }, ContextCompat.getMainExecutor(app))

        viewModelScope.launch {
            while (true) {
                controller?.let { c ->
                    positionMs = c.currentPosition.coerceAtLeast(0L)
                    val d = c.duration
                    durationMs = if (d > 0) d else (currentSong?.durationMs ?: 0L)
                }
                delay(500)
            }
        }
    }

    fun loadSongs() {
        if (isLoading) return
        viewModelScope.launch {
            isLoading = true
            songs = repository.loadSongs()
            isLoading = false
            updateCurrentSong()
        }
    }

    fun playSong(song: Song) {
        val c = controller ?: return
        val index = songs.indexOfFirst { it.id == song.id }
        if (index < 0) return
        val signature = songs.map { it.id }.hashCode()
        if (signature != queueSignature || c.mediaItemCount != songs.size) {
            c.setMediaItems(songs.map { it.toMediaItem() }, index, 0L)
            queueSignature = signature
        } else {
            c.seekTo(index, 0L)
        }
        c.prepare()
        c.play()
        currentSong = song
    }

    fun togglePlayPause() {
        controller?.let { if (it.isPlaying) it.pause() else it.play() }
    }

    fun next() {
        controller?.seekToNext()
    }

    fun previous() {
        controller?.seekToPrevious()
    }

    fun seekTo(ms: Long) {
        controller?.seekTo(ms)
        positionMs = ms
    }

    fun toggleShuffle() {
        controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled }
    }

    fun cycleRepeat() {
        controller?.let {
            it.repeatMode = when (it.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
        }
    }

    private fun updateCurrentSong() {
        val id = controller?.currentMediaItem?.mediaId
        currentSong = songs.firstOrNull { it.id.toString() == id }
    }

    private fun Song.toMediaItem(): MediaItem =
        MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(artist)
                    .setAlbumTitle(album)
                    .build()
            )
            .build()

    override fun onCleared() {
        cleared = true
        controller?.removeListener(playerListener)
        controller?.release()
        controller = null
        super.onCleared()
    }
}
