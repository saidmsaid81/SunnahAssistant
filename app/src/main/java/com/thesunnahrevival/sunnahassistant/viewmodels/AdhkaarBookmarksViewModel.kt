package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.lifecycle.ViewModel
import com.thesunnahrevival.sunnahassistant.data.model.embedded.BookmarkedAdhkaarDataEmbedded
import com.thesunnahrevival.sunnahassistant.data.repositories.AdhkaarItemRepository
import com.thesunnahrevival.sunnahassistant.utilities.AdhkaarLanguageProvider
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*

class AdhkaarBookmarksViewModel(
    private val repo: AdhkaarItemRepository,
    private val adhkaarLanguage: AdhkaarLanguageProvider
) : ViewModel() {

    private val searchQuery = MutableStateFlow<String?>(null)

    @OptIn(FlowPreview::class)
    val bookmarkedItemsFlow: Flow<List<BookmarkedAdhkaarDataEmbedded>> = searchQuery
        .map { it?.trim().orEmpty() }
        .distinctUntilChanged()
        .flatMapLatest { query ->
            val language = adhkaarLanguage.current()
            if (query.isBlank()) {
                repo.getBookmarkedAdhkaarData(language)
            } else {
                val q = "%$query%"
                repo.searchBookmarkedAdhkaarData(language, q)
            }
        }

    fun setSearchQuery(query: String?) {
        searchQuery.value = query
    }
}
