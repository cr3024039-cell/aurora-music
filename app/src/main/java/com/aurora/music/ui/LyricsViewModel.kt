package com.aurora.music.ui

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aurora.music.data.LrcParser
import com.aurora.music.data.LrclibClient
import com.aurora.music.data.Lyrics
import com.aurora.music.data.LyricsPrefs
import com.aurora.music.data.LyricsStorage
import com.aurora.music.data.OnlineResult
import com.aurora.music.data.Song
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class LyricsViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = LyricsPrefs(application)
    private var loadedSongId = -1L
    private var offsets by mutableStateOf<Map<Long, Long>>(emptyMap())

    var lyrics by mutableStateOf<Lyrics?>(null)
        private set
    var loading by mutableStateOf(false)
        private set
    var searching by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
        private set
    var fontScale by mutableFloatStateOf(1f)
        private set

    init {
        viewModelScope.launch {
            fontScale = prefs.fontScale.first()
            offsets = prefs.offsets.first()
        }
    }

    fun offsetFor(songId: Long): Long = offsets[songId] ?: 0L

    fun setOffset(songId: Long, ms: Long) {
        val value = ms.coerceIn(-10_000L, 10_000L)
        val updated = if (value == 0L) offsets - songId else offsets + (songId to value)
        offsets = updated
        viewModelScope.launch { prefs.saveOffsets(updated) }
    }

    fun adjustFont(delta: Float) {
        val value = (fontScale + delta).coerceIn(0.8f, 1.8f)
        fontScale = value
        viewModelScope.launch { prefs.saveFontScale(value) }
    }

    fun clearMessage() {
        message = null
    }

    fun load(song: Song?) {
        if (song == null) {
            loadedSongId = -1L
            lyrics = null
            loading = false
            return
        }
        if (song.id == loadedSongId) return
        loadedSongId = song.id
        lyrics = null
        loading = true
        message = null
        viewModelScope.launch {
            val result = LyricsStorage.load(getApplication(), song.id)
            if (loadedSongId == song.id) {
                lyrics = result
                loading = false
            }
        }
    }

    fun searchOnline(song: Song) {
        if (searching) return
        searching = true
        message = null
        viewModelScope.launch {
            when (val result = LrclibClient.find(song)) {
                is OnlineResult.Found -> {
                    val saved = LyricsStorage.save(getApplication(), song.id, result.text)
                    if (saved) {
                        if (loadedSongId == song.id) lyrics = LrcParser.parse(result.text)
                        message = if (result.synced) {
                            "Letra sincronizada guardada en tu teléfono."
                        } else {
                            "Se encontró la letra, pero sin sincronización."
                        }
                    } else {
                        message = "No se pudo guardar la letra."
                    }
                }
                OnlineResult.Instrumental -> message = "Esta canción figura como instrumental."
                OnlineResult.NotFound -> message = "No se encontró letra para esta canción."
                is OnlineResult.Failed -> message = result.reason
            }
            searching = false
        }
    }

    fun importFile(song: Song, uri: Uri) {
        viewModelScope.launch {
            val text = LyricsStorage.readUri(getApplication(), uri)
            if (text.isNullOrBlank()) {
                message = "No se pudo leer el archivo."
            } else {
                storeText(song, text, "Letra importada.")
            }
        }
    }

    fun saveText(song: Song, text: String) {
        if (text.isBlank()) {
            message = "La letra está vacía."
            return
        }
        viewModelScope.launch { storeText(song, text, "Letra guardada.") }
    }

    fun remove(song: Song) {
        viewModelScope.launch {
            LyricsStorage.delete(getApplication(), song.id)
            if (loadedSongId == song.id) lyrics = null
            setOffset(song.id, 0L)
            message = "Letra quitada."
        }
    }

    private suspend fun storeText(song: Song, text: String, success: String) {
        val saved = LyricsStorage.save(getApplication(), song.id, text)
        if (saved) {
            if (loadedSongId == song.id) lyrics = LrcParser.parse(text)
            message = success
        } else {
            message = "No se pudo guardar la letra."
        }
    }
}
