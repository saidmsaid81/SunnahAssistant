package com.thesunnahrevival.sunnahassistant.workers

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkRequest
import androidx.work.WorkerParameters
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.audio.AudioDownload
import com.thesunnahrevival.sunnahassistant.audio.AudioDownloadsState
import com.thesunnahrevival.sunnahassistant.audio.QuranAudioDownloads
import com.thesunnahrevival.sunnahassistant.audio.QuranAudioRepository
import com.thesunnahrevival.sunnahassistant.receivers.AudioDownloadCancelReceiver
import com.thesunnahrevival.sunnahassistant.utilities.AUDIO_DOWNLOAD_NOTIFICATION_ID
import com.thesunnahrevival.sunnahassistant.utilities.getLocale
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform
import java.util.concurrent.TimeUnit

private const val WORK_NAME = "quran_audio_download"
private const val NOTIFICATION_UPDATE_INTERVAL_MS = 1_000L

/** Downloads the recordings that are waiting, also while the app is closed. */
class AudioDownloadWorker(context: Context, parameters: WorkerParameters) :
    CoroutineWorker(context, parameters) {

    private val downloads: QuranAudioDownloads = KoinPlatform.getKoin().get()
    private val repository: QuranAudioRepository = KoinPlatform.getKoin().get()

    override suspend fun doWork(): Result = coroutineScope {
        createDownloadsNotificationChannel(applicationContext)
        showNotification(null, null)
        val notificationUpdates = launch { showProgress() }
        val isDone = downloads.run()
        notificationUpdates.cancelAndJoin()
        if (isDone) Result.success() else Result.retry()
    }

    private suspend fun showProgress(): Nothing = downloads.state.collect { state ->
        val download = state.pending.find { it.status == AudioDownload.Status.RUNNING } ?: return@collect
        val surahName = repository.getIndex().getSurah(download.surahId)
            .getLocalizedName(applicationContext.getLocale())
        showNotification(surahName, getPercentage(state, download))
        delay(NOTIFICATION_UPDATE_INTERVAL_MS)
    }

    private fun getPercentage(state: AudioDownloadsState, download: AudioDownload): Int {
        val saved = state.getSaved(download.source)
        return 100 * download.ayahIds.count(saved::contains) / download.ayahIds.count()
    }

    private suspend fun showNotification(surahName: String?, percentage: Int?) = tryToShowNotification(
        AUDIO_DOWNLOAD_NOTIFICATION_ID,
        createDownloadNotification(
            context = applicationContext,
            notificationId = AUDIO_DOWNLOAD_NOTIFICATION_ID,
            title = applicationContext.getString(R.string.downloading_quran_audio),
            details = surahName,
            percentage = percentage,
            cancelReceiver = AudioDownloadCancelReceiver::class.java
        )
    )

    companion object {
        /** After a download that is already running, in case that one does not see the new ones. */
        fun start(context: Context) {
            WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_NAME,
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                OneTimeWorkRequestBuilder<AudioDownloadWorker>()
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .setBackoffCriteria(BackoffPolicy.LINEAR, WorkRequest.MIN_BACKOFF_MILLIS, TimeUnit.MILLISECONDS)
                    .build()
            )
        }
    }
}
