package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.repositories.LocationRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.LocationSearchResult
import com.thesunnahrevival.sunnahassistant.data.repositories.PrayerTimesRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** [applicationScope] is for the work that starts when the user leaves the screen. */
class PrayerTimeSettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val locationRepository: LocationRepository,
    private val prayerTimesRepository: PrayerTimesRepository,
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

    /** Brings the saved prayer times in line with the settings, if those were changed here. */
    fun updatePrayerTimes() {
        if (!arePrayerTimesOutdated) return
        arePrayerTimesOutdated = false
        applicationScope.launch {
            settingsRepository.getSettings()?.let { prayerTimesRepository.updatePrayerTimes(it) }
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
