package com.thesunnahrevival.sunnahassistant.audio

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.thesunnahrevival.sunnahassistant.utilities.EXPECTED_USER_AGENT
import kotlinx.coroutines.CompletableDeferred

/** Plays one short recording, only while its screen is open. */
interface ClipPlayer {

    /**
     * Returns after the end, or false if [source], a link or a file, could not be played. It stops when
     * the coroutine is cancelled. Call it on the main thread.
     */
    suspend fun play(source: String): Boolean
}

class Media3ClipPlayer(private val applicationContext: Context) : ClipPlayer {

    override suspend fun play(source: String): Boolean {
        val player = createPlayer()
        val isPlayed = CompletableDeferred<Boolean>()
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) isPlayed.complete(true)
            }

            override fun onPlayerError(error: PlaybackException) {
                isPlayed.complete(false)
            }

            /** A call, or another app that plays sound. */
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (!playWhenReady) isPlayed.complete(true)
            }
        })
        return try {
            player.setMediaItem(MediaItem.fromUri(source))
            player.playWhenReady = true
            player.prepare()
            isPlayed.await()
        } finally {
            player.release()
        }
    }

    @OptIn(UnstableApi::class)
    private fun createPlayer(): ExoPlayer {
        val webSource = DefaultHttpDataSource.Factory().setUserAgent(EXPECTED_USER_AGENT)
        val attributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
            .build()
        return ExoPlayer.Builder(applicationContext)
            .setMediaSourceFactory(DefaultMediaSourceFactory(DefaultDataSource.Factory(applicationContext, webSource)))
            .setAudioAttributes(attributes, /* handleAudioFocus = */ true)
            .build()
    }
}
