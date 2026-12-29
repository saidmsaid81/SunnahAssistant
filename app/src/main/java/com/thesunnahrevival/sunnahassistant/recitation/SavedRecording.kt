package com.thesunnahrevival.sunnahassistant.recitation

import com.thesunnahrevival.sunnahassistant.audio.ClipPlayer
import java.io.DataOutputStream
import java.io.File
import java.io.RandomAccessFile
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant
import kotlin.time.TimeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch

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

/** Plays a [recording], and gives the same sound to the engine, as if the user recites it now. */
class RecordingMicrophone(
    private val recording: SavedRecording,
    private val logs: RecitationLogs,
    private val clipPlayer: ClipPlayer,
    private val onEnd: () -> Unit
) : Microphone {

    override val isAllowed = true

    /** How many samples were given to the engine. */
    private var position = 0

    override fun listen(): Flow<FloatArray> = channelFlow {
        val samples = logs.readSound(recording) ?: throw MicrophoneUnavailableException()
        val start = position
        val source = logs.saveClip(recording.name, start.toLong()..samples.size)
        val player = launch { if (source != null) clipPlayer.play(source) }
        val startedAt = TimeSource.Monotonic.markNow()
        while (position < samples.size) {
            val end = minOf(position + CHUNK_SAMPLES, samples.size)
            delay(((end - start) * 1000L / Microphone.SAMPLE_RATE).milliseconds - startedAt.elapsedNow())
            send(samples.copyOfRange(position, end))
            position = end
        }
        player.join()
        onEnd()
    }

    private companion object {
        const val CHUNK_SAMPLES = Microphone.SAMPLE_RATE / 10
    }
}

private const val BYTES_PER_SAMPLE = 2

/** Copies the [samples] of the file, so that they can be played. */
internal fun File.copyToWav(target: File, samples: LongRange) = RandomAccessFile(this, "r").use { sound ->
    val first = (samples.first * BYTES_PER_SAMPLE).coerceIn(0, sound.length())
    val last = (samples.last * BYTES_PER_SAMPLE).coerceIn(first, sound.length())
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

internal fun File.readSamples(): FloatArray {
    val bytes = readBytes()
    return FloatArray(bytes.size / BYTES_PER_SAMPLE) {
        ((bytes[it * 2 + 1].toInt() shl 8) or (bytes[it * 2].toInt() and 0xFF)) / 32768f
    }
}
