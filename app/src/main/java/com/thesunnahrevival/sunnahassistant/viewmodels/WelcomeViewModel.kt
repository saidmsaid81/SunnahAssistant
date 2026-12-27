package com.thesunnahrevival.sunnahassistant.viewmodels

import android.net.Uri
import androidx.lifecycle.ViewModel
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.repositories.FirstRunGuide
import com.thesunnahrevival.sunnahassistant.data.repositories.SettingsRepository
import kotlinx.coroutines.flow.StateFlow

class WelcomeViewModel(
    private val settingsRepository: SettingsRepository,
    private val firstRunGuide: FirstRunGuide
) : ViewModel() {

    /** Null until the settings have been read. */
    val settings: StateFlow<AppSettings?> = settingsRepository.settings

    fun finishSetup(notificationTone: Uri?, shareUsageData: Boolean) {
        firstRunGuide.start()
        settingsRepository.update {
            it.copy(
                notificationToneUri = notificationTone,
                isFirstLaunch = false,
                shareAnonymousUsageData = shareUsageData
            )
        }
    }
}
