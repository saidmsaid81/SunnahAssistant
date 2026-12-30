package com.thesunnahrevival.sunnahassistant.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import androidx.annotation.StringRes
import androidx.core.net.toUri
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.utilities.TEXT_COLOR
import com.thesunnahrevival.sunnahassistant.utilities.getMainActivityPendingIntent

/** A widget with a title above a list, in the theme chosen when it was added. */
abstract class ToDoListWidget(
    private val rowsService: Class<out RemoteViewsService>,
    /** Where the themes are stored, so it must never change. */
    private val themesName: String,
    @StringRes private val title: Int
) : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { update(context, appWidgetManager, it) }
        appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.widgetListView)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) =
        themes(context).delete(appWidgetIds)

    /** Android updates the widgets with their new ids after this. */
    override fun onRestored(context: Context, oldWidgetIds: IntArray, newWidgetIds: IntArray) =
        themes(context).move(oldWidgetIds, newWidgetIds)

    fun add(context: Context, appWidgetId: Int, theme: WidgetTheme) {
        themes(context).save(appWidgetId, theme)
        update(context, AppWidgetManager.getInstance(context), appWidgetId)
    }

    private fun update(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        val theme = themes(context).get(appWidgetId)
        val views = RemoteViews(context.packageName, R.layout.widget_today_to_dos)
        // Android keeps using the same rows for intents that differ only in their extras.
        val rowsIntent = Intent(context, rowsService)
            .setData("widget://$appWidgetId/${theme.key}".toUri())
            .putExtra(TEXT_COLOR, theme.textColor)
        views.setRemoteAdapter(R.id.widgetListView, rowsIntent)
        views.setInt(R.id.widget, "setBackgroundColor", theme.backgroundColor)
        views.setTextColor(R.id.widgetTitleLabel, theme.textColor)
        // The home screen would show the text of a layout in the phone's language.
        views.setTextViewText(R.id.widgetTitleLabel, context.applicationContext.getString(title))

        val openApp = getMainActivityPendingIntent(context)
        views.setOnClickPendingIntent(R.id.widgetTitleLabel, openApp)
        views.setPendingIntentTemplate(R.id.widgetListView, openApp)
        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    private fun themes(context: Context) = WidgetThemeStore(context, themesName)
}
