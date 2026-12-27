package com.thesunnahrevival.sunnahassistant.data.repositories

import android.content.Context
import androidx.paging.PagingSource
import com.thesunnahrevival.sunnahassistant.data.local.PinnedSurahDao
import com.thesunnahrevival.sunnahassistant.data.local.SunnahAssistantDatabase
import com.thesunnahrevival.sunnahassistant.data.local.SurahDao
import com.thesunnahrevival.sunnahassistant.data.model.embedded.SurahWithPinEmbedded
import com.thesunnahrevival.sunnahassistant.data.model.entity.PinnedSurah
import com.thesunnahrevival.sunnahassistant.data.model.entity.Surah
import com.thesunnahrevival.sunnahassistant.data.repositories.SurahRepository.PinResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface SurahRepository {

    fun getAllSurahs(): PagingSource<Int, SurahWithPinEmbedded>

    fun searchSurahs(query: String): PagingSource<Int, SurahWithPinEmbedded>

    fun getFirst3Surahs(): Flow<List<Surah>>

    suspend fun getSurahByPage(page: Int): Surah?

    suspend fun toggleSurahPin(surahId: Int): PinResult

    enum class PinResult {
        Pinned, Unpinned, LimitReached
    }

    companion object {
        @Volatile
        private var instance: SurahRepository? = null

        fun getInstance(context: Context): SurahRepository =
            instance ?: synchronized(this) {
                instance ?: DefaultSurahRepository(context.applicationContext).also { instance = it }
            }
    }
}

private class DefaultSurahRepository(
    private val applicationContext: Context
) : SurahRepository {

    private val surahDao: SurahDao
        get() = SunnahAssistantDatabase.getInstance(applicationContext).surahDao()
    
    private val pinnedSurahDao: PinnedSurahDao
        get() = SunnahAssistantDatabase.getInstance(applicationContext).pinnedSurahDao()

    override fun getAllSurahs() = surahDao.getAllSurahsWithPin()

    override fun searchSurahs(query: String)= surahDao.searchSurahsWithPin(query)

    override fun getFirst3Surahs() = surahDao.getFirst3SurahsWithPin().map { surahs -> surahs.map { it.toSurah() } }

    override suspend fun getSurahByPage(page: Int) = surahDao.getSurahByPage(page)

    override suspend fun toggleSurahPin(surahId: Int): PinResult {
        val existingPin = pinnedSurahDao.getPinnedSurahById(surahId)
        
        val result = if (existingPin != null) {
            pinnedSurahDao.deleteBysurahId(surahId)
            PinResult.Unpinned
        } else {
            val pinnedCount = pinnedSurahDao.getPinnedCount()
            if (pinnedCount >= 5) {
                PinResult.LimitReached
            } else {
                val nextPinOrder = (pinnedSurahDao.getMaxPinOrder() ?: 0) + 1
                pinnedSurahDao.insert(PinnedSurah(surahId = surahId, pinOrder = nextPinOrder))
                PinResult.Pinned
            }
        }
        return result
    }
}
