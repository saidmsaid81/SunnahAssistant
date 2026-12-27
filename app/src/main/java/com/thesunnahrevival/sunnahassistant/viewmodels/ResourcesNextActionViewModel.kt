package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesunnahrevival.sunnahassistant.data.repositories.AdhkaarResourcesNextActionRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository.NextActionsData
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

class ResourcesNextActionViewModel(
    private val resourcesNextActionRepository: ResourcesNextActionRepository,
    private val adhkaarResourcesNextActionRepository: AdhkaarResourcesNextActionRepository,
    private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    private val _nextActionsData = MutableStateFlow<NextActionsData?>(null)
    val nextActionsData: StateFlow<NextActionsData?> = _nextActionsData.asStateFlow()

    private var lastQuranPage: Int? = null
    private var lastAdhkaarChapterId: Int? = null

    private var loadJob: Job? = null

    var isSheetOpen by mutableStateOf(false)
        private set

    /** The only action of a sheet runs by itself, but not after another one was tapped. */
    var hasUsedAction = false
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

    fun onActionUsed() {
        hasUsedAction = true
    }

    fun openForQuranPage(page: Int) = openSheet {
        lastQuranPage = page
        _nextActionsData.value =
            withContext(ioDispatcher) { resourcesNextActionRepository.getNextActions(page) }
    }

    fun openForAdhkaarChapter(chapterId: Int) = openSheet {
        lastAdhkaarChapterId = chapterId
        adhkaarResourcesNextActionRepository.getAdhkaarNextActions(chapterId).collect {
            _nextActionsData.value = it
        }
    }

    /** Does nothing while the sheet is open. */
    private fun openSheet(loadNextActions: suspend () -> Unit) {
        if (isSheetOpen) return
        // The sheet must not act on what the last one showed.
        lastQuranPage = null
        lastAdhkaarChapterId = null
        _nextActionsData.value = null
        hasUsedAction = false
        isSheetOpen = true
        loadJob = viewModelScope.launch { loadNextActions() }
    }

    fun closeSheet() {
        loadJob?.cancel()
        isSheetOpen = false
    }

    fun markToDoAsComplete(toDoId: Int, date: LocalDate) {
        viewModelScope.launch {
            withContext(ioDispatcher) {
                resourcesNextActionRepository.markToDoAsComplete(toDoId, date)
                reloadNextActions()
            }
            markedAsCompleteCount++
            _markedAsComplete.send(date)
        }
    }

    private suspend fun reloadNextActions() {
        lastQuranPage?.let {
            _nextActionsData.value = resourcesNextActionRepository.getNextActions(it)
        }
        lastAdhkaarChapterId?.let {
            _nextActionsData.value = adhkaarResourcesNextActionRepository.getAdhkaarNextActions(it).first()
        }
    }
}
