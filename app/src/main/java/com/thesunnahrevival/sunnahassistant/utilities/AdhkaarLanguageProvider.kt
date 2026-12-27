package com.thesunnahrevival.sunnahassistant.utilities

import android.content.ComponentCallbacks
import android.content.Context
import android.content.res.Configuration
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * The adhkaar exist in Arabic and English. Ask each time, or follow [changes], because the user can
 * switch language.
 */
class AdhkaarLanguageProvider(appLanguages: Flow<String>, private val appLanguage: () -> String) {

    /** The language now, and then each new one. */
    val changes: Flow<String> = appLanguages.map(::toAdhkaarLanguage).distinctUntilChanged()

    fun current(): String = toAdhkaarLanguage(appLanguage())

    private fun toAdhkaarLanguage(language: String) =
        if (language.startsWith(ARABIC, ignoreCase = true)) ARABIC else ENGLISH

    companion object {
        const val ARABIC = "ar"
        private const val ENGLISH = "en"
    }
}

/** The app's language now, and again each time that the configuration changes. */
fun Context.getAppLanguages(): Flow<String> = callbackFlow {
    val callbacks = object : ComponentCallbacks {
        override fun onConfigurationChanged(newConfig: Configuration) {
            trySend(getLocale().language)
        }

        @Deprecated("Required by the interface")
        override fun onLowMemory() = Unit
    }
    applicationContext.registerComponentCallbacks(callbacks)
    trySend(getLocale().language)
    awaitClose { applicationContext.unregisterComponentCallbacks(callbacks) }
}.conflate()
