package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesunnahrevival.sunnahassistant.analytics.AppFeature
import com.thesunnahrevival.sunnahassistant.analytics.Reader
import com.thesunnahrevival.sunnahassistant.analytics.UsageAnalytics
import com.thesunnahrevival.sunnahassistant.analytics.UsageEvent
import com.thesunnahrevival.sunnahassistant.data.model.entity.AdhkaarItem
import com.thesunnahrevival.sunnahassistant.data.repositories.AdhkaarItemRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.AdhkaarResourcesNextActionRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.AdhkaarResourcesNextActionRepository.AdhkaarNextActions
import com.thesunnahrevival.sunnahassistant.data.repositories.FlagRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository.NextAction
import com.thesunnahrevival.sunnahassistant.utilities.AdhkaarLanguageProvider
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

private const val HAS_SEEN_SWIPE_ADHKAAR_TUTORIAL = "has_seen_swipe_adhkaar_tutorial"

class AdhkaarViewModel(
    private val adhkaarItemRepository: AdhkaarItemRepository,
    private val adhkaarResourcesNextActionRepository: AdhkaarResourcesNextActionRepository,
    private val flagRepository: FlagRepository,
    private val adhkaarLanguage: AdhkaarLanguageProvider,
    private val usageAnalytics: UsageAnalytics,
    private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {
    /** The next actions are read again when this changes. */
    private val nextActionsRevision = MutableStateFlow(0)

    init {
        viewModelScope.launch(ioDispatcher) { adhkaarItemRepository.loadAdhkaarItems() }
    }

    fun onChapterOpened(chapterId: Int) {
        viewModelScope.launch(ioDispatcher) { adhkaarResourcesNextActionRepository.onChapterRead(chapterId) }
    }

    /** [date] is the day that it is completed for. */
    fun setToDoComplete(toDoId: Int, date: LocalDate, isComplete: Boolean) {
        viewModelScope.launch(ioDispatcher) {
            adhkaarResourcesNextActionRepository.setToDoComplete(toDoId, date, isComplete)
            refreshNextActions()
        }
    }

    fun onNextActionsShown(actions: List<NextAction>) = actions.forEach {
        usageAnalytics.count(UsageEvent.nextAction(Reader.ADHKAAR, it.actionType, isTapped = false))
    }

    fun onNextActionTapped(action: NextAction) =
        usageAnalytics.count(UsageEvent.nextAction(Reader.ADHKAAR, action.actionType, isTapped = true))

    /** What comes next depends on the time, and on what is already done. */
    fun refreshNextActions() = nextActionsRevision.update { it + 1 }

    fun getAdhkaarItemsByChapterId(chapterId: Int): StateFlow<AdhkaarUiState> {
        return combine(
            adhkaarItemRepository.getAdhkaarItemsByChapterId(chapterId).onStart { emit(listOf()) },
            nextActionsRevision
                .flatMapLatest { adhkaarResourcesNextActionRepository.getAdhkaarNextActions(chapterId) }
                .onStart { emit(AdhkaarNextActions()) }
        ) { adhkaarItems, nextActions ->
            val processedAdhkaarItems = processAdhkaarItems(items = adhkaarItems)
            AdhkaarUiState(
                adhkaarItems = processedAdhkaarItems,
                adhkaarGroups = groupAdhkaarItemsByReference(processedAdhkaarItems),
                isLoading = adhkaarItems.isEmpty(),
                nextActions = nextActions
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AdhkaarUiState(adhkaarItems = listOf(), isLoading = false)
        )
    }

    suspend fun getChapterNameByChapterId(id: Int): String? {
        return adhkaarItemRepository.getChapterNameByChapterId(id, adhkaarLanguage.current())
    }

    fun setBookmarks(items: List<AdhkaarDisplayItem>, shouldBookmark: Boolean) {
        if (shouldBookmark) usageAnalytics.countUsed(AppFeature.ADHKAAR_BOOKMARK)
        viewModelScope.launch(ioDispatcher) {
            items.forEach { item ->
                if (item.bookmarked != shouldBookmark) {
                    adhkaarItemRepository.toggleBookmark(item.itemId)
                }
            }
        }
    }

    suspend fun setHasSeenSwipeAdhkaarTutorial() {
        flagRepository.setFlag(HAS_SEEN_SWIPE_ADHKAAR_TUTORIAL, 1)
    }

    val hasSeenSwipeTutorial: Flow<Boolean> =
        flagRepository.getIntFlagFlow(HAS_SEEN_SWIPE_ADHKAAR_TUTORIAL).map { it == 1 }
    
    private fun processAdhkaarItems(items: List<AdhkaarItem>): List<AdhkaarDisplayItem> {
        val isArabic = adhkaarLanguage.current() == AdhkaarLanguageProvider.ARABIC
        val groupedItems = items.groupBy { it.itemId }
        
        return groupedItems.map { (itemId, itemList) ->
            val arabicItem = itemList.find { it.language == "ar" }
            val englishItem = itemList.find { it.language == "en" }
            val itemOrder = arabicItem?.itemOrder ?: englishItem?.itemOrder
            
            AdhkaarDisplayItem(
                itemId = itemId,
                arabicText = arabicItem?.itemTranslation,
                englishText = if (!isArabic) englishItem?.itemTranslation else null,
                reference = if (!isArabic) englishItem?.reference else arabicItem?.reference,
                itemOrder = itemOrder,
                bookmarked = arabicItem?.bookmarked ?: englishItem?.bookmarked ?: false
            )
        }.sortedWith(
            compareBy<AdhkaarDisplayItem> { it.itemOrder ?: it.itemId }
                .thenBy { it.itemId }
        )
    }

    private fun groupAdhkaarItemsByReference(items: List<AdhkaarDisplayItem>): List<AdhkaarDisplayGroup> {
        val groups = mutableListOf<MutableList<AdhkaarDisplayItem>>()
        var currentGroup = mutableListOf<AdhkaarDisplayItem>()
        var previousReferenceKey: String? = null

        items.forEach { item ->
            val currentReferenceKey = item.reference?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }

            if (currentGroup.isNotEmpty()) {
                if (currentReferenceKey != null && previousReferenceKey == currentReferenceKey) {
                    currentGroup.add(item)
                } else {
                    groups.add(currentGroup)
                    currentGroup = mutableListOf(item)
                }
            } else {
                currentGroup.add(item)
            }

            previousReferenceKey = currentReferenceKey
        }

        if (currentGroup.isNotEmpty()) {
            groups.add(currentGroup)
        }

        return groups.map { groupItems ->
            val groupItemIds = groupItems.map { it.itemId }
            AdhkaarDisplayGroup(
                itemIds = groupItemIds,
                items = groupItems,
                reference = groupItems.firstOrNull { !it.reference.isNullOrBlank() }?.reference,
                bookmarked = groupItems.all { it.bookmarked }
            )
        }
    }
    
    data class AdhkaarUiState(
        val adhkaarItems: List<AdhkaarDisplayItem> = emptyList(),
        val adhkaarGroups: List<AdhkaarDisplayGroup> = emptyList(),
        val isLoading: Boolean = false,
        val nextActions: AdhkaarNextActions = AdhkaarNextActions()
    )
    
    data class AdhkaarDisplayItem(
        val itemId: Int,
        val arabicText: String?,
        val englishText: String?,
        val reference: String?,
        val itemOrder: Int?,
        val bookmarked: Boolean = false
    )

    data class AdhkaarDisplayGroup(
        val itemIds: List<Int>,
        val items: List<AdhkaarDisplayItem>,
        val reference: String?,
        val bookmarked: Boolean
    )
}
