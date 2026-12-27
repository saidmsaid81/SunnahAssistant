package com.thesunnahrevival.sunnahassistant.data.repositories

import android.content.Context
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.utilities.TemplateToDos

/** The to-dos that the app suggests, in the language that it has at the moment. */
interface ToDoTemplateRepository {

    /** By id, each with its icon. */
    fun getTemplates(): Map<Int, Pair<Int, ToDo>>
}

class DefaultToDoTemplateRepository(
    private val applicationContext: Context
) : ToDoTemplateRepository {

    override fun getTemplates(): Map<Int, Pair<Int, ToDo>> =
        TemplateToDos().getTemplateToDos(applicationContext)
}
