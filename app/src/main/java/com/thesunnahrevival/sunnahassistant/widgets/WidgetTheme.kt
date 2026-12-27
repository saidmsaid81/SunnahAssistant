package com.thesunnahrevival.sunnahassistant.widgets

import android.content.Context
import android.graphics.Color
import androidx.annotation.ColorInt
import androidx.core.content.edit

/**
 * In the order of `R.array.widget_theme_options`. [key] is stored for every widget on a home
 * screen, so it must never change.
 */
enum class WidgetTheme(
    val key: String,
    @ColorInt val backgroundColor: Int,
    @ColorInt val textColor: Int
) {
    LIGHT("light", Color.WHITE, Color.BLACK),
    DARK("dark", Color.BLACK, Color.WHITE),
    TRANSPARENT("transparent", Color.TRANSPARENT, Color.WHITE)
}

/**
 * Remembers the theme chosen for each widget of one kind. Every kind needs its own [name]: Android
 * restores them one by one, and the new id of one kind can be the old id of another.
 */
class WidgetThemeStore(context: Context, name: String) {
    private val preferences = context.getSharedPreferences(name, Context.MODE_PRIVATE)

    /** Light for a widget from before themes were saved. */
    fun get(appWidgetId: Int): WidgetTheme {
        val key = preferences.getString(appWidgetId.toString(), null)
        return WidgetTheme.entries.find { it.key == key } ?: WidgetTheme.LIGHT
    }

    fun save(appWidgetId: Int, theme: WidgetTheme) =
        preferences.edit { putString(appWidgetId.toString(), theme.key) }

    fun delete(appWidgetIds: IntArray) =
        preferences.edit { appWidgetIds.forEach { remove(it.toString()) } }

    /** A widget's new id can be the old id of another one, so everything is read first. */
    fun move(oldIds: IntArray, newIds: IntArray) {
        val themes = oldIds.map(::get)
        preferences.edit {
            oldIds.forEach { remove(it.toString()) }
            newIds.zip(themes).forEach { (id, theme) -> putString(id.toString(), theme.key) }
        }
    }
}
