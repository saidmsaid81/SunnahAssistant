package com.thesunnahrevival.sunnahassistant.data.repositories

import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.utilities.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import java.util.TreeSet

enum class RepeatingToDoDeletion { ONLY_THIS_DATE, FUTURE_REPETITIONS, ALL }

/**
 * Saves what the user does with to-dos on any screen, and keeps the reminders in line with it. It
 * works in [applicationScope], because a screen often closes at the same moment.
 */
class ToDoEditor(
    private val toDoRepository: ToDoRepository,
    private val templateRepository: ToDoTemplateRepository,
    private val storedNamesRepository: StoredNamesRepository,
    private val reminderScheduler: ReminderScheduler,
    private val applicationScope: CoroutineScope
) {
    private val _version = MutableStateFlow(0)

    /** Changes when to-dos are added or deleted. */
    val version: StateFlow<Int> = _version.asStateFlow()

    /** Adds [toDo], or replaces the one with the same id. */
    fun save(toDo: ToDo) = changeToDos { toDoRepository.insertToDo(toDo.withTranslatedCategory()) }

    /** For changes that do not affect the reminders, such as completing it. */
    fun saveCompletion(toDo: ToDo) {
        applicationScope.launch { toDoRepository.updateToDo(toDo) }
    }

    fun delete(toDo: ToDo) = changeToDos { toDoRepository.deleteToDo(toDo) }

    fun deleteAll(toDos: List<ToDo>) = changeToDos { toDoRepository.deleteListOfToDos(toDos) }

    /** [shownDate] is the day for which the user deletes it. */
    fun deleteRepeating(toDo: ToDo, deletion: RepeatingToDoDeletion, shownDate: LocalDate) {
        val date = shownDate.toString()
        when (deletion) {
            RepeatingToDoDeletion.ONLY_THIS_DATE ->
                save(toDo.copy(deletedDates = TreeSet(toDo.deletedDates).apply { add(date) }))
            RepeatingToDoDeletion.FUTURE_REPETITIONS -> save(toDo.copy(endsOnDate = date))
            RepeatingToDoDeletion.ALL -> delete(toDo)
        }
    }

    /** Only changes [savedPrayer], not the same prayer on other days. */
    fun savePrayer(savedPrayer: ToDo, editedPrayer: ToDo) {
        applicationScope.launch {
            toDoRepository.updatePrayerDetails(savedPrayer, editedPrayer)
            reminderScheduler.refresh()
        }
    }

    /** Keeps the suggested to-dos that already exist. */
    fun addAutomaticToDos(settings: AppSettings) = changeToDos {
        templateRepository.getAutomaticToDos(settings)
            .filter { toDoRepository.getToDoById(it.id) == null }
            .forEach { toDoRepository.insertToDo(it.withTranslatedCategory()) }
    }

    fun moveToUncategorized(deletedCategories: Collection<String>) {
        applicationScope.launch {
            val uncategorized = storedNamesRepository.uncategorized
            deletedCategories.forEach { toDoRepository.updateCategory(it, uncategorized) }
        }
    }

    private fun changeToDos(change: suspend () -> Unit) {
        applicationScope.launch {
            change()
            _version.update { it + 1 }
            reminderScheduler.refresh()
        }
    }

    /** A form or Undo from before a language change still has the old name. */
    private fun ToDo.withTranslatedCategory(): ToDo {
        val savedCategory = category ?: return this
        val language = storedNamesRepository.currentLanguage
        val translatedCategory = storedNamesRepository.translateCategory(savedCategory, language)
        return if (translatedCategory == savedCategory) this else copy(category = translatedCategory)
    }
}
