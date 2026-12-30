package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.lifecycle.ViewModel
import com.thesunnahrevival.sunnahassistant.data.model.dto.AppLanguage
import com.thesunnahrevival.sunnahassistant.data.repositories.AppLanguageRepository
import kotlinx.coroutines.flow.StateFlow

class SettingsListViewModel(private val appLanguageRepository: AppLanguageRepository) : ViewModel() {

    /** Null follows the phone. */
    val chosenLanguage: StateFlow<AppLanguage?> = appLanguageRepository.chosenLanguage

    fun chooseLanguage(language: AppLanguage?) = appLanguageRepository.choose(language)

    fun refreshLanguage() = appLanguageRepository.refresh()
}
