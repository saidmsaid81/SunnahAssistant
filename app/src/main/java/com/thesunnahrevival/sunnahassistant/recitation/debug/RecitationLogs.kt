package com.thesunnahrevival.sunnahassistant.recitation.debug

import android.util.Log
import com.thesunnahrevival.sunnahassistant.data.repositories.FlagRepository
import com.thesunnahrevival.sunnahassistant.recitation.Microphone
import com.thesunnahrevival.sunnahassistant.recitation.QuranWord
import java.io.File
import java.io.IOException
import kotlin.math.abs
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Writes down everything that the engine reports, to find out why it heard something wrong. Only for debug builds:
 * the files say what was recited, and hold the sound of it when the user chose that. They stay on the phone, are
 * not part of its backup, and are deleted after [KEPT_TIME].
 */
class RecitationLogs(
    /** Null when nothing is logged, as in the version for the public. */
    private val folder: File?,
    private val flagRepository: FlagRepository,
    private val scope: CoroutineScope,
    ioDispatcher: CoroutineDispatcher
) {
    /** One line after the other, in the right order. */
    private val dispatcher = ioDispatcher.limitedParallelism(1)

    /** Null when nothing is logged. */
    val recordings: SavedRecordings? = folder?.let { SavedRecordings(it, dispatcher) }

    /** Whether the sound is saved too. */
    val isSavingSound: StateFlow<Boolean> = if (folder == null) {
        MutableStateFlow(false)
    } else {
        flagRepository.getIntFlagFlow(SAVES_SOUND_FLAG).map { it == 1 }.stateIn(scope, SharingStarted.Eagerly, false)
    }

    /** Since the app was opened. The last one is the newest. */
    private val logs = mutableListOf<RecitationLog>()

    /** The sound comes from a recording. It is not listed a second time. */
    var isReplay = false

    init {
        if (folder != null) onFiles { deleteOldFiles(folder) }
    }

    /** Starts a new file. [title] says what is recited. Null when nothing is logged. */
    fun start(title: String): RecitationLog? {
        if (folder == null) return null
        val name = Clock.System.now().toString().replace(':', '-') + if (isReplay) REPLAY_SUFFIX else ""
        val textFile = File(folder, "$name.txt")
        val soundFile = File(folder, "$name$SOUND_EXTENSION")
        onFiles {
            folder.mkdirs()
            deleteOldFiles(folder)
        }
        val log = RecitationLog(
            name = name,
            writeLine = { line -> onFiles { textFile.appendText("$line\n") } },
            writeSound = { samples ->
                if (isSavingSound.value) onFiles { appendSound(soundFile, samples) }
            }
        )
        log.add(title)
        synchronized(logs) { logs += log }
        return log
    }

    /** Where the user themselves said something instead of the words from [first] to [last]. */
    fun findSound(first: QuranWord, last: QuranWord): SoundPart? =
        synchronized(logs) { logs.toList() }.asReversed().firstNotNullOfOrNull { log ->
            log.findSound(first, last)?.let { SoundPart(log.name, it) }
        }

    fun setSoundSaving(isOn: Boolean) {
        scope.launch { flagRepository.setFlag(SAVES_SOUND_FLAG, if (isOn) 1 else 0) }
    }

    private fun onFiles(action: () -> Unit) {
        scope.launch(dispatcher) {
            try {
                action()
            } catch (exception: IOException) {
                Log.w(LOG_TAG, "Could not use the logs", exception)
            }
        }
    }

    private fun appendSound(file: File, samples: FloatArray) {
        val bytes = ByteArray(samples.size * 2)
        samples.forEachIndexed { index, sample ->
            val value = (sample * 32768).toInt().coerceIn(-32768, 32767)
            bytes[index * 2] = value.toByte()
            bytes[index * 2 + 1] = (value shr 8).toByte()
        }
        file.appendBytes(bytes)
    }

    private fun deleteOldFiles(folder: File) {
        val oldest = Clock.System.now() - KEPT_TIME
        folder.listFiles()?.filter { Instant.fromEpochMilliseconds(it.lastModified()) < oldest }?.forEach { it.delete() }
        var bytes = 0L
        folder.getSounds().sortedByDescending { it.name }.forEach { file ->
            bytes += file.length()
            if (bytes > MAX_SOUND_BYTES) file.delete()
        }
    }

    private companion object {
        const val LOG_TAG = "RecitationLogs"
        const val SAVES_SOUND_FLAG = "recite_saves_sound"
        /** More than four hours. */
        const val MAX_SOUND_BYTES = 500_000_000L
        val KEPT_TIME = 7.days
    }
}

/**
 * The log of one recitation. Each line starts with the time since the start, and how much sound went in. The engine
 * writes it, while the user can already ask for a sound.
 */
class RecitationLog(
    val name: String,
    private val writeLine: (String) -> Unit,
    private val writeSound: (FloatArray) -> Unit
) {
    private class HeardWord(val word: QuranWord, val atSample: Long)

    private val heardWords = mutableListOf<HeardWord>()

    private val startedAt = TimeSource.Monotonic.markNow()
    private var sampleCount = 0L
    private var loudest = 0f

    @Synchronized
    fun add(text: String) {
        val soundMs = sampleCount * 1000 / Microphone.SAMPLE_RATE
        writeLine("${startedAt.elapsedNow().inWholeMilliseconds} ms, sound $soundMs ms: $text")
    }

    /** The engine has just heard [word]. */
    @Synchronized
    fun hear(word: QuranWord) {
        if (heardWords.lastOrNull()?.word != word) heardWords += HeardWord(word, sampleCount)
    }

    /**
     * Where the user recited [first] to [last] for the last time, or went on after leaving them out. The engine
     * says about when it heard each word, so a bit more is added on both sides.
     */
    @Synchronized
    fun findSound(first: QuranWord, last: QuranWord): LongRange? {
        val index = heardWords.indices.lastOrNull { index ->
            heardWords[index].word.surahId == first.surahId && heardWords[index].word >= first &&
                (index == 0 || heardWords[index - 1].word < first)
        } ?: return null
        val isLeftOut = heardWords[index].word > last
        val start = heardWords[if (isLeftOut) maxOf(index - 1, 0) else index].atSample
        val next = heardWords.drop(index).find { it.word > last }?.atSample ?: sampleCount
        val end = minOf(next, start + MAX_OWN_SAMPLES)
        return maxOf(start - EXTRA_SAMPLES, 0)..minOf(end + EXTRA_SAMPLES, sampleCount)
    }

    /** Also writes how loud it was, once a second. */
    @Synchronized
    fun addSound(samples: FloatArray) {
        writeSound(samples)
        val secondsBefore = sampleCount / Microphone.SAMPLE_RATE
        sampleCount += samples.size
        loudest = maxOf(loudest, samples.maxOfOrNull(::abs) ?: 0f)
        if (sampleCount / Microphone.SAMPLE_RATE == secondsBefore) return
        add("loudest $loudest")
        loudest = 0f
    }

    private companion object {
        const val EXTRA_SAMPLES = Microphone.SAMPLE_RATE * 3 / 2
        const val MAX_OWN_SAMPLES = 15L * Microphone.SAMPLE_RATE
    }
}
