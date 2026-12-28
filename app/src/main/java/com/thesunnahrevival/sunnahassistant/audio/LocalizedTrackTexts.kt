package com.thesunnahrevival.sunnahassistant.audio

import android.content.Context
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.utilities.getLocale

class LocalizedTrackTexts(private val applicationContext: Context) : AudioTrackTexts {

    override fun getTitle(position: AyahPosition, track: AudioTrack): String {
        val surahName = position.surah.getLocalizedName(applicationContext.getLocale())
        val part = if (track.isBasmalah) {
            applicationContext.getString(R.string.basmalah)
        } else {
            applicationContext.getString(R.string.ayah_number, position.number)
        }
        return "$surahName · $part"
    }

    override fun getArtist(reciter: Reciter): String {
        val isArabic = applicationContext.getLocale().language == "ar"
        return "${reciter.getName(isArabic)} · $QURAN_FOUNDATION"
    }

    private companion object {
        const val QURAN_FOUNDATION = "Quran Foundation"
    }
}
