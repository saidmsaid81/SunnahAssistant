package com.thesunnahrevival.sunnahassistant.viewmodels

import android.net.Uri
import androidx.lifecycle.ViewModel
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.repositories.FirstRunGuide
import com.thesunnahrevival.sunnahassistant.data.repositories.NewFeatureGuide
import com.thesunnahrevival.sunnahassistant.data.repositories.SettingsRepository
import kotlinx.coroutines.flow.StateFlow

class WelcomeViewModel(
    private val settingsRepository: SettingsRepository,
    private val firstRunGuide: FirstRunGuide,
    private val newFeatureGuide: NewFeatureGuide
) : ViewModel() {

    /** Null until the settings have been read. */
    val settings: StateFlow<AppSettings?> = settingsRepository.settings

    fun finishSetup(notificationTone: Uri?, shareUsageData: Boolean) {
        firstRunGuide.start()
        // For a new user everything is new. The reader points these features out by itself.
        newFeatureGuide.setIntroSeen()
        settingsRepository.update {
            it.copy(
                notificationToneUri = notificationTone,
                isFirstLaunch = false,
                shareAnonymousUsageData = shareUsageData
            )
        }
    }
}
