package com.thesunnahrevival.sunnahassistant.data.repositories

import android.content.Context
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.app.LocaleManagerCompat
import androidx.core.os.LocaleListCompat
import com.thesunnahrevival.sunnahassistant.SunnahAssistantApplication
import com.thesunnahrevival.sunnahassistant.data.model.dto.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The language that the user chose for the app. Null follows the phone. */
interface AppLanguageRepository {

    val chosenLanguage: StateFlow<AppLanguage?>

    fun choose(language: AppLanguage?)

    /** Call it when the user comes back, because the phone's settings can change the language too. */
    fun refresh()
}

/** From Android 13 the phone keeps the choice, and before that AppCompat does. */
class DefaultAppLanguageRepository(
    private val application: SunnahAssistantApplication
) : AppLanguageRepository {

    private val _chosenLanguage = MutableStateFlow(readChosenLanguage(application))
    override val chosenLanguage: StateFlow<AppLanguage?> = _chosenLanguage.asStateFlow()

    override fun choose(language: AppLanguage?) {
        if (IS_LANGUAGE_APPLIED_BY_ANDROID) {
            AppCompatDelegate.setApplicationLocales(language.toLocaleList())
        } else {
            application.changeLanguage(language)
        }
        _chosenLanguage.value = language
    }

    override fun refresh() {
        // AppCompat saves a choice a little later, so reading it back could give the old one.
        if (IS_LANGUAGE_APPLIED_BY_ANDROID) _chosenLanguage.value = readChosenLanguage(application)
    }
}

/** Older versions of Android do not know that an app can have its own language. */
val IS_LANGUAGE_APPLIED_BY_ANDROID = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

/** Reads a file before Android 13. */
fun readChosenLanguage(context: Context): AppLanguage? =
    LocaleManagerCompat.getApplicationLocales(context)[0]?.let { AppLanguage.of(it.language) }

fun AppLanguage?.toLocaleList(): LocaleListCompat = LocaleListCompat.forLanguageTags(this?.tag)
