package tech.linuxmc.hugefmapp

import android.content.Intent
import android.media.audiofx.DynamicsProcessing
import android.os.Build
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

class RadioService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private lateinit var player: ExoPlayer
    private var dynamicsProcessing: DynamicsProcessing? = null

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .build()

        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    setupVolumeLeveler()
                }
            }
        })

        val streamUrl = "https://radio.linuxmc.tech/huge-fm"
        val mediaItem = MediaItem.Builder()
            .setUri(streamUrl)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setStation("HUGE FM")
                    .build()
            )
            .build()

        player.setMediaItem(mediaItem)
        player.prepare()

        mediaSession = MediaSession.Builder(this, player).build()
    }

    @OptIn(UnstableApi::class)
    private fun setupVolumeLeveler() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && dynamicsProcessing == null) {
            try {
                val sessionId = player.audioSessionId
                if (sessionId != C.AUDIO_SESSION_ID_UNSET) {
                    val config = DynamicsProcessing.Config.Builder(
                        DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                        2, 
                        false, 0, 
                        false, 0, 
                        false, 0, 
                        true 
                    ).build()
                    
                    dynamicsProcessing = DynamicsProcessing(0, sessionId, config).apply {
                        // Limiter with +6dB post-gain to bring up quiet songs, and -1dB threshold to prevent distortion
                        val limiter = DynamicsProcessing.Limiter(
                            true, // inUse
                            true, // enabled
                            0,    // linkGroup
                            1.0f, // attackTime
                            60.0f, // releaseTime
                            10.0f, // ratio
                            -1.0f, // threshold
                            6.0f   // postGain (Boost quiet songs)
                        )
                        setLimiterAllChannelsTo(limiter)
                        enabled = true
                    }
                    Log.d("HUGEFM_SERVICE", "Volume Leveler enabled (+6dB boost + Limiter)")
                }
            } catch (e: Exception) {
                Log.e("HUGEFM_SERVICE", "Volume Leveler failed", e)
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onDestroy() {
        dynamicsProcessing?.release()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }
    
    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player != null) {
            if (!player.playWhenReady || player.mediaItemCount == 0) {
                stopSelf()
            }
        }
    }
}