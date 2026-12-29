package com.thesunnahrevival.sunnahassistant.recitation

import android.util.Log
import com.thesunnahrevival.sunnahassistant.data.repositories.FlagRepository
import java.io.File
import java.io.IOException
import kotlin.math.abs
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Whether the sound of each recitation is saved, and what is on the phone. The newest one comes first. */
data class SoundSaving(val isOn: Boolean, val recordings: List<SavedRecording>)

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

    private val recordings = MutableStateFlow(emptyList<SavedRecording>())

    /** Those with sound since the app was opened. The last one is the newest. */
    private val logs = mutableListOf<RecitationLog>()

    /** The sound comes from a recording. It is not listed a second time. */
    var isReplay = false

    /** Null when it cannot be chosen. */
    val soundSaving: StateFlow<SoundSaving?> = if (folder == null) {
        MutableStateFlow(null)
    } else {
        combine(flagRepository.getIntFlagFlow(SAVES_SOUND_FLAG), recordings) { flag, saved -> SoundSaving(flag == 1, saved) }
            .stateIn(scope, SharingStarted.Eagerly, null)
    }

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
                if (soundSaving.value?.isOn == true) onFiles { appendSound(soundFile, samples) }
            }
        )
        log.add(title)
        logs += log
        return log
    }

    fun setSoundSaving(isOn: Boolean) {
        scope.launch { flagRepository.setFlag(SAVES_SOUND_FLAG, if (isOn) 1 else 0) }
    }

    fun deleteSounds() = onFiles {
        folder?.getSounds()?.forEach { it.delete() }
        folder?.resolve(CLIP_FILE)?.delete()
        recordings.value = emptyList()
    }

    /** Reads again what is on the phone. */
    fun updateRecordings() = onFiles {
        recordings.value = folder?.getSounds().orEmpty().filterNot { REPLAY_SUFFIX in it.name }
            .sortedByDescending { it.name }.mapNotNull(::readRecording)
    }

    private fun readRecording(sound: File): SavedRecording? {
        val name = sound.name.removeSuffix(SOUND_EXTENSION)
        val textFile = File(folder, "$name.txt")
        if (!textFile.exists()) return null
        val lines = textFile.readLines()
        val passage = lines.firstOrNull()?.let(PASSAGE::find)?.destructured
            ?.let { (surahId, first, last) -> RecitationPassage(surahId.toInt(), first.toInt()..last.toInt()) }
        val heardAyahs = lines.mapNotNull(HEARD_AYAH::find)
            .filter { it.groupValues[1].toInt() == passage?.surahId }.map { it.groupValues[2].toInt() }
        val (date, time) = name.split('T')
        return SavedRecording(
            name = name,
            startedAt = Instant.parse("${date}T${time.replace('-', ':')}"),
            length = (sound.length() / 2 * 1000 / Microphone.SAMPLE_RATE).milliseconds,
            passage = passage,
            heardAyahs = if (heardAyahs.isEmpty()) null else heardAyahs.min()..heardAyahs.max()
        )
    }

    suspend fun readSound(recording: SavedRecording): FloatArray? = readFiles { getSound(recording.name)?.readSamples() }

    /** Null when there is no sound. Otherwise a file, which is only there until the next one. */
    suspend fun saveClip(recordingName: String, samples: LongRange): String? = readFiles {
        val target = File(folder, CLIP_FILE)
        getSound(recordingName)?.copyToWav(target, samples)?.let { target.path }
    }

    /** What the user themselves said instead of the words from [first] to [last]. */
    suspend fun saveOwnClip(first: QuranWord, last: QuranWord): String? {
        for (log in logs.reversed()) return saveClip(log.name, log.findSound(first, last) ?: continue)
        return null
    }

    private fun getSound(name: String): File? = File(folder, name + SOUND_EXTENSION).takeIf { it.exists() }

    private suspend fun <T> readFiles(action: () -> T?): T? = withContext(dispatcher) {
        try {
            action()
        } catch (exception: IOException) {
            Log.w(LOG_TAG, "Could not read the logs", exception)
            null
        }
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

    private fun File.getSounds(): List<File> = listFiles()?.filter { it.name.endsWith(SOUND_EXTENSION) }.orEmpty()

    private companion object {
        const val LOG_TAG = "RecitationLogs"
        const val SAVES_SOUND_FLAG = "recite_saves_sound"

        /** One channel of 16 bits, with [Microphone.SAMPLE_RATE]. */
        const val SOUND_EXTENSION = ".pcm"
        const val REPLAY_SUFFIX = "-replay"
        const val CLIP_FILE = "clip.wav"

        /** What the engine writes when it starts. */
        val PASSAGE = Regex("surahId=(\\d+), ayahs=(\\d+)\\.\\.(\\d+)")
        val HEARD_AYAH = Regex("\"type\":\"position\".*\"observed\":\\[\\{\"word\":\\{\"surah\":(\\d+),\"ayah\":(\\d+).*\"state\":\"locked\"")

        /** More than four hours. */
        const val MAX_SOUND_BYTES = 500_000_000L
        val KEPT_TIME = 7.days
    }
}

/** The log of one recitation. Each line starts with the time since the start, and how much sound went in. */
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

    fun add(text: String) {
        val soundMs = sampleCount * 1000 / Microphone.SAMPLE_RATE
        writeLine("${startedAt.elapsedNow().inWholeMilliseconds} ms, sound $soundMs ms: $text")
    }

    /** The engine has just heard [word]. */
    fun hear(word: QuranWord) {
        if (heardWords.lastOrNull()?.word != word) heardWords += HeardWord(word, sampleCount)
    }

    /**
     * Where the user recited [first] to [last] for the last time, or went on after leaving them out. The engine
     * says about when it heard each word, so a bit more is added on both sides.
     */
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
