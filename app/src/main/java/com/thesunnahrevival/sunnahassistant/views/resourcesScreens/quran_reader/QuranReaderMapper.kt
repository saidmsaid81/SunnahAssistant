package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import android.content.Context
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.Surah
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository.NextAction
import com.thesunnahrevival.sunnahassistant.utilities.getLocale

/** Words the reader's data in the language of [context]. */
class QuranReaderMapper(private val context: Context) {

    fun getPageMeta(surah: Surah?, nextAction: NextAction?) = QuranPageMeta(
        surahName = surah?.getLocalizedName(context.getLocale()),
        nextActionLabel = nextAction?.let(::getNextActionLabel)
    )

    fun getNextActionLabel(nextAction: NextAction): String =
        "${context.getString(R.string.next)}: ${context.getString(nextAction.actionResId)}"
}
