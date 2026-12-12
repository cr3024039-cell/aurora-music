package com.aurora.music.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class LyricLine(val timeMs: Long, val text: String)

data class Lyrics(val lines: List<LyricLine>, val synced: Boolean)

/** Lee letras en formato LRC (con tiempos) o en texto normal (sin tiempos). */
object LrcParser {

    private val timeTag = Regex("""\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?]""")
    private val wordTag = Regex("""<\d{1,3}:\d{1,2}(?:[.:]\d{1,3})?>""")
    private val offsetTag = Regex("""^\[offset:\s*([+-]?\d+)\s*]$""", RegexOption.IGNORE_CASE)
    private val infoTag = Regex(
        """^\[(ar|ti|al|au|by|length|re|ve|tool|#):.*]$""",
        RegexOption.IGNORE_CASE
    )

    private fun toMillis(match: MatchResult): Long {
        val minutes = match.groupValues[1].toLongOrNull() ?: 0L
        val seconds = match.groupValues[2].toLongOrNull() ?: 0L
        val fraction = match.groupValues[3]
        val millis = when (fraction.length) {
            0 -> 0L
            1 -> (fraction.toLongOrNull() ?: 0L) * 100L
            2 -> (fraction.toLongOrNull() ?: 0L) * 10L
            else -> fraction.take(3).toLongOrNull() ?: 0L
        }
        return minutes * 60_000L + seconds * 1000L + millis
    }

    fun parse(raw: String): Lyrics {
        val text = raw.removePrefix("\uFEFF")
        var offset = 0L
        val timed = mutableListOf<LyricLine>()
        val plain = mutableListOf<String>()

        for (rawLine in text.lines()) {
            val line = rawLine.trim()
            if (line.isEmpty()) {
                plain.add("")
                continue
            }
            val offsetMatch = offsetTag.matchEntire(line)
            if (offsetMatch != null) {
                offset = offsetMatch.groupValues[1].toLongOrNull() ?: 0L
                continue
            }
            if (infoTag.matches(line)) continue

            val tags = timeTag.findAll(line).toList()
            if (tags.isNotEmpty()) {
                val content = wordTag.replace(timeTag.replace(line, ""), "").trim()
                for (tag in tags) timed.add(LyricLine(toMillis(tag), content))
            } else {
                plain.add(wordTag.replace(line, "").trim())
            }
        }

        if (timed.isNotEmpty()) {
            val lines = timed
                .map { it.copy(timeMs = (it.timeMs - offset).coerceAtLeast(0L)) }
                .sortedBy { it.timeMs }
            return Lyrics(lines, synced = true)
        }

        val cleaned = mutableListOf<String>()
        for (line in plain) {
            if (line.isEmpty() && (cleaned.isEmpty() || cleaned.last().isEmpty())) continue
            cleaned.add(line)
        }
        while (cleaned.isNotEmpty() && cleaned.last().isEmpty()) cleaned.removeAt(cleaned.size - 1)
        return Lyrics(cleaned.map { LyricLine(-1L, it) }, synced = false)
    }
}

/** Guarda y lee las letras dentro de la carpeta privada de la app. */
object LyricsStorage {

    private const val MAX_BYTES = 2 * 1024 * 1024

    private fun fileFor(context: Context, songId: Long): File {
        val dir = File(context.filesDir, "lyrics")
        dir.mkdirs()
        return File(dir, "$songId.lrc")
    }

    suspend fun load(context: Context, songId: Long): Lyrics? =
        withContext(Dispatchers.IO) {
            val file = fileFor(context, songId)
            if (!file.exists()) {
                null
            } else {
                try {
                    LrcParser.parse(file.readText()).takeIf { it.lines.isNotEmpty() }
                } catch (e: Exception) {
                    null
                }
            }
        }

    suspend fun save(context: Context, songId: Long, text: String): Boolean =
        withContext(Dispatchers.IO) {
            try {
                fileFor(context, songId).writeText(text)
                true
            } catch (e: Exception) {
                false
            }
        }

    suspend fun delete(context: Context, songId: Long) {
        withContext(Dispatchers.IO) { fileFor(context, songId).delete() }
    }

    suspend fun readUri(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    val bytes = input.readBytes()
                    if (bytes.size > MAX_BYTES) {
                        null
                    } else {
                        val utf8 = String(bytes, Charsets.UTF_8)
                        if (utf8.contains('\uFFFD')) String(bytes, Charsets.ISO_8859_1) else utf8
                    }
                }
            } catch (e: Exception) {
                null
            }
        }
}
