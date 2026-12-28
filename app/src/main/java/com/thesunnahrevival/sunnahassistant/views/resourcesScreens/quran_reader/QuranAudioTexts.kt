package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.audio.AudioSource
import com.thesunnahrevival.sunnahassistant.audio.ListeningSelection
import com.thesunnahrevival.sunnahassistant.audio.Reciter
import com.thesunnahrevival.sunnahassistant.audio.SpokenTranslation
import com.thesunnahrevival.sunnahassistant.data.model.entity.Surah
import com.thesunnahrevival.sunnahassistant.utilities.getLocale
import com.thesunnahrevival.sunnahassistant.views.utilities.isArabic

@Composable
internal fun getSurahName(surah: Surah): String = surah.getLocalizedName(LocalContext.current.getLocale())

@Composable
internal fun getVoiceName(source: AudioSource): String = when (source) {
    is Reciter -> source.getName(isArabic())
    is SpokenTranslation -> stringResource(R.string.audio_meaning_by, source.languageName)
}

/** With the digits of the app's language, like the numbers in the strings. */
@Composable
internal fun formatNumber(number: Int): String {
    LocalConfiguration.current
    return String.format(LocalContext.current.getLocale(), "%d", number)
}

@Composable
internal fun getSurahCount(count: Int): String = pluralStringResource(R.plurals.audio_surah_count, count, count)

@Composable
internal fun getAyahCount(count: Int): String = pluralStringResource(R.plurals.audio_ayah_count, count, count)

@Composable
internal fun getSelectionName(selection: ListeningSelection, surahs: List<Surah>): String = when (selection) {
    is ListeningSelection.Surahs -> {
        val surahId = selection.surahIds.singleOrNull()
        when {
            surahId != null -> surahs.getOrNull(surahId - 1)?.let { getSurahName(it) }.orEmpty()
            selection.surahIds.size == surahs.size -> stringResource(R.string.audio_whole_quran)
            else -> getSurahCount(selection.surahIds.size)
        }
    }
    is ListeningSelection.Pages -> if (selection.first == selection.last) {
        stringResource(R.string.audio_single_page, selection.first)
    } else {
        stringResource(R.string.audio_page_range, selection.first, selection.last)
    }
    is ListeningSelection.Ayahs -> {
        val surahName = surahs.getOrNull(selection.surahId - 1)?.let { getSurahName(it) }.orEmpty()
        if (selection.first == selection.last) {
            stringResource(R.string.audio_single_ayah, surahName, selection.first)
        } else {
            stringResource(R.string.audio_ayah_range, surahName, selection.first, selection.last)
        }
    }
}
