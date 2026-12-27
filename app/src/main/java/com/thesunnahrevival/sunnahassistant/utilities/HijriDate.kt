package com.thesunnahrevival.sunnahassistant.utilities

import com.github.msarhan.ummalqura.calendar.UmmalquraCalendar
import java.time.LocalDate
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale

/** A date in the Umm al-Qura calendar. [month] is 1 for Muharram to 12 for Dhul-Hijjah. */
data class HijriDate(val year: Int, val month: Int, val day: Int, val monthName: String)

/**
 * The only place that knows the Hijri calendar library. It covers 14 March 1937 to
 * 16 November 2077 and has month names in English and Arabic.
 */
fun LocalDate.toHijriDate(locale: Locale = getLocale()): HijriDate {
    val calendar = UmmalquraCalendar()
    calendar.time = GregorianCalendar(year, monthValue - 1, dayOfMonth).time
    return HijriDate(
        year = calendar.get(Calendar.YEAR),
        month = calendar.get(Calendar.MONTH) + 1,
        day = calendar.get(Calendar.DAY_OF_MONTH),
        monthName = calendar.getMonthName(locale)
    )
}

private fun UmmalquraCalendar.getMonthName(locale: Locale): String {
    val isEnglish = locale.language == Locale.ENGLISH.language
    // The library writes these two with "Thul"
    return when {
        isEnglish && get(Calendar.MONTH) == UmmalquraCalendar.THUL_QIDAH -> "Dhul-Qa'dah"
        isEnglish && get(Calendar.MONTH) == UmmalquraCalendar.THUL_HIJJAH -> "Dhul-Hijjah"
        else -> getDisplayName(Calendar.MONTH, Calendar.LONG, locale).orEmpty()
    }
}
