package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.lifecycle.ViewModel
import com.thesunnahrevival.sunnahassistant.data.repositories.FirstRunGuide

class SettingsListViewModel(private val firstRunGuide: FirstRunGuide) : ViewModel() {
    fun restartSwipePractice() = firstRunGuide.restartPractice()
}
