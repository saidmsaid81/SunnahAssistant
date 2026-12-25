package com.thesunnahrevival.sunnahassistant.views.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.View.VISIBLE
import android.view.ViewGroup
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.Card
import androidx.compose.material.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.utilities.generateDateText
import com.thesunnahrevival.sunnahassistant.views.customviews.SunnahCalendar
import com.thesunnahrevival.sunnahassistant.views.customviews.clampCalendarDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale

class CalendarFragment : TodayFragment() {

    private var eventDatesState by mutableStateOf<Set<LocalDate>>(emptySet())
    private var visibleMonthState by mutableStateOf(YearMonth.now())
    private var calendarUpdateNonce by mutableIntStateOf(0)
    private var loadEventsJob: Job? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = super.onCreateView(inflater, container, savedInstanceState)
        mBinding.calendarComposeView.visibility = VISIBLE
        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val initialSelectedDate = clampCalendarDate(mainActivityViewModel.selectedToDoDate)
        visibleMonthState = YearMonth.of(initialSelectedDate.year, initialSelectedDate.monthValue)
        updateSelectedDateHeader(initialSelectedDate)

        mainActivityViewModel.triggerCalendarUpdate.observe(viewLifecycleOwner) {
            calendarUpdateNonce++
        }

        mBinding.calendarComposeView.apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SunnahAssistantTheme {
                    val settings by mainActivityViewModel.getSettings().observeAsState(
                        initial = mainActivityViewModel.settingsValue
                    )
                    val showHijriDate = settings?.includeHijriDateInCalendar ?: true
                    val today = remember { LocalDate.now() }
                    var selectedDate by remember { mutableStateOf(initialSelectedDate) }

                    LaunchedEffect(visibleMonthState, calendarUpdateNonce) {
                        loadEventsForSurroundingMonths(visibleMonthState)
                    }

                    Card(
                        shape = RectangleShape,
                        backgroundColor = MaterialTheme.extendedColors.calendarBackground,
                        elevation = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        SunnahCalendar(
                            selectedDate = selectedDate,
                            today = today,
                            showHijriDate = showHijriDate,
                            eventDates = eventDatesState,
                            onDateSelected = { date ->
                                selectedDate = date
                                onCalendarDateSelected(date)
                            },
                            onVisibleMonthChanged = { year, monthNumber ->
                                visibleMonthState = YearMonth.of(year, monthNumber)
                            }
                        )
                    }
                }
            }
        }
    }

    private fun loadEventsForSurroundingMonths(centerMonth: YearMonth) {
        loadEventsJob?.cancel()
        loadEventsJob = viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            val monthsToLoad = listOfNotNull(
                centerMonth.minusMonths(1).takeIf { !it.isBefore(YearMonth.of(1970, 1)) },
                centerMonth,
                centerMonth.plusMonths(1).takeIf { !it.isAfter(YearMonth.of(2069, 12)) }
            )
            val calendar = Calendar.getInstance(Locale.US)
            val foundDates = buildSet {
                for (month in monthsToLoad) {
                    val daysInMonth = month.lengthOfMonth()
                    for (day in 1..daysInMonth) {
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
            withContext(Dispatchers.Main) {
                eventDatesState = foundDates
            }
        }
    }

    private fun onCalendarDateSelected(date: LocalDate) {
        mainActivityViewModel.setToDoParameters(date = date.toEpochDay() * 86400000)
        updateSelectedDateHeader(date)
    }

    private fun updateSelectedDateHeader(date: LocalDate) {
        val gregorianCalendar = GregorianCalendar(
            date.year,
            date.month.ordinal,
            date.dayOfMonth
        )
        mBinding.selectedDate.visibility = VISIBLE
        mBinding.selectedDate.text = generateDateText(
            gregorianCalendar,
            mainActivityViewModel.settingsValue?.isDisplayHijriDate ?: true
        )
    }
}