package com.aurora.music.data

import org.json.JSONArray
import org.json.JSONObject

data class Playlist(
    val id: String,
    val name: String,
    val songIds: List<Long>
)

object PlaylistJson {

    fun encode(list: List<Playlist>): String {
        val array = JSONArray()
        list.forEach { playlist ->
            val ids = JSONArray()
            playlist.songIds.forEach { ids.put(it) }
            array.put(
                JSONObject()
                    .put("id", playlist.id)
                    .put("name", playlist.name)
                    .put("songIds", ids)
            )
        }
        return array.toString()
    }

    fun decode(json: String?): List<Playlist> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(json)
            (0 until array.length()).map { i ->
                val obj = array.getJSONObject(i)
                val idsArray = obj.getJSONArray("songIds")
                Playlist(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    songIds = (0 until idsArray.length()).map { idsArray.getLong(it) }
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }
}
