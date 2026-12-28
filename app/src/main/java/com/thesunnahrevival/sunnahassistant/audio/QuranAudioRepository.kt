package com.thesunnahrevival.sunnahassistant.audio

import android.content.Context
import com.thesunnahrevival.sunnahassistant.data.local.SunnahAssistantDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

interface QuranAudioRepository {

    /** Waits until the surahs are in the database, which takes a moment after the app is installed. */
    suspend fun getIndex(): QuranIndex

    /** Null while the pages are not in the database. */
    suspend fun getPlan(selection: ListeningSelection): ListeningPlan?

    /** The first ayah that is on [page], or null while the page is not in the database. */
    suspend fun getFirstAyahId(page: Int): Int?

    suspend fun getPage(ayahId: Int): Int?
}

class DefaultQuranAudioRepository(
    private val applicationContext: Context,
    private val isQuranDataReady: () -> Flow<Boolean>
) : QuranAudioRepository {

    private var index: QuranIndex? = null

    // Asked for every time, because restoring a backup closes the database.
    private val database get() = SunnahAssistantDatabase.getInstance(applicationContext)

    override suspend fun getIndex(): QuranIndex = index ?: run {
        isQuranDataReady().first { it }
        QuranIndex(database.surahDao().getSurahs()).also { index = it }
    }

    override suspend fun getPlan(selection: ListeningSelection): ListeningPlan? {
        val index = getIndex()
        return when (selection) {
            is ListeningSelection.Surahs -> ListeningPlan(selection.surahIds.sorted().map(index::getAyahIds))
            is ListeningSelection.Pages -> {
                val first = getFirstAyahId(selection.first) ?: return null
                val last = database.lineDao().getLastAyahId(selection.last) ?: return null
                ListeningPlan(listOf(first..last))
            }
            is ListeningSelection.Ayahs -> ListeningPlan(
                listOf(
                    index.getAyahId(selection.surahId, selection.first)..
                        index.getAyahId(selection.surahId, selection.last)
                )
            )
        }
    }

    override suspend fun getFirstAyahId(page: Int): Int? = database.lineDao().getFirstAyahId(page)

    override suspend fun getPage(ayahId: Int): Int? = database.ayahDao().getPageNumberByAyahId(ayahId)
}
