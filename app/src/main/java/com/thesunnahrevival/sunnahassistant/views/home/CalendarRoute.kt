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
import com.thesunnahrevival.sunnahassistant.utilities.generateDateText
import com.thesunnahrevival.sunnahassistant.viewmodels.AppBannerType
import com.thesunnahrevival.sunnahassistant.viewmodels.SettingsViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.SunnahAssistantViewModel
import com.thesunnahrevival.sunnahassistant.views.customviews.MAX_CALENDAR_YEAR
import com.thesunnahrevival.sunnahassistant.views.customviews.MIN_CALENDAR_YEAR
import com.thesunnahrevival.sunnahassistant.views.customviews.clampCalendarDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.util.Calendar
import java.util.GregorianCalendar

@Composable
fun CalendarRoute(
    mainViewModel: SunnahAssistantViewModel,
    settingsViewModel: SettingsViewModel,
    onNavigate: (AppDestination) -> Unit,
    onOpenWebView: (link: String) -> Unit
) {
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val selectedDate by rememberSelectedDate(mainViewModel)
    val currentTimeMillis = rememberCurrentTimeMillis()
    val today = remember(currentTimeMillis) { LocalDate.now() }
    var visibleMonth by remember { mutableStateOf(YearMonth.from(clampCalendarDate(selectedDate))) }
    val toDosVersion by mainViewModel.toDosVersion.collectAsState()
    val eventDates by produceState(emptySet<LocalDate>(), mainViewModel, visibleMonth, toDosVersion) {
        value = getDatesWithToDos(mainViewModel, visibleMonth)
    }

    val includeHijriDate = settings?.isDisplayHijriDate ?: true
    ToDoListHost(
        mainViewModel = mainViewModel,
        settings = settings,
        selectedDate = selectedDate,
        baseUiState = TodayUiState(
            showCalendar = true,
            isHijriDateShown = includeHijriDate,
            selectedDateText = remember(selectedDate, includeHijriDate) {
                generateDateText(selectedDate.toCalendar(), includeHijriDate)
            },
            banner = rememberAppBanner(
                mainViewModel, listOf(AppBannerType.FIX_NOTIFICATIONS), onOpenWebView
            ),
            currentTimeMillis = currentTimeMillis,
            calendarSelectedDate = clampCalendarDate(selectedDate, today),
            calendarToday = today,
            includeHijriDateInCalendar = settings?.includeHijriDateInCalendar ?: true,
            calendarEventDates = eventDates
        ),
        onNavigate = onNavigate,
        onCalendarDateSelected = { date ->
            mainViewModel.setToDoParameters(date = date.toCalendar().timeInMillis)
        },
        onCalendarVisibleMonthChanged = { year, month -> visibleMonth = YearMonth.of(year, month) }
    )
}

private fun LocalDate.toCalendar() = GregorianCalendar(year, month.ordinal, dayOfMonth)

/** Covers the months next to [month] too, so that their marks are ready when they scroll into view. */
private suspend fun getDatesWithToDos(
    mainViewModel: SunnahAssistantViewModel,
    month: YearMonth
): Set<LocalDate> = withContext(Dispatchers.IO) {
    val months = listOf(month.minusMonths(1), month, month.plusMonths(1))
        .filter { it.year in MIN_CALENDAR_YEAR..MAX_CALENDAR_YEAR }
    months.flatMap { visibleMonth -> (1..visibleMonth.lengthOfMonth()).map(visibleMonth::atDay) }
        .filterTo(mutableSetOf()) { date ->
            ensureActive()
            mainViewModel.thereToDosOnDay(
                date.toCalendar().get(Calendar.DAY_OF_WEEK).toString(),
                date.dayOfMonth,
                date.month.ordinal,
                date.year
            )
        }
}
