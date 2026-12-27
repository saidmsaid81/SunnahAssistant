package com.thesunnahrevival.sunnahassistant.utilities

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.thesunnahrevival.sunnahassistant.views.MainActivity

/**
 * A screen that a notification opens. [action] must never change: a notification from before an
 * app update can still be tapped after it.
 */
enum class NotificationTarget(val action: String) {
    SNOOZE_OPTIONS("com.thesunnahrevival.sunnahassistant.OPEN_SNOOZE"),
    QURAN_READER("com.thesunnahrevival.sunnahassistant.OPEN_QURAN_READER"),
    ADHKAAR_READER("com.thesunnahrevival.sunnahassistant.OPEN_ADHKAAR_READER"),
    DAILY_HADITH("com.thesunnahrevival.sunnahassistant.OPEN_DAILY_HADITH"),
    SURAH_LIST("com.thesunnahrevival.sunnahassistant.OPEN_SURAH_LIST"),
    RESOURCES("com.thesunnahrevival.sunnahassistant.OPEN_RESOURCES");

    companion object {
        /** Null if [intent] does not come from one of these notifications. */
        fun of(intent: Intent): NotificationTarget? = entries.find { it.action == intent.action }
    }
}

/**
 * Two notifications for the same [target] need a different [notificationId], or tapping one would
 * open what the other is about.
 */
fun createNotificationPendingIntent(
    context: Context,
    target: NotificationTarget,
    notificationId: Int,
    extras: Bundle = Bundle.EMPTY
): PendingIntent {
    val intent = Intent(context, MainActivity::class.java)
        .setAction(target.action)
        .putExtras(extras)
        // Reuses the open app instead of starting it a second time on top of itself.
        .addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        )
    val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    return PendingIntent.getActivity(context, notificationId, intent, flags)
}
