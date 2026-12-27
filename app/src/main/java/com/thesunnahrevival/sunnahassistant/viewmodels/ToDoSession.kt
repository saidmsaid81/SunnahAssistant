package com.thesunnahrevival.sunnahassistant.viewmodels

import com.thesunnahrevival.sunnahassistant.data.model.dto.HadithReminder
import com.thesunnahrevival.sunnahassistant.data.model.entity.Frequency
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.data.repositories.StoredNamesRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.ToDoRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.ToDoTemplateRepository
import com.thesunnahrevival.sunnahassistant.utilities.toDoMonth
import com.thesunnahrevival.sunnahassistant.utilities.today
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate

/** Which to-dos the lists show. An empty [category] stands for all of them. */
data class ToDoListFilter(val date: LocalDate, val category: String)

/**
 * What the user is looking at, for the screens that follow each other: Today and Calendar, which
 * show the same day and category, and the many screens that open To-Do Details. It lasts until the
 * app is closed with Back or by Android, and none of it is saved. Use it on the main thread.
 */
class ToDoSession(
    private val toDoRepository: ToDoRepository,
    private val templateRepository: ToDoTemplateRepository,
    private val storedNamesRepository: StoredNamesRepository
) {
    private val _listFilter = MutableStateFlow(ToDoListFilter(date = today(), category = ""))
    val listFilter: StateFlow<ToDoListFilter> = _listFilter.asStateFlow()

    /** What To-Do Details opens with. */
    var selectedToDo: ToDo = createEmptyToDo(today(), storedNamesRepository.uncategorized)
        private set

    /** The day for which [selectedToDo] can be completed or deleted. */
    var selectedDate: LocalDate = listFilter.value.date
        private set

    /** True when [selectedToDo] is a suggestion or needs fixing, so that saving it always counts. */
    var isTemplate = false
        private set

    fun showDate(date: LocalDate) = _listFilter.update { it.copy(date = date) }

    fun showCategory(category: String) = _listFilter.update { it.copy(category = category) }

    /** For when the language of the app has changed. */
    fun translateCategory(language: String) =
        showCategory(storedNamesRepository.translateCategory(listFilter.value.category, language))

    fun selectToDo(
        toDo: ToDo,
        isTemplate: Boolean = false,
        date: LocalDate = listFilter.value.date
    ) {
        selectedToDo = toDo
        selectedDate = date
        this.isTemplate = isTemplate
    }

    /** A new one for the day and category that are shown, if that is one of the saved [categories]. */
    fun selectNewToDo(categories: Set<String>?) {
        val (date, shownCategory) = listFilter.value
        val category = categories?.find { it == shownCategory } ?: storedNamesRepository.uncategorized
        selectToDo(createEmptyToDo(date, category))
    }

    /** Returns false if there is no such template. */
    fun selectTemplate(templateId: Int?): Boolean {
        val template = templateRepository.getTemplates()[templateId]?.second ?: return false
        selectToDo(template, isTemplate = true)
        return true
    }

    /** Like [selectTemplate], but selects the to-do that was already made from it, if any. */
    suspend fun selectToDoFromTemplate(templateId: Int): Boolean {
        val existingToDo = toDoRepository.getToDoById(templateId)?.takeUnless { it.isAutomaticToDo }
            ?: return selectTemplate(templateId)
        selectToDo(existingToDo)
        return true
    }

    /** The to-do that was already made from [reminder], or a new one. Returns false if it has none. */
    suspend fun selectToDoFromHadith(reminder: HadithReminder): Boolean {
        if (reminder.habitId != null) return selectToDoFromTemplate(reminder.habitId)
        val date = reminder.date ?: return false
        val existingToDo = toDoRepository.getOneTimeToDoFlow(reminder.title, date).first()
        if (existingToDo != null) {
            selectToDo(existingToDo, date = date)
        } else {
            val toDo = createEmptyToDo(date, storedNamesRepository.uncategorized)
            selectToDo(toDo.copy(name = reminder.title), isTemplate = true, date = date)
        }
        return true
    }

    private fun createEmptyToDo(date: LocalDate, category: String) = ToDo(
        name = "",
        frequency = Frequency.OneTime,
        category = category,
        day = date.day,
        month = date.toDoMonth,
        year = date.year
    )
}
