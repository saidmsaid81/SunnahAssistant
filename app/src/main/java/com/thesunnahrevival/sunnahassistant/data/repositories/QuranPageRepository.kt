package com.thesunnahrevival.sunnahassistant.data.repositories

import android.content.Context
import com.thesunnahrevival.sunnahassistant.data.local.LineDao
import com.thesunnahrevival.sunnahassistant.data.local.SunnahAssistantDatabase
import com.thesunnahrevival.sunnahassistant.utilities.QuranPageProfile
import okhttp3.ResponseBody
import retrofit2.Response

data class DownloadedQuranPage(
    val profile: QuranPageProfile,
    val response: Response<ResponseBody>?
)

class QuranPageRepository private constructor(
    private val applicationContext: Context
) {
    companion object {
        @Volatile
        private var instance: QuranPageRepository? = null

        fun getInstance(context: Context): QuranPageRepository {
            return instance ?: synchronized(this) {
                instance ?: QuranPageRepository(context.applicationContext).also { instance = it }
            }
        }
    }

    private val downloadFileRepository = DownloadFileRepository.getInstance(applicationContext)

    private val lineDao: LineDao
        get() = SunnahAssistantDatabase.getInstance(applicationContext).lineDao()

    suspend fun getLinesByPageNumber(pageNumber: Int) = lineDao.getLineByPageNumber(pageNumber)

    suspend fun getLinesByAyahId(ayahId: Int) = lineDao.getLineByAyahId(ayahId)

    suspend fun downloadQuranPage(
        pageNumber: Int,
        preferredProfile: QuranPageProfile
    ): DownloadedQuranPage {
        val links = downloadFileRepository.getResourceLinks().body()
            ?: return DownloadedQuranPage(preferredProfile, null)
        val useTall = preferredProfile == QuranPageProfile.TALL &&
            !links.quranTallPagesLink.isNullOrBlank()
        val effectiveProfile = if (useTall) QuranPageProfile.TALL else QuranPageProfile.CLASSIC
        val baseUrl = if (useTall) links.quranTallPagesLink else links.quranPagesLink
        val response = downloadFileRepository.downloadFile("$baseUrl/$pageNumber.png")
        return DownloadedQuranPage(effectiveProfile, response)
    }

    suspend fun isHideDownloadFilePrompt() = downloadFileRepository.isHideDownloadFilePrompt()
}