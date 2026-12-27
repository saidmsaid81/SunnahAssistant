package com.thesunnahrevival.sunnahassistant.widgets

class TodayToDosWidget : ToDoListWidget(
    rowsService = TodaysToDosRemoteViewsService::class.java,
    themesName = "today_widget_themes"
)
