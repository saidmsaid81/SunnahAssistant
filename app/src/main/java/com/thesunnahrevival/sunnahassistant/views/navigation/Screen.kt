package com.thesunnahrevival.sunnahassistant.views.navigation

import android.net.Uri
import androidx.annotation.StringRes
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.AppDestination
import com.thesunnahrevival.sunnahassistant.utilities.ADHKAAR_CHAPTER_FROM_NOTIFICATION
import com.thesunnahrevival.sunnahassistant.utilities.NOTIFICATION_ID
import com.thesunnahrevival.sunnahassistant.utilities.QURAN_PAGE_FROM_NOTIFICATION
import com.thesunnahrevival.sunnahassistant.viewmodels.BackupRestoreViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.FeedbackFormViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.QuranReaderViewModel
import com.thesunnahrevival.sunnahassistant.views.settings.SettingsDestination
import com.thesunnahrevival.sunnahassistant.views.shell.AppTab

internal const val ARG_LINK = "link"
internal const val ARG_PREDEFINED_TO_DO_ID = "predefinedToDoId"
internal const val ARG_CHAPTER_ID = ADHKAAR_CHAPTER_FROM_NOTIFICATION
internal const val ARG_SCROLL_TO_ITEM_ID = "scrollToItemId"

/** Stands for an optional number that was not given, because these cannot be null. */
internal const val NO_NUMBER = -1

/**
 * Every screen of the app. [title] is null when it is only known once the screen is open.
 * [analyticsName] is the class name that the screen had as a Fragment, and must never change:
 * Firebase would count it as a new screen.
 */
internal enum class Screen(
    private val path: String,
    val analyticsName: String,
    @StringRes val title: Int?,
    val arguments: List<NamedNavArgument> = emptyList()
) {
    TODAY("today", "TodayFragment", R.string.app_name),
    CALENDAR("calendar", "CalendarFragment", R.string.app_name),
    TIPS("tips", "TipsFragment", R.string.app_name),
    RESOURCES("resources", "ResourcesFragment", R.string.app_name),
    TO_DO_DETAILS("to_do_details", "ToDoDetailsFragment", null),
    MALFORMED_TO_DOS(
        "malformed_to_dos", "ResolveMalformedToDosFragment", R.string.resolve_malformed_to_dos
    ),
    PRAYER_SETUP("prayer_setup", "PrayerSetupScreen", R.string.prayer_times),
    HABITS("habits", "HabitsScreen", R.string.sunnah_habits),

    WELCOME("welcome", "WelcomeFragment", R.string.app_name),
    CHANGELOG("changelog", "ChangelogFragment", R.string.what_s_new),
    NEW_FEATURES("new_features", "NewFeaturesScreen", R.string.what_s_new),
    ABOUT("about", "AboutAppFragment", R.string.about_app),
    PRIVACY_POLICY("privacy_policy", "PrivacyPolicyFragment", R.string.read_privacy_policy),
    TERMS("terms", "TermsScreen", R.string.terms_of_use),
    WEB_VIEW(
        "web_view", "WebViewFragment", R.string.developers_messages,
        listOf(
            navArgument(ARG_LINK) { type = NavType.StringType },
            optionalNumber(ARG_PREDEFINED_TO_DO_ID)
        )
    ),

    FEEDBACK(
        "feedback", "FeedbackScreen", R.string.send_feedback,
        listOf(optionalText(FeedbackFormViewModel.ARG_KIND), optionalText(FeedbackFormViewModel.ARG_TOPIC))
    ),
    FEEDBACK_IDEAS("feedback_ideas", "FeedbackIdeasScreen", R.string.feedback_ideas),

    SETTINGS("settings", "SettingsListFragment", R.string.settings),
    HIJRI_DATE_SETTINGS(
        "hijri_date_settings", "HijriDateSettingsFragment", R.string.hijri_date_settings
    ),
    PRAYER_TIME_SETTINGS(
        "prayer_time_settings", "PrayerTimeSettingsFragment", R.string.prayer_time_settings
    ),
    CATEGORIES("categories", "CustomizeCategoriesFragment", R.string.customize_categories),
    NOTIFICATION_SETTINGS(
        "notification_settings", "NotificationSettingsFragment", R.string.notification_settings
    ),
    LAYOUT_SETTINGS(
        "layout_settings", "LayoutSettingsFragment", R.string.layout_and_theme_settings
    ),
    FONT_SETTINGS("font_settings", "FontSettingsFragment", R.string.font_settings),
    PRIVACY_SETTINGS("privacy_settings", "PrivacySettingsFragment", R.string.privacy_settings),
    USAGE_COUNTS("usage_counts", "UsageCountsScreen", R.string.usage_data_what_we_count),
    BACKUP_RESTORE(
        "backup_restore", "BackupRestoreFragment", R.string.backup_restore_data,
        listOf(
            navArgument(BackupRestoreViewModel.ARG_IS_DATA_RESTORED) {
                type = NavType.BoolType
                defaultValue = false
            }
        )
    ),

    QURAN_READER(
        "quran_reader", "QuranReaderFragment", R.string.quran,
        // QuranReaderViewModel reads the page and the feature by these names.
        listOf(
            optionalNumber(QURAN_PAGE_FROM_NOTIFICATION),
            optionalNumber(NOTIFICATION_ID),
            navArgument(QuranReaderViewModel.ARG_FEATURE) {
                type = NavType.StringType
                nullable = true
            }
        )
    ),
    SURAH_LIST("surah_list", "SurahListFragment", R.string.quran),
    QURAN_BOOKMARKS("quran_bookmarks", "QuranBookmarksFragment", R.string.bookmarks),
    PAGE_TRANSLATION("page_translation", "PageTranslationFragment", null),
    ADHKAAR_CHAPTERS("adhkaar_chapters", "AdhkaarChapterListFragment", R.string.adhkaar),
    ADHKAAR_BOOKMARKS("adhkaar_bookmarks", "AdhkaarBookmarksFragment", R.string.bookmarks),
    ADHKAAR_READER(
        "adhkaar_reader", "AdhkaarReaderFragment", R.string.adhkaar,
        listOf(
            navArgument(ARG_CHAPTER_ID) { type = NavType.IntType },
            optionalNumber(ARG_SCROLL_TO_ITEM_ID),
            optionalNumber(NOTIFICATION_ID)
        )
    ),
    DAILY_HADITH(
        "daily_hadith", "DailyHadithFragment", R.string.daily_hadith,
        listOf(optionalNumber(NOTIFICATION_ID))
    );

    /** Names this screen in the navigation graph, whatever its arguments are. */
    val pattern: String = buildRoute(path, arguments.map { it.name to "{${it.name}}" })

    /** Opens this screen with [values]; those that are null keep their default. */
    fun route(vararg values: Pair<String, Any?>): String = buildRoute(
        path,
        values.mapNotNull { (name, value) -> value?.let { name to Uri.encode(it.toString()) } }
    )
}

private fun buildRoute(path: String, values: List<Pair<String, String>>): String =
    if (values.isEmpty()) {
        path
    } else {
        values.joinToString(prefix = "$path?", separator = "&") { (name, value) -> "$name=$value" }
    }

private fun optionalNumber(name: String) = navArgument(name) {
    type = NavType.IntType
    defaultValue = NO_NUMBER
}

private fun optionalText(name: String) = navArgument(name) {
    type = NavType.StringType
    nullable = true
    defaultValue = null
}

internal val AppTab.screen: Screen
    get() = when (this) {
        AppTab.TODAY -> Screen.TODAY
        AppTab.CALENDAR -> Screen.CALENDAR
        AppTab.TIPS -> Screen.TIPS
        AppTab.RESOURCES -> Screen.RESOURCES
    }

internal val AppDestination.screen: Screen
    get() = when (this) {
        AppDestination.TO_DO_DETAILS -> Screen.TO_DO_DETAILS
        AppDestination.MALFORMED_TO_DOS -> Screen.MALFORMED_TO_DOS
        AppDestination.WELCOME -> Screen.WELCOME
        AppDestination.CHANGELOG -> Screen.CHANGELOG
        AppDestination.NEW_FEATURES -> Screen.NEW_FEATURES
        AppDestination.PRAYER_SETUP -> Screen.PRAYER_SETUP
        AppDestination.HABITS -> Screen.HABITS
        AppDestination.RESOURCES -> Screen.RESOURCES
        AppDestination.SURAH_LIST -> Screen.SURAH_LIST
        AppDestination.QURAN_READER -> Screen.QURAN_READER
        AppDestination.QURAN_BOOKMARKS -> Screen.QURAN_BOOKMARKS
        AppDestination.DAILY_HADITH -> Screen.DAILY_HADITH
        AppDestination.ADHKAAR_CHAPTERS -> Screen.ADHKAAR_CHAPTERS
        AppDestination.ADHKAAR_BOOKMARKS -> Screen.ADHKAAR_BOOKMARKS
        AppDestination.PRIVACY_POLICY -> Screen.PRIVACY_POLICY
        AppDestination.PRIVACY_SETTINGS -> Screen.PRIVACY_SETTINGS
    }

internal val SettingsDestination.screen: Screen
    get() = when (this) {
        SettingsDestination.HIJRI_DATE -> Screen.HIJRI_DATE_SETTINGS
        SettingsDestination.PRAYER_TIMES -> Screen.PRAYER_TIME_SETTINGS
        SettingsDestination.CATEGORIES -> Screen.CATEGORIES
        SettingsDestination.NOTIFICATIONS -> Screen.NOTIFICATION_SETTINGS
        SettingsDestination.LAYOUT -> Screen.LAYOUT_SETTINGS
        SettingsDestination.FONT -> Screen.FONT_SETTINGS
        SettingsDestination.BACKUP_RESTORE -> Screen.BACKUP_RESTORE
        SettingsDestination.PRIVACY -> Screen.PRIVACY_SETTINGS
        SettingsDestination.ABOUT -> Screen.ABOUT
        SettingsDestination.CHANGELOG -> Screen.CHANGELOG
    }
