package com.thesunnahrevival.sunnahassistant.views.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.NavGraphBuilder
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.di.injectedViewModel
import com.thesunnahrevival.sunnahassistant.utilities.NOTIFICATION_ID
import com.thesunnahrevival.sunnahassistant.viewmodels.BookmarksViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.SurahListViewModel
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader.PageTranslationRoute
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader.QuranBookmarksRoute
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader.QuranReaderRoute
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader.SurahListRoute
import com.thesunnahrevival.sunnahassistant.views.shell.AppTab
import com.thesunnahrevival.sunnahassistant.views.shell.TopBarAction
import com.thesunnahrevival.sunnahassistant.views.shell.TopBarSearch

internal fun NavGraphBuilder.quranScreens(app: AppState) {
    screen(app, Screen.QURAN_READER) {
        // The dock replaces the top bar in the reader.
        Frame(defaultBars().copy(showUpArrow = false, isFullScreen = true)) {
            QuranReaderRoute(
                systemBarHeights = app.appViewModel.systemBarHeights,
                toDoSession = app.toDoSession,
                settingsViewModel = injectedViewModel(),
                session = app.quranSession,
                viewModel = injectedViewModel(),
                ayahTranslationViewModel = injectedViewModel(),
                audioViewModel = injectedViewModel(),
                recitationViewModel = injectedViewModel(),
                findAyahViewModel = injectedViewModel(),
                downloadFileViewModel = injectedViewModel(),
                nextActionViewModel = injectedViewModel(),
                reportMistakeViewModel = injectedViewModel(),
                notificationId = getNumber(NOTIFICATION_ID),
                onOpenPageTranslation = { navigator.open(Screen.PAGE_TRANSLATION) },
                onOpenSurahList = navigator::openOrReturnToSurahList,
                onOpenFontSettings = { navigator.open(Screen.FONT_SETTINGS) },
                onOpenResources = { navigator.openTab(AppTab.RESOURCES) },
                nextActionNavigation = navigator.nextActionNavigation
            )
        }
    }
    screen(app, Screen.SURAH_LIST) {
        val viewModel = injectedViewModel<SurahListViewModel>()
        val bars = defaultBars().copy(
            actions = listOf(
                TopBarAction(R.string.bookmarks, R.drawable.ic_bookmark) {
                    navigator.open(Screen.QURAN_BOOKMARKS)
                }
            ),
            search = TopBarSearch(R.string.search_surah, viewModel::setSearchQuery)
        )
        Frame(bars) {
            SurahListRoute(
                session = app.quranSession,
                viewModel = viewModel,
                downloadFileViewModel = injectedViewModel(),
                onOpenQuranReader = { navigator.replaceQuranReader() }
            )
        }
    }
    screen(app, Screen.QURAN_BOOKMARKS) {
        val viewModel = injectedViewModel<BookmarksViewModel>()
        val search = TopBarSearch(R.string.search_bookmarks, viewModel::setSearchQuery)
        Frame(defaultBars().copy(search = search)) {
            QuranBookmarksRoute(
                session = app.quranSession,
                viewModel = viewModel,
                onOpenQuranReader = { navigator.open(Screen.QURAN_READER) },
                onClose = navigator::close
            )
        }
    }
    screen(app, Screen.PAGE_TRANSLATION) {
        var title by remember { mutableStateOf("") }
        val bars = defaultBars().copy(
            title = title,
            actions = listOf(
                TopBarAction(R.string.font_settings, R.drawable.ic_settings) {
                    navigator.open(Screen.FONT_SETTINGS)
                }
            )
        )
        Frame(bars) {
            PageTranslationRoute(
                settingsViewModel = injectedViewModel(),
                session = app.quranSession,
                viewModel = injectedViewModel(),
                reportMistakeViewModel = injectedViewModel(),
                onTitleChange = { title = it }
            )
        }
    }
}
