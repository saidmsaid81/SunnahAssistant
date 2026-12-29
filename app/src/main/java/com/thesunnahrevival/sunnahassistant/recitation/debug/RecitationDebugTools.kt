package com.thesunnahrevival.sunnahassistant.recitation.debug

import com.thesunnahrevival.sunnahassistant.audio.ClipPlayer
import com.thesunnahrevival.sunnahassistant.audio.ClipResult
import com.thesunnahrevival.sunnahassistant.audio.QuranAudioController
import com.thesunnahrevival.sunnahassistant.recitation.QuranPageWords
import com.thesunnahrevival.sunnahassistant.recitation.QuranWord
import com.thesunnahrevival.sunnahassistant.recitation.RecitationMode
import com.thesunnahrevival.sunnahassistant.recitation.RecitationSetup
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the debug parts of the sheets show. */
data class RecitationDebugState(
    val isSavingSound: Boolean = false,
    val recordings: List<SavedRecording> = emptyList(),
    val openRecording: SavedRecording? = null,
    val isPlaying: Boolean = false,
    /** After the user wanted to play something that is not there. */
    val isSoundMissing: Boolean = false
)

/**
 * Lets a developer hear what was recited, and let the engine hear it again. Everything about that is in this
 * package and in the views with the same name, and it does nothing in the version for the public.
 */
class RecitationDebugTools(
    private val logs: RecitationLogs,
    private val clipPlayer: ClipPlayer,
    private val audioController: QuranAudioController,
    /** On the main thread. */
    private val scope: CoroutineScope
) {
    private val recordings = logs.recordings
    private val _state = MutableStateFlow(RecitationDebugState())
    private var playing: Job? = null

    /** Null in the version for the public. */
    val state: Flow<RecitationDebugState?> = if (recordings == null) {
        flowOf(null)
    } else {
        combine(_state, logs.isSavingSound) { state, isSavingSound -> state.copy(isSavingSound = isSavingSound) }
    }

    /** What the engine hears now comes from a recording. */
    var isReplay by logs::isReplay

    fun setSoundSaving(isOn: Boolean) = logs.setSoundSaving(isOn)

    /** Also closes the one that is open. */
    fun loadRecordings() {
        openRecording(null)
        scope.launch {
            val all = recordings?.getAll().orEmpty()
            _state.update { it.copy(recordings = all) }
        }
    }

    fun deleteRecordings() {
        scope.launch {
            recordings?.deleteAll()
            _state.update { it.copy(recordings = emptyList()) }
        }
    }

    /** Null closes the one that is open. */
    fun openRecording(recording: SavedRecording?) {
        stop()
        _state.update { it.copy(openRecording = recording) }
    }

    fun playRecording() {
        val name = _state.value.openRecording?.name ?: return
        play(SoundPart(name))
    }

    /** What the user said instead of the words from [first] to [last]. */
    fun playOwnWords(first: QuranWord, last: QuranWord) = play(logs.findSound(first, last))

    private fun play(part: SoundPart?) {
        stop()
        audioController.stop()
        playing = scope.launch {
            _state.update { it.copy(isPlaying = true) }
            val source = part?.let { recordings?.savePlayable(it) }
            val isMissing = source == null || clipPlayer.play(source) == ClipResult.FAILED
            _state.update { it.copy(isPlaying = false, isSoundMissing = isMissing) }
        }
    }

    fun stop() {
        playing?.cancel()
        _state.update { it.copy(isPlaying = false, isSoundMissing = false) }
    }

    /** Null when no recording is open. Otherwise it is recited again, until [onEnd]. */
    fun createReplay(mode: RecitationMode, onEnd: () -> Unit): RecitationReplay? {
        val recording = _state.value.openRecording ?: return null
        val passage = recording.passage ?: return null
        val microphone = RecordingMicrophone(recording, recordings ?: return null, clipPlayer, onEnd)
        return RecitationReplay(microphone) { words ->
            when (mode) {
                RecitationMode.READ -> {
                    val rest = words.getRestOfSurah(passage.surahId, passage.ayahs.first)
                    RecitationSetup(mode, listOf(rest), isOpenEnded = true)
                }
                // The recording does not say what was tested, when only some ayahs of it were repeated.
                RecitationMode.HIFDH -> RecitationSetup(
                    mode, listOf(passage), testedPassages = listOf(words.getRestOfSurah(passage.surahId, passage.ayahs.first))
                )
            }
        }
    }
}

/** A recitation that comes from a recording. */
class RecitationReplay(val microphone: RecordingMicrophone, val getSetup: (QuranPageWords) -> RecitationSetup)
