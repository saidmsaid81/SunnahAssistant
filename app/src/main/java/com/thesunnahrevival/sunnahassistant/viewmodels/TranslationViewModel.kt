package com.thesunnahrevival.sunnahassistant.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.thesunnahrevival.sunnahassistant.data.model.entity.Translation
import com.thesunnahrevival.sunnahassistant.data.repositories.QuranTranslationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

open class TranslationViewModel(application: Application) : AndroidViewModel(application) {
    private val quranTranslationRepository =
        QuranTranslationRepository.getInstance(application)

    private val _translationsDownloadInProgress = MutableStateFlow<Set<Int>>(emptySet())
    private val _translationsWithUpdatesAvailable = MutableStateFlow<Set<Int>>(emptySet())
    private val _isUpdatingInstalledTranslations = MutableStateFlow(false)
    private val _updateProgress = MutableStateFlow<QuranTranslationRepository.TranslationUpdateProgress?>(null)
    private var refreshUpdatesJob: Job? = null

    val translationUiState = combine(
        quranTranslationRepository.getTranslations(),
        _translationsDownloadInProgress,
        _translationsWithUpdatesAvailable,
        _isUpdatingInstalledTranslations,
        _updateProgress
    ) { translations, downloadingIds, updatesAvailableIds, isUpdatingInstalled, updateProgress ->
        TranslationUiState(
            allTranslations = translations,
            selectedTranslations = translations.filter { it.selected },
            translationsDownloadInProgress = translations.filter { it.id in downloadingIds },
            translationsWithUpdatesAvailable = translations.filter { it.id in updatesAvailableIds },
            updatesAvailableCount = updatesAvailableIds.size,
            isUpdatingInstalledTranslations = isUpdatingInstalled,
            updateProgress = updateProgress
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TranslationUiState()
    )

    fun toggleTranslationSelection(translation: Translation, order: Int, callback: suspend () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            _translationsDownloadInProgress.value = _translationsDownloadInProgress.value + translation.id
            val didUpdate = try {
                val updatedTranslation = translation.copy(selected = !translation.selected)
                updatedTranslation.order = if (updatedTranslation.selected) order else null
                val updated = quranTranslationRepository.updateTranslation(updatedTranslation)
                if (!updated) {
                    quranTranslationRepository.updateTranslation(translation)
                }
                updated
            } finally {
                _translationsDownloadInProgress.value = _translationsDownloadInProgress.value - translation.id
            }
            refreshInstalledTranslationUpdates()
            if (didUpdate) {
                callback()
            }
        }
    }

    fun refreshInstalledTranslationUpdates() {
        if (refreshUpdatesJob?.isActive == true) return
        refreshUpdatesJob = viewModelScope.launch(Dispatchers.IO) {
            _translationsWithUpdatesAvailable.value = quranTranslationRepository.getInstalledTranslationUpdates()
        }
    }

    fun updateInstalledTranslations(onComplete: suspend (Boolean) -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            _isUpdatingInstalledTranslations.value = true
            _updateProgress.value = null
            val updatesToDownload = _translationsWithUpdatesAvailable.value
            _translationsDownloadInProgress.value = _translationsDownloadInProgress.value + updatesToDownload
            val result = try {
                val updateResult = quranTranslationRepository.updateInstalledTranslations { progress ->
                    _updateProgress.value = progress
                }
                _translationsWithUpdatesAvailable.value = quranTranslationRepository.getInstalledTranslationUpdates()
                updateResult
            } finally {
                _translationsDownloadInProgress.value = _translationsDownloadInProgress.value - updatesToDownload
                _updateProgress.value = null
                _isUpdatingInstalledTranslations.value = false
            }
            onComplete(result.failedTranslationIds.isEmpty())
        }
    }

    fun updateSingleInstalledTranslation(
        translation: Translation,
        onComplete: suspend (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            _translationsDownloadInProgress.value = _translationsDownloadInProgress.value + translation.id
            val didUpdate = try {
                val updated = quranTranslationRepository.updateInstalledTranslation(translation.id)
                _translationsWithUpdatesAvailable.value = quranTranslationRepository.getInstalledTranslationUpdates()
                updated
            } finally {
                _translationsDownloadInProgress.value = _translationsDownloadInProgress.value - translation.id
            }
            onComplete(didUpdate)
        }
    }

    data class TranslationUiState(
        val allTranslations: List<Translation> = listOf(),
        val selectedTranslations: List<Translation> = listOf(),
        val translationsDownloadInProgress: List<Translation> = listOf(),
        val translationsWithUpdatesAvailable: List<Translation> = listOf(),
        val updatesAvailableCount: Int = 0,
        val isUpdatingInstalledTranslations: Boolean = false,
        val updateProgress: QuranTranslationRepository.TranslationUpdateProgress? = null
    )
}
