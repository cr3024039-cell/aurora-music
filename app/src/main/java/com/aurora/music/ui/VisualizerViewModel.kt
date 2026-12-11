package com.aurora.music.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aurora.music.data.Song
import com.aurora.music.data.SpectrumAnalyzer
import com.aurora.music.data.SpectrumData
import com.aurora.music.data.VisualizerPrefs
import com.aurora.music.data.VisualizerSettings
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class VisualizerViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = VisualizerPrefs(application)
    private var job: Job? = null
    private var analyzedSongId = -1L
    private val cache = LinkedHashMap<Long, SpectrumData>()

    var settings by mutableStateOf(VisualizerSettings())
        private set
    var spectrum by mutableStateOf<SpectrumData?>(null)
        private set
    var analyzing by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set

    init {
        viewModelScope.launch { settings = prefs.settings.first() }
    }

    fun update(transform: (VisualizerSettings) -> VisualizerSettings) {
        settings = transform(settings)
    }

    fun save() {
        val snapshot = settings
        viewModelScope.launch { prefs.save(snapshot) }
    }

    fun analyze(song: Song?) {
        if (song == null) {
            job?.cancel()
            spectrum = null
            analyzing = false
            failed = false
            analyzedSongId = -1L
            return
        }
        if (song.id == analyzedSongId && (spectrum != null || analyzing)) return

        job?.cancel()
        analyzedSongId = song.id
        failed = false

        val cached = cache[song.id]
        if (cached != null) {
            spectrum = cached
            analyzing = false
            return
        }

        spectrum = null
        analyzing = true
        job = viewModelScope.launch {
            val result = SpectrumAnalyzer.analyze(getApplication(), song)
            if (result != null) {
                cache[song.id] = result
                while (cache.size > 4) cache.remove(cache.keys.first())
                spectrum = result
            } else {
                failed = true
            }
            analyzing = false
        }
    }
}
