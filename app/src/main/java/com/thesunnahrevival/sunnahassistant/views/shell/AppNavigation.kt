package com.thesunnahrevival.sunnahassistant.views.shell

import android.os.Bundle
import androidx.annotation.IdRes
import androidx.core.os.bundleOf
import androidx.navigation.NavController
import androidx.navigation.NavOptions
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.AppDestination
import com.thesunnahrevival.sunnahassistant.utilities.NOTIFICATION_ID
import com.thesunnahrevival.sunnahassistant.utilities.PREDEFINED_TO_DO_ID
import com.thesunnahrevival.sunnahassistant.utilities.QURAN_PAGE_FROM_NOTIFICATION
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.NextActionNavigation

fun NavController.open(destination: AppDestination) = navigate(destination.navigationId)

fun NavController.openWebView(link: String, predefinedToDoId: Int? = null) {
    val arguments = Bundle().apply {
        putString("link", link)
        if (predefinedToDoId != null) putInt(PREDEFINED_TO_DO_ID, predefinedToDoId)
    }
    navigate(R.id.webviewFragment, arguments)
}

/** Replaces a reader that is already open instead of stacking another one. */
fun NavController.replaceQuranReader(page: Int? = null) = navigate(
    R.id.quranReaderFragment,
    page?.let { bundleOf(QURAN_PAGE_FROM_NOTIFICATION to it) },
    NavOptions.Builder().setPopUpTo(R.id.quranReaderFragment, inclusive = true).build()
)

/** Goes back to the list of surahs if it is open, so that they do not stack up. */
fun NavController.openOrReturnToSurahList() {
    if (!popBackStack(R.id.surahList, inclusive = false)) navigate(R.id.surahList)
}

/** Scrolls to [itemId], if given. */
fun NavController.openAdhkaarReader(chapterId: Int, itemId: Int? = null) {
    val arguments = bundleOf("chapterId" to chapterId)
    if (itemId != null) arguments.putInt("scrollToItemId", itemId)
    navigate(R.id.adhkaarReaderFragment, arguments)
}

/** The notification that opened a screen, or null. */
fun Bundle.getNotificationId(): Int? = getInt(NOTIFICATION_ID, -1).takeIf { it != -1 }

fun NavController.nextActionNavigation() = NextActionNavigation(
    onOpenToDoDetails = { open(AppDestination.TO_DO_DETAILS) },
    onOpenQuranPage = { page -> replaceQuranReader(page) },
    onOpenAdhkaarChapter = { chapterId -> openAdhkaarReader(chapterId) },
    onOpenWebView = ::openWebView
)

@get:IdRes
private val AppDestination.navigationId: Int
    get() = when (this) {
        AppDestination.TO_DO_DETAILS -> R.id.toDoDetailsFragment
        AppDestination.MALFORMED_TO_DOS -> R.id.resolveMalformedToDosFragment
        AppDestination.WELCOME -> R.id.welcomeFragment
        AppDestination.CHANGELOG -> R.id.changelogFragment
        AppDestination.PRAYER_TIME_SETTINGS -> R.id.prayerTimeSettingsFragment
        AppDestination.FONT_SETTINGS -> R.id.fontSettingsFragment
        AppDestination.RESOURCES -> R.id.resourcesFragment
        AppDestination.QURAN_READER -> R.id.quranReaderFragment
        AppDestination.SURAH_LIST -> R.id.surahList
        AppDestination.QURAN_BOOKMARKS -> R.id.bookmarksFragment
        AppDestination.PAGE_TRANSLATION -> R.id.pageTranslationFragment
        AppDestination.DAILY_HADITH -> R.id.dailyHadithFragment
        AppDestination.ADHKAAR_CHAPTERS -> R.id.adhkaarChaptersList
        AppDestination.ADHKAAR_BOOKMARKS -> R.id.adhkaarBookmarksFragment
    }
