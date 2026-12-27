package com.thesunnahrevival.sunnahassistant.data.repositories

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.ArrayRes
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.utilities.SUPPORTED_LOCALES
import com.thesunnahrevival.sunnahassistant.utilities.getLocale
import java.util.Locale
import java.util.TreeSet

/**
 * The default categories and the prayer names. They are stored as text with every to-do, so they
 * have to be translated when the language of the app changes.
 */
interface StoredNamesRepository {

    val currentLanguage: String

    /** The category of to-dos that have no other. It cannot be deleted. */
    val uncategorized: String

    fun isStoredInOtherLanguage(settings: AppSettings, language: String): Boolean

    /** Translates the names in all saved to-dos. */
    suspend fun translateToDos(language: String)

    fun translateCategories(categories: Set<String>, language: String): TreeSet<String>

    /** Returns [category] itself if it is in [language] already, or made by the user. */
    fun translateCategory(category: String, language: String): String
}

class DefaultStoredNamesRepository(
    private val applicationContext: Context,
    private val toDoRepository: ToDoRepository
) : StoredNamesRepository {

    override val currentLanguage: String
        get() = getLocale().language

    override val uncategorized: String
        get() = applicationContext.resources.getStringArray(R.array.categories)[0]

    /**
     * The stored language alone is not enough to go by: older versions could save it without the
     * categories, or with the categories of both languages.
     */
    override fun isStoredInOtherLanguage(settings: AppSettings, language: String): Boolean {
        val categories = settings.categories.orEmpty()
        return settings.language != language ||
            !categories.containsAll(getRequiredCategories(language)) ||
            categories.any { it in getCategoryTranslations(language) }
    }

    override suspend fun translateToDos(language: String) {
        for (oldLanguage in SUPPORTED_LOCALES.filter { it != language }) {
            toDoRepository.updatePrayerNames(
                getStringArray(R.array.prayer_names, oldLanguage),
                getStringArray(R.array.prayer_names, language)
            )
        }
        getCategoryTranslations(language).forEach { (old, new) -> toDoRepository.updateCategory(old, new) }
    }

    override fun translateCategories(categories: Set<String>, language: String): TreeSet<String> {
        val translations = getCategoryTranslations(language)
        return categories.mapTo(TreeSet(getRequiredCategories(language))) { translations[it] ?: it }
    }

    override fun translateCategory(category: String, language: String): String =
        getCategoryTranslations(language)[category] ?: category

    /** "Uncategorized" and "Prayer", which cannot be deleted. */
    private fun getRequiredCategories(language: String): List<String> =
        getStringArray(R.array.categories, language).let { listOf(it[0], it[2]) }

    /** From the default categories in the other languages to the ones in [language]. */
    private fun getCategoryTranslations(language: String): Map<String, String> {
        val categories = getStringArray(R.array.categories, language)
        return SUPPORTED_LOCALES.filter { it != language }
            .flatMap { getStringArray(R.array.categories, it).zip(categories) }
            .toMap()
    }

    private fun getStringArray(@ArrayRes id: Int, language: String): Array<String> {
        val configuration = Configuration(applicationContext.resources.configuration)
        configuration.setLocale(Locale(language))
        return applicationContext.createConfigurationContext(configuration).resources.getStringArray(id)
    }
}
