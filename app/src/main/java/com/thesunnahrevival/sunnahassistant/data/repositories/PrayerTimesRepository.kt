package com.thesunnahrevival.sunnahassistant.data.repositories

import com.thesunnahrevival.sunnahassistant.data.model.dto.AdhanTimes
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import java.time.LocalDate

interface PrayerTimesRepository {

    fun getSunriseTime(settings: AppSettings, date: LocalDate): Long

    fun getAdhanTimes(settings: AppSettings, date: LocalDate): AdhanTimes

    /**
     * Brings the prayer times that are already saved as to-dos, from today on, in line with
     * [settings]. Deletes them if prayer alerts are off.
     */
    suspend fun updatePrayerTimes(settings: AppSettings)
}
