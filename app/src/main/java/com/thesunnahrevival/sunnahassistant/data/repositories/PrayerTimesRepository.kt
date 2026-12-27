package com.thesunnahrevival.sunnahassistant.data.repositories

import com.thesunnahrevival.sunnahassistant.data.model.dto.AdhanTimes
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import kotlinx.datetime.LocalDate

interface PrayerTimesRepository {

    /** Null when the sun does not rise or set on [date], as happens in the far north. */
    fun getSunriseTime(settings: AppSettings, date: LocalDate): Long?

    /** Null on the same days as [getSunriseTime]. */
    fun getAdhanTimes(settings: AppSettings, date: LocalDate): AdhanTimes?

    /**
     * Brings the prayer times that are already saved as to-dos, from today on, in line with
     * [settings]. Deletes them if prayer alerts are off.
     */
    suspend fun updatePrayerTimes(settings: AppSettings)
}
