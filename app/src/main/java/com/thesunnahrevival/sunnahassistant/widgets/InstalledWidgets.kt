package com.thesunnahrevival.sunnahassistant.widgets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context

private val widgets =
    listOf(HijriDateWidget::class.java, PrayerTimesWidget::class.java, TodayToDosWidget::class.java)

/** Whether the user has added a widget of the app to the home screen. */
fun hasWidgets(context: Context): Boolean {
    // Null on a device without widgets.
    val manager: AppWidgetManager = AppWidgetManager.getInstance(context) ?: return false
    return widgets.any { manager.getAppWidgetIds(ComponentName(context, it)).isNotEmpty() }
}
