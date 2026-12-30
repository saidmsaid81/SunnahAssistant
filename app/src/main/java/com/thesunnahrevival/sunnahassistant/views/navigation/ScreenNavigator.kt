package com.thesunnahrevival.sunnahassistant.views.navigation

import android.content.Intent
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import com.thesunnahrevival.sunnahassistant.data.model.dto.AppDestination
import com.thesunnahrevival.sunnahassistant.data.model.dto.FeedbackKind
import com.thesunnahrevival.sunnahassistant.data.model.dto.FeedbackTopic
import com.thesunnahrevival.sunnahassistant.data.model.dto.HabitReading
import com.thesunnahrevival.sunnahassistant.data.model.dto.QuranFeature
import com.thesunnahrevival.sunnahassistant.utilities.NOTIFICATION_ID
import com.thesunnahrevival.sunnahassistant.utilities.NotificationTarget
import com.thesunnahrevival.sunnahassistant.utilities.QURAN_PAGE_FROM_NOTIFICATION
import com.thesunnahrevival.sunnahassistant.utilities.TO_DO_ID
import com.thesunnahrevival.sunnahassistant.viewmodels.BackupRestoreViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.FeedbackFormViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.QuranReaderViewModel
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.NextActionNavigation
import com.thesunnahrevival.sunnahassistant.views.shell.AppTab

/**
 * Where the screen of [entry] can go. It does nothing once another screen is open, so a fast second
 * tap neither opens a screen twice nor closes the one below.
 */
internal class ScreenNavigator(
    private val navController: NavController,
    private val entry: NavBackStackEntry
) {
    val nextActionNavigation = NextActionNavigation(
        onOpenToDoDetails = { open(Screen.TO_DO_DETAILS) },
        onOpenQuranPage = ::replaceQuranReader,
        onOpenAdhkaarChapter = { chapterId -> openAdhkaarReader(chapterId) },
        onOpenWebView = ::openWebView
    )

    fun open(screen: Screen) = ifShown { navigate(screen.route()) }

    fun open(destination: AppDestination) = open(destination.screen)

    fun openTab(tab: AppTab) = ifShown { openTab(tab) }

    fun openWebView(link: String, predefinedToDoId: Int? = null) =
        ifShown { openWebView(link, predefinedToDoId) }

    fun openFeedback(kind: FeedbackKind? = null, topic: FeedbackTopic? = null) = ifShown {
        navigate(feedbackRoute(kind, topic))
    }

    /** Goes back to the form if the ideas were opened there. Back then leads to what is below them. */
    fun replaceIdeasWithFeedback() = ifShown {
        if (!popBackStack(Screen.FEEDBACK.pattern, inclusive = false)) {
            navigate(feedbackRoute(FeedbackKind.IDEA, topic = null)) {
                popUpTo(Screen.FEEDBACK_IDEAS.pattern) { inclusive = true }
            }
        }
    }

    private fun feedbackRoute(kind: FeedbackKind?, topic: FeedbackTopic?) = Screen.FEEDBACK.route(
        FeedbackFormViewModel.ARG_KIND to kind?.code,
        FeedbackFormViewModel.ARG_TOPIC to topic?.code
    )

    /** Replaces a reader that is already open instead of stacking another one. */
    fun replaceQuranReader(page: Int? = null) = ifShown {
        navigate(Screen.QURAN_READER.route(QURAN_PAGE_FROM_NOTIFICATION to page)) {
            popUpTo(Screen.QURAN_READER.pattern) { inclusive = true }
        }
    }

    /** Opens the reader with the sheet of [feature]. Back then leads to Today. */
    fun tryQuranFeature(feature: QuranFeature, lastReadPage: Int?) = ifShown {
        val route = Screen.QURAN_READER.route(
            QURAN_PAGE_FROM_NOTIFICATION to (lastReadPage ?: 1),
            QuranReaderViewModel.ARG_FEATURE to feature.name
        )
        navigateAboveToday(route)
    }

    /** Back then leads to Today. */
    fun openChangelogAboveToday() = ifShown { navigateAboveToday(Screen.CHANGELOG.route()) }

    /** Goes back to the list of surahs if it is open, so that they do not stack up. */
    fun openOrReturnToSurahList() = ifShown {
        if (!popBackStack(Screen.SURAH_LIST.pattern, inclusive = false)) {
            navigate(Screen.SURAH_LIST.route())
        }
    }

    /** Scrolls to [itemId], if given. */
    fun openAdhkaarReader(chapterId: Int, itemId: Int? = null) = ifShown {
        navigate(
            Screen.ADHKAAR_READER.route(ARG_CHAPTER_ID to chapterId, ARG_SCROLL_TO_ITEM_ID to itemId)
        )
    }

    /** The Quran opens at its first page if there is no [lastReadPage] yet. */
    fun openReading(reading: HabitReading, lastReadPage: Int?) = when (reading) {
        is HabitReading.QuranPage -> replaceQuranReader(reading.page)
        HabitReading.LastReadQuranPage -> replaceQuranReader(lastReadPage ?: 1)
        is HabitReading.AdhkaarChapter -> openAdhkaarReader(reading.chapterId)
        HabitReading.DailyHadith -> open(Screen.DAILY_HADITH)
    }

    /** Back then leads to where the prayer setup was opened. */
    fun replacePrayerSetupWithHabits() = ifShown {
        navigate(Screen.HABITS.route()) {
            popUpTo(Screen.PRAYER_SETUP.pattern) { inclusive = true }
        }
    }

    fun returnToToday() = ifShown { popBackStack(Screen.TODAY.pattern, inclusive = false) }

    fun close() = ifShown { popBackStack() }

    private inline fun ifShown(navigate: NavController.() -> Unit) {
        if (navController.currentBackStackEntry?.id == entry.id) navController.navigate()
    }
}

internal val NavDestination.screen: Screen?
    get() = Screen.entries.find { it.pattern == route }

internal val NavController.currentScreen: Screen?
    get() = currentDestination?.screen

/** Every tab opens fresh, with only Today below it. */
internal fun NavController.openTab(tab: AppTab) = navigate(tab.screen.route()) {
    popUpTo(Screen.TODAY.pattern) { inclusive = tab == AppTab.TODAY }
}

internal fun NavController.openWebView(link: String, predefinedToDoId: Int?) = navigate(
    Screen.WEB_VIEW.route(ARG_LINK to link, ARG_PREDEFINED_TO_DO_ID to predefinedToDoId)
)

/** Shows that the restore, after which the app was restarted, has worked. */
internal fun NavController.openRestoredBackup() =
    navigate(Screen.BACKUP_RESTORE.route(BackupRestoreViewModel.ARG_IS_DATA_RESTORED to true))

/** [intent] is one from `createNotificationPendingIntent`. */
internal fun NavController.openFromNotification(target: NotificationTarget, intent: Intent) {
    fun number(name: String): Int? = intent.getIntExtra(name, NO_NUMBER).takeIf { it != NO_NUMBER }
    val notificationId = NOTIFICATION_ID to number(NOTIFICATION_ID)

    when (target) {
        NotificationTarget.SNOOZE_OPTIONS -> openSnoozeOptions(intent.getIntExtra(TO_DO_ID, 0))
        NotificationTarget.QURAN_READER -> navigateAboveToday(
            Screen.QURAN_READER.route(
                QURAN_PAGE_FROM_NOTIFICATION to number(QURAN_PAGE_FROM_NOTIFICATION),
                notificationId
            )
        )
        NotificationTarget.ADHKAAR_READER -> number(ARG_CHAPTER_ID)?.let { chapterId ->
            navigateAboveToday(
                Screen.ADHKAAR_READER.route(ARG_CHAPTER_ID to chapterId, notificationId)
            )
        }
        NotificationTarget.DAILY_HADITH ->
            navigateAboveToday(Screen.DAILY_HADITH.route(notificationId))
        NotificationTarget.SURAH_LIST -> navigateAboveToday(Screen.SURAH_LIST.route())
        NotificationTarget.RESOURCES -> openTab(AppTab.RESOURCES)
    }
}

/** Back then leads to Today, whatever was open when the notification was tapped. */
private fun NavController.navigateAboveToday(route: String) =
    navigate(route) { popUpTo(Screen.TODAY.pattern) }
