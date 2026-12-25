package com.thesunnahrevival.sunnahassistant.views.customviews

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.msarhan.ummalqura.calendar.UmmalquraCalendar
import com.kizitonwose.calendar.compose.HorizontalCalendar
import com.kizitonwose.calendar.compose.rememberCalendarState
import com.kizitonwose.calendar.core.CalendarDay
import com.kizitonwose.calendar.core.CalendarMonth
import com.kizitonwose.calendar.core.DayPosition
import com.kizitonwose.calendar.core.OutDateStyle
import com.kizitonwose.calendar.core.YearMonth
import com.kizitonwose.calendar.core.minusMonths
import com.kizitonwose.calendar.core.plusMonths
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.utilities.getHijriMonthName
import com.thesunnahrevival.sunnahassistant.utilities.getLocale
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.Month
import java.time.LocalDate
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale

const val MIN_CALENDAR_YEAR = 1970
const val MAX_CALENDAR_YEAR = 2069

private val MIN_CALENDAR_YEAR_MONTH = YearMonth(MIN_CALENDAR_YEAR, Month.JANUARY)
private val MAX_CALENDAR_YEAR_MONTH = YearMonth(MAX_CALENDAR_YEAR, Month.DECEMBER)
private val MIN_CALENDAR_DATE: LocalDate = LocalDate.of(MIN_CALENDAR_YEAR, 1, 1)
private val MAX_CALENDAR_DATE: LocalDate = LocalDate.of(MAX_CALENDAR_YEAR, 12, 31)
private val ONE_MONTH_YEAR_MONTH = YearMonth(2017, Month.JANUARY)

fun clampCalendarDate(date: LocalDate, fallback: LocalDate = LocalDate.now()): LocalDate {
    return if (date.isBefore(MIN_CALENDAR_DATE) || date.isAfter(MAX_CALENDAR_DATE)) {
        fallback
    } else {
        date
    }
}

fun formatHijriMonthRange(
    year: Int,
    monthNumber: Int,
    locale: Locale = getLocale()
): String {
    val gregorianCalendar = GregorianCalendar(year, monthNumber - 1, 1)
    val hijriCalendar = UmmalquraCalendar().apply {
        time = gregorianCalendar.time
    }

    val startHijriMonth = hijriCalendar.getHijriMonthName()
    val startHijriYear = hijriCalendar.get(Calendar.YEAR)

    val daysInMonth = java.time.YearMonth.of(year, monthNumber).lengthOfMonth()
    gregorianCalendar.set(Calendar.DAY_OF_MONTH, daysInMonth)
    hijriCalendar.time = gregorianCalendar.time

    val endHijriMonth = hijriCalendar.getHijriMonthName()
    val endHijriYear = hijriCalendar.get(Calendar.YEAR)

    val builder = StringBuilder(startHijriMonth)
    if (endHijriMonth != startHijriMonth) {
        if (startHijriYear != endHijriYear) {
            builder.append(" ${String.format(locale, "%d", startHijriYear)}")
        }
        builder.append(" - $endHijriMonth ")
    } else {
        builder.append(" ")
    }
    builder.append(String.format(locale, "%d", endHijriYear))
    return builder.toString()
}

fun getHijriDayOfMonth(year: Int, monthNumber: Int, dayOfMonth: Int): Int {
    val gregorianCalendar = GregorianCalendar(year, monthNumber - 1, dayOfMonth)
    return UmmalquraCalendar().apply {
        time = gregorianCalendar.time
    }.get(Calendar.DAY_OF_MONTH)
}

@Composable
fun SunnahCalendar(
    selectedDate: LocalDate,
    today: LocalDate,
    showHijriDate: Boolean,
    onDateSelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    isOneMonth: Boolean = false,
    eventDates: Set<LocalDate> = emptySet(),
    onVisibleMonthChanged: (year: Int, monthNumber: Int) -> Unit = { _, _ -> },
    gregorianMonthNames: List<String> = stringArrayResource(R.array.gregorian_month_names).toList(),
    locale: Locale = getLocale(),
    hijriMonthHeaderProvider: (year: Int, monthNumber: Int) -> String = { y, m ->
        formatHijriMonthRange(y, m, locale)
    },
    hijriDayProvider: (year: Int, monthNumber: Int, dayOfMonth: Int) -> Int = ::getHijriDayOfMonth
) {
    val clampedSelection = remember(selectedDate, today, isOneMonth) {
        if (isOneMonth) {
            LocalDate.of(2017, 1, selectedDate.dayOfMonth.coerceIn(1, 31))
        } else {
            clampCalendarDate(selectedDate, today)
        }
    }

    val startMonth = if (isOneMonth) ONE_MONTH_YEAR_MONTH else MIN_CALENDAR_YEAR_MONTH
    val endMonth = if (isOneMonth) ONE_MONTH_YEAR_MONTH else MAX_CALENDAR_YEAR_MONTH
    val initialMonth = remember(isOneMonth) {
        if (isOneMonth) {
            ONE_MONTH_YEAR_MONTH
        } else {
            YearMonth(clampedSelection.year, clampedSelection.monthValue)
        }
    }
    val todayYearMonth = remember(today) { YearMonth(today.year, today.monthValue) }

    val calendarState = rememberCalendarState(
        startMonth = startMonth,
        endMonth = endMonth,
        firstVisibleMonth = initialMonth,
        firstDayOfWeek = DayOfWeek.SUNDAY,
        outDateStyle = OutDateStyle.EndOfRow
    )
    val coroutineScope = rememberCoroutineScope()
    val currentOnVisibleMonthChanged by rememberUpdatedState(onVisibleMonthChanged)

    LaunchedEffect(calendarState) {
        snapshotFlow { calendarState.firstVisibleMonth.yearMonth }
            .distinctUntilChanged()
            .collect { yearMonth ->
                currentOnVisibleMonthChanged(yearMonth.year, yearMonth.monthNumber)
            }
    }

    val weekdayLabels = listOf(
        stringResource(R.string.sunday_abbreviated),
        stringResource(R.string.monday_abbreviated),
        stringResource(R.string.tuesday_abbreviated),
        stringResource(R.string.wednesday_abbreviated),
        stringResource(R.string.thursday_abbreviated),
        stringResource(R.string.friday_abbreviated),
        stringResource(R.string.saturday_abbreviated)
    )

    val extendedColors = MaterialTheme.extendedColors

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(extendedColors.calendarBackground)
    ) {
        HorizontalCalendar(
            state = calendarState,
            userScrollEnabled = !isOneMonth,
            monthHeader = { month ->
                if (isOneMonth) {
                    OneMonthHeader()
                } else {
                    FullMonthHeader(
                        month = month,
                        todayYearMonth = todayYearMonth,
                        showHijriDate = showHijriDate,
                        gregorianMonthNames = gregorianMonthNames,
                        weekdayLabels = weekdayLabels,
                        locale = locale,
                        hijriMonthHeaderProvider = hijriMonthHeaderProvider,
                        canGoPrevious = month.yearMonth > startMonth,
                        canGoNext = month.yearMonth < endMonth,
                        onPreviousMonth = {
                            val previous = month.yearMonth.minusMonths(1)
                            if (previous >= startMonth) {
                                coroutineScope.launch {
                                    calendarState.animateScrollToMonth(previous)
                                }
                            }
                        },
                        onNextMonth = {
                            val next = month.yearMonth.plusMonths(1)
                            if (next <= endMonth) {
                                coroutineScope.launch {
                                    calendarState.animateScrollToMonth(next)
                                }
                            }
                        },
                        onGoToToday = {
                            onDateSelected(today)
                            coroutineScope.launch {
                                calendarState.animateScrollToMonth(todayYearMonth)
                            }
                        }
                    )
                }
            },
            dayContent = { calendarDay ->
                CalendarDayCell(
                    day = calendarDay,
                    selectedDate = clampedSelection,
                    today = today,
                    showHijriDate = showHijriDate,
                    isOneMonth = isOneMonth,
                    eventDates = eventDates,
                    locale = locale,
                    hijriDayProvider = hijriDayProvider,
                    onDateSelected = onDateSelected
                )
            }
        )
    }
}

@Composable
private fun OneMonthHeader() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.gregorian_dates),
            style = MaterialTheme.typography.subtitle1,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.extendedColors.textPrimary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun MonthNavigationArrow(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    if (!enabled) {
        Spacer(modifier = Modifier.size(48.dp))
        return
    }
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = MaterialTheme.extendedColors.infoIcon,
            modifier = Modifier.size(48.dp)
        )
    }
}

@Composable
private fun FullMonthHeader(
    month: CalendarMonth,
    todayYearMonth: YearMonth,
    showHijriDate: Boolean,
    gregorianMonthNames: List<String>,
    weekdayLabels: List<String>,
    locale: Locale,
    hijriMonthHeaderProvider: (year: Int, monthNumber: Int) -> String,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onGoToToday: () -> Unit
) {
    val extendedColors = MaterialTheme.extendedColors
    val monthIndex = (month.yearMonth.monthNumber - 1)
        .coerceIn(0, (gregorianMonthNames.size - 1).coerceAtLeast(0))
    val gregorianMonthName = gregorianMonthNames.getOrElse(monthIndex) { "" }
    val gregorianYear = remember(month.yearMonth.year, locale) {
        String.format(locale, "%d", month.yearMonth.year)
    }
    val hijriHeader = remember(month.yearMonth, showHijriDate, locale) {
        if (showHijriDate) hijriMonthHeaderProvider(month.yearMonth.year, month.yearMonth.monthNumber) else ""
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MonthNavigationArrow(
                iconRes = R.drawable.ic_arrow_left,
                contentDescription = stringResource(R.string.scroll_to_previous_month),
                enabled = canGoPrevious,
                onClick = onPreviousMonth
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "$gregorianMonthName $gregorianYear",
                    style = MaterialTheme.typography.subtitle1,
                    fontWeight = if (showHijriDate) FontWeight.Bold else FontWeight.Normal,
                    color = extendedColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (showHijriDate) {
                    Text(
                        text = hijriHeader,
                        style = MaterialTheme.typography.body2,
                        fontWeight = FontWeight.Light,
                        color = extendedColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            MonthNavigationArrow(
                iconRes = R.drawable.ic_arrow_right,
                contentDescription = stringResource(R.string.scroll_to_next_month_icon),
                enabled = canGoNext,
                onClick = onNextMonth
            )
        }

        if (month.yearMonth != todayYearMonth) {
            Text(
                text = stringResource(R.string.go_to_today),
                style = MaterialTheme.typography.body2,
                color = extendedColors.calendarAccent,
                modifier = Modifier
                    .padding(bottom = 12.dp)
                    .clickable(role = Role.Button, onClick = onGoToToday)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            weekdayLabels.forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.caption,
                    fontWeight = FontWeight.Medium,
                    color = extendedColors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    day: CalendarDay,
    selectedDate: LocalDate,
    today: LocalDate,
    showHijriDate: Boolean,
    isOneMonth: Boolean,
    eventDates: Set<LocalDate>,
    locale: Locale,
    hijriDayProvider: (year: Int, monthNumber: Int, dayOfMonth: Int) -> Int,
    onDateSelected: (LocalDate) -> Unit
) {
    val extendedColors = MaterialTheme.extendedColors
    val isMonthDate = day.position == DayPosition.MonthDate

    if (!isMonthDate) {
        Box(
            modifier = Modifier
                .aspectRatio(1f)
                .padding(start = 1.dp, end = 1.dp, top = 1.dp)
                .background(extendedColors.calendarDayBackground)
        )
        return
    }

    val javaDate = remember(day.date) {
        LocalDate.of(day.date.year, day.date.monthNumber, day.date.dayOfMonth)
    }
    val isSelected = javaDate == selectedDate
    val isToday = !isOneMonth && javaDate == today
    val hasEvent = !isOneMonth && javaDate in eventDates

    val cellBackground = if (isSelected) extendedColors.brand else extendedColors.calendarDayBackground
    val textColor = if (isSelected) MaterialTheme.colors.onPrimary else extendedColors.textPrimary
    val borderModifier = if (isToday && !isSelected) {
        Modifier.border(width = 1.dp, color = extendedColors.todayBackground)
    } else {
        Modifier
    }

    val gregorianText = remember(day.date.dayOfMonth, locale) {
        String.format(locale, "%d", day.date.dayOfMonth)
    }
    val hijriText = remember(day.date, showHijriDate, isOneMonth, locale) {
        if (!isOneMonth && showHijriDate) {
            String.format(
                locale,
                "%d",
                hijriDayProvider(day.date.year, day.date.monthNumber, day.date.dayOfMonth)
            )
        } else {
            null
        }
    }

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .padding(start = 1.dp, end = 1.dp, top = 1.dp)
            .background(cellBackground)
            .then(borderModifier)
            .clickable(role = Role.Button) { onDateSelected(javaDate) },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = gregorianText,
                fontSize = 15.sp,
                fontWeight = if (isOneMonth) FontWeight.Normal else FontWeight.Bold,
                color = textColor,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
            if (hijriText != null) {
                Text(
                    text = hijriText,
                    style = MaterialTheme.typography.caption,
                    fontWeight = FontWeight.Light,
                    color = textColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
            if (!isOneMonth) {
                Spacer(modifier = Modifier.height(1.dp))
                Box(
                    modifier = Modifier
                        .size(4.5.dp)
                        .clip(CircleShape)
                        .background(if (hasEvent) extendedColors.calendarAccent else Color.Transparent)
                )
            }
        }
    }
}
