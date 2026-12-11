package com.aurora.music.data

import org.json.JSONArray
import org.json.JSONObject

data class AudioSettings(
    val eqEnabled: Boolean = true,
    val presetId: String = "flat",
    val levels: List<Float> = listOf(0f, 0f, 0f, 0f, 0f),
    val bassTone: Float = 0f,
    val trebleTone: Float = 0f,
    val bassBoost: Boolean = false,
    val virtualizer: Boolean = false,
    val loudness: Boolean = false,
    val enhance: Boolean = false,
    val enhanceLevel: Float = 0.5f,
    val crossfadeSeconds: Int = 0
)

data class EqPreset(
    val id: String,
    val name: String,
    val levels: List<Float>,
    val bassTone: Float = 0f,
    val trebleTone: Float = 0f,
    val builtIn: Boolean = true
)

object EqPresets {

    val builtIn: List<EqPreset> = listOf(
        EqPreset("flat", "Plano", listOf(0f, 0f, 0f, 0f, 0f)),
        EqPreset("rock", "Rock", listOf(5f, 3f, -1f, 3f, 5f)),
        EqPreset("pop", "Pop", listOf(-1f, 2f, 4f, 2f, -1f)),
        EqPreset("jazz", "Jazz", listOf(3f, 2f, -1f, 2f, 4f)),
        EqPreset("classic", "Clásica", listOf(4f, 2f, -1f, 3f, 4f)),
        EqPreset("electronic", "Electrónica", listOf(6f, 3f, 0f, 2f, 5f)),
        EqPreset("hiphop", "Hip-Hop", listOf(6f, 4f, 0f, 2f, 3f)),
        EqPreset("bass", "Graves+", listOf(7f, 5f, 1f, 0f, 0f)),
        EqPreset("vocal", "Voces", listOf(-3f, -1f, 4f, 3f, 0f))
    )

    /** Ajusta una lista de niveles al número de bandas que tenga el teléfono. */
    fun resample(levels: List<Float>, n: Int): List<Float> {
        if (n <= 0) return emptyList()
        if (levels.isEmpty()) return List(n) { 0f }
        if (levels.size == n) return levels
        if (levels.size == 1) return List(n) { levels[0] }
        return List(n) { i ->
            val pos = if (n == 1) 0f else i * (levels.size - 1).toFloat() / (n - 1)
            val lo = pos.toInt().coerceIn(0, levels.size - 1)
            val hi = (lo + 1).coerceAtMost(levels.size - 1)
            val frac = pos - lo
            levels[lo] + (levels[hi] - levels[lo]) * frac
        }
    }
}

object AudioJson {

    fun encode(s: AudioSettings): String {
        val levels = JSONArray()
        s.levels.forEach { levels.put(it.toDouble()) }
        return JSONObject()
            .put("eq", s.eqEnabled)
            .put("preset", s.presetId)
            .put("levels", levels)
            .put("bass", s.bassTone.toDouble())
            .put("treble", s.trebleTone.toDouble())
            .put("bassBoost", s.bassBoost)
            .put("virtualizer", s.virtualizer)
            .put("loudness", s.loudness)
            .put("enhance", s.enhance)
            .put("enhanceLevel", s.enhanceLevel.toDouble())
            .put("crossfade", s.crossfadeSeconds)
            .toString()
    }

    fun decode(json: String?): AudioSettings {
        if (json.isNullOrBlank()) return AudioSettings()
        return try {
            val o = JSONObject(json)
            val arr = o.getJSONArray("levels")
            AudioSettings(
                eqEnabled = o.optBoolean("eq", true),
                presetId = o.optString("preset", "flat"),
                levels = (0 until arr.length()).map { arr.getDouble(it).toFloat() },
                bassTone = o.optDouble("bass", 0.0).toFloat(),
                trebleTone = o.optDouble("treble", 0.0).toFloat(),
                bassBoost = o.optBoolean("bassBoost", false),
                virtualizer = o.optBoolean("virtualizer", false),
                loudness = o.optBoolean("loudness", false),
                enhance = o.optBoolean("enhance", false),
                enhanceLevel = o.optDouble("enhanceLevel", 0.5).toFloat(),
                crossfadeSeconds = o.optInt("crossfade", 0)
            )
        } catch (e: Exception) {
            AudioSettings()
        }
    }

    fun encodePresets(list: List<EqPreset>): String {
        val array = JSONArray()
        list.forEach { p ->
            val levels = JSONArray()
            p.levels.forEach { levels.put(it.toDouble()) }
            array.put(
                JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("levels", levels)
                    .put("bass", p.bassTone.toDouble())
                    .put("treble", p.trebleTone.toDouble())
            )
        }
        return array.toString()
    }

    fun decodePresets(json: String?): List<EqPreset> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(json)
            (0 until array.length()).map { i ->
                val o = array.getJSONObject(i)
                val arr = o.getJSONArray("levels")
                EqPreset(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    levels = (0 until arr.length()).map { arr.getDouble(it).toFloat() },
                    bassTone = o.optDouble("bass", 0.0).toFloat(),
                    trebleTone = o.optDouble("treble", 0.0).toFloat(),
                    builtIn = false
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }
}
