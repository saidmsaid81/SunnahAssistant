package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesunnahrevival.sunnahassistant.analytics.Reader
import com.thesunnahrevival.sunnahassistant.analytics.UsageAnalytics
import com.thesunnahrevival.sunnahassistant.analytics.UsageEvent
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository.NextAction
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository.NextActionsData
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

class ResourcesNextActionViewModel(
    private val resourcesNextActionRepository: ResourcesNextActionRepository,
    private val usageAnalytics: UsageAnalytics,
    private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    private val _nextActionsData = MutableStateFlow<NextActionsData?>(null)
    val nextActionsData: StateFlow<NextActionsData?> = _nextActionsData.asStateFlow()

    private var lastQuranPage: Int? = null

    private var loadJob: Job? = null

    var isSheetOpen by mutableStateOf(false)
        private set

    /** Changes when a to-do has been marked as complete, so that the next actions may be different. */
    var markedAsCompleteCount by mutableIntStateOf(0)
        private set

    private val _markedAsComplete = Channel<LocalDate>(Channel.BUFFERED)

    /**
     * Emits once for each to-do that has been marked as complete, with the day that it is for. Waits
     * while nothing collects it.
     */
    val markedAsComplete: Flow<LocalDate> = _markedAsComplete.receiveAsFlow()

    /** Does nothing while the sheet is open. */
    fun openForQuranPage(page: Int) {
        if (isSheetOpen) return
        _nextActionsData.value = null
        lastQuranPage = page
        isSheetOpen = true
        loadJob = viewModelScope.launch { withContext(ioDispatcher) { loadNextActions(page) } }
    }

    fun closeSheet() {
        loadJob?.cancel()
        isSheetOpen = false
    }

    fun markToDoAsComplete(toDoId: Int, date: LocalDate) {
        viewModelScope.launch {
            withContext(ioDispatcher) {
                resourcesNextActionRepository.markToDoAsComplete(toDoId, date)
                lastQuranPage?.let { loadNextActions(it) }
            }
            markedAsCompleteCount++
            _markedAsComplete.send(date)
        }
    }

    private suspend fun loadNextActions(page: Int) {
        val data = resourcesNextActionRepository.getNextActions(page)
        _nextActionsData.value = data
        if (isSheetOpen) data.nextActions.forEach(::onActionShown)
    }

    fun onActionShown(action: NextAction) =
        usageAnalytics.count(UsageEvent.nextAction(Reader.QURAN, action.actionType, isTapped = false))

    fun onActionTapped(action: NextAction) =
        usageAnalytics.count(UsageEvent.nextAction(Reader.QURAN, action.actionType, isTapped = true))
}
