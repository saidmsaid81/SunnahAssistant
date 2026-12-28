package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import android.content.Context
import com.thesunnahrevival.sunnahassistant.data.model.entity.Surah
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository.NextAction
import com.thesunnahrevival.sunnahassistant.utilities.getLocale

/** Words the reader's data in the language of [context]. */
class QuranReaderMapper(private val context: Context) {

    fun getPageMeta(surah: Surah?, nextActions: List<NextAction>) = QuranPageMeta(
        surahName = surah?.getLocalizedName(context.getLocale()),
        nextAction = getNextAction(nextActions)
    )

    /** Highlights the first of [nextActions]. */
    fun getNextAction(nextActions: List<NextAction>): QuranNextAction? {
        val action = nextActions.firstOrNull() ?: return null
        return QuranNextAction(
            label = context.getString(action.actionResId),
            action = action,
            hasMoreActions = nextActions.size > 1
        )
    }
}
