package com.thesunnahrevival.sunnahassistant.workers

import android.app.NotificationManager
import android.content.Context
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.thesunnahrevival.sunnahassistant.utilities.DOWNLOAD_COMPLETE_NOTIFICATION_ID
import com.thesunnahrevival.sunnahassistant.utilities.DOWNLOAD_WORK_TAG
import com.thesunnahrevival.sunnahassistant.utilities.DownloadManager
import com.thesunnahrevival.sunnahassistant.utilities.DownloadManager.DownloadProgress
import kotlinx.coroutines.flow.Flow

/** Downloads all pages of the Quran, also while the app is closed. */
interface QuranDownloader {
    val progress: Flow<DownloadProgress>
    val latestProgress: DownloadProgress

    /** Does nothing while a download is running. */
    fun start()

    fun cancel()

    /** Forgets how the last download ended. */
    fun resetToNotInitiated()
}

class WorkManagerQuranDownloader(
    private val applicationContext: Context,
    private val downloadManager: DownloadManager
) : QuranDownloader {

    private val workManager: WorkManager
        get() = WorkManager.getInstance(applicationContext)

    override val progress = downloadManager.downloadProgress

    override val latestProgress: DownloadProgress
        get() = downloadManager.latestProgress

    override fun start() {
        if (isDownloading()) return

        // How the last download ended no longer matters.
        applicationContext.getSystemService(NotificationManager::class.java)
            .cancel(DOWNLOAD_COMPLETE_NOTIFICATION_ID)
        workManager.enqueue(
            OneTimeWorkRequestBuilder<DownloadWorker>().addTag(DOWNLOAD_WORK_TAG).build()
        )
    }

    private fun isDownloading(): Boolean = try {
        workManager.getWorkInfosByTag(DOWNLOAD_WORK_TAG).get().any { workInfo ->
            workInfo.state == WorkInfo.State.RUNNING || workInfo.state == WorkInfo.State.ENQUEUED
        }
    } catch (exception: Exception) {
        exception.printStackTrace()
        false
    }

    override fun cancel() {
        workManager.cancelAllWorkByTag(DOWNLOAD_WORK_TAG)
        downloadManager.cancelDownload()
    }

    override fun resetToNotInitiated() = downloadManager.resetToNotInitiated()
}
