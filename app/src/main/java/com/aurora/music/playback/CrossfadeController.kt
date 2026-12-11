package com.aurora.music.playback

import android.content.Context
import android.os.SystemClock
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Mezcla el final de una canción con el inicio de la siguiente.
 *
 * El reproductor principal salta a la canción siguiente cuando empieza la mezcla
 * y un segundo reproductor oculto reproduce el final de la anterior bajando el volumen.
 * Todo se hace desde el hilo principal.
 */
class CrossfadeController(
    private val context: Context,
    private val player: ExoPlayer,
    private val scope: CoroutineScope
) {

    private enum class Phase { IDLE, ARMED, FADING }

    private var fader: ExoPlayer? = null
    private var phase = Phase.IDLE
    private var crossfadeMs = 0L
    private var job: Job? = null

    private var armedMediaId: String? = null
    private var armedStartMs = 0L
    private var fadeLengthMs = 1L
    private var fadeElapsedMs = 0L
    private var lastTickNanos = 0L

    fun setDurationSeconds(seconds: Int) {
        crossfadeMs = seconds.coerceAtLeast(0) * 1000L
        if (crossfadeMs <= 0L) {
            job?.cancel()
            job = null
            abort()
        } else {
            ensureRunning()
        }
    }

    fun release() {
        job?.cancel()
        job = null
        fader?.release()
        fader = null
        if (player.volume != 1f) player.volume = 1f
    }

    private fun ensureRunning() {
        if (job?.isActive == true) return
        lastTickNanos = 0L
        job = scope.launch {
            while (isActive) {
                tick()
                delay(if (phase == Phase.IDLE) IDLE_TICK_MS else ACTIVE_TICK_MS)
            }
        }
    }

    private fun tick() {
        val now = SystemClock.elapsedRealtimeNanos()
        val dtMs = if (lastTickNanos == 0L) 0L else (now - lastTickNanos) / 1_000_000L
        lastTickNanos = now

        if (crossfadeMs <= 0L) {
            abort()
            return
        }

        when (phase) {
            Phase.IDLE -> {
                if (player.volume != 1f) player.volume = 1f
                tryArm()
            }
            Phase.ARMED -> tickArmed()
            Phase.FADING -> tickFading(dtMs)
        }
    }

    private fun eligible(): Boolean {
        if (player.repeatMode == Player.REPEAT_MODE_ONE) return false
        if (player.currentMediaItem == null) return false
        if (player.nextMediaItemIndex == C.INDEX_UNSET) return false
        val duration = player.duration
        return duration != C.TIME_UNSET && duration > MIN_TRACK_MS
    }

    private fun tryArm() {
        if (!player.isPlaying || !eligible()) return
        val duration = player.duration
        val fade = min(crossfadeMs, duration / 3)
        val remaining = duration - player.currentPosition
        if (remaining > fade + PREPARE_MS) return
        if (remaining < MIN_REMAINING_MS) return
        val item = player.currentMediaItem ?: return

        val start = (duration - fade).coerceAtLeast(0L)
        val f = fader ?: createFader().also { fader = it }
        f.volume = 0f
        f.setAudioSessionId(player.audioSessionId)
        f.setMediaItem(item, start)
        f.prepare()
        f.playWhenReady = false

        armedMediaId = item.mediaId
        armedStartMs = start
        fadeLengthMs = fade.coerceAtLeast(1L)
        phase = Phase.ARMED
    }

    private fun tickArmed() {
        val f = fader
        if (f == null || !eligible() || player.currentMediaItem?.mediaId != armedMediaId) {
            abort()
            return
        }
        val pos = player.currentPosition
        if (pos < armedStartMs - REWIND_TOLERANCE_MS) {
            abort()
            return
        }
        if (!player.isPlaying) return
        if (pos >= armedStartMs && f.playbackState == Player.STATE_READY) {
            startFade(pos)
        }
    }

    private fun startFade(pos: Long) {
        val f = fader ?: return
        if (pos - armedStartMs > SYNC_TOLERANCE_MS) f.seekTo(pos)
        f.volume = 1f
        f.playWhenReady = true
        player.volume = 0f
        player.seekToNextMediaItem()
        fadeElapsedMs = 0L
        phase = Phase.FADING
    }

    private fun tickFading(dtMs: Long) {
        val f = fader
        val state = player.playbackState
        if (f == null || player.mediaItemCount == 0 ||
            state == Player.STATE_IDLE || state == Player.STATE_ENDED
        ) {
            abort()
            return
        }
        if (!player.playWhenReady) {
            f.playWhenReady = false
            return
        }
        if (!f.playWhenReady) f.playWhenReady = true

        fadeElapsedMs += dtMs
        val x = (fadeElapsedMs.toFloat() / fadeLengthMs.toFloat()).coerceIn(0f, 1f)
        val angle = x * (PI.toFloat() / 2f)
        player.volume = sin(angle)
        f.volume = cos(angle)
        if (x >= 1f) abort()
    }

    private fun abort() {
        fader?.let {
            it.playWhenReady = false
            it.stop()
            it.clearMediaItems()
        }
        if (player.volume != 1f) player.volume = 1f
        armedMediaId = null
        fadeElapsedMs = 0L
        phase = Phase.IDLE
    }

    private fun createFader(): ExoPlayer =
        ExoPlayer.Builder(context)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                false
            )
            .build()

    private companion object {
        const val IDLE_TICK_MS = 400L
        const val ACTIVE_TICK_MS = 25L
        const val PREPARE_MS = 4_000L
        const val MIN_TRACK_MS = 8_000L
        const val MIN_REMAINING_MS = 1_500L
        const val REWIND_TOLERANCE_MS = 2_000L
        const val SYNC_TOLERANCE_MS = 120L
    }
}
