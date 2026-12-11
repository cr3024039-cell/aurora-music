package com.aurora.music.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import com.aurora.music.data.AudioSettings
import com.aurora.music.data.EqPresets
import kotlin.math.ln
import kotlin.math.max

class AudioEffectsController {

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudness: LoudnessEnhancer? = null

    var bandFreqsHz: List<Int> = emptyList()
        private set

    private fun <T> create(block: () -> T): T? =
        try {
            block()
        } catch (e: Exception) {
            null
        }

    fun attach(sessionId: Int) {
        release()
        if (sessionId <= 0) return
        equalizer = create { Equalizer(0, sessionId) }
        bassBoost = create { BassBoost(0, sessionId) }
        virtualizer = create { Virtualizer(0, sessionId) }
        loudness = create { LoudnessEnhancer(sessionId) }
        bandFreqsHz = try {
            val eq = equalizer
            if (eq == null) {
                emptyList()
            } else {
                (0 until eq.numberOfBands.toInt()).map { eq.getCenterFreq(it.toShort()) / 1000 }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun apply(s: AudioSettings) {
        try {
            val eq = equalizer
            if (eq != null) {
                val n = eq.numberOfBands.toInt()
                val range = eq.bandLevelRange
                val minLevel = range[0].toInt()
                val maxLevel = range[1].toInt()
                val levels = EqPresets.resample(s.levels, n)
                val enhanceK = if (s.enhance) s.enhanceLevel.coerceIn(0f, 1f) else 0f
                for (i in 0 until n) {
                    val t = if (n > 1) i.toFloat() / (n - 1) else 0f
                    val bassWeight = max(0f, 1f - t * 2f)
                    val trebleWeight = max(0f, t * 2f - 1f)
                    val userDb = if (s.eqEnabled) {
                        levels[i] + s.bassTone * bassWeight + s.trebleTone * trebleWeight
                    } else {
                        0f
                    }
                    val hz = eq.getCenterFreq(i.toShort()) / 1000f
                    val db = userDb + enhanceDb(hz) * enhanceK
                    val mb = (db * 100f).toInt().coerceIn(minLevel, maxLevel)
                    eq.setBandLevel(i.toShort(), mb.toShort())
                }
                eq.setEnabled(s.eqEnabled || s.enhance)
            }
        } catch (e: Exception) {
            // El teléfono no soporta este efecto; se ignora.
        }

        try {
            bassBoost?.let {
                if (it.strengthSupported) it.setStrength(700.toShort())
                it.setEnabled(s.bassBoost)
            }
        } catch (e: Exception) {
            // Efecto no soportado.
        }

        try {
            virtualizer?.let {
                if (it.strengthSupported) it.setStrength(800.toShort())
                it.setEnabled(s.virtualizer)
            }
        } catch (e: Exception) {
            // Efecto no soportado.
        }

        try {
            loudness?.let {
                it.setTargetGain(600)
                it.setEnabled(s.loudness)
            }
        } catch (e: Exception) {
            // Efecto no soportado.
        }
    }

    fun release() {
        try { equalizer?.release() } catch (e: Exception) { }
        try { bassBoost?.release() } catch (e: Exception) { }
        try { virtualizer?.release() } catch (e: Exception) { }
        try { loudness?.release() } catch (e: Exception) { }
        equalizer = null
        bassBoost = null
        virtualizer = null
        loudness = null
    }

    private val enhancePoints = listOf(
        60f to 1.5f,
        250f to 0.5f,
        1000f to 0f,
        3000f to 1.5f,
        6000f to 3f,
        12000f to 4f,
        20000f to 4f
    )

    /** Curva de realce en decibelios para una frecuencia (graves y agudos suben un poco). */
    private fun enhanceDb(hz: Float): Float {
        val points = enhancePoints
        if (hz <= points.first().first) return points.first().second
        if (hz >= points.last().first) return points.last().second
        for (i in 0 until points.size - 1) {
            val (f0, g0) = points[i]
            val (f1, g1) = points[i + 1]
            if (hz >= f0 && hz <= f1) {
                val t = (ln(hz) - ln(f0)) / (ln(f1) - ln(f0))
                return g0 + (g1 - g0) * t
            }
        }
        return 0f
    }
}
