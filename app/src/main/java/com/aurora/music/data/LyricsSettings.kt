package com.aurora.music.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.lyricsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "lyrics"
)

class LyricsPrefs(private val context: Context) {

    private val offsetsKey = stringPreferencesKey("offsets_json")
    private val scaleKey = floatPreferencesKey("font_scale")

    val offsets: Flow<Map<Long, Long>> =
        context.lyricsDataStore.data.map { decodeOffsets(it[offsetsKey]) }

    val fontScale: Flow<Float> =
        context.lyricsDataStore.data.map { it[scaleKey] ?: 1f }

    suspend fun saveOffsets(map: Map<Long, Long>) {
        context.lyricsDataStore.edit { it[offsetsKey] = encodeOffsets(map) }
    }

    suspend fun saveFontScale(value: Float) {
        context.lyricsDataStore.edit { it[scaleKey] = value }
    }

    private fun encodeOffsets(map: Map<Long, Long>): String {
        val root = JSONObject()
        map.forEach { (songId, offset) -> root.put(songId.toString(), offset) }
        return root.toString()
    }

    private fun decodeOffsets(json: String?): Map<Long, Long> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val root = JSONObject(json)
            val result = mutableMapOf<Long, Long>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val songId = key.toLongOrNull() ?: continue
                result[songId] = root.optLong(key, 0L)
            }
            result
        } catch (e: Exception) {
            emptyMap()
        }
    }
}
