package com.thesunnahrevival.sunnahassistant.data.model.dto

import androidx.compose.runtime.Immutable
import kotlinx.datetime.LocalDate

/**
 * A reminder in a Daily Hadith post. It is about the Sunnah habit [habitId], or about one [date],
 * or about neither, and then there is nothing to set. [link] is to an article of its own.
 */
@Immutable
data class HadithReminder(
    val title: String,
    val habitId: Int?,
    val date: LocalDate?,
    val link: String?
) {
    fun canBeSet(today: LocalDate): Boolean =
        habitId != null || (date != null && date >= today && title.isNotBlank())
}
