package com.thesunnahrevival.sunnahassistant.views.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thesunnahrevival.sunnahassistant.data.model.dto.AppDestination
import com.thesunnahrevival.sunnahassistant.data.model.dto.HabitReading
import com.thesunnahrevival.sunnahassistant.utilities.generateDateText
import com.thesunnahrevival.sunnahassistant.utilities.today
import com.thesunnahrevival.sunnahassistant.viewmodels.AppBannerType
import com.thesunnahrevival.sunnahassistant.viewmodels.AppViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.SettingsViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.ToDoListViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.ToDoSession
import com.thesunnahrevival.sunnahassistant.views.customviews.MAX_CALENDAR_YEAR
import com.thesunnahrevival.sunnahassistant.views.customviews.MIN_CALENDAR_YEAR
import com.thesunnahrevival.sunnahassistant.views.customviews.clampCalendarDate
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.minusMonth
import kotlinx.datetime.plusMonth
import kotlinx.datetime.yearMonth

@Composable
fun CalendarRoute(
    appViewModel: AppViewModel,
    toDoListViewModel: ToDoListViewModel,
    toDoSession: ToDoSession,
    settingsViewModel: SettingsViewModel,
    onNavigate: (AppDestination) -> Unit,
    onRead: (HabitReading) -> Unit,
    onOpenWebView: (link: String) -> Unit
) {
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val filter by toDoListViewModel.filter.collectAsState()
    val selectedDate = filter.date
    val currentTimeMillis = rememberCurrentTimeMillis()
    val today = remember(currentTimeMillis) { today() }
    var visibleMonth by remember { mutableStateOf(clampCalendarDate(selectedDate).yearMonth) }
    val toDosVersion by toDoListViewModel.toDosVersion.collectAsState()
    val eventDates by produceState(emptySet<LocalDate>(), toDoListViewModel, visibleMonth, toDosVersion) {
        value = toDoListViewModel.getDatesWithToDos(getDatesAround(visibleMonth))
    }

    val includeHijriDate = settings?.isDisplayHijriDate ?: true
    ToDoListHost(
        viewModel = toDoListViewModel,
        toDoSession = toDoSession,
        settings = settings,
        baseUiState = TodayUiState(
            showCalendar = true,
            isHijriDateShown = includeHijriDate,
            selectedDateText = remember(selectedDate, includeHijriDate) {
                generateDateText(selectedDate, includeHijriDate)
            },
            banner = rememberAppBanner(
                appViewModel, listOf(AppBannerType.FIX_NOTIFICATIONS), onOpenWebView
            ),
            calendarSelectedDate = clampCalendarDate(selectedDate, today),
            calendarToday = today,
            includeHijriDateInCalendar = settings?.includeHijriDateInCalendar ?: true,
            calendarEventDates = eventDates
        ),
        onNavigate = onNavigate,
        onRead = onRead,
        onCalendarDateSelected = toDoListViewModel::showDate,
        onCalendarVisibleMonthChanged = { year, month -> visibleMonth = YearMonth(year, month) }
    )
}

/** Covers the months next to [month] too, so that their marks are ready when they scroll into view. */
private fun getDatesAround(month: YearMonth): List<LocalDate> =
    listOf(month.minusMonth(), month, month.plusMonth())
        .filter { it.year in MIN_CALENDAR_YEAR..MAX_CALENDAR_YEAR }
        .flatMap { it.days }
