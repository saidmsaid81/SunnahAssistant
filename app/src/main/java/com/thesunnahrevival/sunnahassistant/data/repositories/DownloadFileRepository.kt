package com.thesunnahrevival.sunnahassistant.data.repositories

import android.content.Context
import com.thesunnahrevival.sunnahassistant.data.local.AppSettingsDao
import com.thesunnahrevival.sunnahassistant.data.local.SunnahAssistantDatabase
import com.thesunnahrevival.sunnahassistant.data.model.dto.ResourceLinks
import com.thesunnahrevival.sunnahassistant.data.remote.ResourceApiInterface
import com.thesunnahrevival.sunnahassistant.utilities.retrofit
import okhttp3.ResponseBody
import retrofit2.Response


interface DownloadFileRepository {

    suspend fun updateHideDownloadFilePrompt(value: Boolean)

    suspend fun isHideDownloadFilePrompt(): Boolean

    suspend fun getResourceLinks(): Response<ResourceLinks?>

    /** Null when the server could not be reached. */
    suspend fun downloadFile(url: String, rangeStart: Long = 0): Response<ResponseBody>?

    companion object {
        @Volatile
        private var instance: DownloadFileRepository? = null

        fun getInstance(context: Context): DownloadFileRepository =
            instance ?: synchronized(this) {
                instance ?: DefaultDownloadFileRepository(context.applicationContext).also { instance = it }
            }
    }
}

private class DefaultDownloadFileRepository(
    private val applicationContext: Context
) : DownloadFileRepository {

    private val appSettingsDao: AppSettingsDao
        get() = SunnahAssistantDatabase.getInstance(applicationContext).appSettingsDao()

    private val resourceApiRestApi = retrofit.create(ResourceApiInterface::class.java)

    override suspend fun updateHideDownloadFilePrompt(value: Boolean) =
        appSettingsDao.updateHideDownloadFilePrompt(value)

    override suspend fun isHideDownloadFilePrompt() = appSettingsDao.isHideDownloadFilePrompt()

    override suspend fun getResourceLinks(): Response<ResourceLinks?> {
        val response = resourceApiRestApi.getResourceLinks()
        if (!response.isSuccessful) return response
        return Response.success(response.body()?.forCurrentBuild(), response.raw())
    }

    override suspend fun downloadFile(url: String, rangeStart: Long): Response<ResponseBody>? {
        return try {
            if (rangeStart > 0) {
                val rangeHeader = "bytes=$rangeStart-"
                resourceApiRestApi.downloadFileWithRange(rangeHeader, url)
            } else {
                resourceApiRestApi.downloadFile(url)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
