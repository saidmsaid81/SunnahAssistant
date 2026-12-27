package com.thesunnahrevival.sunnahassistant.data.repositories

import android.content.Context
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.utilities.TemplateToDos
import com.thesunnahrevival.sunnahassistant.utilities.getAutomaticSunnahToDos

/** The to-dos that the app suggests, in the language that it has at the moment. */
interface ToDoTemplateRepository {

    /** By id, each with its icon. */
    fun getTemplates(): Map<Int, Pair<Int, ToDo>>

    /** The ones that are added when prayer alerts are turned on, at times that follow the prayers. */
    fun getAutomaticToDos(settings: AppSettings): List<ToDo>
}

class DefaultToDoTemplateRepository(
    private val applicationContext: Context
) : ToDoTemplateRepository {

    override fun getTemplates(): Map<Int, Pair<Int, ToDo>> =
        TemplateToDos().getTemplateToDos(applicationContext)

    override fun getAutomaticToDos(settings: AppSettings): List<ToDo> =
        getAutomaticSunnahToDos(applicationContext, settings)
}
