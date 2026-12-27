package com.thesunnahrevival.sunnahassistant.data.repositories

import android.content.Context
import com.thesunnahrevival.sunnahassistant.data.local.LineDao
import com.thesunnahrevival.sunnahassistant.data.local.SunnahAssistantDatabase
import com.thesunnahrevival.sunnahassistant.data.model.entity.Line
import com.thesunnahrevival.sunnahassistant.utilities.QuranPageProfile
import com.thesunnahrevival.sunnahassistant.utilities.getQuranPageFile
import okhttp3.ResponseBody

interface QuranPageRepository {

    suspend fun getLinesByPageNumber(pageNumber: Int): List<Line>

    suspend fun getLinesByAyahId(ayahId: Int): List<Line>

    /**
     * Downloads the image of one page and saves it. Returns the profile that it was saved for,
     * which is not always [preferredProfile], or null if there is no image.
     */
    suspend fun downloadQuranPage(
        pageNumber: Int,
        preferredProfile: QuranPageProfile
    ): QuranPageProfile?

    suspend fun isHideDownloadFilePrompt(): Boolean

    companion object {
        @Volatile
        private var instance: QuranPageRepository? = null

        fun getInstance(context: Context): QuranPageRepository =
            instance ?: synchronized(this) {
                instance ?: DefaultQuranPageRepository(context.applicationContext).also { instance = it }
            }
    }
}

private class DefaultQuranPageRepository(
    private val applicationContext: Context
) : QuranPageRepository {

    private val downloadFileRepository = DownloadFileRepository.getInstance(applicationContext)
    private val resourcesRepository = ResourcesRepository.getInstance(applicationContext)

    private val lineDao: LineDao
        get() = SunnahAssistantDatabase.getInstance(applicationContext).lineDao()

    override suspend fun getLinesByPageNumber(pageNumber: Int) = lineDao.getLineByPageNumber(pageNumber)

    override suspend fun getLinesByAyahId(ayahId: Int) = lineDao.getLineByAyahId(ayahId)

    override suspend fun downloadQuranPage(
        pageNumber: Int,
        preferredProfile: QuranPageProfile
    ): QuranPageProfile? {
        val links = downloadFileRepository.getResourceLinks().body() ?: return null
        val useTall = preferredProfile == QuranPageProfile.TALL &&
            !links.quranTallPagesLink.isNullOrBlank()
        val profile = if (useTall) QuranPageProfile.TALL else QuranPageProfile.CLASSIC
        val baseUrl = if (useTall) links.quranTallPagesLink else links.quranPagesLink

        val response = downloadFileRepository.downloadFile("$baseUrl/$pageNumber.png")
        if (response?.isSuccessful != true) return null
        resourcesRepository.ensureQuranLinesForProfile(profile)
        val image = response.body() ?: return null
        savePageImage(pageNumber, profile, image)
        return profile
    }

    private fun savePageImage(pageNumber: Int, profile: QuranPageProfile, image: ResponseBody) {
        val file = getQuranPageFile(applicationContext, pageNumber, profile)
        file.parentFile?.mkdirs()
        image.byteStream().use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        }
    }

    override suspend fun isHideDownloadFilePrompt() = downloadFileRepository.isHideDownloadFilePrompt()
}
