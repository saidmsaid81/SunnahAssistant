package com.thesunnahrevival.sunnahassistant.widgets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent

private val widgets =
    listOf(HijriDateWidget::class.java, PrayerTimesWidget::class.java, TodayToDosWidget::class.java)

/** Whether the user has added a widget of the app to the home screen. */
fun hasWidgets(context: Context): Boolean {
    // Null on a device without widgets.
    val manager: AppWidgetManager = AppWidgetManager.getInstance(context) ?: return false
    return widgets.any { manager.getAppWidgetIds(ComponentName(context, it)).isNotEmpty() }
}

/** Draws them again, with their titles too, because the language can have changed. */
fun updateWidgets(context: Context) {
    val manager: AppWidgetManager = AppWidgetManager.getInstance(context) ?: return
    for (widget in widgets) {
        val ids = manager.getAppWidgetIds(ComponentName(context, widget))
        if (ids.isEmpty()) continue
        context.sendBroadcast(
            Intent(context, widget)
                .setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        )
    }
}
