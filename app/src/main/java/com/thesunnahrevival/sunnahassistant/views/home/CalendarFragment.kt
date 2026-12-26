package com.thesunnahrevival.sunnahassistant.views.home

import android.os.Bundle
import android.view.View
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.thesunnahrevival.sunnahassistant.views.customviews.MAX_CALENDAR_YEAR
import com.thesunnahrevival.sunnahassistant.views.customviews.MIN_CALENDAR_YEAR
import com.thesunnahrevival.sunnahassistant.views.customviews.clampCalendarDate
import com.thesunnahrevival.sunnahassistant.views.shell.AppTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale

class CalendarFragment : TodayFragment() {

    override val tab = AppTab.CALENDAR
    override val showCalendar: Boolean = true

    private var eventDatesState by mutableStateOf<Set<LocalDate>>(emptySet())
    override val calendarEventDates: Set<LocalDate>
        get() = eventDatesState

    private var visibleMonth: YearMonth = YearMonth.now()
    private var loadEventsJob: Job? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val initialSelectedDate = clampCalendarDate(mainActivityViewModel.selectedToDoDate)
        visibleMonth = YearMonth.of(initialSelectedDate.year, initialSelectedDate.monthValue)
        refreshEventDates(visibleMonth)

        mainActivityViewModel.triggerCalendarUpdate.observe(viewLifecycleOwner) {
            refreshEventDates(visibleMonth)
        }
    }

    override fun onDestroyView() {
        loadEventsJob?.cancel()
        loadEventsJob = null
        super.onDestroyView()
    }

    override fun onCalendarDateSelected(date: LocalDate) {
        val localMidnightMillis = GregorianCalendar(
            date.year,
            date.monthValue - 1,
            date.dayOfMonth
        ).timeInMillis
        mainActivityViewModel.setToDoParameters(date = localMidnightMillis)
    }

    override fun onCalendarVisibleMonthChanged(year: Int, monthNumber: Int) {
        val newMonth = YearMonth.of(year, monthNumber)
        if (newMonth != visibleMonth) {
            visibleMonth = newMonth
            refreshEventDates(newMonth)
        }
    }

    private fun refreshEventDates(centerMonth: YearMonth) {
        loadEventsJob?.cancel()
        loadEventsJob = viewLifecycleOwner.lifecycleScope.launch {
            eventDatesState = loadEventsForSurroundingMonths(centerMonth)
        }
    }

    private suspend fun loadEventsForSurroundingMonths(centerMonth: YearMonth): Set<LocalDate> =
        withContext(Dispatchers.IO) {
            val minMonth = YearMonth.of(MIN_CALENDAR_YEAR, 1)
            val maxMonth = YearMonth.of(MAX_CALENDAR_YEAR, 12)
            val monthsToLoad = listOfNotNull(
                centerMonth.minusMonths(1).takeIf { !it.isBefore(minMonth) },
                centerMonth,
                centerMonth.plusMonths(1).takeIf { !it.isAfter(maxMonth) }
            )
            val calendar = Calendar.getInstance(Locale.US)
            buildSet {
                for (month in monthsToLoad) {
                    val daysInMonth = month.lengthOfMonth()
                    for (day in 1..daysInMonth) {
                        ensureActive()
                        calendar.set(month.year, month.monthValue - 1, day)
                        val hasEvents = mainActivityViewModel.thereToDosOnDay(
                            calendar.get(Calendar.DAY_OF_WEEK).toString(),
                            day,
                            month.monthValue - 1,
                            month.year
                        )
                        if (hasEvents) {
                            add(LocalDate.of(month.year, month.monthValue, day))
                        }
                    }
                }
            }
        }
}