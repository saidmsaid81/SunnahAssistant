package com.thesunnahrevival.sunnahassistant.views.shell

import android.os.Bundle
import androidx.annotation.IdRes
import androidx.navigation.NavController
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.AppDestination
import com.thesunnahrevival.sunnahassistant.utilities.PREDEFINED_TO_DO_ID

fun NavController.open(destination: AppDestination) = navigate(destination.navigationId)

fun NavController.openWebView(link: String, predefinedToDoId: Int? = null) {
    val arguments = Bundle().apply {
        putString("link", link)
        if (predefinedToDoId != null) putInt(PREDEFINED_TO_DO_ID, predefinedToDoId)
    }
    navigate(R.id.webviewFragment, arguments)
}

@get:IdRes
private val AppDestination.navigationId: Int
    get() = when (this) {
        AppDestination.TO_DO_DETAILS -> R.id.toDoDetailsFragment
        AppDestination.MALFORMED_TO_DOS -> R.id.resolveMalformedToDosFragment
        AppDestination.WELCOME -> R.id.welcomeFragment
        AppDestination.CHANGELOG -> R.id.changelogFragment
        AppDestination.PRAYER_TIME_SETTINGS -> R.id.prayerTimeSettingsFragment
        AppDestination.QURAN_READER -> R.id.quranReaderFragment
        AppDestination.SURAH_LIST -> R.id.surahList
        AppDestination.QURAN_BOOKMARKS -> R.id.bookmarksFragment
        AppDestination.DAILY_HADITH -> R.id.dailyHadithFragment
        AppDestination.ADHKAAR_CHAPTERS -> R.id.adhkaarChaptersList
        AppDestination.ADHKAAR_BOOKMARKS -> R.id.adhkaarBookmarksFragment
    }
