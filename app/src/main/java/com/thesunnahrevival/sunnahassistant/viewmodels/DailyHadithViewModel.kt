package com.thesunnahrevival.sunnahassistant.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.*
import com.thesunnahrevival.sunnahassistant.data.model.entity.DailyHadith
import com.thesunnahrevival.sunnahassistant.data.repositories.DailyHadithRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.DailyHadithRepository.DailyHadithFetchingStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DailyHadithViewModel(application: Application) : AndroidViewModel(application) {

    private val mRepository: DailyHadithRepository =
        DailyHadithRepository.getInstance(application)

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

    fun fetchDailyHadith() {
        viewModelScope.launch {
            _isFetching.value = true
            val result = withContext(Dispatchers.IO) { mRepository.fetchDailyHadith() }
            _isFetching.value = false
            _fetchResults.emit(result)
        }
    }
}
