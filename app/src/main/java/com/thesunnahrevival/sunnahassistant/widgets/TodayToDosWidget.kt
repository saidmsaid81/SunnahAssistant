package com.thesunnahrevival.sunnahassistant.widgets

import com.thesunnahrevival.sunnahassistant.R

class TodayToDosWidget : ToDoListWidget(
    rowsService = TodaysToDosRemoteViewsService::class.java,
    themesName = "today_widget_themes",
    title = R.string.today_s_to_dos
)
