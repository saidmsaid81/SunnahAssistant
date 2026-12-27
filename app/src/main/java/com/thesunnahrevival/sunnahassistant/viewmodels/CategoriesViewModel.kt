package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.lifecycle.ViewModel
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.model.entity.withCategory
import com.thesunnahrevival.sunnahassistant.data.model.entity.withoutCategory
import com.thesunnahrevival.sunnahassistant.data.repositories.SettingsRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.ToDoEditor
import kotlinx.coroutines.flow.StateFlow

class CategoriesViewModel(
    private val settingsRepository: SettingsRepository,
    private val toDoEditor: ToDoEditor
) : ViewModel() {

    /** Null until the settings have been read. */
    val settings: StateFlow<AppSettings?> = settingsRepository.settings

    /** Their to-dos have not been moved yet, because Undo can still bring the category back. */
    private val deletedCategories = mutableSetOf<String>()

    /** Also for undoing [delete]. */
    fun add(category: String) {
        deletedCategories.remove(category)
        settingsRepository.update { it.withCategory(category) }
    }

    /** Returns false if the settings have not been read yet. */
    fun delete(category: String): Boolean {
        settingsRepository.update { it.withoutCategory(category) } ?: return false
        deletedCategories.add(category)
        return true
    }

    /** Call it when the user leaves, which ends Undo. */
    fun moveToDosOfDeletedCategories() {
        toDoEditor.moveToUncategorized(deletedCategories.toList())
        deletedCategories.clear()
    }
}
