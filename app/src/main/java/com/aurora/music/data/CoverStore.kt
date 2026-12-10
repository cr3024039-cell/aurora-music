package com.aurora.music.data

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import java.io.File

const val COVER_SCHEME = "aurora-cover"

fun songCoverFile(filesDir: File, songId: Long): File =
    File(filesDir, "song_cover_$songId.img")

fun defaultCoverFile(filesDir: File): File =
    File(filesDir, "default_cover.img")

/** Contador que sube cada vez que cambia una portada, para refrescar la interfaz. */
object CoverState {
    var tick by mutableLongStateOf(0L)
}

/**
 * Busca la mejor portada de una canción: la propia, la del archivo o la predeterminada.
 * Lo usan tanto la interfaz como el servicio de reproducción.
 */
object CoverResolver {

    fun resolve(context: Context, songId: Long, sizePx: Int): Bitmap? {
        val dir = context.filesDir
        decodeFile(songCoverFile(dir, songId), sizePx)?.let { return it }
        systemArt(context, songId, sizePx)?.let { return it }
        return decodeFile(defaultCoverFile(dir), sizePx)
    }

    private fun decodeFile(file: File, maxSide: Int): Bitmap? {
        if (!file.exists()) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, bounds)
            var sample = 1
            while (bounds.outWidth / sample > maxSide || bounds.outHeight / sample > maxSide) {
                sample *= 2
            }
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(file.path, options)
        } catch (e: Exception) {
            null
        }
    }

    private fun systemArt(context: Context, songId: Long, sizePx: Int): Bitmap? {
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }
        val songUri = ContentUris.withAppendedId(collection, songId)
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                context.contentResolver.loadThumbnail(songUri, Size(sizePx, sizePx), null)
            } else {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, songUri)
                    val bytes = retriever.embeddedPicture
                    if (bytes == null) {
                        null
                    } else {
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    }
                } finally {
                    retriever.release()
                }
            }
        } catch (e: Exception) {
            null
        }
    }
}
