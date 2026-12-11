package com.aurora.music.playback

import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.aurora.music.data.AudioSettings
import com.aurora.music.data.AuroraStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val effects = AudioEffectsController()
    private var crossfade: CrossfadeController? = null
    private var settings = AudioSettings()
    private lateinit var store: AuroraStore

    override fun onCreate() {
        super.onCreate()
        store = AuroraStore(applicationContext)

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .build()

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                attachEffects(audioSessionId)
            }
        })

        mediaSession = MediaSession.Builder(this, player)
            .setBitmapLoader(AuroraBitmapLoader(applicationContext))
            .build()

        crossfade = CrossfadeController(applicationContext, player, scope)

        attachEffects(player.audioSessionId)
        scope.launch {
            store.audioSettings.collect {
                settings = it
                effects.apply(it)
                crossfade?.setDurationSeconds(it.crossfadeSeconds)
            }
        }
    }

    private fun attachEffects(sessionId: Int) {
        effects.attach(sessionId)
        effects.apply(settings)
        val freqs = effects.bandFreqsHz
        if (freqs.isNotEmpty()) {
            scope.launch { store.setEqBands(freqs) }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        scope.cancel()
        crossfade?.release()
        crossfade = null
        effects.release()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }
}
