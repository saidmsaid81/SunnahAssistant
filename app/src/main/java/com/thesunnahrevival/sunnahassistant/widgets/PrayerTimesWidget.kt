package com.thesunnahrevival.sunnahassistant.widgets

class PrayerTimesWidget : ToDoListWidget(
    rowsService = PrayerToDosRemoteViewsService::class.java,
    themesName = "prayer_times_widget_themes",
    title = "Prayer Times"
)
