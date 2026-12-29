package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.lifecycle.viewModelScope
import com.thesunnahrevival.sunnahassistant.analytics.AppFeature
import com.thesunnahrevival.sunnahassistant.analytics.UsageAnalytics
import com.thesunnahrevival.sunnahassistant.data.model.dto.FullAyahDetails
import com.thesunnahrevival.sunnahassistant.data.model.entity.Footnote
import com.thesunnahrevival.sunnahassistant.data.repositories.QuranTranslationRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

open class AyahTranslationViewModel(
    quranTranslationRepository: QuranTranslationRepository,
    private val usageAnalytics: UsageAnalytics,
    ioDispatcher: CoroutineDispatcher
) : TranslationViewModel(quranTranslationRepository, ioDispatcher) {

    private val _selectedAyah = MutableStateFlow<FullAyahDetails?>(null)
    val selectedAyah = _selectedAyah.asStateFlow()

    private val _visibleFootnotes = mutableStateMapOf<String, Footnote>()
    val visibleFootnotes: SnapshotStateMap<String, Footnote> = _visibleFootnotes

    private var loadAyahJob: Job? = null
    private var requestedAyahId: Int? = null

    fun loadAyah(ayahId: Int) {
        requestedAyahId = ayahId
        loadAyahJob?.cancel()
        loadAyahJob = viewModelScope.launch {
            val ayah = withContext(ioDispatcher) {
                quranTranslationRepository.getFullAyahDetailsById(ayahId)
            } ?: return@launch
            if (_selectedAyah.value == null) refreshInstalledTranslationUpdates()
            _selectedAyah.value = ayah
            usageAnalytics.countUsed(AppFeature.AYAH_TRANSLATION)
        }
    }

    /** Reads the shown ayah again, after a change to its bookmark or translations. */
    fun reloadAyah() {
        requestedAyahId?.let(::loadAyah)
    }

    suspend fun toggleAyahBookmark(ayahId: Int) {
        val isBookmarked =
            withContext(ioDispatcher) { quranTranslationRepository.toggleAyahBookmarkStatus(ayahId) }
        if (isBookmarked) usageAnalytics.countUsed(AppFeature.QURAN_BOOKMARK)
    }

    fun clearSelectedAyah() {
        requestedAyahId = null
        loadAyahJob?.cancel()
        _selectedAyah.value = null
        _visibleFootnotes.clear()
    }

    fun toggleFootnote(ayahTranslationId: Int, footnoteNumber: Int) {
        val footnoteKey = "$ayahTranslationId-$footnoteNumber"

        if (_visibleFootnotes.remove(footnoteKey) == null) {
            viewModelScope.launch(ioDispatcher) {
                quranTranslationRepository.getFootnote(ayahTranslationId, footnoteNumber)?.let { footnote ->
                    _visibleFootnotes[footnoteKey] = footnote
                }
            }
        }
    }
}
