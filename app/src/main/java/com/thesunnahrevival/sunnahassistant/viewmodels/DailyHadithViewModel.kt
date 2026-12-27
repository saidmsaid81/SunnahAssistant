package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.*
import com.thesunnahrevival.sunnahassistant.data.model.dto.HadithReminder
import com.thesunnahrevival.sunnahassistant.data.model.entity.DailyHadith
import com.thesunnahrevival.sunnahassistant.data.repositories.DailyHadithRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.DailyHadithRepository.DailyHadithFetchingStatus
import com.thesunnahrevival.sunnahassistant.data.repositories.ToDoRepository
import com.thesunnahrevival.sunnahassistant.utilities.NetworkManager
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DailyHadithViewModel(
    private val mRepository: DailyHadithRepository,
    private val toDoRepository: ToDoRepository,
    private val networkManager: NetworkManager,
    private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    val isOffline: Boolean
        get() = networkManager.isOffline

    private val _isFetching = MutableStateFlow(false)
    val isFetching = _isFetching.asStateFlow()

    /** The result of each fetch, once. */
    private val _fetchResults = MutableSharedFlow<DailyHadithFetchingStatus>()
    val fetchResults = _fetchResults.asSharedFlow()

    val dailyHadithFlow: Flow<PagingData<DailyHadith>> = Pager(
        PagingConfig(3),
        pagingSourceFactory = {
            mRepository.getDailyHadithFromTheSunnahRevivalBlog()
        }
    ).flow.cachedIn(viewModelScope)

    fun isReminderSet(reminder: HadithReminder): Flow<Boolean> {
        val toDo = when {
            reminder.habitId != null -> toDoRepository.getToDoFlow(reminder.habitId)
            reminder.date != null -> toDoRepository.getOneTimeToDoFlow(reminder.title, reminder.date)
            else -> flowOf(null)
        }
        return toDo.map { it != null && !it.isAutomaticToDo }
    }

    fun fetchDailyHadith() {
        viewModelScope.launch {
            _isFetching.value = true
            val result = withContext(ioDispatcher) { mRepository.fetchDailyHadith() }
            _isFetching.value = false
            _fetchResults.emit(result)
        }
    }
}
