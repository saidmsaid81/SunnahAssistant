package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.lifecycle.ViewModel
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.repositories.SettingsRepository
import kotlinx.coroutines.flow.StateFlow

/** The settings of the app, for a screen to show and change. */
class SettingsViewModel(private val settingsRepository: SettingsRepository) : ViewModel() {

    /** Null until the settings have been read. */
    val settings: StateFlow<AppSettings?> = settingsRepository.settings

    /** See [SettingsRepository.update]. */
    fun update(change: (AppSettings) -> AppSettings): AppSettings? = settingsRepository.update(change)
}
