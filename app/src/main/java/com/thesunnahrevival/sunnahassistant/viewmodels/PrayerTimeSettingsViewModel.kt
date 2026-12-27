package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.repositories.LocationRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.LocationSearchResult
import com.thesunnahrevival.sunnahassistant.data.repositories.PrayerTimesRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.SettingsRepository
import com.thesunnahrevival.sunnahassistant.utilities.ReminderScheduler
import com.thesunnahrevival.sunnahassistant.utilities.startOfDay
import com.thesunnahrevival.sunnahassistant.utilities.today
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalTime
import kotlinx.datetime.minus

/** [applicationScope] is for the work that starts when the user leaves the screen. */
class PrayerTimeSettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val locationRepository: LocationRepository,
    private val prayerTimesRepository: PrayerTimesRepository,
    private val reminderScheduler: ReminderScheduler,
    private val applicationScope: CoroutineScope
) : ViewModel() {

    /** Null until the settings have been read. */
    val settings: StateFlow<AppSettings?> = settingsRepository.settings

    private val _locationUpdate = MutableStateFlow<LocationUpdate>(LocationUpdate.Idle)
    val locationUpdate: StateFlow<LocationUpdate> = _locationUpdate.asStateFlow()

    private var locationUpdateJob: Job? = null
    private var arePrayerTimesOutdated = false

    /** See [SettingsRepository.update]. The prayer times follow in [updatePrayerTimes]. */
    fun updateSettings(change: (AppSettings) -> AppSettings): AppSettings? {
        arePrayerTimesOutdated = true
        return settingsRepository.update(change)
    }

    /** Starts with Fajr. Null when they cannot be calculated, as happens in the far north. */
    fun getTodaysPrayerTimes(settings: AppSettings): List<LocalTime>? =
        prayerTimesRepository.getAdhanTimes(settings, today())?.getPrayerTimes()

    /** Returns false if the settings have not been read yet. */
    fun turnOnPrayerAlerts(): Boolean {
        val startOfYesterday = today().minus(1, DateTimeUnit.DAY).startOfDay()
        return updateSettings {
            it.copy(isAutomaticPrayerAlertsEnabled = true, generatePrayerToDosAfter = startOfYesterday)
        } != null
    }

    /** Brings the saved prayer times and their reminders in line with the settings, if those were changed here. */
    fun updatePrayerTimes() {
        if (!arePrayerTimesOutdated) return
        arePrayerTimesOutdated = false
        applicationScope.launch {
            val savedSettings = settingsRepository.getSettings() ?: return@launch
            prayerTimesRepository.updatePrayerTimes(savedSettings)
            // The alarm that was set when the app went to the background may be for the old times.
            reminderScheduler.refresh()
        }
    }

    fun updateLocation(address: String) {
        locationUpdateJob?.cancel()
        _locationUpdate.value = LocationUpdate.InProgress
        locationUpdateJob = viewModelScope.launch {
            val language = settings.value?.language ?: "en"
            _locationUpdate.value =
                when (val result = locationRepository.findLocation(address, language)) {
                    is LocationSearchResult.Found -> {
                        saveLocation(result)
                        // The user can have left the app while the search was running.
                        updatePrayerTimes()
                        LocationUpdate.Saved
                    }
                    is LocationSearchResult.Failure -> LocationUpdate.Failed(result)
                }
        }
    }

    private fun saveLocation(location: LocationSearchResult.Found) {
        updateSettings {
            it.copy(
                formattedAddress = location.formattedAddress,
                latitude = location.latitude,
                longitude = location.longitude
            )
        }
    }

    /** Forgets the last result, and stops the update if it is still running. */
    fun resetLocationUpdate() {
        locationUpdateJob?.cancel()
        _locationUpdate.value = LocationUpdate.Idle
    }
}

sealed interface LocationUpdate {
    data object Idle : LocationUpdate
    data object InProgress : LocationUpdate
    data object Saved : LocationUpdate
    data class Failed(val reason: LocationSearchResult.Failure) : LocationUpdate
}
