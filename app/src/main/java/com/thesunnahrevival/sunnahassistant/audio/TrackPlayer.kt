package com.thesunnahrevival.sunnahassistant.audio

/** Plays recordings one after the other, also while the app is in the background. Use it on the main thread. */
interface TrackPlayer {

    var listener: Listener?

    /** How long the current recording has played. */
    val positionMs: Long

    /** Replaces everything with [tracks]. */
    fun play(tracks: List<QueuedTrack>, startsPaused: Boolean = false)

    /** Changes what comes after the current recording. It does not touch the ones that stay in place. */
    fun setUpcoming(tracks: List<QueuedTrack>)

    fun resume()

    fun pause()

    fun restartTrack()

    fun stop()

    interface Listener {
        fun onTrackStarted(id: Long)

        fun onStatusChanged(status: Status)

        /** From the lock screen, the notification or a headset, like [onPreviousRequested]. */
        fun onNextRequested()

        fun onPreviousRequested()
    }

    enum class Status { LOADING, PLAYING, PAUSED, ENDED, FAILED }
}

/** The [title] and [artist] are for the lock screen. [source] is a link or a file. */
data class QueuedTrack(
    val id: Long,
    val source: String,
    val title: String,
    val artist: String
)
