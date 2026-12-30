package com.thesunnahrevival.sunnahassistant.workers

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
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
import com.thesunnahrevival.sunnahassistant.receivers.RecitationDownloadCancelReceiver
import com.thesunnahrevival.sunnahassistant.recitation.RecitationDownload
import com.thesunnahrevival.sunnahassistant.recitation.RecitationDownloadState
import com.thesunnahrevival.sunnahassistant.utilities.DOWNLOAD_COMPLETE_NOTIFICATION_CHANNEL_ID
import com.thesunnahrevival.sunnahassistant.utilities.NotificationTarget
import com.thesunnahrevival.sunnahassistant.utilities.RECITATION_DOWNLOAD_NOTIFICATION_ID
import com.thesunnahrevival.sunnahassistant.utilities.RECITATION_READY_NOTIFICATION_ID
import com.thesunnahrevival.sunnahassistant.utilities.createNotificationPendingIntent
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform

private const val WORK_NAME = "recitation_download"
private const val NOTIFICATION_UPDATE_INTERVAL_MS = 1_000L

/** Downloads what is needed to follow a recitation, also while the app is closed. */
class RecitationDownloadWorker(context: Context, parameters: WorkerParameters) :
    CoroutineWorker(context, parameters) {

    private val download: RecitationDownload = KoinPlatform.getKoin().get()

    override suspend fun doWork(): Result = coroutineScope {
        createDownloadsNotificationChannel(applicationContext)
        tryToShowNotification(RECITATION_DOWNLOAD_NOTIFICATION_ID, createNotification(null))
        val notificationUpdates = launch { showProgress() }
        val result = download.run()
        notificationUpdates.cancelAndJoin()
        when (result) {
            RecitationDownload.Result.DONE -> showResult(hasFailed = false)
            RecitationDownload.Result.FAILED -> showResult(hasFailed = true)
            RecitationDownload.Result.WAITING, RecitationDownload.Result.NOTHING_TO_DO -> Unit
        }
        if (result == RecitationDownload.Result.WAITING) Result.retry() else Result.success()
    }

    private suspend fun showProgress(): Nothing = download.state.collect { state ->
        if (state !is RecitationDownloadState.Running) return@collect
        tryToShowNotification(RECITATION_DOWNLOAD_NOTIFICATION_ID, createNotification(state))
        delay(NOTIFICATION_UPDATE_INTERVAL_MS)
    }

    private fun createNotification(state: RecitationDownloadState.Running?): Notification = createDownloadNotification(
        context = applicationContext,
        notificationId = RECITATION_DOWNLOAD_NOTIFICATION_ID,
        title = applicationContext.getString(R.string.recite_downloading),
        details = state?.let {
            applicationContext.getString(R.string.recite_downloaded_megabytes, it.megabytes, it.totalMegabytes)
        },
        percentage = state?.let { (it.progress * 100).toInt() },
        cancelReceiver = RecitationDownloadCancelReceiver::class.java
    )

    /** The user may be doing something else in the meantime. */
    private fun showResult(hasFailed: Boolean) {
        createDownloadCompleteNotificationChannel(applicationContext)
        val title = if (hasFailed) R.string.recite_download_failed else R.string.recite_ready
        val details = if (hasFailed) R.string.recite_download_failed_notification else R.string.recite_ready_details
        val notification =
            NotificationCompat.Builder(applicationContext, DOWNLOAD_COMPLETE_NOTIFICATION_CHANNEL_ID)
                .setContentTitle(applicationContext.getString(title))
                .setContentText(applicationContext.getString(details))
                .setSmallIcon(R.drawable.ic_alarm)
                .setContentIntent(
                    createNotificationPendingIntent(
                        applicationContext, NotificationTarget.QURAN_READER, RECITATION_READY_NOTIFICATION_ID
                    )
                )
                .setAutoCancel(true)
                .build()
        applicationContext.getSystemService(NotificationManager::class.java)
            .notify(RECITATION_READY_NOTIFICATION_ID, notification)
    }

    companion object {
        /** After work that is just about to end. */
        fun start(context: Context) {
            WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_NAME,
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                OneTimeWorkRequestBuilder<RecitationDownloadWorker>()
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .setBackoffCriteria(BackoffPolicy.LINEAR, WorkRequest.MIN_BACKOFF_MILLIS, TimeUnit.MILLISECONDS)
                    .build()
            )
        }

        fun stop(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
