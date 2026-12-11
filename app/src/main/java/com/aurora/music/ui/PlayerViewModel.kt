package com.aurora.music.ui

import android.app.Application
import android.content.ComponentName
import android.net.Uri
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
import com.aurora.music.data.AudioSettings
import com.aurora.music.data.AuroraStore
import com.aurora.music.data.BACKGROUND_FILE
import com.aurora.music.data.COVER_SCHEME
import com.aurora.music.data.CoverState
import com.aurora.music.data.EqPreset
import com.aurora.music.data.EqPresets
import com.aurora.music.data.LastPlayback
import com.aurora.music.data.MusicRepository
import com.aurora.music.data.Playlist
import com.aurora.music.data.Song
import com.aurora.music.data.TextStyleSetting
import com.aurora.music.data.cardImageFile
import com.aurora.music.data.defaultCoverFile
import com.aurora.music.data.songCoverFile
import com.aurora.music.playback.PlaybackService
import com.aurora.music.ui.theme.AuroraPalette
import com.aurora.music.ui.theme.paletteById
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

const val SOURCE_LIBRARY = "library"
const val SOURCE_FAVORITES = "favorites"
const val FAVORITES_ID = "favorites"
const val SCOPE_ALL = "all"

fun playlistSource(id: String) = "playlist:$id"

class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = MusicRepository(application)
    private val store = AuroraStore(application)
    private var controller: MediaController? = null
    private var queueSignature = 0
    private var queueSource = SOURCE_LIBRARY
    private var cleared = false

    private var restored = false
    private var lastLoaded = false
    private var playlistsLoaded = false
    private var favoritesLoaded = false
    private var lastPlayback: LastPlayback? = null

    private var pendingAudio: AudioSettings? = null
    private var saveAudioJob: Job? = null

    var songs by mutableStateOf<List<Song>>(emptyList())
        private set
    var playlists by mutableStateOf<List<Playlist>>(emptyList())
        private set
    var favorites by mutableStateOf<Set<Long>>(emptySet())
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

    var themeId by mutableStateOf("aurora")
        private set
    var settingsLoaded by mutableStateOf(false)
        private set
    var backgroundVersion by mutableLongStateOf(0L)
        private set

    var audio by mutableStateOf(AudioSettings())
        private set
    var customPresets by mutableStateOf<List<EqPreset>>(emptyList())
        private set
    var eqBandFreqs by mutableStateOf(listOf(60, 230, 910, 3600, 14000))
        private set

    var textStyles by mutableStateOf<Map<String, TextStyleSetting>>(emptyMap())
        private set
    var cardImages by mutableStateOf<Map<String, Long>>(emptyMap())
        private set

    var songCovers by mutableStateOf<Map<String, Long>>(emptyMap())
        private set
    var defaultCoverVersion by mutableLongStateOf(0L)
        private set

    val palette: AuroraPalette
        get() = paletteById(themeId)

    val favoriteSongs: List<Song>
        get() = songs.filter { it.id in favorites }

    val allPresets: List<EqPreset>
        get() = EqPresets.builtIn + customPresets

    val bandLevels: List<Float>
        get() = EqPresets.resample(audio.levels, eqBandFreqs.size)

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            playing = isPlaying
            if (!isPlaying) saveProgress()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            updateCurrentSong()
            saveProgress()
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
                    restoreIfReady()
                }
            } catch (e: Exception) {
                // Si falla la conexión, la app sigue mostrando la biblioteca.
            }
        }, ContextCompat.getMainExecutor(app))

        viewModelScope.launch {
            lastPlayback = store.loadLastPlayback()
            lastLoaded = true
            restoreIfReady()
        }

        viewModelScope.launch {
            store.playlists.collect {
                playlists = it
                playlistsLoaded = true
                restoreIfReady()
            }
        }

        viewModelScope.launch {
            store.favorites.collect {
                favorites = it
                favoritesLoaded = true
                restoreIfReady()
            }
        }

        viewModelScope.launch {
            textStyles = store.textStyles.first()
            cardImages = store.cardImages.first()
            songCovers = store.songCovers.first()
            defaultCoverVersion = store.defaultCoverVersion.first()
            store.themeId.collect {
                themeId = it ?: "aurora"
                settingsLoaded = true
            }
        }

        viewModelScope.launch {
            store.backgroundVersion.collect { backgroundVersion = it }
        }

        viewModelScope.launch {
            audio = store.audioSettings.first()
            customPresets = store.customPresets.first()
        }

        viewModelScope.launch {
            store.eqBandFreqs.collect { freqs ->
                if (freqs.isNotEmpty()) eqBandFreqs = freqs
            }
        }

        viewModelScope.launch {
            var ticks = 0
            while (true) {
                controller?.let { c ->
                    positionMs = c.currentPosition.coerceAtLeast(0L)
                    val d = c.duration
                    durationMs = if (d > 0) d else (currentSong?.durationMs ?: 0L)
                }
                ticks++
                if (ticks % 10 == 0 && playing) saveProgress()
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
            restoreIfReady()
        }
    }

    fun songsOf(playlist: Playlist): List<Song> {
        val byId = songs.associateBy { it.id }
        return playlist.songIds.mapNotNull { byId[it] }
    }

    fun playSong(
        song: Song,
        queue: List<Song> = songs,
        source: String = SOURCE_LIBRARY
    ) {
        val c = controller ?: return
        val index = queue.indexOfFirst { it.id == song.id }
        if (index < 0) return
        val signature = signatureOf(source, queue)
        if (signature != queueSignature || c.mediaItemCount != queue.size) {
            c.setMediaItems(queue.map { it.toMediaItem() }, index, 0L)
            queueSignature = signature
        } else {
            c.seekTo(index, 0L)
        }
        queueSource = source
        c.prepare()
        c.play()
        currentSong = song
        saveProgress()
    }

    fun playShuffled() {
        val c = controller ?: return
        val song = songs.randomOrNull() ?: return
        c.shuffleModeEnabled = true
        playSong(song)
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

    // ---------- Favoritos ----------

    fun toggleFavorite(song: Song) {
        val updated = if (song.id in favorites) favorites - song.id else favorites + song.id
        favorites = updated
        viewModelScope.launch { store.saveFavorites(updated) }
    }

    // ---------- Listas de reproducción ----------

    fun createPlaylist(name: String, firstSong: Song? = null) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val playlist = Playlist(
            id = UUID.randomUUID().toString(),
            name = clean,
            songIds = listOfNotNull(firstSong?.id)
        )
        updatePlaylists(playlists + playlist)
    }

    fun addToPlaylist(playlistId: String, song: Song) {
        updatePlaylists(
            playlists.map {
                if (it.id == playlistId && song.id !in it.songIds) {
                    it.copy(songIds = it.songIds + song.id)
                } else {
                    it
                }
            }
        )
    }

    fun removeFromPlaylist(playlistId: String, songId: Long) {
        updatePlaylists(
            playlists.map {
                if (it.id == playlistId) it.copy(songIds = it.songIds - songId) else it
            }
        )
    }

    fun deletePlaylist(playlistId: String) {
        updatePlaylists(playlists.filter { it.id != playlistId })
    }

    private fun updatePlaylists(newList: List<Playlist>) {
        playlists = newList
        viewModelScope.launch { store.savePlaylists(newList) }
    }

    // ---------- Apariencia ----------

    fun setTheme(id: String) {
        themeId = id
        viewModelScope.launch { store.setTheme(id) }
    }

    fun setBackground(uri: Uri) {
        viewModelScope.launch {
            val target = File(getApplication<Application>().filesDir, BACKGROUND_FILE)
            if (copyUriTo(uri, target)) store.setBackgroundVersion(System.currentTimeMillis())
        }
    }

    fun clearBackground() {
        viewModelScope.launch {
            deleteFile(File(getApplication<Application>().filesDir, BACKGROUND_FILE))
            store.setBackgroundVersion(0L)
        }
    }

    // ---------- Estilo del texto ----------

    fun styleFor(scope: String): TextStyleSetting =
        textStyles[scope] ?: textStyles[SCOPE_ALL] ?: TextStyleSetting()

    fun setTextStyle(scope: String, setting: TextStyleSetting) {
        textStyles = textStyles + (scope to setting)
    }

    fun saveTextStyles() {
        val snapshot = textStyles
        viewModelScope.launch { store.saveTextStyles(snapshot) }
    }

    fun resetTextStyle(scope: String) {
        textStyles = textStyles - scope
        saveTextStyles()
    }

    // ---------- Imágenes de tarjetas ----------

    fun setCardImage(key: String, uri: Uri) {
        viewModelScope.launch {
            val target = cardImageFile(getApplication<Application>().filesDir, key)
            if (copyUriTo(uri, target)) {
                val updated = cardImages + (key to System.currentTimeMillis())
                cardImages = updated
                store.saveCardImages(updated)
            }
        }
    }

    fun clearCardImage(key: String) {
        viewModelScope.launch {
            deleteFile(cardImageFile(getApplication<Application>().filesDir, key))
            val updated = cardImages - key
            cardImages = updated
            store.saveCardImages(updated)
        }
    }

    fun clearAllCardImages() {
        val keys = cardImages.keys.toList()
        viewModelScope.launch {
            val dir = getApplication<Application>().filesDir
            keys.forEach { deleteFile(cardImageFile(dir, it)) }
            cardImages = emptyMap()
            store.saveCardImages(emptyMap())
        }
    }

    // ---------- Portadas ----------

    fun hasSongCover(songId: Long): Boolean =
        (songCovers[songId.toString()] ?: 0L) != 0L

    fun setSongCover(song: Song, uri: Uri) {
        viewModelScope.launch {
            val target = songCoverFile(getApplication<Application>().filesDir, song.id)
            if (copyUriTo(uri, target)) {
                val updated = songCovers + (song.id.toString() to System.currentTimeMillis())
                songCovers = updated
                store.saveSongCovers(updated)
                onCoversChanged()
            }
        }
    }

    fun clearSongCover(song: Song) {
        viewModelScope.launch {
            deleteFile(songCoverFile(getApplication<Application>().filesDir, song.id))
            val updated = songCovers - song.id.toString()
            songCovers = updated
            store.saveSongCovers(updated)
            onCoversChanged()
        }
    }

    fun setDefaultCover(uri: Uri) {
        viewModelScope.launch {
            val target = defaultCoverFile(getApplication<Application>().filesDir)
            if (copyUriTo(uri, target)) {
                val version = System.currentTimeMillis()
                defaultCoverVersion = version
                store.setDefaultCoverVersion(version)
                onCoversChanged()
            }
        }
    }

    fun clearDefaultCover() {
        viewModelScope.launch {
            deleteFile(defaultCoverFile(getApplication<Application>().filesDir))
            defaultCoverVersion = 0L
            store.setDefaultCoverVersion(0L)
            onCoversChanged()
        }
    }

    private fun onCoversChanged() {
        CoverState.tick += 1
        refreshCurrentItemMetadata()
    }

    private fun coverUriFor(song: Song): Uri {
        val version = "${songCovers[song.id.toString()] ?: 0L}_$defaultCoverVersion"
        return Uri.parse("$COVER_SCHEME://song/${song.id}?v=$version")
    }

    /** Actualiza la imagen de la canción que suena sin interrumpirla. */
    private fun refreshCurrentItemMetadata() {
        val c = controller ?: return
        val song = currentSong ?: return
        val index = c.currentMediaItemIndex
        if (index < 0 || index >= c.mediaItemCount) return
        if (c.getMediaItemAt(index).mediaId != song.id.toString()) return
        c.replaceMediaItem(index, song.toMediaItem())
    }

    // ---------- Audio ----------

    fun setEqEnabled(enabled: Boolean) {
        updateAudio(audio.copy(eqEnabled = enabled))
    }

    fun setBandLevel(index: Int, db: Float) {
        val levels = bandLevels.toMutableList()
        if (index !in levels.indices) return
        levels[index] = db
        updateAudio(audio.copy(levels = levels, presetId = "custom"))
    }

    fun setBassTone(db: Float) {
        updateAudio(audio.copy(bassTone = db, presetId = "custom"))
    }

    fun setTrebleTone(db: Float) {
        updateAudio(audio.copy(trebleTone = db, presetId = "custom"))
    }

    fun setBassBoost(enabled: Boolean) {
        updateAudio(audio.copy(bassBoost = enabled))
    }

    fun setVirtualizer(enabled: Boolean) {
        updateAudio(audio.copy(virtualizer = enabled))
    }

    fun setLoudness(enabled: Boolean) {
        updateAudio(audio.copy(loudness = enabled))
    }

    fun setEnhance(enabled: Boolean) {
        updateAudio(audio.copy(enhance = enabled))
    }

    fun setEnhanceLevel(level: Float) {
        updateAudio(audio.copy(enhanceLevel = level.coerceIn(0f, 1f)))
    }

    fun setCrossfade(seconds: Int) {
        updateAudio(audio.copy(crossfadeSeconds = seconds.coerceIn(0, 12)))
    }

    fun applyPreset(preset: EqPreset) {
        updateAudio(
            audio.copy(
                eqEnabled = true,
                presetId = preset.id,
                levels = preset.levels,
                bassTone = preset.bassTone,
                trebleTone = preset.trebleTone
            )
        )
    }

    fun resetEq() {
        applyPreset(EqPresets.builtIn.first())
    }

    fun saveCustomPreset(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val preset = EqPreset(
            id = "custom_" + UUID.randomUUID().toString(),
            name = clean,
            levels = bandLevels,
            bassTone = audio.bassTone,
            trebleTone = audio.trebleTone,
            builtIn = false
        )
        val updated = customPresets + preset
        customPresets = updated
        viewModelScope.launch { store.saveCustomPresets(updated) }
        updateAudio(audio.copy(presetId = preset.id))
    }

    fun deleteCustomPreset(id: String) {
        val updated = customPresets.filter { it.id != id }
        customPresets = updated
        viewModelScope.launch { store.saveCustomPresets(updated) }
        if (audio.presetId == id) updateAudio(audio.copy(presetId = "custom"))
    }

    private fun updateAudio(new: AudioSettings) {
        audio = new
        pendingAudio = new
        if (saveAudioJob?.isActive == true) return
        saveAudioJob = viewModelScope.launch {
            while (true) {
                delay(150)
                val toSave = pendingAudio ?: break
                pendingAudio = null
                store.saveAudioSettings(toSave)
            }
        }
    }

    // ---------- Internos ----------

    private suspend fun copyUriTo(uri: Uri, target: File): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val app = getApplication<Application>()
                app.contentResolver.openInputStream(uri)?.use { input ->
                    target.outputStream().use { out -> input.copyTo(out) }
                    true
                } ?: false
            } catch (e: Exception) {
                false
            }
        }

    private suspend fun deleteFile(file: File) {
        withContext(Dispatchers.IO) { file.delete() }
    }

    private fun signatureOf(source: String, queue: List<Song>): Int =
        source.hashCode() * 31 + queue.map { it.id }.hashCode()

    private fun queueFor(source: String): List<Song> {
        if (source == SOURCE_FAVORITES) return favoriteSongs.ifEmpty { songs }
        if (source.startsWith("playlist:")) {
            val id = source.removePrefix("playlist:")
            val playlist = playlists.firstOrNull { it.id == id } ?: return songs
            return songsOf(playlist)
        }
        return songs
    }

    private fun restoreIfReady() {
        val c = controller ?: return
        if (restored || !lastLoaded || !playlistsLoaded || !favoritesLoaded || songs.isEmpty()) {
            return
        }
        restored = true
        val last = lastPlayback ?: return
        if (c.mediaItemCount > 0) {
            queueSource = last.source
            return
        }
        val queue = queueFor(last.source)
        val index = queue.indexOfFirst { it.id == last.songId }
        if (index < 0) return
        c.setMediaItems(queue.map { it.toMediaItem() }, index, last.positionMs)
        c.prepare()
        queueSource = last.source
        queueSignature = signatureOf(last.source, queue)
        currentSong = songs.firstOrNull { it.id == last.songId }
        positionMs = last.positionMs
    }

    private fun saveProgress() {
        val song = currentSong ?: return
        val position = controller?.currentPosition ?: return
        val source = queueSource
        viewModelScope.launch {
            store.saveLastPlayback(song.id, position.coerceAtLeast(0L), source)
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
                    .setArtworkUri(coverUriFor(this))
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
