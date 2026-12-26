package com.thesunnahrevival.sunnahassistant.viewmodels

import android.app.Application
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.lifecycle.viewModelScope
import com.thesunnahrevival.sunnahassistant.data.model.dto.FullAyahDetails
import com.thesunnahrevival.sunnahassistant.data.model.entity.Footnote
import com.thesunnahrevival.sunnahassistant.data.repositories.QuranTranslationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

open class AyahTranslationViewModel(application: Application) : TranslationViewModel(application) {

    private val quranTranslationRepository = QuranTranslationRepository.getInstance(getApplication())

    private val _selectedAyah = MutableStateFlow<FullAyahDetails?>(null)
    val selectedAyah = _selectedAyah.asStateFlow()

    private val _visibleFootnotes = mutableStateMapOf<String, Footnote>()
    val visibleFootnotes: SnapshotStateMap<String, Footnote> = _visibleFootnotes

    private var loadAyahJob: Job? = null

    fun loadAyah(ayahId: Int) {
        loadAyahJob?.cancel()
        loadAyahJob = viewModelScope.launch {
            val ayah = withContext(Dispatchers.IO) {
                quranTranslationRepository.getFullAyahDetailsById(ayahId)
            } ?: return@launch
            if (_selectedAyah.value == null) refreshInstalledTranslationUpdates()
            _selectedAyah.value = ayah
        }
    }

    fun clearSelectedAyah() {
        loadAyahJob?.cancel()
        _selectedAyah.value = null
        _visibleFootnotes.clear()
    }

    fun toggleFootnote(ayahTranslationId: Int, footnoteNumber: Int) {
        val footnoteKey = "$ayahTranslationId-$footnoteNumber"

        if (_visibleFootnotes.remove(footnoteKey) == null) {
            viewModelScope.launch(Dispatchers.IO) {
                quranTranslationRepository.getFootnote(ayahTranslationId, footnoteNumber)?.let { footnote ->
                    _visibleFootnotes[footnoteKey] = footnote
                }
            }
        }
    }

}
