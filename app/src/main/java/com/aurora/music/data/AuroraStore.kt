package com.aurora.music.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.auroraDataStore: DataStore<Preferences> by preferencesDataStore(name = "aurora")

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

    val playlists: Flow<List<Playlist>> =
        context.auroraDataStore.data.map { PlaylistJson.decode(it[playlistsKey]) }

    suspend fun savePlaylists(list: List<Playlist>) {
        context.auroraDataStore.edit { it[playlistsKey] = PlaylistJson.encode(list) }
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
