package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.data.repositories.ToDoEditor
import com.thesunnahrevival.sunnahassistant.data.repositories.ToDoRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** To-dos without a real date, which older versions of the app could save. */
class MalformedToDosViewModel(
    toDoRepository: ToDoRepository,
    private val toDoEditor: ToDoEditor
) : ViewModel() {

    /** Null until they have been read. */
    val malformedToDos: StateFlow<List<ToDo>?> = toDoRepository.getMalformedToDos().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    fun delete(toDo: ToDo) = toDoEditor.delete(toDo)

    /** Also works when the screen has closed, because Undo stays after deleting the last one. */
    fun undoDelete(toDo: ToDo) = toDoEditor.save(toDo)

    fun deleteAll() = toDoEditor.deleteAll(malformedToDos.value.orEmpty())
}
