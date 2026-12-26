package com.thesunnahrevival.sunnahassistant.viewmodels

import android.app.Application
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.repositories.AdhkaarResourcesNextActionRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository.NextActionsData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ResourcesNextActionViewModel(application: Application) : AndroidViewModel(application) {
    private val resourcesNextActionRepository = ResourcesNextActionRepository.getInstance(getApplication())
    private val adhkaarResourcesNextActionRepository = AdhkaarResourcesNextActionRepository.getInstance(getApplication())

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

    fun onActionUsed() {
        hasUsedAction = true
    }

    fun openForQuranPage(page: Int) = openSheet {
        lastQuranPage = page
        _nextActionsData.value =
            withContext(Dispatchers.IO) { resourcesNextActionRepository.getNextActions(page) }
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

    fun markToDoAsComplete(toDoId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            resourcesNextActionRepository.markToDoAsComplete(toDoId)
            lastQuranPage?.let {
                _nextActionsData.value = resourcesNextActionRepository.getNextActions(it)
            }
            lastAdhkaarChapterId?.let {
                _nextActionsData.value = adhkaarResourcesNextActionRepository.getAdhkaarNextActions(it).first()
            }
            withContext(Dispatchers.Main) {
                markedAsCompleteCount++
                Toast.makeText(getApplication(), R.string.marked_as_complete, Toast.LENGTH_SHORT).show()
            }
        }
    }

}
