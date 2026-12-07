package com.example.myapplication.player.pip

import androidx.media3.cast.CastPlayer
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

class PlayerService : MediaSessionService() {

    private lateinit var localPlayer: ExoPlayer
    private lateinit var player: CastPlayer
    private lateinit var session: MediaSession

    override fun onCreate() {
        super.onCreate()

        localPlayer = ExoPlayer.Builder(this)
            .setHandleAudioBecomingNoisy(true)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                true
            )
            .build()
        localPlayer.repeatMode = Player.REPEAT_MODE_OFF
        localPlayer.addListener(object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                val focusLost = player.playbackSuppressionReason ==
                    Player.PLAYBACK_SUPPRESSION_REASON_TRANSIENT_AUDIO_FOCUS_LOSS
                if (focusLost && player.playWhenReady && events.containsAny(
                        Player.EVENT_PLAYBACK_SUPPRESSION_REASON_CHANGED,
                        Player.EVENT_PLAY_WHEN_READY_CHANGED
                    )
                ) {
                    // Clear the play request so focus gain cannot resume playback.
                    player.pause()
                }
            }
        })
        player = CastPlayer.Builder(this)
            .setLocalPlayer(localPlayer)
            .build()
        PlayerHolder.player = player

        session = MediaSession.Builder(this, player).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession = session

    override fun onDestroy() {
        session.release()
        if (PlayerHolder.player === player) PlayerHolder.player = null
        player.release()
        localPlayer.release()
        super.onDestroy()
    }

}
