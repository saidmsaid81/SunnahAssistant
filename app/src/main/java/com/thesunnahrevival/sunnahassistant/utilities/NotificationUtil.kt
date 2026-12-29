package com.thesunnahrevival.sunnahassistant.utilities

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.views.MainActivity

fun createNotification(
    context: Context,
    channel: NotificationChannel?,
    title: String?,
    text: String?,
    priority: Int = NotificationCompat.PRIORITY_DEFAULT,
    pendingIntent: PendingIntent? = null,
    onlyAlertOnce: Boolean = false,
    category: String = Notification.CATEGORY_REMINDER,
    actions: List<NotificationCompat.Action> = listOf()
): Notification {
    val builder: NotificationCompat.Builder = NotificationCompat.Builder(
        context,
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) channel?.id ?: "" else ""
    )
        .setSmallIcon(R.drawable.ic_alarm)
        .setContentTitle(title)
        .setContentText(text)
        .setContentIntent(pendingIntent ?: getMainActivityPendingIntent(context))
        .setPriority(priority)
        .setTicker(title)
        .setOnlyAlertOnce(onlyAlertOnce)
        .setStyle(
            NotificationCompat.BigTextStyle()
                .bigText(text)
                .setBigContentTitle(title)
        )
        .setAutoCancel(true)
        .setCategory(category)

    for (action in actions) {
        builder.addAction(action)
    }

    return builder.build()
}

fun areNotificationsAllowed(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

fun cancelNotificationIfCompletedToday(context: Context, toDo: ToDo) {
    if (toDo.isComplete(today())) {
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(toDo.id)
    }
}

/**
 * Opens the app like its icon does: on the screen that was open, or on Today. The widgets can share
 * it, because the icon's action keeps it apart from the intents with extras.
 */
fun getMainActivityPendingIntent(context: Context): PendingIntent =
    PendingIntent.getActivity(context, 0, createMainActivityIntent(context), PendingIntent.FLAG_IMMUTABLE)

/** The same for the reminder of a to-do, which [getOpenedReminder] then recognizes. */
fun getReminderPendingIntent(context: Context, toDoId: Int): PendingIntent = PendingIntent.getActivity(
    context,
    toDoId,
    createMainActivityIntent(context).putExtra(NOTIFICATION_ID, toDoId),
    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
)

private fun createMainActivityIntent(context: Context): Intent =
    Intent.makeMainActivity(ComponentName(context, MainActivity::class.java))
        // Reuses the open app; MainActivity closes itself if Android still adds a second one.
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)

/** The to-do whose reminder opened the app with [intent], also if it opened a reader. */
fun getOpenedReminder(intent: Intent): Int? = intent.getIntExtra(NOTIFICATION_ID, 0).takeIf { it != 0 }

fun getPrayerNotificationChannel(
    context: Context,
    settings: AppSettings? = null
): NotificationChannel? {
    var notificationChannel: NotificationChannel? = null
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val manager = getNotificationManager(context)
        notificationChannel = manager.notificationChannels
            .find { it.id.startsWith(PRAYER_NOTIFICATION_CHANNEL_PREFIX) }

        val expectedSound = settings?.let { resolvePrayerNotificationToneUri(context, it) }
        // Recreate if missing or pointing at a stale/shifted numeric raw URI
        if (notificationChannel == null || (settings != null && notificationChannel.sound != expectedSound)) {
            if (settings != null) {
                updatePrayerNotificationChannel(
                    context,
                    expectedSound,
                    settings.isVibrate,
                    settings.priority
                )
                return manager.notificationChannels
                    .find { it.id.startsWith(PRAYER_NOTIFICATION_CHANNEL_PREFIX) }
            }
            notificationChannel = NotificationChannel(
                PRAYER_NOTIFICATION_CHANNEL_PREFIX + System.currentTimeMillis(),
                context.getString(R.string.prayer_times),
                NotificationManager.IMPORTANCE_DEFAULT
            )
            manager.createNotificationChannel(notificationChannel)
            return notificationChannel
        }
    }

    return notificationChannel
}

fun resolvePrayerNotificationToneUri(context: Context, settings: AppSettings): Uri? {
    return when (val tone = settings.prayerNotificationTone) {
        null -> settings.notificationToneUri
        "" -> null
        AppSettings.PRAYER_TONE_MAKKAH_SHORT, "adhan_makkah_full" ->
            Uri.parse("android.resource://${context.packageName}/raw/adhan_makkah_short")
        AppSettings.PRAYER_TONE_MADINAH_SHORT, "adhan_madinah_full" ->
            Uri.parse("android.resource://${context.packageName}/raw/adhan_madinah_short")
        else -> Uri.parse(tone)
    }
}

fun getToDoNotificationChannel(context: Context): NotificationChannel? {
    var notificationChannel: NotificationChannel? = null
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val manager = getNotificationManager(context)
        notificationChannel = manager.notificationChannels
            .find { it.id.startsWith(TODO_NOTIFICATION_CHANNEL_PREFIX) }

        if (notificationChannel == null) {
            notificationChannel = NotificationChannel(
                TODO_NOTIFICATION_CHANNEL_PREFIX + System.currentTimeMillis(),
                context.getString(R.string.to_dos),
                NotificationManager.IMPORTANCE_DEFAULT
            )
            manager.createNotificationChannel(notificationChannel)
            return notificationChannel
        }
    }

    return notificationChannel
}

fun getNudgeNotificationChannel(context: Context): NotificationChannel? {
    var notificationChannel: NotificationChannel? = null
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val manager = getNotificationManager(context)
        notificationChannel = manager.notificationChannels
            .find { it.id == NUDGE_NOTIFICATION_CHANNEL_ID }

        if (notificationChannel == null) {
            notificationChannel = NotificationChannel(
                NUDGE_NOTIFICATION_CHANNEL_ID,
                context.getString(R.string.nudges),
                NotificationManager.IMPORTANCE_DEFAULT
            )
            notificationChannel.description =
                context.getString(R.string.sunnah_nudges_channel_description)
            manager.createNotificationChannel(notificationChannel)
            return notificationChannel
        }
    }

    return notificationChannel
}

fun getDeveloperMessagesNotificationChannel(context: Context): NotificationChannel? {
    var notificationChannel: NotificationChannel? = null
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val manager = getNotificationManager(context)
        notificationChannel = manager.notificationChannels
            .find { it.id.matches(DEVELOPER_MESSAGES_CHANNEL_ID.toRegex()) }

        if (notificationChannel == null) {
            notificationChannel = NotificationChannel(
                DEVELOPER_MESSAGES_CHANNEL_ID,
                context.getString(R.string.developers_messages),
                NotificationManager.IMPORTANCE_DEFAULT
            )
            notificationChannel.description =
                context.getString(R.string.developer_messages_description)
            manager.createNotificationChannel(notificationChannel)
            return notificationChannel
        }
    }

    return notificationChannel
}

fun getMaintenanceNotificationsChannel(context: Context): NotificationChannel? {
    var notificationChannel: NotificationChannel? = null
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val manager = getNotificationManager(context)
        notificationChannel = manager.notificationChannels
            .find { it.id.matches(LOW_PRIORITY_MAINTENANCE_NOTIFICATION_CHANNEL_ID.toRegex()) }

        if (notificationChannel == null) {
            notificationChannel = NotificationChannel(
                LOW_PRIORITY_MAINTENANCE_NOTIFICATION_CHANNEL_ID,
                context.getString(R.string.maintenance_notifications_channel_title),
                NotificationManager.IMPORTANCE_LOW
            )
            notificationChannel.description =
                context.getString(R.string.maintenance_notifications_channel_description)
            manager.createNotificationChannel(notificationChannel)
            return notificationChannel
        }
    }

    return notificationChannel
}

@RequiresApi(Build.VERSION_CODES.O)
private fun getNotificationManager(context: Context): NotificationManager {
    val manager = context.getSystemService(NotificationManager::class.java)
    deleteObsoleteNotificationChannels(manager)
    return manager
}

@RequiresApi(Build.VERSION_CODES.O)
private fun deleteObsoleteNotificationChannels(notificationManager: NotificationManager?) {
    notificationManager?.let {
        for (channel in it.notificationChannels) {
            if (
                !channel.id.startsWith(TODO_NOTIFICATION_CHANNEL_PREFIX) &&
                !channel.id.startsWith(PRAYER_NOTIFICATION_CHANNEL_PREFIX) &&
                channel.id != NUDGE_NOTIFICATION_CHANNEL_ID &&
                channel.id != DOWNLOADS_NOTIFICATION_CHANNEL_ID &&
                channel.id != DOWNLOAD_COMPLETE_NOTIFICATION_CHANNEL_ID &&
                channel.id != QURAN_AUDIO_NOTIFICATION_CHANNEL_ID &&
                !channel.id.matches(DEVELOPER_MESSAGES_CHANNEL_ID.toRegex()) &&
                !channel.id.matches(LOW_PRIORITY_MAINTENANCE_NOTIFICATION_CHANNEL_ID.toRegex())
            ) {
                try {
                    notificationManager.deleteNotificationChannel(channel.id)
                } catch (_: SecurityException) {
                    // Active foreground service owns this channel; skip deletion.
                }
            }
        }
    }
}

fun updateToDoNotificationChannel(
    context: Context,
    notificationToneUri: Uri?,
    isVibrate: Boolean,
    priority: Int
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val notificationManager = getNotificationManager(context)

        // Delete existing to do channels
        notificationManager.notificationChannels
            .filter { it.id.startsWith(TODO_NOTIFICATION_CHANNEL_PREFIX) }
            .forEach { notificationManager.deleteNotificationChannel(it.id) }

        val notificationChannel = NotificationChannel(
            TODO_NOTIFICATION_CHANNEL_PREFIX + System.currentTimeMillis(),
            context.getString(R.string.to_dos),
            priority
        )

        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()

        notificationChannel.setSound(notificationToneUri, attributes)
        notificationChannel.enableVibration(isVibrate)
        notificationManager.createNotificationChannel(notificationChannel)
    }
}

fun updatePrayerNotificationChannel(context: Context, settings: AppSettings) =
    updatePrayerNotificationChannel(
        context,
        resolvePrayerNotificationToneUri(context, settings),
        settings.isVibrate,
        settings.priority
    )

fun updatePrayerNotificationChannel(
    context: Context,
    notificationToneUri: Uri?,
    isVibrate: Boolean,
    priority: Int
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val notificationManager = getNotificationManager(context)

        notificationManager.notificationChannels
            .filter { it.id.startsWith(PRAYER_NOTIFICATION_CHANNEL_PREFIX) }
            .forEach { notificationManager.deleteNotificationChannel(it.id) }

        val notificationChannel = NotificationChannel(
            PRAYER_NOTIFICATION_CHANNEL_PREFIX + System.currentTimeMillis(),
            context.getString(R.string.prayer_times),
            priority
        )

        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()

        notificationChannel.setSound(notificationToneUri, attributes)
        notificationChannel.enableVibration(isVibrate)
        notificationManager.createNotificationChannel(notificationChannel)
    }
}

fun updateNudgeNotificationChannel(
    context: Context,
    notificationToneUri: Uri?,
    isVibrate: Boolean,
    priority: Int
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val notificationManager = getNotificationManager(context)
        notificationManager.deleteNotificationChannel(NUDGE_NOTIFICATION_CHANNEL_ID)

        val notificationChannel = NotificationChannel(
            NUDGE_NOTIFICATION_CHANNEL_ID,
            context.getString(R.string.nudges),
            priority
        )
        notificationChannel.description =
            context.getString(R.string.sunnah_nudges_channel_description)

        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()

        notificationChannel.setSound(notificationToneUri, attributes)
        notificationChannel.enableVibration(isVibrate)
        notificationManager.createNotificationChannel(notificationChannel)
    }
}
