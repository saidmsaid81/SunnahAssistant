package com.thesunnahrevival.sunnahassistant.audio

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class PlaybackStatus { LOADING, PLAYING, PAUSED, OFFLINE, FAILED, FINISHED }

data class QuranPlayback(
    val index: QuranIndex,
    val setup: ListeningSetup,
    val track: AudioTrack,
    val status: PlaybackStatus
) {
    val position: AyahPosition
        get() = index.getPosition(track.ayahId)

    /** Who is heard now. */
    val source: AudioSource
        get() = getSource(track)

    fun getSource(track: AudioTrack): AudioSource =
        setup.meaning?.takeIf { track.isMeaning } ?: setup.reciter

    /** Also while it loads. */
    val isPlaying: Boolean
        get() = status == PlaybackStatus.LOADING || status == PlaybackStatus.PLAYING

    /** From 0 to 1. */
    val progress: Float
        get() = if (status == PlaybackStatus.FINISHED) {
            1f
        } else {
            setup.plan.countBefore(track.ayahId).toFloat() / setup.plan.ayahCount
        }
}

/** The words for the lock screen. */
interface AudioTrackTexts {
    fun getTitle(position: AyahPosition, track: AudioTrack): String

    fun getArtist(source: AudioSource): String
}

/**
 * Plays the Quran, one recording for each ayah. It lives as long as the app, so that listening
 * carries on when the reader is closed. Use it on the main thread.
 */
class QuranAudioController(
    private val player: TrackPlayer,
    private val audioFiles: QuranAudioFiles,
    private val texts: AudioTrackTexts,
    private val isOffline: () -> Boolean
) : TrackPlayer.Listener {

    private val _playback = MutableStateFlow<QuranPlayback?>(null)

    /** Null when the user is not listening. */
    val playback: StateFlow<QuranPlayback?> = _playback.asStateFlow()

    private class Entry(val track: AudioTrack, val queued: QueuedTrack)

    /** The current recording and the ones that the player already loads. */
    private var queue: List<Entry> = emptyList()
    private var lastId = 0L

    init {
        player.listener = this
    }

    fun start(index: QuranIndex, setup: ListeningSetup) {
        val playback = QuranPlayback(index, setup, AudioTrack(setup.plan.first), PlaybackStatus.LOADING)
        startAt(playback, playback.sequence.startOf(setup.plan.first))
    }

    fun togglePlaying() {
        val playback = _playback.value ?: return
        when (playback.status) {
            PlaybackStatus.LOADING, PlaybackStatus.PLAYING -> player.pause()
            PlaybackStatus.PAUSED -> player.resume()
            PlaybackStatus.OFFLINE, PlaybackStatus.FAILED -> startAt(playback)
            PlaybackStatus.FINISHED -> startAt(playback, playback.sequence.startOf(playback.setup.plan.first))
        }
    }

    fun next() {
        val playback = _playback.value?.takeIf { it.status != PlaybackStatus.FINISHED } ?: return
        if (playback.isSingleAyah) {
            moveSingleAyah(playback, 1)
            return
        }
        val track = playback.sequence.skipFrom(playback.track)
        if (track != null) startAt(playback, track) else finish()
    }

    fun previous() {
        val playback = _playback.value?.takeIf { it.status != PlaybackStatus.FINISHED } ?: return
        val ayahId = playback.track.ayahId
        val ayahBefore = playback.setup.plan.ayahBefore(ayahId)
        when {
            playback.track.isMeaning -> startAt(playback, AudioTrack(ayahId, round = playback.track.round))
            player.positionMs > RESTART_AFTER_MS -> player.restartTrack()
            playback.isSingleAyah -> moveSingleAyah(playback, -1)
            ayahBefore != null -> startAt(playback, AudioTrack(ayahBefore, round = playback.track.round))
            else -> extendBackwards(playback)
        }
    }

    fun setReciter(reciter: Reciter) {
        val playback = _playback.value ?: return
        if (playback.setup.reciter == reciter) return
        val changed = playback.withSetup { it.copy(reciter = reciter) }
        if (playback.track.isMeaning) {
            changeWhatFollows(changed)
        } else {
            changeOrStartAgain(changed, playback.track.copy(repetition = 0))
        }
    }

    /** The meaning in another language, or none. */
    fun setMeaning(meaning: SpokenTranslation?) {
        val playback = _playback.value ?: return
        if (playback.setup.meaning == meaning) return
        val changed = playback.withSetup { it.copy(meaning = meaning) }
        when {
            !playback.track.isMeaning || playback.status == PlaybackStatus.FINISHED -> changeWhatFollows(changed)
            meaning != null -> startAt(changed)
            else -> skipMeaning(changed)
        }
    }

    fun setRepeats(repeats: RepeatOptions) {
        val playback = _playback.value ?: return
        changeWhatFollows(playback.withSetup { it.copy(repeats = repeats) })
    }

    /** Carries on where it is if the current ayah is also in the new [plan]. */
    fun setSelection(selection: ListeningSelection, plan: ListeningPlan) {
        val playback = _playback.value ?: return
        val changed = playback.withSetup { it.copy(selection = selection, plan = plan) }
        if (playback.track.ayahId in plan && playback.status != PlaybackStatus.FINISHED) {
            changeWhatFollows(changed)
        } else {
            changeOrStartAgain(changed, changed.sequence.startOf(plan.first))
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
        update { it.copy(track = track) }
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
        if (entry.queued.source != sourceOf(playback, entry.track)) {
            startAt(playback)
            return
        }
        if (entry.track.isMeaning) {
            skipMeaning(playback)
            return
        }
        val status = if (isOffline()) PlaybackStatus.OFFLINE else PlaybackStatus.FAILED
        _playback.value = playback.copy(status = status)
    }

    /** Without the meaning the user can still listen to the Quran, such as when only that is downloaded. */
    private fun skipMeaning(playback: QuranPlayback) {
        val track = playback.sequence.after(playback.track)
        if (track != null) {
            startAt(playback, track)
        } else {
            _playback.value = playback
            finish()
        }
    }

    private fun finish() {
        update { it.copy(status = PlaybackStatus.FINISHED) }
        queue = emptyList()
        player.stop()
    }

    private fun moveSingleAyah(playback: QuranPlayback, offset: Int) {
        val ayahId = (playback.track.ayahId + offset).coerceIn(1, playback.index.lastAyahId)
        val position = playback.index.getPosition(ayahId)
        val changed = playback.withSetup {
            it.copy(
                selection = ListeningSelection.Ayahs(position.surah.id, position.number, position.number),
                plan = ListeningPlan(listOf(ayahId..ayahId))
            )
        }
        startAt(changed, AudioTrack(ayahId))
    }

    /** The user may go back to before the ayah where listening started, in the same surah. */
    private fun extendBackwards(playback: QuranPlayback) {
        val (selection, plan) = playback.setup
        if (selection !is ListeningSelection.Ayahs || selection.first == 1) {
            startAt(playback, playback.sequence.startOf(plan.first, playback.track.round))
            return
        }
        val first = plan.first - 1
        val changed = playback.withSetup {
            it.copy(
                selection = selection.copy(first = selection.first - 1),
                plan = ListeningPlan(listOf(first..plan.last))
            )
        }
        startAt(changed, AudioTrack(first, round = playback.track.round))
    }

    /** The current recording carries on. */
    private fun changeWhatFollows(playback: QuranPlayback) {
        _playback.value = playback
        if (playback.status != PlaybackStatus.FINISHED) fillQueue()
    }

    /** Does not start the sound by itself when everything has been played. */
    private fun changeOrStartAgain(playback: QuranPlayback, track: AudioTrack) {
        if (playback.status == PlaybackStatus.FINISHED) {
            _playback.value = playback.copy(track = track)
        } else {
            startAt(playback, track)
        }
    }

    /** Stays paused if it is. */
    private fun startAt(playback: QuranPlayback, track: AudioTrack = playback.track) {
        val startsPaused = playback.status == PlaybackStatus.PAUSED
        _playback.value = playback.copy(
            track = track,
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
        return generateSequence(current, playback.sequence::after)
            .take(1 + UPCOMING_TRACKS)
            .mapIndexed { i, track ->
                // What is playing stays, but the file of another one may have changed.
                queue.getOrNull(i)
                    ?.takeIf { it.track == track && (i == 0 || it.queued.source == sourceOf(playback, track)) }
                    ?: createEntry(playback, track)
            }
            .toList()
    }

    private fun createEntry(playback: QuranPlayback, track: AudioTrack) = Entry(
        track = track,
        queued = QueuedTrack(
            id = ++lastId,
            source = sourceOf(playback, track),
            title = texts.getTitle(playback.index.getPosition(track.ayahId), track),
            artist = texts.getArtist(playback.getSource(track))
        )
    )

    /** A link or a file. */
    private fun sourceOf(playback: QuranPlayback, track: AudioTrack): String {
        val audioSource = playback.getSource(track)
        val fileNumber = if (track.isBasmalah) QuranAudioFiles.BASMALAH else track.ayahId
        return audioFiles.getSavedFile(audioSource, fileNumber)
            ?: audioFiles.getUrl(audioSource, fileNumber, playback.index)
    }

    private val QuranPlayback.sequence
        get() = TrackSequence(setup.plan, setup.repeats, setup.meaning != null, index::opensWithBasmalah)

    private val QuranPlayback.isSingleAyah get() = setup.plan.ayahCount == 1

    private fun QuranPlayback.withSetup(change: (ListeningSetup) -> ListeningSetup) = copy(setup = change(setup))

    private inline fun update(change: (QuranPlayback) -> QuranPlayback) {
        _playback.value = _playback.value?.let(change)
    }

    private companion object {
        /** More than one, because some ayahs last only a few seconds. */
        const val UPCOMING_TRACKS = 3
        const val RESTART_AFTER_MS = 3_000L
    }
}
