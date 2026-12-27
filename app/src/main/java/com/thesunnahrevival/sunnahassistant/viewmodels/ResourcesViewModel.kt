package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesunnahrevival.sunnahassistant.data.model.dto.TrainingSection
import com.thesunnahrevival.sunnahassistant.data.model.dto.TrainingStep
import com.thesunnahrevival.sunnahassistant.data.model.entity.AdhkaarChapter
import com.thesunnahrevival.sunnahassistant.data.model.entity.ResourceItem
import com.thesunnahrevival.sunnahassistant.data.model.entity.Surah
import com.thesunnahrevival.sunnahassistant.data.repositories.AdhkaarChapterRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.FirstRunGuide
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.SurahRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.TrainingInfoRepository
import com.thesunnahrevival.sunnahassistant.utilities.AdhkaarLanguageProvider
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch

class ResourcesViewModel(
    private val repository: ResourcesRepository,
    private val surahRepository: SurahRepository,
    private val adhkaarChapterRepository: AdhkaarChapterRepository,
    private val trainingInfoRepository: TrainingInfoRepository,
    private val adhkaarLanguage: AdhkaarLanguageProvider,
    firstRunGuide: FirstRunGuide,
    private val ioDispatcher: CoroutineDispatcher
) : ViewModel(), AdhkaarChapterPinnable, SurahPinnable {

    private val pinHelper = PinHelper(this, ioDispatcher, adhkaarChapterRepository, surahRepository)

    private val _uiState = MutableStateFlow(ResourcesUIState())
    val uiState: StateFlow<ResourcesUIState> = _uiState.asStateFlow()

    private val _lastReadSurah = MutableStateFlow<Surah?>(null)

    init {
        firstRunGuide.dismissResourcesTip()
        viewModelScope.launch(ioDispatcher) {
            try {
                _uiState.value = _uiState.value.copy(isLoading = true)
                
                repository.prepopulateResourcesData()

                combine(
                    surahRepository.getFirst3Surahs(),
                    _lastReadSurah,
                    adhkaarLanguage.changes.flatMapLatest(adhkaarChapterRepository::getFirstThreeChapters),
                    repository.isTallUpgradeAvailableFlow()
                ) { surahs, lastReadSurah, adhkaarChapters, showTallQuranUpgradeCard ->
                    ResourcesUIState(
                        isLoading = false,
                        surahs = surahs,
                        lastReadSurah = lastReadSurah,
                        resourceItems = repository.resourceItems(),
                        adhkaarChapters = adhkaarChapters,
                        error = null,
                        showTallQuranUpgradeCard = showTallQuranUpgradeCard
                    )
                }.collect { newState ->
                    _uiState.value = newState
                    loadTrainingSteps()
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message
                )
            }
        }
    }

    fun setLastReadPage(page: Int) {
        viewModelScope.launch(ioDispatcher) {
            try {
                val surah = surahRepository.getSurahByPage(page)
                surah?.let {
                    val modifiedSurah = it.copy(startPage = page)
                    _lastReadSurah.emit(modifiedSurah)
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    override fun toggleChapterPin(chapterId: Int, onResult: (AdhkaarChapterRepository.PinResult) -> Unit) {
        pinHelper.toggleChapterPin(chapterId, onResult)
    }

    override fun toggleSurahPin(surahId: Int, onResult: (SurahRepository.PinResult) -> Unit) {
        pinHelper.toggleSurahPin(surahId, onResult)
    }

    private fun loadTrainingSteps() {
        viewModelScope.launch(ioDispatcher) {
            val nextQuranStep = trainingInfoRepository.getNextTrainingStep(TrainingSection.QURAN_RESOURCE_SECTION)
            val nextAdhkaarStep = trainingInfoRepository.getNextTrainingStep(TrainingSection.ADHKAAR_RESOURCE_SECTION)

            _uiState.value = _uiState.value.copy(
                currentQuranTrainingStep = nextQuranStep,
                currentAdhkaarTrainingStep = nextAdhkaarStep
            )
        }
    }

    fun onTrainingActionCompleted(section: TrainingSection) {
        viewModelScope.launch(ioDispatcher) {
            trainingInfoRepository.completeCurrentTrainingStep(section)
            loadTrainingSteps()
        }
    }
}

data class ResourcesUIState(
    val isLoading: Boolean = true,
    val surahs: List<Surah> = emptyList(),
    val lastReadSurah: Surah? = null,
    val resourceItems: List<ResourceItem> = emptyList(),
    val adhkaarChapters: List<AdhkaarChapter> = emptyList(),
    val error: String? = null,
    val currentQuranTrainingStep: TrainingStep? = null,
    val currentAdhkaarTrainingStep: TrainingStep? = null,
    val showTallQuranUpgradeCard: Boolean = false
)
