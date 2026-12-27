package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.data.repositories.ToDoRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.ToDoTemplateRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class TipsViewModel(
    toDoRepository: ToDoRepository,
    private val templateRepository: ToDoTemplateRepository
) : ViewModel() {

    /** The templates that the user already has as a to-do. Null until they have been read. */
    val addedTemplateIds: StateFlow<List<Int>?> = toDoRepository.getAddedTemplateIds().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    /** Each with its icon. */
    fun getTemplates(): Collection<Pair<Int, ToDo>> = templateRepository.getTemplates().values
}
