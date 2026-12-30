package com.thesunnahrevival.sunnahassistant

import android.app.Application
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import androidx.appcompat.app.AppCompatDelegate
import com.thesunnahrevival.sunnahassistant.data.model.dto.AppLanguage
import com.thesunnahrevival.sunnahassistant.data.repositories.IS_LANGUAGE_APPLIED_BY_ANDROID
import com.thesunnahrevival.sunnahassistant.data.repositories.readChosenLanguage
import com.thesunnahrevival.sunnahassistant.data.repositories.toLocaleList
import com.thesunnahrevival.sunnahassistant.di.appModules
import com.thesunnahrevival.sunnahassistant.utilities.createLocaleContext
import com.thesunnahrevival.sunnahassistant.utilities.withArabicDigits
import org.koin.core.context.startKoin
import java.util.Locale

/**
 * Gives the language of the app to everything that reads text through the application context:
 * notifications, widgets, workers and repositories. Receivers and services have to use that context
 * instead of their own. Before Android 13 only the activities would have the chosen language, and on
 * every version Arabic needs its digits.
 */
class SunnahAssistantApplication : Application() {

    /** Only set before Android 13. Null follows the phone, or the language that Android applies. */
    private var chosenLanguage: AppLanguage? = null

    /** Null when the resources that Android gives are right already. */
    @Volatile
    private var localizedResources: Resources? = null

    override fun onCreate() {
        super.onCreate()
        if (!IS_LANGUAGE_APPLIED_BY_ANDROID) chosenLanguage = readChosenLanguage(this)
        updateResources()
        startKoin { modules(appModules(this@SunnahAssistantApplication)) }
    }

    /** Only for before Android 13. Null follows the phone. */
    fun changeLanguage(language: AppLanguage?) {
        chosenLanguage = language
        // AppCompat takes the phone's languages from here, and sets the default locale to the old one.
        updateResources()
        AppCompatDelegate.setApplicationLocales(language.toLocaleList())
        // What Android itself calls when the language changes.
        onConfigurationChanged(resources.configuration)
    }

    override fun getResources(): Resources = localizedResources ?: super.getResources()

    override fun onConfigurationChanged(newConfig: Configuration) {
        updateResources()
        super.onConfigurationChanged(newConfig)
    }

    private fun updateResources() {
        val androidLocale = super.getResources().configuration.locales[0]
        val locale = (chosenLanguage?.let { Locale(it.tag) } ?: androidLocale).withArabicDigits()
        localizedResources = if (locale == androidLocale) null else createLocaleContext(locale).resources
        // Dates and numbers use the default.
        LocaleList.setDefault(resources.configuration.locales)
    }
}
