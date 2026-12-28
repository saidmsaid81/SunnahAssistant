package com.thesunnahrevival.sunnahassistant.audio

import android.content.Context
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.utilities.getLocale

class LocalizedTrackTexts(private val applicationContext: Context) : AudioTrackTexts {

    override fun getTitle(position: AyahPosition, track: AudioTrack): String {
        val surahName = position.surah.getLocalizedName(applicationContext.getLocale())
        if (track.isBasmalah) return "$surahName · ${applicationContext.getString(R.string.basmalah)}"
        val ayah = "$surahName · ${applicationContext.getString(R.string.ayah_number, position.number)}"
        return if (track.isMeaning) "$ayah · ${applicationContext.getString(R.string.audio_meaning)}" else ayah
    }

    override fun getArtist(source: AudioSource): String = when (source) {
        is Reciter -> {
            val isArabic = applicationContext.getLocale().language == "ar"
            "${source.getName(isArabic)} · $QURAN_FOUNDATION"
        }
        is SpokenTranslation -> "${source.credit} · $QURANENC"
    }

    private companion object {
        const val QURAN_FOUNDATION = "Quran Foundation"
        const val QURANENC = "QuranEnc.com"
    }
}
