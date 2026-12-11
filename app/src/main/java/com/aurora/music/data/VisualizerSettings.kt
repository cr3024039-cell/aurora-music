package com.aurora.music.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.visualizerDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "visualizer"
)

data class VisualizerSettings(
    val mode: Int = 0,
    val sensitivity: Float = 0.6f,
    val speed: Float = 0.5f,
    val brightness: Float = 0.7f,
    val colorIndex: Int = 0
)

object VisualizerJson {

    fun encode(s: VisualizerSettings): String =
        JSONObject()
            .put("mode", s.mode)
            .put("sensitivity", s.sensitivity.toDouble())
            .put("speed", s.speed.toDouble())
            .put("brightness", s.brightness.toDouble())
            .put("color", s.colorIndex)
            .toString()

    fun decode(json: String?): VisualizerSettings {
        if (json.isNullOrBlank()) return VisualizerSettings()
        return try {
            val o = JSONObject(json)
            VisualizerSettings(
                mode = o.optInt("mode", 0).coerceIn(0, 2),
                sensitivity = o.optDouble("sensitivity", 0.6).toFloat().coerceIn(0f, 1f),
                speed = o.optDouble("speed", 0.5).toFloat().coerceIn(0f, 1f),
                brightness = o.optDouble("brightness", 0.7).toFloat().coerceIn(0f, 1f),
                colorIndex = o.optInt("color", 0).coerceAtLeast(0)
            )
        } catch (e: Exception) {
            VisualizerSettings()
        }
    }
}

class VisualizerPrefs(private val context: Context) {

    private val key = stringPreferencesKey("settings_json")

    val settings: Flow<VisualizerSettings> =
        context.visualizerDataStore.data.map { VisualizerJson.decode(it[key]) }

    suspend fun save(settings: VisualizerSettings) {
        context.visualizerDataStore.edit { it[key] = VisualizerJson.encode(settings) }
    }
}
