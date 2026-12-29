package com.thesunnahrevival.sunnahassistant.recitation.debug

import android.util.Log
import com.thesunnahrevival.sunnahassistant.recitation.Microphone
import com.thesunnahrevival.sunnahassistant.recitation.RecitationPassage
import java.io.DataOutputStream
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** The sound of a recitation, only in debug builds. */
data class SavedRecording(
    /** Of its files, without the extension. */
    val name: String,
    val startedAt: Instant,
    val length: Duration,
    /** What the engine followed. Null when the user looked for an ayah. */
    val passage: RecitationPassage?,
    /** What was heard of [passage]. Null when nothing was. */
    val heardAyahs: IntRange?
)

/** The [samples] of the recording with this [name], or all of it. */
class SoundPart(val name: String, val samples: LongRange? = null)

/** One channel of 16 bits, with [Microphone.SAMPLE_RATE]. */
internal const val SOUND_EXTENSION = ".pcm"

/** The sound came from another recording, so it is not listed a second time. */
internal const val REPLAY_SUFFIX = "-replay"
private const val CLIP_FILE = "clip.wav"
private const val BYTES_PER_SAMPLE = 2

/** What the engine writes when it starts. */
private val PASSAGE = Regex("surahId=(\\d+), ayahs=(\\d+)\\.\\.(\\d+)")
private val HEARD_AYAH =
    Regex("\"type\":\"position\".*\"observed\":\\[\\{\"word\":\\{\"surah\":(\\d+),\"ayah\":(\\d+).*\"state\":\"locked\"")

/** Reads what [RecitationLogs] has written in [folder]. The [dispatcher] is the one that writes it. */
class SavedRecordings(private val folder: File, private val dispatcher: CoroutineDispatcher) {

    /** The newest one comes first. */
    suspend fun getAll(): List<SavedRecording> = onFiles {
        folder.getSounds().filterNot { REPLAY_SUFFIX in it.name }.sortedByDescending { it.name }.mapNotNull(::read)
    }.orEmpty()

    private fun read(sound: File): SavedRecording? {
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
            length = (sound.length() / BYTES_PER_SAMPLE * 1000 / Microphone.SAMPLE_RATE).milliseconds,
            passage = passage,
            heardAyahs = if (heardAyahs.isEmpty()) null else heardAyahs.min()..heardAyahs.max()
        )
    }

    suspend fun readSound(name: String): FloatArray? = onFiles { getSound(name)?.readSamples() }

    /** Gives a file that can be played, until the next one is saved. Null when there is no sound. */
    suspend fun savePlayable(part: SoundPart): String? = onFiles {
        val target = File(folder, CLIP_FILE)
        getSound(part.name)?.copyToWav(target, part.samples)?.let { target.path }
    }

    suspend fun deleteAll() {
        onFiles { (folder.getSounds() + File(folder, CLIP_FILE)).forEach { it.delete() } }
    }

    private fun getSound(name: String): File? = File(folder, name + SOUND_EXTENSION).takeIf { it.exists() }

    private suspend fun <T> onFiles(action: () -> T): T? = withContext(dispatcher) {
        try {
            action()
        } catch (exception: IOException) {
            Log.w("SavedRecordings", "Could not use the recordings", exception)
            null
        }
    }
}

internal fun File.getSounds(): List<File> = listFiles()?.filter { it.name.endsWith(SOUND_EXTENSION) }.orEmpty()

/** Copies the [samples] of the file, so that they can be played. */
private fun File.copyToWav(target: File, samples: LongRange?) = RandomAccessFile(this, "r").use { sound ->
    val first = if (samples == null) 0 else (samples.first * BYTES_PER_SAMPLE).coerceIn(0, sound.length())
    val last = if (samples == null) sound.length() else (samples.last * BYTES_PER_SAMPLE).coerceIn(first, sound.length())
    val bytes = ByteArray((last - first).toInt())
    sound.seek(first)
    sound.readFully(bytes)
    DataOutputStream(target.outputStream().buffered()).use { output ->
        fun writeNumber(number: Int) = output.writeInt(Integer.reverseBytes(number))
        fun writeShortNumber(number: Int) = output.writeShort(Integer.reverseBytes(number) ushr 16)
        output.writeBytes("RIFF")
        writeNumber(36 + bytes.size)
        output.writeBytes("WAVEfmt ")
        writeNumber(16)
        writeShortNumber(1)
        writeShortNumber(1)
        writeNumber(Microphone.SAMPLE_RATE)
        writeNumber(Microphone.SAMPLE_RATE * BYTES_PER_SAMPLE)
        writeShortNumber(BYTES_PER_SAMPLE)
        writeShortNumber(BYTES_PER_SAMPLE * 8)
        output.writeBytes("data")
        writeNumber(bytes.size)
        output.write(bytes)
    }
}

private fun File.readSamples(): FloatArray {
    val bytes = readBytes()
    return FloatArray(bytes.size / BYTES_PER_SAMPLE) {
        ((bytes[it * 2 + 1].toInt() shl 8) or (bytes[it * 2].toInt() and 0xFF)) / 32768f
    }
}
