package com.aurora.music.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.abs

sealed class OnlineResult {
    data class Found(val text: String, val synced: Boolean) : OnlineResult()
    object Instrumental : OnlineResult()
    object NotFound : OnlineResult()
    data class Failed(val reason: String) : OnlineResult()
}

/**
 * Busca letras en LRCLIB (lrclib.net), una base de datos abierta de letras.
 * Solo se llama cuando el usuario pulsa "Buscar en Internet".
 */
object LrclibClient {

    private const val BASE_URL = "https://lrclib.net/api"
    private const val USER_AGENT =
        "AuroraMusic/0.6.0 (https://github.com/cr3024039-cell/aurora-music)"
    private const val DURATION_TOLERANCE_SECONDS = 5

    private val extension = Regex(
        """\.(mp3|mp4|m4a|aac|flac|wav|ogg|opus|wma)$""",
        RegexOption.IGNORE_CASE
    )
    private val brackets = Regex("""\s*[(\[].*?[)\]]""")

    suspend fun find(song: Song): OnlineResult =
        withContext(Dispatchers.IO) {
            try {
                val title = cleanTitle(song.title)
                if (title.isBlank()) return@withContext OnlineResult.NotFound

                val artist = song.artist.takeUnless { it.isBlank() || it == "Artista desconocido" }
                val album = song.album.takeUnless { it.isBlank() || it == "Álbum desconocido" }
                val seconds = (song.durationMs / 1000).toInt()

                if (artist != null && album != null && seconds > 0) {
                    val exact = request(
                        "$BASE_URL/get?track_name=${enc(title)}" +
                            "&artist_name=${enc(artist)}" +
                            "&album_name=${enc(album)}" +
                            "&duration=$seconds"
                    )
                    if (exact != null) {
                        val result = toResult(JSONObject(exact))
                        if (result != null) return@withContext result
                    }
                }

                val url = StringBuilder("$BASE_URL/search?track_name=${enc(title)}")
                if (artist != null) url.append("&artist_name=${enc(artist)}")
                val body = request(url.toString()) ?: return@withContext OnlineResult.NotFound
                pickBest(JSONArray(body), seconds)
            } catch (e: IOException) {
                OnlineResult.Failed("Sin conexión o el servicio no responde.")
            } catch (e: Exception) {
                OnlineResult.Failed("No se pudo leer la respuesta del servicio.")
            }
        }

    private fun cleanTitle(raw: String): String =
        raw.substringAfterLast('/')
            .replace(extension, "")
            .replace(brackets, "")
            .trim()

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun JSONObject.stringOrNull(name: String): String? =
        if (isNull(name)) null else optString(name).takeIf { it.isNotBlank() }

    private fun toResult(obj: JSONObject): OnlineResult? {
        if (obj.optBoolean("instrumental", false)) return OnlineResult.Instrumental
        val synced = obj.stringOrNull("syncedLyrics")
        if (synced != null) return OnlineResult.Found(synced, true)
        val plain = obj.stringOrNull("plainLyrics")
        if (plain != null) return OnlineResult.Found(plain, false)
        return null
    }

    private fun pickBest(array: JSONArray, seconds: Int): OnlineResult {
        val candidates = mutableListOf<JSONObject>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val duration = obj.optDouble("duration", -1.0)
            val close = seconds <= 0 || duration.isNaN() || duration <= 0.0 ||
                abs(duration - seconds) <= DURATION_TOLERANCE_SECONDS
            if (close) candidates.add(obj)
        }

        candidates.firstOrNull { it.stringOrNull("syncedLyrics") != null }?.let {
            return OnlineResult.Found(it.stringOrNull("syncedLyrics") ?: "", true)
        }
        candidates.firstOrNull { it.stringOrNull("plainLyrics") != null }?.let {
            return OnlineResult.Found(it.stringOrNull("plainLyrics") ?: "", false)
        }
        if (candidates.any { it.optBoolean("instrumental", false) }) {
            return OnlineResult.Instrumental
        }
        return OnlineResult.NotFound
    }

    private fun request(address: String): String? {
        val connection = URL(address).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.setRequestProperty("User-Agent", USER_AGENT)
            connection.setRequestProperty("Accept", "application/json")
            val code = connection.responseCode
            if (code == 404) return null
            if (code !in 200..299) throw IOException("HTTP $code")
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}
