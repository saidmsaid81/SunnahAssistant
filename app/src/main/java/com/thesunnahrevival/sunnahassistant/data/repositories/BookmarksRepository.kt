package com.thesunnahrevival.sunnahassistant.data.repositories

import android.content.Context
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.PagingSource
import androidx.paging.map
import com.thesunnahrevival.sunnahassistant.data.local.AyahDao
import com.thesunnahrevival.sunnahassistant.data.local.PageBookmarkDao
import com.thesunnahrevival.sunnahassistant.data.local.SunnahAssistantDatabase
import com.thesunnahrevival.sunnahassistant.data.local.SurahDao
import com.thesunnahrevival.sunnahassistant.data.model.dto.PageBookmarkWithSurah
import com.thesunnahrevival.sunnahassistant.data.model.embedded.AyahWithSurahEmbedded
import com.thesunnahrevival.sunnahassistant.data.model.entity.PageBookmark
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface BookmarksRepository {

    fun getBookmarkedAyahs(): PagingSource<Int, AyahWithSurahEmbedded>

    fun searchBookmarkedAyahs(query: String): PagingSource<Int, AyahWithSurahEmbedded>

    fun getBookmarkedPagesWithSurah(): Flow<PagingData<PageBookmarkWithSurah>>

    fun searchBookmarkedPagesWithSurah(query: String): Flow<PagingData<PageBookmarkWithSurah>>

    suspend fun isPageBookmarked(pageNumber: Int): Boolean

    /** Returns whether the page is bookmarked now. */
    suspend fun togglePageBookmark(pageNumber: Int): Boolean

    suspend fun getPageNumberByAyahId(ayahId: Int): Int?

    companion object {
        @Volatile
        private var instance: BookmarksRepository? = null

        fun getInstance(context: Context): BookmarksRepository =
            instance ?: synchronized(this) {
                instance ?: DefaultBookmarksRepository(context.applicationContext).also { instance = it }
            }
    }
}

private class DefaultBookmarksRepository(
    private val applicationContext: Context
) : BookmarksRepository {

    private val ayahDao: AyahDao
        get() = SunnahAssistantDatabase.getInstance(applicationContext).ayahDao()

    private val pageBookmarkDao: PageBookmarkDao
        get() = SunnahAssistantDatabase.getInstance(applicationContext).pageBookmarkDao()

    private val surahDao: SurahDao
        get() = SunnahAssistantDatabase.getInstance(applicationContext).surahDao()

    override fun getBookmarkedAyahs() = ayahDao.getBookmarkedAyahs()

    override fun searchBookmarkedAyahs(query: String) = ayahDao.searchBookmarkedAyahs(query)


    override fun getBookmarkedPagesWithSurah(): Flow<PagingData<PageBookmarkWithSurah>> {
        return Pager(
            PagingConfig(
                pageSize = 20,
                prefetchDistance = 40,
                enablePlaceholders = true,
                initialLoadSize = 20
            ),
            pagingSourceFactory = {
                pageBookmarkDao.getAllPageBookmarks()
            }
        ).flow.map { pagingData ->
            pagingData.map { pageBookmark ->
                val surah = surahDao.getSurahByPage(pageBookmark.pageNumber) 
                    ?: throw IllegalStateException("No Surah found for page ${pageBookmark.pageNumber}")
                PageBookmarkWithSurah(pageBookmark, surah)
            }
        }
    }

    override fun searchBookmarkedPagesWithSurah(query: String): Flow<PagingData<PageBookmarkWithSurah>> {
        return Pager(
            PagingConfig(
                pageSize = 20,
                prefetchDistance = 40,
                enablePlaceholders = true,
                initialLoadSize = 20
            ),
            pagingSourceFactory = {
                pageBookmarkDao.searchPageBookmarks(query)
            }
        ).flow.map { pagingData ->
            pagingData.map { pageBookmark ->
                val surah = surahDao.getSurahByPage(pageBookmark.pageNumber) 
                    ?: throw IllegalStateException("No Surah found for page ${pageBookmark.pageNumber}")
                PageBookmarkWithSurah(pageBookmark, surah)
            }
        }
    }

    override suspend fun isPageBookmarked(pageNumber: Int) = pageBookmarkDao.isPageBookmarked(pageNumber)

    override suspend fun togglePageBookmark(pageNumber: Int): Boolean {
        val existingBookmark = pageBookmarkDao.getPageBookmarkByPageNumber(pageNumber)
        if (existingBookmark != null) {
            pageBookmarkDao.deletePageBookmark(existingBookmark)
        } else {
            pageBookmarkDao.insertPageBookmark(PageBookmark(pageNumber = pageNumber))
        }
        return existingBookmark == null
    }

    override suspend fun getPageNumberByAyahId(ayahId: Int): Int? = ayahDao.getPageNumberByAyahId(ayahId)
}
