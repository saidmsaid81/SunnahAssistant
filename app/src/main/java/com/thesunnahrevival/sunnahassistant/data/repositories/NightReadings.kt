package com.thesunnahrevival.sunnahassistant.data.repositories

import android.content.Context

const val TRACK_READ_SURAH_PREFIX = "track-read-surah"

/** What is recommended every night. [key] is saved. */
internal enum class NightReading(val key: String) {
    SURATUL_MULK("mulk"),
    SURATUL_SAJDAH("sajdah"),
    SLEEPING_ADHKAAR("sleeping-adhkaar")
}

/** Remembers what has been read tonight. A night ends at Fajr, not at midnight. */
internal class NightReadingTracker(
    private val context: Context,
    private val toDoRepository: ToDoRepository,
    private val flagRepository: FlagRepository
) {
    suspend fun markAsRead(reading: NightReading) = flagRepository.setFlag(getFlagKey(reading), 1)

    suspend fun isRead(reading: NightReading): Boolean =
        flagRepository.getIntFlag(getFlagKey(reading)) != null

    private fun getFlagKey(reading: NightReading): String =
        "$TRACK_READ_SURAH_PREFIX-${getNightDate(context, toDoRepository)}-${reading.key}"
}
