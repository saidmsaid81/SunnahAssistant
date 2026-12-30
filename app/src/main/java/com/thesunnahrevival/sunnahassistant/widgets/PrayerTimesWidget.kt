package com.thesunnahrevival.sunnahassistant.widgets

import com.thesunnahrevival.sunnahassistant.R

class PrayerTimesWidget : ToDoListWidget(
    rowsService = PrayerToDosRemoteViewsService::class.java,
    themesName = "prayer_times_widget_themes",
    title = R.string.prayer_times
)
