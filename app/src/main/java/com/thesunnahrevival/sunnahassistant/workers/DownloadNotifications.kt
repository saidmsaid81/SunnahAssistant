package com.thesunnahrevival.sunnahassistant.workers

import android.app.Notification
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.utilities.DOWNLOADS_NOTIFICATION_CHANNEL_ID
import kotlinx.coroutines.CancellationException

private const val LOG_TAG = "DownloadNotifications"

/** Without a [percentage], it is not known yet how long it takes. */
internal fun createDownloadNotification(
    context: Context,
    notificationId: Int,
    title: String,
    details: String?,
    percentage: Int?,
    cancelReceiver: Class<out BroadcastReceiver>
): Notification {
    val cancelIntent = PendingIntent.getBroadcast(
        context,
        notificationId,
        Intent(context, cancelReceiver),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    return NotificationCompat.Builder(context, DOWNLOADS_NOTIFICATION_CHANNEL_ID)
        .setContentTitle(title)
        .setContentText(details)
        .setSmallIcon(R.drawable.ic_downloading)
        .setProgress(100, percentage ?: 0, percentage == null)
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .addAction(android.R.drawable.ic_delete, context.getString(R.string.cancel), cancelIntent)
        .build()
}

/**
 * Lets the download go on while the app is closed. Android does not always allow it when it restarts
 * the work by itself, and then the download runs without a notification.
 */
internal suspend fun CoroutineWorker.tryToShowNotification(notificationId: Int, notification: Notification) {
    val foregroundInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        ForegroundInfo(notificationId, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
    } else {
        ForegroundInfo(notificationId, notification)
    }
    try {
        setForeground(foregroundInfo)
    } catch (exception: IllegalStateException) {
        if (exception is CancellationException) throw exception
        Log.w(LOG_TAG, "Downloading without a notification", exception)
    }
}
