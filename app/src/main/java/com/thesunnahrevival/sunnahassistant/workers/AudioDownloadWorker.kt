package com.thesunnahrevival.sunnahassistant.workers

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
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
import com.thesunnahrevival.sunnahassistant.utilities.DOWNLOADS_NOTIFICATION_CHANNEL_ID
import com.thesunnahrevival.sunnahassistant.utilities.getLocale
import kotlinx.coroutines.CancellationException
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
        tryToShowNotification(createNotification(null, 0))
        val notificationUpdates = launch { showProgress() }
        val isDone = downloads.run()
        notificationUpdates.cancelAndJoin()
        if (isDone) Result.success() else Result.retry()
    }

    private suspend fun showProgress(): Nothing = downloads.state.collect { state ->
        val download = state.pending.find { it.status == AudioDownload.Status.RUNNING } ?: return@collect
        val surahName = repository.getIndex().getSurah(download.surahId)
            .getLocalizedName(applicationContext.getLocale())
        tryToShowNotification(createNotification(surahName, getPercentage(state, download)))
        delay(NOTIFICATION_UPDATE_INTERVAL_MS)
    }

    private fun getPercentage(state: AudioDownloadsState, download: AudioDownload): Int {
        val saved = state.getSaved(download.reciter)
        return 100 * download.ayahIds.count(saved::contains) / download.ayahIds.count()
    }

    /** Android does not always allow it when it restarts the work while the app is closed. */
    private suspend fun tryToShowNotification(notification: Notification) = try {
        setForeground(createForegroundInfo(notification))
    } catch (exception: IllegalStateException) {
        if (exception is CancellationException) throw exception
        Log.w(WORK_NAME, "Downloading without a notification", exception)
        Unit
    }

    override suspend fun getForegroundInfo(): ForegroundInfo {
        createDownloadsNotificationChannel(applicationContext)
        return createForegroundInfo(createNotification(null, 0))
    }

    private fun createForegroundInfo(notification: Notification) =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                AUDIO_DOWNLOAD_NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            ForegroundInfo(AUDIO_DOWNLOAD_NOTIFICATION_ID, notification)
        }

    private fun createNotification(surahName: String?, percentage: Int): Notification {
        val cancelIntent = PendingIntent.getBroadcast(
            applicationContext,
            AUDIO_DOWNLOAD_NOTIFICATION_ID,
            Intent(applicationContext, AudioDownloadCancelReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(applicationContext, DOWNLOADS_NOTIFICATION_CHANNEL_ID)
            .setContentTitle(applicationContext.getString(R.string.downloading_quran_audio))
            .setContentText(surahName)
            .setSmallIcon(R.drawable.ic_downloading)
            .setProgress(100, percentage, surahName == null)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(
                android.R.drawable.ic_delete, applicationContext.getString(R.string.cancel), cancelIntent
            )
            .build()
    }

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
