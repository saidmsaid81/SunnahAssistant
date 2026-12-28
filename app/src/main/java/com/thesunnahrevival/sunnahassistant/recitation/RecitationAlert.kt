package com.thesunnahrevival.sunnahassistant.recitation

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import androidx.core.content.getSystemService

/** How the user notices a word to check. The [code] is saved, so it may not change. */
enum class RecitationAlert(val code: Int) {
    VIBRATION(0),
    SOUND(1),

    /** Only the mark on the page. */
    NONE(2);

    companion object {
        fun ofCode(code: Int?): RecitationAlert = entries.find { it.code == code } ?: VIBRATION
    }
}

interface RecitationAlerter {
    fun alert(alert: RecitationAlert)
}

class PhoneRecitationAlerter(private val applicationContext: Context) : RecitationAlerter {

    private val toneGenerator by lazy {
        try {
            ToneGenerator(AudioManager.STREAM_MUSIC, TONE_VOLUME)
        } catch (exception: RuntimeException) {
            // Android runs out of them when other apps keep too many.
            Log.w("RecitationAlerter", "No tone", exception)
            null
        }
    }

    override fun alert(alert: RecitationAlert) {
        when (alert) {
            RecitationAlert.VIBRATION -> vibrate()
            RecitationAlert.SOUND -> toneGenerator?.startTone(ToneGenerator.TONE_PROP_ACK, TONE_MS)
            RecitationAlert.NONE -> Unit
        }
    }

    private fun vibrate() {
        val vibrator = applicationContext.getSystemService<Vibrator>() ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(VIBRATION_MS, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(VIBRATION_MS)
        }
    }

    private companion object {
        const val VIBRATION_MS = 120L
        const val TONE_MS = 150
        const val TONE_VOLUME = 60
    }
}
