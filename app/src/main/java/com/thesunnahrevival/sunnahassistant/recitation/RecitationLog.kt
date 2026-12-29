package com.thesunnahrevival.sunnahassistant.recitation

import android.util.Log
import com.thesunnahrevival.sunnahassistant.data.repositories.FlagRepository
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Whether the sound of each recitation is saved, and how many are on the phone. */
data class SoundSaving(val isOn: Boolean, val savedCount: Int)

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

    private val savedCount = MutableStateFlow(0)

    /** Null when it cannot be chosen. */
    val soundSaving: StateFlow<SoundSaving?> = if (folder == null) {
        MutableStateFlow(null)
    } else {
        combine(flagRepository.getIntFlagFlow(SAVES_SOUND_FLAG), savedCount) { flag, count -> SoundSaving(flag == 1, count) }
            .stateIn(scope, SharingStarted.Eagerly, null)
    }

    init {
        if (folder != null) onFiles { deleteOldFiles(folder) }
    }

    /** Starts a new file. [title] says what is recited. Null when nothing is logged. */
    fun start(title: String): RecitationLog? {
        if (folder == null) return null
        val name = Clock.System.now().toString().replace(':', '-')
        val textFile = File(folder, "$name.txt")
        val soundFile = File(folder, "$name$SOUND_EXTENSION")
        onFiles {
            folder.mkdirs()
            deleteOldFiles(folder)
        }
        val log = RecitationLog(
            writeLine = { line -> onFiles { textFile.appendText("$line\n") } },
            writeSound = { samples ->
                if (soundSaving.value?.isOn == true) onFiles { appendSound(soundFile, samples) }
            }
        )
        log.add(title)
        return log
    }

    fun setSoundSaving(isOn: Boolean) {
        scope.launch { flagRepository.setFlag(SAVES_SOUND_FLAG, if (isOn) 1 else 0) }
    }

    fun deleteSounds() = onFiles {
        folder?.getSounds()?.forEach { it.delete() }
        savedCount.value = 0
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
        if (!file.exists()) savedCount.value++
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
        savedCount.value = folder.getSounds().size
    }

    private fun File.getSounds(): List<File> = listFiles()?.filter { it.name.endsWith(SOUND_EXTENSION) }.orEmpty()

    private companion object {
        const val LOG_TAG = "RecitationLogs"
        const val SAVES_SOUND_FLAG = "recite_saves_sound"

        /** One channel of 16 bits, with [Microphone.SAMPLE_RATE]. */
        const val SOUND_EXTENSION = ".pcm"

        /** More than four hours. */
        const val MAX_SOUND_BYTES = 500_000_000L
        val KEPT_TIME = 7.days
    }
}

/** The log of one recitation. Each line starts with the time since the start, and how much sound went in. */
class RecitationLog(private val writeLine: (String) -> Unit, private val writeSound: (FloatArray) -> Unit) {

    private val startedAt = TimeSource.Monotonic.markNow()
    private var sampleCount = 0L
    private var loudest = 0f

    fun add(text: String) {
        val soundMs = sampleCount * 1000 / Microphone.SAMPLE_RATE
        writeLine("${startedAt.elapsedNow().inWholeMilliseconds} ms, sound $soundMs ms: $text")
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
}
