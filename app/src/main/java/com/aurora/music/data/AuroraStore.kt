package com.aurora.music.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.auroraDataStore: DataStore<Preferences> by preferencesDataStore(name = "aurora")

const val BACKGROUND_FILE = "background.img"
const val DEFAULT_DIM = 0.65f

data class LastPlayback(
    val songId: Long,
    val positionMs: Long,
    val source: String
)

class AuroraStore(private val context: Context) {

    private val playlistsKey = stringPreferencesKey("playlists_json")
    private val lastSongKey = longPreferencesKey("last_song_id")
    private val lastPositionKey = longPreferencesKey("last_position_ms")
    private val lastSourceKey = stringPreferencesKey("last_source")
    private val themeKey = stringPreferencesKey("theme_id")
    private val backgroundKey = longPreferencesKey("background_version")
    private val favoritesKey = stringSetPreferencesKey("favorite_ids")
    private val dimKey = floatPreferencesKey("background_dim")
    private val audioKey = stringPreferencesKey("audio_json")
    private val presetsKey = stringPreferencesKey("eq_custom_presets")
    private val eqBandsKey = stringPreferencesKey("eq_band_freqs")
    private val textStylesKey = stringPreferencesKey("text_styles_json")
    private val cardImagesKey = stringPreferencesKey("card_images_json")
    private val songCoversKey = stringPreferencesKey("song_covers_json")
    private val defaultCoverKey = longPreferencesKey("default_cover_version")

    val playlists: Flow<List<Playlist>> =
        context.auroraDataStore.data.map { PlaylistJson.decode(it[playlistsKey]) }

    val themeId: Flow<String?> =
        context.auroraDataStore.data.map { it[themeKey] }

    val backgroundVersion: Flow<Long> =
        context.auroraDataStore.data.map { it[backgroundKey] ?: 0L }

    val backgroundDim: Flow<Float> =
        context.auroraDataStore.data.map { it[dimKey] ?: DEFAULT_DIM }

    val favorites: Flow<Set<Long>> =
        context.auroraDataStore.data.map { prefs ->
            (prefs[favoritesKey] ?: emptySet()).mapNotNull { it.toLongOrNull() }.toSet()
        }

    val audioSettings: Flow<AudioSettings> =
        context.auroraDataStore.data.map { AudioJson.decode(it[audioKey]) }

    val customPresets: Flow<List<EqPreset>> =
        context.auroraDataStore.data.map { AudioJson.decodePresets(it[presetsKey]) }

    val eqBandFreqs: Flow<List<Int>> =
        context.auroraDataStore.data.map { prefs ->
            (prefs[eqBandsKey] ?: "")
                .split(",")
                .mapNotNull { it.trim().toIntOrNull() }
        }

    val textStyles: Flow<Map<String, TextStyleSetting>> =
        context.auroraDataStore.data.map { StyleJson.decodeTextStyles(it[textStylesKey]) }

    val cardImages: Flow<Map<String, Long>> =
        context.auroraDataStore.data.map { StyleJson.decodeCardImages(it[cardImagesKey]) }

    val songCovers: Flow<Map<String, Long>> =
        context.auroraDataStore.data.map { StyleJson.decodeCardImages(it[songCoversKey]) }

    val defaultCoverVersion: Flow<Long> =
        context.auroraDataStore.data.map { it[defaultCoverKey] ?: 0L }

    suspend fun savePlaylists(list: List<Playlist>) {
        context.auroraDataStore.edit { it[playlistsKey] = PlaylistJson.encode(list) }
    }

    suspend fun setTheme(id: String) {
        context.auroraDataStore.edit { it[themeKey] = id }
    }

    suspend fun setBackgroundVersion(version: Long) {
        context.auroraDataStore.edit { it[backgroundKey] = version }
    }

    suspend fun setBackgroundDim(value: Float) {
        context.auroraDataStore.edit { it[dimKey] = value }
    }

    suspend fun saveFavorites(ids: Set<Long>) {
        context.auroraDataStore.edit { prefs ->
            prefs[favoritesKey] = ids.map { it.toString() }.toSet()
        }
    }

    suspend fun saveAudioSettings(settings: AudioSettings) {
        context.auroraDataStore.edit { it[audioKey] = AudioJson.encode(settings) }
    }

    suspend fun saveCustomPresets(list: List<EqPreset>) {
        context.auroraDataStore.edit { it[presetsKey] = AudioJson.encodePresets(list) }
    }

    suspend fun setEqBands(freqsHz: List<Int>) {
        context.auroraDataStore.edit { it[eqBandsKey] = freqsHz.joinToString(",") }
    }

    suspend fun saveTextStyles(map: Map<String, TextStyleSetting>) {
        context.auroraDataStore.edit { it[textStylesKey] = StyleJson.encodeTextStyles(map) }
    }

    suspend fun saveCardImages(map: Map<String, Long>) {
        context.auroraDataStore.edit { it[cardImagesKey] = StyleJson.encodeCardImages(map) }
    }

    suspend fun saveSongCovers(map: Map<String, Long>) {
        context.auroraDataStore.edit { it[songCoversKey] = StyleJson.encodeCardImages(map) }
    }

    suspend fun setDefaultCoverVersion(version: Long) {
        context.auroraDataStore.edit { it[defaultCoverKey] = version }
    }

    suspend fun saveLastPlayback(songId: Long, positionMs: Long, source: String) {
        context.auroraDataStore.edit {
            it[lastSongKey] = songId
            it[lastPositionKey] = positionMs
            it[lastSourceKey] = source
        }
    }

    suspend fun loadLastPlayback(): LastPlayback? {
        val prefs = context.auroraDataStore.data.first()
        val songId = prefs[lastSongKey] ?: return null
        return LastPlayback(
            songId = songId,
            positionMs = prefs[lastPositionKey] ?: 0L,
            source = prefs[lastSourceKey] ?: "library"
        )
    }
}
