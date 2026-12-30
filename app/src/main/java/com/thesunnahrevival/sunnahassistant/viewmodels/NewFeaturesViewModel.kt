package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.lifecycle.ViewModel
import com.thesunnahrevival.sunnahassistant.data.repositories.NewFeatureGuide

class NewFeaturesViewModel(private val newFeatureGuide: NewFeatureGuide) : ViewModel() {

    fun setSeen() = newFeatureGuide.setIntroSeen()
}
