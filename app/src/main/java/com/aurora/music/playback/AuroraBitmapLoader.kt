package com.aurora.music.playback

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import com.aurora.music.data.COVER_SCHEME
import com.aurora.music.data.CoverResolver
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import java.util.concurrent.Callable
import java.util.concurrent.Executors

/**
 * Entrega a Android la imagen que se ve en la notificación, el panel rápido
 * y la pantalla de bloqueo. Entiende direcciones del tipo aurora-cover://song/<id>.
 */
@OptIn(UnstableApi::class)
class AuroraBitmapLoader(private val context: Context) : BitmapLoader {

    private val executor =
        MoreExecutors.listeningDecorator(Executors.newSingleThreadExecutor())

    override fun supportsMimeType(mimeType: String): Boolean =
        mimeType.startsWith("image/")

    override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> =
        executor.submit(Callable<Bitmap> {
            BitmapFactory.decodeByteArray(data, 0, data.size)
                ?: throw IllegalStateException("No se pudo decodificar la imagen")
        })

    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> =
        executor.submit(Callable<Bitmap> {
            if (uri.scheme != COVER_SCHEME) {
                throw IllegalStateException("Dirección de portada no soportada")
            }
            val songId = uri.lastPathSegment?.toLongOrNull()
                ?: throw IllegalStateException("Canción desconocida")
            CoverResolver.resolve(context, songId, 512)
                ?: throw IllegalStateException("La canción no tiene portada")
        })
}
