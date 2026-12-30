package com.thesunnahrevival.sunnahassistant.audio

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.utilities.EXPECTED_USER_AGENT
import java.io.File
import java.io.IOException
import kotlin.time.Duration.Companion.days

/** The only place, with [QuranAudioService] and [Media3ClipPlayer], that uses Media3. */
@OptIn(UnstableApi::class)
class Media3TrackPlayer(private val applicationContext: Context) : TrackPlayer {

    override var listener: TrackPlayer.Listener? = null

    private val streamCache by lazy { StreamCache(applicationContext) }

    private val exoPlayer: ExoPlayer by lazy {
        val dataSourceFactory = DefaultDataSource.Factory(applicationContext, streamCache.dataSourceFactory)
        ExoPlayer.Builder(applicationContext)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    // Other sounds, such as a navigation voice, then pause the Quran instead of lowering it.
                    .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                    .build(),
                /* handleAudioFocus = */ true
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
            .apply { addListener(PlayerListener()) }
    }

    /** For the lock screen and headsets. Next and previous go through the [listener]. */
    val sessionPlayer: Player by lazy { SessionPlayer(exoPlayer) }

    /** Keeps the service with the notification running. */
    private var serviceConnection: ListenableFuture<MediaController>? = null

    override val positionMs: Long
        get() = exoPlayer.currentPosition

    override fun play(tracks: List<QueuedTrack>, startsPaused: Boolean) {
        connectService()
        exoPlayer.setMediaItems(tracks.map(::toMediaItem))
        exoPlayer.playWhenReady = !startsPaused
        exoPlayer.prepare()
    }

    override fun setUpcoming(tracks: List<QueuedTrack>) {
        val current = exoPlayer.currentMediaItemIndex
        if (current > 0) exoPlayer.removeMediaItems(0, current)

        val wantedIds = tracks.map { it.id.toString() }
        val queuedIds = (1 until exoPlayer.mediaItemCount).map { exoPlayer.getMediaItemAt(it).mediaId }
        val kept = wantedIds.zip(queuedIds).takeWhile { (wanted, queued) -> wanted == queued }.size
        if (kept < queuedIds.size) exoPlayer.removeMediaItems(1 + kept, exoPlayer.mediaItemCount)
        exoPlayer.addMediaItems(tracks.drop(kept).map(::toMediaItem))
    }

    override fun resume() = exoPlayer.play()

    override fun pause() = exoPlayer.pause()

    override fun restartTrack() = exoPlayer.seekTo(0)

    override fun stop() {
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        serviceConnection?.let(MediaController::releaseFuture)
        serviceConnection = null
        applicationContext.stopService(Intent(applicationContext, QuranAudioService::class.java))
    }

    private fun connectService() {
        if (serviceConnection != null) return
        val token = SessionToken(
            applicationContext, ComponentName(applicationContext, QuranAudioService::class.java)
        )
        serviceConnection = MediaController.Builder(applicationContext, token).buildAsync()
    }

    private fun toMediaItem(track: QueuedTrack) = MediaItem.Builder()
        .setMediaId(track.id.toString())
        .setUri(if (track.source.startsWith("/")) Uri.fromFile(File(track.source)) else Uri.parse(track.source))
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(track.title)
                .setArtist(track.artist)
                .setArtworkUri(Uri.parse("android.resource://${applicationContext.packageName}/${R.drawable.logo}"))
                .build()
        )
        .build()

    private inner class PlayerListener : Player.Listener {

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            mediaItem?.mediaId?.toLongOrNull()?.let { listener?.onTrackStarted(it) }
        }

        override fun onEvents(player: Player, events: Player.Events) {
            val isStatusChanged = events.containsAny(
                Player.EVENT_PLAYBACK_STATE_CHANGED,
                Player.EVENT_PLAY_WHEN_READY_CHANGED,
                Player.EVENT_PLAYBACK_SUPPRESSION_REASON_CHANGED,
                Player.EVENT_PLAYER_ERROR
            )
            if (isStatusChanged) getStatus(player)?.let { listener?.onStatusChanged(it) }
        }

        private fun getStatus(player: Player): TrackPlayer.Status? = when {
            player.playerError != null -> TrackPlayer.Status.FAILED
            player.playbackState == Player.STATE_IDLE -> null
            player.playbackState == Player.STATE_ENDED -> TrackPlayer.Status.ENDED
            !player.playWhenReady ||
                player.playbackSuppressionReason != Player.PLAYBACK_SUPPRESSION_REASON_NONE ->
                TrackPlayer.Status.PAUSED
            player.playbackState == Player.STATE_BUFFERING -> TrackPlayer.Status.LOADING
            else -> TrackPlayer.Status.PLAYING
        }
    }

    private inner class SessionPlayer(player: Player) : ForwardingPlayer(player) {
        override fun seekToNext() {
            listener?.onNextRequested()
        }

        override fun seekToNextMediaItem() = seekToNext()

        override fun seekToPrevious() {
            listener?.onPreviousRequested()
        }

        override fun seekToPreviousMediaItem() = seekToPrevious()

        /** From a headset, or when the notification is swiped away. The user can still carry on in the app. */
        override fun stop() = pause()
    }
}

/**
 * What was streamed lately, so that repeating an ayah does not download it again. Quran Foundation
 * allows this for a week. QuranEnc.com sets no limit.
 */
@OptIn(UnstableApi::class)
private class StreamCache(context: Context) {

    private val directory = File(context.cacheDir, "quran_audio")
    private val database = StandaloneDatabaseProvider(context)

    /** Changed whenever the cache starts empty. */
    private val startedFile = File(context.cacheDir, "quran_audio_started")

    private val cache: SimpleCache

    init {
        deleteOldFiles()
        cache = SimpleCache(directory, LeastRecentlyUsedCacheEvictor(MAX_BYTES), database)
    }

    val dataSourceFactory: CacheDataSource.Factory = CacheDataSource.Factory()
        .setCache(cache)
        .setUpstreamDataSourceFactory(DefaultHttpDataSource.Factory().setUserAgent(EXPECTED_USER_AGENT))
        .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

    private fun deleteOldFiles() {
        val age = System.currentTimeMillis() - startedFile.lastModified()
        if (age in 0..MAX_AGE_MS) return
        SimpleCache.delete(directory, database)
        startedFile.delete()
        try {
            startedFile.createNewFile()
        } catch (exception: IOException) {
            // The cache then starts empty again next time.
            Log.w("StreamCache", "Could not save when the cache started", exception)
        }
    }

    private companion object {
        const val MAX_BYTES = 64L * 1024 * 1024

        /** Well under a week, because it is only checked when the app starts to play. */
        val MAX_AGE_MS = 3.days.inWholeMilliseconds
    }
}
