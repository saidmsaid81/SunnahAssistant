package com.thesunnahrevival.sunnahassistant.views.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.NavGraphBuilder
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.di.injectedViewModel
import com.thesunnahrevival.sunnahassistant.utilities.NOTIFICATION_ID
import com.thesunnahrevival.sunnahassistant.viewmodels.AdhkaarBookmarksViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.AdhkaarChapterListViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.SettingsViewModel
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.DailyHadithRoute
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.adhkaar.AdhkaarBookmarksRoute
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.adhkaar.AdhkaarChapterListRoute
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.adhkaar.AdhkaarReaderRoute
import com.thesunnahrevival.sunnahassistant.views.shell.TopBarAction
import com.thesunnahrevival.sunnahassistant.views.shell.TopBarSearch

internal fun NavGraphBuilder.adhkaarScreens(app: AppState) {
    screen(app, Screen.ADHKAAR_CHAPTERS) {
        val viewModel = injectedViewModel<AdhkaarChapterListViewModel>()
        val bars = defaultBars().copy(
            actions = listOf(
                TopBarAction(R.string.bookmarks, R.drawable.ic_bookmark) {
                    navigator.open(Screen.ADHKAAR_BOOKMARKS)
                }
            ),
            search = TopBarSearch(R.string.search_chapter_or_category, viewModel::setSearchQuery)
        )
        Frame(bars) {
            AdhkaarChapterListRoute(
                viewModel = viewModel,
                onOpenChapter = { chapterId -> navigator.openAdhkaarReader(chapterId) }
            )
        }
    }
    screen(app, Screen.ADHKAAR_BOOKMARKS) {
        val viewModel = injectedViewModel<AdhkaarBookmarksViewModel>()
        val search = TopBarSearch(R.string.search_adhkaar_bookmarks, viewModel::setSearchQuery)
        Frame(defaultBars().copy(search = search)) {
            AdhkaarBookmarksRoute(viewModel = viewModel, onOpenItem = navigator::openAdhkaarReader)
        }
    }
    screen(app, Screen.ADHKAAR_READER) {
        val defaultBars = defaultBars()
        var bars by remember { mutableStateOf(defaultBars) }
        Frame(bars) {
            AdhkaarReaderRoute(
                toDoSession = app.toDoSession,
                settingsViewModel = injectedViewModel(),
                quranSession = app.quranSession,
                viewModel = injectedViewModel(),
                reportMistakeViewModel = injectedViewModel(),
                initialChapterId = getNumber(ARG_CHAPTER_ID) ?: 1,
                scrollToItemId = getNumber(ARG_SCROLL_TO_ITEM_ID),
                notificationId = getNumber(NOTIFICATION_ID),
                onTopBarChange = { title, actions, overflowItems ->
                    bars = bars.copy(title = title, actions = actions, overflowItems = overflowItems)
                },
                onOpenFontSettings = { navigator.open(Screen.FONT_SETTINGS) },
                nextActionNavigation = navigator.nextActionNavigation
            )
        }
    }
}

internal fun NavGraphBuilder.dailyHadithScreen(app: AppState) = screen(app, Screen.DAILY_HADITH) {
    val defaultBars = defaultBars()
    var bars by remember { mutableStateOf(defaultBars) }
    val settingsViewModel = injectedViewModel<SettingsViewModel>()
    Frame(bars) {
        DailyHadithRoute(
            toDoSession = app.toDoSession,
            settingsViewModel = settingsViewModel,
            viewModel = injectedViewModel(),
            notificationId = getNumber(NOTIFICATION_ID),
            onTopBarChange = { actions, overflowItems ->
                bars = bars.copy(actions = actions, overflowItems = overflowItems)
            },
            onOpenToDoDetails = { navigator.open(Screen.TO_DO_DETAILS) },
            onRead = { reading ->
                navigator.openReading(reading, settingsViewModel.settings.value?.lastReadPage)
            },
            onOpenWebView = navigator::openWebView
        )
    }
}
