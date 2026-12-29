package com.thesunnahrevival.sunnahassistant.recitation

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.annotation.RequiresApi
import androidx.core.content.getSystemService
import com.thesunnahrevival.sunnahassistant.R

/** How the user notices a word to check. The [code] is saved, so it may not change. */
enum class RecitationAlert(val code: Int) {
    VIBRATION(0),

    /** Like a teacher who taps on the table. */
    KNOCK(1),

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

    private var isKnockLoaded = false

    /** The first knock is heard as soon as it is loaded. */
    private val knock by lazy {
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val soundPool = SoundPool.Builder().setAudioAttributes(attributes).build()
        soundPool.setOnLoadCompleteListener { pool, soundId, _ ->
            isKnockLoaded = true
            pool.playOnce(soundId)
        }
        soundPool to soundPool.load(applicationContext, R.raw.knock, 1)
    }

    override fun alert(alert: RecitationAlert) {
        when (alert) {
            RecitationAlert.VIBRATION -> vibrate()
            RecitationAlert.KNOCK -> knock.let { (soundPool, soundId) -> if (isKnockLoaded) soundPool.playOnce(soundId) }
            RecitationAlert.NONE -> Unit
        }
    }

    private fun SoundPool.playOnce(soundId: Int) {
        play(soundId, 1f, 1f, 1, 0, 1f)
    }

    private fun vibrate() {
        val vibrator = applicationContext.getSystemService<Vibrator>() ?: return
        // The user chose it here. Without this, a phone where touches do not vibrate ignores it.
        val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY).build()
        @Suppress("DEPRECATION")
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> vibrator.vibrate(
                createVibration(),
                VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ACCESSIBILITY)
            )
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> vibrator.vibrate(createVibration(), attributes)
            else -> vibrator.vibrate(VIBRATION_MS, attributes)
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun createVibration() = VibrationEffect.createOneShot(VIBRATION_MS, VibrationEffect.DEFAULT_AMPLITUDE)

    private companion object {
        const val VIBRATION_MS = 120L
    }
}
