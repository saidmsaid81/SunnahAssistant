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
import org.koin.core.context.startKoin
import java.util.Locale

/**
 * Before Android 13, AppCompat gives only the activities the language chosen for the app. This class
 * then gives it to everything that reads text through the application context: notifications, widgets,
 * workers and repositories. Receivers and services have to use that context instead of their own.
 */
class SunnahAssistantApplication : Application() {

    /** In the language chosen for the app. Null if it is the phone's, or if Android applies it. */
    @Volatile
    private var resourcesInAppLanguage: Resources? = null

    override fun onCreate() {
        super.onCreate()
        if (!IS_LANGUAGE_APPLIED_BY_ANDROID) {
            readChosenLanguage(this)?.let {
                resourcesInAppLanguage = createResources(it)
                updateDefaultLocale()
            }
        }
        startKoin { modules(appModules(this@SunnahAssistantApplication)) }
    }

    /** Only for before Android 13. Null follows the phone. */
    fun changeLanguage(language: AppLanguage?) {
        // AppCompat takes the phone's languages from here, and sets the default locale to the old one.
        resourcesInAppLanguage = language?.let(::createResources)
        AppCompatDelegate.setApplicationLocales(language.toLocaleList())
        // What Android itself calls when the language changes.
        onConfigurationChanged(resources.configuration)
    }

    override fun getResources(): Resources = resourcesInAppLanguage ?: super.getResources()

    override fun onConfigurationChanged(newConfig: Configuration) {
        if (!IS_LANGUAGE_APPLIED_BY_ANDROID) updateDefaultLocale()
        super.onConfigurationChanged(newConfig)
    }

    /** Only the language is set, so that the rest, such as dark mode, still follows the phone. */
    private fun createResources(language: AppLanguage): Resources {
        val configuration = Configuration().apply {
            setLocale(Locale(language.tag))
            fontScale = 0f // Not set. Android 7 starts with 1.
        }
        return createConfigurationContext(configuration).resources
    }

    /** Dates and numbers use it. */
    private fun updateDefaultLocale() = LocaleList.setDefault(resources.configuration.locales)
}
