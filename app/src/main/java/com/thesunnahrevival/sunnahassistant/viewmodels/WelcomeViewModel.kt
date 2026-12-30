package com.thesunnahrevival.sunnahassistant.viewmodels

import android.net.Uri
import androidx.lifecycle.ViewModel
import com.thesunnahrevival.sunnahassistant.analytics.UsageAnalytics
import com.thesunnahrevival.sunnahassistant.data.model.dto.AppLanguage
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.repositories.AppLanguageRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.FirstRunGuide
import com.thesunnahrevival.sunnahassistant.data.repositories.NewFeatureGuide
import com.thesunnahrevival.sunnahassistant.data.repositories.PrivacyNotice
import com.thesunnahrevival.sunnahassistant.data.repositories.SettingsRepository
import kotlinx.coroutines.flow.StateFlow

class WelcomeViewModel(
    private val settingsRepository: SettingsRepository,
    private val firstRunGuide: FirstRunGuide,
    private val newFeatureGuide: NewFeatureGuide,
    private val privacyNotice: PrivacyNotice,
    private val usageAnalytics: UsageAnalytics,
    private val appLanguageRepository: AppLanguageRepository
) : ViewModel() {

    /** Null until the settings have been read. */
    val settings: StateFlow<AppSettings?> = settingsRepository.settings

    fun chooseLanguage(language: AppLanguage) = appLanguageRepository.choose(language)

    fun finishSetup(notificationTone: Uri?, shareUsageData: Boolean) {
        firstRunGuide.start()
        // For a new user everything is new. The reader points these features out by itself.
        newFeatureGuide.setIntroSeen()
        privacyNotice.close()
        settingsRepository.update {
            it.copy(
                notificationToneUri = notificationTone,
                isFirstLaunch = false,
                shareAnonymousUsageData = shareUsageData
            )
        }?.let(usageAnalytics::applyChoice)
    }

    /** A backup can only turn sharing off, so the choice made here has to be known before a restore. */
    fun saveSharingChoice(shareUsageData: Boolean) {
        privacyNotice.close()
        settingsRepository.update { it.copy(shareAnonymousUsageData = shareUsageData) }
    }
}
