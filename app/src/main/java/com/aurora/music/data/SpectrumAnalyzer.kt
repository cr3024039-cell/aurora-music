package com.aurora.music.data

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.coroutines.coroutineContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

const val SPECTRUM_BANDS = 40
const val SPECTRUM_FRAME_RATE = 30
private const val FFT_SIZE = 2048
private const val MAX_FRAMES = 15 * 60 * SPECTRUM_FRAME_RATE
private const val TIMEOUT_US = 10_000L

/** Mapa de frecuencias de una canción: 30 fotogramas por segundo y 40 bandas. */
class SpectrumData(
    val frameRate: Int,
    val bandCount: Int,
    private val frames: ByteArray
) {
    val frameCount: Int = if (bandCount == 0) 0 else frames.size / bandCount

    fun fill(positionMs: Long, out: FloatArray) {
        val n = min(out.size, bandCount)
        if (frameCount < 2 || positionMs < 0) {
            out.fill(0f)
            return
        }
        val exact = positionMs * frameRate / 1000f
        val i0 = exact.toInt()
        if (i0 >= frameCount - 1) {
            out.fill(0f)
            return
        }
        val frac = exact - i0
        for (b in 0 until n) {
            val a = (frames[i0 * bandCount + b].toInt() and 0xFF) / 255f
            val c = (frames[(i0 + 1) * bandCount + b].toInt() and 0xFF) / 255f
            out[b] = a + (c - a) * frac
        }
    }
}

object SpectrumAnalyzer {

    suspend fun analyze(context: Context, song: Song): SpectrumData? =
        withContext(Dispatchers.Default) {
            val ctx = coroutineContext
            try {
                decode(context, song) { ctx.isActive }
            } catch (e: Exception) {
                null
            }
        }

    private fun decode(context: Context, song: Song, isActive: () -> Boolean): SpectrumData? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(context, song.uri, null)
            var trackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    trackIndex = i
                    format = f
                    break
                }
            }
            if (trackIndex < 0 || format == null) return null
            extractor.selectTrack(trackIndex)

            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            var sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else {
                44100
            }
            var channels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else {
                2
            }
            var encoding = 2

            val decoder = MediaCodec.createDecoderByType(mime)
            codec = decoder
            decoder.configure(format, null, null, 0)
            decoder.start()

            val analyzer = FrameAnalyzer(sampleRate)
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false

            while (!outputDone) {
                if (!isActive()) return null
                if (analyzer.full) break

                if (!inputDone) {
                    val inIndex = decoder.dequeueInputBuffer(TIMEOUT_US)
                    if (inIndex >= 0) {
                        val buffer = decoder.getInputBuffer(inIndex)
                        val size = if (buffer == null) -1 else extractor.readSampleData(buffer, 0)
                        if (size < 0) {
                            decoder.queueInputBuffer(
                                inIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM
                            )
                            inputDone = true
                        } else {
                            decoder.queueInputBuffer(inIndex, 0, size, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIndex = decoder.dequeueOutputBuffer(info, TIMEOUT_US)
                if (outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    val out = decoder.outputFormat
                    if (out.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                        sampleRate = out.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        analyzer.configure(sampleRate)
                    }
                    if (out.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                        channels = out.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    }
                    encoding = if (out.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                        out.getInteger(MediaFormat.KEY_PCM_ENCODING)
                    } else {
                        2
                    }
                } else if (outIndex >= 0) {
                    val outBuffer = decoder.getOutputBuffer(outIndex)
                    if (outBuffer != null && info.size > 0) {
                        outBuffer.position(info.offset)
                        outBuffer.limit(info.offset + info.size)
                        analyzer.feed(outBuffer, channels.coerceAtLeast(1), encoding)
                    }
                    decoder.releaseOutputBuffer(outIndex, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                        outputDone = true
                    }
                }
            }

            if (analyzer.frameCount < 2) return null
            return SpectrumData(SPECTRUM_FRAME_RATE, SPECTRUM_BANDS, analyzer.toByteArray())
        } finally {
            try { codec?.stop() } catch (e: Exception) { }
            try { codec?.release() } catch (e: Exception) { }
            extractor.release()
        }
    }
}

private class Fft(private val n: Int) {

    private val cosTable = FloatArray(n / 2) { cos(2.0 * PI * it / n).toFloat() }
    private val sinTable = FloatArray(n / 2) { -sin(2.0 * PI * it / n).toFloat() }
    private val reverse = IntArray(n)

    init {
        var bits = 0
        while ((1 shl bits) < n) bits++
        for (i in 0 until n) {
            var x = i
            var y = 0
            repeat(bits) {
                y = (y shl 1) or (x and 1)
                x = x shr 1
            }
            reverse[i] = y
        }
    }

    fun transform(re: FloatArray, im: FloatArray) {
        for (i in 0 until n) {
            val j = reverse[i]
            if (j > i) {
                val tr = re[i]
                re[i] = re[j]
                re[j] = tr
                val ti = im[i]
                im[i] = im[j]
                im[j] = ti
            }
        }
        var size = 2
        while (size <= n) {
            val half = size / 2
            val step = n / size
            var start = 0
            while (start < n) {
                var k = 0
                for (j in start until start + half) {
                    val wr = cosTable[k]
                    val wi = sinTable[k]
                    val tr = wr * re[j + half] - wi * im[j + half]
                    val ti = wr * im[j + half] + wi * re[j + half]
                    re[j + half] = re[j] - tr
                    im[j + half] = im[j] - ti
                    re[j] += tr
                    im[j] += ti
                    k += step
                }
                start += size
            }
            size *= 2
        }
    }
}

private class FrameAnalyzer(initialSampleRate: Int) {

    private val n = FFT_SIZE
    private val fft = Fft(n)
    private val window = FloatArray(n) {
        (0.5 - 0.5 * cos(2.0 * PI * it / (n - 1))).toFloat()
    }
    private val ring = FloatArray(n)
    private val re = FloatArray(n)
    private val im = FloatArray(n)
    private val output = ByteArrayOutputStream()
    private val lo = IntArray(SPECTRUM_BANDS)
    private val hi = IntArray(SPECTRUM_BANDS)

    private var write = 0
    private var filled = 0
    private var sinceHop = 0
    private var hop = 1

    var frameCount = 0
        private set

    val full: Boolean
        get() = frameCount >= MAX_FRAMES

    init {
        configure(initialSampleRate)
    }

    fun configure(sampleRate: Int) {
        val rate = if (sampleRate > 0) sampleRate else 44100
        hop = max(1, rate / SPECTRUM_FRAME_RATE)
        val binHz = rate.toFloat() / n
        val maxHz = min(16000f, rate * 0.48f)
        val minHz = 40f
        val ratio = maxHz / minHz
        for (b in 0 until SPECTRUM_BANDS) {
            val f0 = minHz * ratio.pow(b.toFloat() / SPECTRUM_BANDS)
            val f1 = minHz * ratio.pow((b + 1).toFloat() / SPECTRUM_BANDS)
            val start = (f0 / binHz).toInt().coerceIn(1, n / 2 - 1)
            val end = ((f1 / binHz).toInt() - 1).coerceIn(start, n / 2 - 1)
            lo[b] = start
            hi[b] = end
        }
    }

    fun toByteArray(): ByteArray = output.toByteArray()

    fun feed(buffer: ByteBuffer, channels: Int, encoding: Int) {
        buffer.order(ByteOrder.nativeOrder())
        when (encoding) {
            4 -> {
                val fb = buffer.asFloatBuffer()
                while (fb.remaining() >= channels && !full) {
                    var sum = 0f
                    repeat(channels) { sum += fb.get() }
                    push(sum / channels)
                }
            }
            22 -> {
                val ib = buffer.asIntBuffer()
                while (ib.remaining() >= channels && !full) {
                    var sum = 0f
                    repeat(channels) { sum += ib.get() / 2147483648f }
                    push(sum / channels)
                }
            }
            else -> {
                val sb = buffer.asShortBuffer()
                while (sb.remaining() >= channels && !full) {
                    var sum = 0f
                    repeat(channels) { sum += sb.get() / 32768f }
                    push(sum / channels)
                }
            }
        }
    }

    private fun push(sample: Float) {
        ring[write] = sample
        write = (write + 1) % n
        if (filled < n) filled++
        sinceHop++
        if (filled >= n && sinceHop >= hop) {
            sinceHop -= hop
            computeFrame()
        }
    }

    private fun computeFrame() {
        for (i in 0 until n) {
            re[i] = ring[(write + i) % n] * window[i]
            im[i] = 0f
        }
        fft.transform(re, im)
        for (b in 0 until SPECTRUM_BANDS) {
            var peak = 0f
            for (k in lo[b]..hi[b]) {
                val m = re[k] * re[k] + im[k] * im[k]
                if (m > peak) peak = m
            }
            val amplitude = sqrt(peak) * 4f / n
            val tilt = b.toFloat() / (SPECTRUM_BANDS - 1) * 12f
            val db = 20f * log10(amplitude + 1e-6f) + tilt
            val value = ((db + 60f) / 50f).coerceIn(0f, 1f)
            output.write((value * 255f).toInt())
        }
        frameCount++
    }
}
