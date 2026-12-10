package com.aurora.music.data

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.os.Build
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

data class AudioInfo(
    val bitrateKbps: Int?,
    val sampleRateHz: Int?,
    val bitDepth: Int?,
    val channels: Int?,
    val lossless: Boolean,
    val efficientCodec: Boolean
)

enum class QualityLevel(val label: String) {
    LOSSLESS("Sin pérdida"),
    HIGH("Calidad alta"),
    GOOD("Calidad buena"),
    MEDIUM("Calidad media"),
    LOW("Calidad baja"),
    UNKNOWN("")
}

fun qualityOf(info: AudioInfo): QualityLevel {
    if (info.lossless) return QualityLevel.LOSSLESS
    val kbps = info.bitrateKbps ?: return QualityLevel.UNKNOWN
    val low = if (info.efficientCodec) 96 else 128
    val medium = if (info.efficientCodec) 144 else 192
    val good = if (info.efficientCodec) 192 else 256
    return when {
        kbps < low -> QualityLevel.LOW
        kbps < medium -> QualityLevel.MEDIUM
        kbps < good -> QualityLevel.GOOD
        else -> QualityLevel.HIGH
    }
}

private fun formatKhz(hz: Int): String =
    "%.1f".format(Locale.US, hz / 1000f).removeSuffix(".0")

fun summaryOf(info: AudioInfo): String {
    val parts = mutableListOf<String>()
    info.bitrateKbps?.let { parts.add("$it kbps") }
    info.sampleRateHz?.let { parts.add("${formatKhz(it)} kHz") }
    info.bitDepth?.let { parts.add("$it bits") }
    info.channels?.let {
        parts.add(
            when (it) {
                1 -> "Mono"
                2 -> "Estéreo"
                else -> "$it canales"
            }
        )
    }
    return parts.joinToString(" · ")
}

object AudioInfoReader {

    private val cache = LruCache<Long, AudioInfo>(64)

    suspend fun read(context: Context, song: Song): AudioInfo =
        withContext(Dispatchers.IO) {
            cache.get(song.id) ?: compute(context, song).also { cache.put(song.id, it) }
        }

    private fun depthFromEncoding(encoding: Int): Int? = when (encoding) {
        3 -> 8            // ENCODING_PCM_8BIT
        2 -> 16           // ENCODING_PCM_16BIT
        21 -> 24          // ENCODING_PCM_24BIT_PACKED
        22, 4 -> 32       // ENCODING_PCM_32BIT / ENCODING_PCM_FLOAT
        else -> null
    }

    private fun compute(context: Context, song: Song): AudioInfo {
        var sampleRate: Int? = null
        var channels: Int? = null
        var bitrate: Int? = null
        var bitDepth: Int? = null
        var mime = song.mime

        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(context, song.uri, null)
            if (extractor.trackCount > 0) {
                val f = extractor.getTrackFormat(0)
                if (f.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                    sampleRate = f.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                }
                if (f.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                    channels = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                }
                if (f.containsKey(MediaFormat.KEY_BIT_RATE)) {
                    bitrate = f.getInteger(MediaFormat.KEY_BIT_RATE)
                }
                if (f.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                    bitDepth = depthFromEncoding(f.getInteger(MediaFormat.KEY_PCM_ENCODING))
                }
                f.getString(MediaFormat.KEY_MIME)?.let { mime = it }
            }
        } catch (e: Exception) {
            // Algunos archivos no se pueden leer; se usan los demás datos.
        } finally {
            extractor.release()
        }

        if (bitrate == null || bitrate <= 0 || sampleRate == null) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, song.uri)
                if (bitrate == null || bitrate <= 0) {
                    bitrate = retriever
                        .extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                        ?.toIntOrNull()
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (sampleRate == null) {
                        sampleRate = retriever
                            .extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)
                            ?.toIntOrNull()
                    }
                    if (bitDepth == null) {
                        bitDepth = retriever
                            .extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITS_PER_SAMPLE)
                            ?.toIntOrNull()
                    }
                }
            } catch (e: Exception) {
                // Sin datos adicionales.
            } finally {
                retriever.release()
            }
        }

        if ((bitrate == null || bitrate <= 0) && song.durationMs > 0) {
            val size = try {
                context.contentResolver.openFileDescriptor(song.uri, "r")?.use { it.statSize }
            } catch (e: Exception) {
                null
            }
            if (size != null && size > 0) {
                bitrate = (size * 8 * 1000 / song.durationMs).toInt()
            }
        }

        val lower = mime.lowercase()
        val lossless = lower.contains("flac") ||
            lower.contains("alac") ||
            lower.contains("wav") ||
            lower.contains("raw") ||
            lower.contains("aiff") ||
            lower.contains("ape")
        val efficient = lower.contains("aac") ||
            lower.contains("mp4a") ||
            lower.contains("opus") ||
            lower.contains("vorbis") ||
            lower.contains("ogg")

        return AudioInfo(
            bitrateKbps = bitrate?.takeIf { it > 0 }?.let { it / 1000 },
            sampleRateHz = sampleRate?.takeIf { it > 0 },
            bitDepth = bitDepth,
            channels = channels,
            lossless = lossless,
            efficientCodec = efficient
        )
    }
}
