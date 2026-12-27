package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.thesunnahrevival.sunnahassistant.data.model.embedded.AdhkaarChapterWithPinEmbedded
import com.thesunnahrevival.sunnahassistant.data.repositories.AdhkaarChapterRepository
import com.thesunnahrevival.sunnahassistant.utilities.AdhkaarLanguageProvider
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*

class AdhkaarChapterListViewModel(
    private val adhkaarChapterRepository: AdhkaarChapterRepository,
    private val adhkaarLanguage: AdhkaarLanguageProvider,
    ioDispatcher: CoroutineDispatcher
) : ViewModel(), AdhkaarChapterPinnable {
    private val pinHelper = PinHelper(this, ioDispatcher, adhkaarChapterRepository)

    var firstVisiblePosition = 0

    private val searchQuery = MutableStateFlow<String?>(null)

    @OptIn(FlowPreview::class)
    val chaptersFlow: Flow<PagingData<AdhkaarChapterWithPinEmbedded>> = searchQuery
        .map { it?.trim().orEmpty() }
        .distinctUntilChanged()
        .flatMapLatest { query ->
            val language = adhkaarLanguage.current()
            Pager(
                PagingConfig(
                    pageSize = 20,
                    prefetchDistance = 40,
                    enablePlaceholders = true,
                    initialLoadSize = firstVisiblePosition + 20
                ),
                pagingSourceFactory = {
                    if (query.isBlank()) {
                        adhkaarChapterRepository.getAllChapters(language)
                    } else {
                        val q = "%$query%"
                        adhkaarChapterRepository.searchChapters(language, q)
                    }
                }
            ).flow
        }
        .cachedIn(viewModelScope)

    fun setSearchQuery(query: String?) {
        if (firstVisiblePosition != 0) firstVisiblePosition = 0
        searchQuery.value = query
    }

    override fun toggleChapterPin(chapterId: Int, onResult: (AdhkaarChapterRepository.PinResult) -> Unit) {
        pinHelper.toggleChapterPin(chapterId, onResult)
    }
}