package com.aurora.music.data

import android.content.ContentUris
import android.net.Uri

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val uri: Uri,
    val albumId: Long = 0L,
    val mime: String = ""
) {
    val artworkUri: Uri
        get() = ContentUris.withAppendedId(
            Uri.parse("content://media/external/audio/albumart"),
            albumId
        )

    val format: String
        get() = when {
            mime.contains("flac", ignoreCase = true) -> "FLAC"
            mime.contains("mpeg", ignoreCase = true) -> "MP3"
            mime.contains("mp4", ignoreCase = true) ||
                mime.contains("aac", ignoreCase = true) -> "AAC"
            mime.contains("ogg", ignoreCase = true) -> "OGG"
            mime.contains("opus", ignoreCase = true) -> "OPUS"
            mime.contains("wav", ignoreCase = true) -> "WAV"
            else -> "AUDIO"
        }
}
