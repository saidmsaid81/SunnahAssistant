package com.thesunnahrevival.sunnahassistant.recitation

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

class PhoneMicrophone(
    private val applicationContext: Context,
    private val ioDispatcher: CoroutineDispatcher
) : Microphone {

    override val isAllowed: Boolean
        get() = ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    override fun listen(): Flow<FloatArray> = flow {
        val recorder = openRecorder()
        try {
            recorder.startRecording()
            if (recorder.recordingState != AudioRecord.RECORDSTATE_RECORDING) throw MicrophoneUnavailableException()
            val buffer = ShortArray(Microphone.SAMPLE_RATE / READS_PER_SECOND)
            while (true) {
                currentCoroutineContext().ensureActive()
                val count = recorder.read(buffer, 0, buffer.size)
                if (count < 0) throw MicrophoneUnavailableException()
                emit(FloatArray(count) { buffer[it] / 32768f })
            }
        } finally {
            recorder.release()
        }
    }.flowOn(ioDispatcher)

    /** The phone does not change the sound of this source, which would make the letters less clear. */
    @SuppressLint("MissingPermission") // The caller asks for it.
    private fun openRecorder(): AudioRecord {
        val minBytes = AudioRecord.getMinBufferSize(
            Microphone.SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
        )
        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                Microphone.SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                maxOf(minBytes, Microphone.SAMPLE_RATE)
            )
        } catch (_: IllegalArgumentException) {
            throw MicrophoneUnavailableException()
        }
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            throw MicrophoneUnavailableException()
        }
        return recorder
    }

    private companion object {
        const val READS_PER_SECOND = 10
    }
}
