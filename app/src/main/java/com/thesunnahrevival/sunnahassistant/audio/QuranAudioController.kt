package com.thesunnahrevival.sunnahassistant.audio

import com.thesunnahrevival.sunnahassistant.utilities.NetworkManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class PlaybackStatus { LOADING, PLAYING, PAUSED, OFFLINE, FAILED, FINISHED }

data class QuranPlayback(
    val selection: ListeningSelection,
    val plan: ListeningPlan,
    val reciter: Reciter,
    val repeats: RepeatOptions,
    val track: AudioTrack,
    val position: AyahPosition,
    val status: PlaybackStatus
) {
    /** From 0 to 1. */
    val progress: Float
        get() = if (status == PlaybackStatus.FINISHED) {
            1f
        } else {
            plan.countBefore(track.ayahId).toFloat() / plan.ayahCount
        }
}

/** The words for the lock screen. */
interface AudioTrackTexts {
    fun getTitle(position: AyahPosition, track: AudioTrack): String

    fun getArtist(reciter: Reciter): String
}

/**
 * Plays the Quran, one recording for each ayah. It lives as long as the app, so that listening
 * carries on when the reader is closed. Use it on the main thread.
 */
class QuranAudioController(
    private val player: TrackPlayer,
    private val audioFiles: QuranAudioFiles,
    private val texts: AudioTrackTexts,
    private val networkManager: NetworkManager
) : TrackPlayer.Listener {

    private val _playback = MutableStateFlow<QuranPlayback?>(null)

    /** Null when the user is not listening. */
    val playback: StateFlow<QuranPlayback?> = _playback.asStateFlow()

    private class Entry(val track: AudioTrack, val queued: QueuedTrack)

    /** The current recording and the ones that the player already loads. */
    private var queue: List<Entry> = emptyList()
    private var lastId = 0L
    private var index: QuranIndex? = null

    init {
        player.listener = this
    }

    fun start(
        index: QuranIndex,
        selection: ListeningSelection,
        plan: ListeningPlan,
        reciter: Reciter,
        repeats: RepeatOptions
    ) {
        this.index = index
        val track = TrackSequence(plan, repeats, index::opensWithBasmalah).startOf(plan.first)
        startAt(
            QuranPlayback(
                selection, plan, reciter, repeats, track,
                index.getPosition(track.ayahId), PlaybackStatus.LOADING
            )
        )
    }

    fun togglePlaying() {
        val playback = _playback.value ?: return
        when (playback.status) {
            PlaybackStatus.LOADING, PlaybackStatus.PLAYING -> player.pause()
            PlaybackStatus.PAUSED -> player.resume()
            PlaybackStatus.OFFLINE, PlaybackStatus.FAILED -> startAt(playback)
            PlaybackStatus.FINISHED -> startAt(playback, playback.sequence().startOf(playback.plan.first))
        }
    }

    fun next() {
        val playback = _playback.value?.takeIf { it.status != PlaybackStatus.FINISHED } ?: return
        if (playback.isSingleAyah) {
            moveSingleAyah(playback, 1)
            return
        }
        val track = playback.sequence().skipFrom(playback.track)
        if (track != null) startAt(playback, track) else finish()
    }

    fun previous() {
        val playback = _playback.value?.takeIf { it.status != PlaybackStatus.FINISHED } ?: return
        val ayahId = playback.track.ayahId
        val ayahBefore = playback.plan.ayahBefore(ayahId)
        when {
            player.positionMs > RESTART_AFTER_MS -> player.restartTrack()
            playback.isSingleAyah -> moveSingleAyah(playback, -1)
            ayahBefore != null -> startAt(playback, AudioTrack(ayahBefore, round = playback.track.round))
            else -> extendBackwards(playback)
        }
    }

    fun setReciter(reciter: Reciter) {
        val playback = _playback.value ?: return
        if (playback.reciter == reciter) return
        changeOrStartAgain(playback.copy(reciter = reciter), playback.track.copy(repetition = 0))
    }

    fun setRepeats(repeats: RepeatOptions) {
        val playback = _playback.value ?: return
        _playback.value = playback.copy(repeats = repeats)
        if (playback.status != PlaybackStatus.FINISHED) fillQueue()
    }

    /** Carries on where it is if the current ayah is also in the new [plan]. */
    fun setSelection(selection: ListeningSelection, plan: ListeningPlan) {
        val playback = _playback.value ?: return
        val changed = playback.copy(selection = selection, plan = plan)
        if (playback.track.ayahId in plan && playback.status != PlaybackStatus.FINISHED) {
            _playback.value = changed
            fillQueue()
        } else {
            changeOrStartAgain(changed, changed.sequence().startOf(plan.first))
        }
    }

    fun stop() {
        _playback.value = null
        queue = emptyList()
        player.stop()
    }

    override fun onTrackStarted(id: Long) {
        val position = queue.indexOfFirst { it.queued.id == id }
        if (position <= 0) return
        queue = queue.drop(position)
        val track = queue.first().track
        update { it.copy(track = track, position = positionOf(track)) }
        fillQueue()
    }

    override fun onStatusChanged(status: TrackPlayer.Status) {
        when (status) {
            TrackPlayer.Status.LOADING -> update { it.copy(status = PlaybackStatus.LOADING) }
            TrackPlayer.Status.PLAYING -> update { it.copy(status = PlaybackStatus.PLAYING) }
            TrackPlayer.Status.PAUSED -> update { it.copy(status = PlaybackStatus.PAUSED) }
            TrackPlayer.Status.ENDED -> finish()
            TrackPlayer.Status.FAILED -> onFailed()
        }
    }

    override fun onNextRequested() = next()

    override fun onPreviousRequested() = previous()

    private fun onFailed() {
        val playback = _playback.value ?: return
        val entry = queue.firstOrNull() ?: return
        // The file was deleted or has just been downloaded.
        if (entry.queued.source != sourceOf(playback.reciter, entry.track)) {
            startAt(playback)
            return
        }
        val status = if (networkManager.isOffline) PlaybackStatus.OFFLINE else PlaybackStatus.FAILED
        _playback.value = playback.copy(status = status)
    }

    private fun finish() {
        update { it.copy(status = PlaybackStatus.FINISHED) }
        queue = emptyList()
        player.stop()
    }

    private fun moveSingleAyah(playback: QuranPlayback, offset: Int) {
        val index = index ?: return
        val ayahId = (playback.track.ayahId + offset).coerceIn(1, index.lastAyahId)
        val position = index.getPosition(ayahId)
        startAt(
            playback.copy(
                selection = ListeningSelection.Ayahs(position.surah.id, position.number, position.number),
                plan = ListeningPlan(listOf(ayahId..ayahId))
            ),
            AudioTrack(ayahId)
        )
    }

    /** The user may go back to before the ayah where listening started, in the same surah. */
    private fun extendBackwards(playback: QuranPlayback) {
        val selection = playback.selection
        val plan = playback.plan
        if (selection !is ListeningSelection.Ayahs || selection.first == 1) {
            startAt(playback, playback.sequence().startOf(plan.first, playback.track.round))
            return
        }
        val first = plan.first - 1
        startAt(
            playback.copy(
                selection = selection.copy(first = selection.first - 1),
                plan = ListeningPlan(listOf(first..plan.last))
            ),
            AudioTrack(first, round = playback.track.round)
        )
    }

    /** Does not start the sound by itself when it is paused, or when everything has been played. */
    private fun changeOrStartAgain(playback: QuranPlayback, track: AudioTrack) {
        when (playback.status) {
            PlaybackStatus.FINISHED ->
                _playback.value = playback.copy(track = track, position = positionOf(track))
            PlaybackStatus.PAUSED -> startAt(playback, track, startsPaused = true)
            else -> startAt(playback, track)
        }
    }

    private fun startAt(
        playback: QuranPlayback,
        track: AudioTrack = playback.track,
        startsPaused: Boolean = false
    ) {
        _playback.value = playback.copy(
            track = track,
            position = positionOf(track),
            status = if (startsPaused) PlaybackStatus.PAUSED else PlaybackStatus.LOADING
        )
        queue = emptyList()
        queue = createQueue(track)
        player.play(queue.map { it.queued }, startsPaused)
    }

    private fun fillQueue() {
        val current = queue.firstOrNull() ?: return
        queue = createQueue(current.track)
        player.setUpcoming(queue.drop(1).map { it.queued })
    }

    /** Keeps the entries that are still right, so that the player does not load them again. */
    private fun createQueue(current: AudioTrack): List<Entry> {
        val playback = _playback.value ?: return emptyList()
        var canReuse = true
        return generateSequence(current, playback.sequence()::after)
            .take(1 + UPCOMING_TRACKS)
            .mapIndexed { i, track ->
                val old = queue.getOrNull(i)?.takeIf { canReuse && it.track == track }
                if (old == null) canReuse = false
                old ?: createEntry(playback.reciter, track)
            }
            .toList()
    }

    private fun createEntry(reciter: Reciter, track: AudioTrack) = Entry(
        track = track,
        queued = QueuedTrack(
            id = ++lastId,
            source = sourceOf(reciter, track),
            title = texts.getTitle(positionOf(track), track),
            artist = texts.getArtist(reciter)
        )
    )

    private fun sourceOf(reciter: Reciter, track: AudioTrack): String {
        val fileNumber = if (track.isBasmalah) QuranAudioFiles.BASMALAH else track.ayahId
        return audioFiles.getSavedFile(reciter, fileNumber) ?: audioFiles.getUrl(reciter, fileNumber, checkNotNull(index))
    }

    private fun positionOf(track: AudioTrack) = checkNotNull(index).getPosition(track.ayahId)

    private fun QuranPlayback.sequence() =
        TrackSequence(plan, repeats, checkNotNull(index)::opensWithBasmalah)

    private val QuranPlayback.isSingleAyah get() = plan.ayahCount == 1

    private inline fun update(change: (QuranPlayback) -> QuranPlayback) {
        _playback.value = _playback.value?.let(change)
    }

    private companion object {
        /** More than one, because some ayahs last only a few seconds. */
        const val UPCOMING_TRACKS = 3
        const val RESTART_AFTER_MS = 3_000L
    }
}
