package com.thesunnahrevival.sunnahassistant.views.utilities

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle

/** Feature bottom sheets tracked as screen views, matching [Screen.analyticsName]. */
enum class AnalyticsSheet(val analyticsName: String) {
    QURAN_AUDIO("QuranAudioSheet"),
    RECITATION("RecitationSheet"),
    FIND_AYAH("FindAyahSheet"),
    AYAH_TRANSLATION("AyahTranslationSheet"),
    REPORT_MISTAKE("ReportMistakeSheet")
}

/** Provided once at the root in MainActivity so screens and sheets stay pure. */
val LocalScreenTracker = compositionLocalOf<(String) -> Unit> { {} }

/** Logs [name] when the composable opens and again when the app returns to it. */
@Composable
fun TrackScreenView(name: String) {
    val trackScreen = LocalScreenTracker.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(name, lifecycle, trackScreen) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            trackScreen(name)
        }
    }
}
