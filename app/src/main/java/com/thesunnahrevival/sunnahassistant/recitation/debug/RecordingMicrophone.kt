package com.thesunnahrevival.sunnahassistant.recitation.debug

import com.thesunnahrevival.sunnahassistant.audio.ClipPlayer
import com.thesunnahrevival.sunnahassistant.recitation.Microphone
import com.thesunnahrevival.sunnahassistant.recitation.MicrophoneUnavailableException
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch

/** Plays a [recording], and gives the same sound to the engine, as if the user recites it now. */
class RecordingMicrophone(
    private val recording: SavedRecording,
    private val recordings: SavedRecordings,
    private val clipPlayer: ClipPlayer,
    private val onEnd: () -> Unit
) : Microphone {

    override val isAllowed = true

    /** How many samples were given to the engine. */
    private var position = 0

    override fun listen(): Flow<FloatArray> = channelFlow {
        val samples = recordings.readSound(recording.name) ?: throw MicrophoneUnavailableException()
        val start = position
        val source = recordings.savePlayable(SoundPart(recording.name, start.toLong()..samples.size))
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
