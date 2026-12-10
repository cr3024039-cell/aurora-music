package com.aurora.music.data

import org.json.JSONObject
import java.io.File

data class TextStyleSetting(
    val tone: Float = 0f,
    val weight: Int = 0
)

fun cardImageFile(filesDir: File, key: String): File {
    val safe = key.filter { it.isLetterOrDigit() || it == '_' || it == '-' }
    return File(filesDir, "card_$safe.img")
}

object StyleJson {

    fun encodeTextStyles(map: Map<String, TextStyleSetting>): String {
        val root = JSONObject()
        map.forEach { (scope, s) ->
            root.put(
                scope,
                JSONObject()
                    .put("tone", s.tone.toDouble())
                    .put("weight", s.weight)
            )
        }
        return root.toString()
    }

    fun decodeTextStyles(json: String?): Map<String, TextStyleSetting> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val root = JSONObject(json)
            val result = mutableMapOf<String, TextStyleSetting>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val o = root.getJSONObject(k)
                result[k] = TextStyleSetting(
                    tone = o.optDouble("tone", 0.0).toFloat(),
                    weight = o.optInt("weight", 0)
                )
            }
            result
        } catch (e: Exception) {
            emptyMap()
        }
    }

    fun encodeCardImages(map: Map<String, Long>): String {
        val root = JSONObject()
        map.forEach { (key, version) -> root.put(key, version) }
        return root.toString()
    }

    fun decodeCardImages(json: String?): Map<String, Long> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val root = JSONObject(json)
            val result = mutableMapOf<String, Long>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                result[k] = root.optLong(k, 0L)
            }
            result
        } catch (e: Exception) {
            emptyMap()
        }
    }
}
