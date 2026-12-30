package com.thesunnahrevival.sunnahassistant.utilities

import com.thesunnahrevival.sunnahassistant.data.model.dto.AppLanguage

private const val SUNNAH_ASSISTANT_BASE_LINK =
    "https://play.google.com/store/apps/details?id=com.thesunnahrevival.sunnahassistant"

val SUPPORTED_LOCALES = AppLanguage.entries.map { it.tag }
const val RETRY_AFTER_KEY = "Retry-After"
const val SUPPORT_EMAIL = "apps@thesunnahrevival.com"
const val EXPECTED_USER_AGENT = "SunnahAssistant-Android-App"
const val NOTIFICATION_PERMISSION_REQUESTS_COUNT_KEY = "notification-permission-requests-count"
const val DB_NAME = "SunnahAssistant.db"
const val DB_NAME_TEMP = "SunnahAssistant_temp.db"
const val SHARE = "SHARE"
const val LINK = "link"
const val PREDEFINED_TO_DO_ID = "com.thesunnahrevival.sunnahassistant.utilities.predefinedToDoId"
const val EXTRA_IS_DATA_RESTORED = "com.thesunnahrevival.sunnahassistant.utilities.isDataRestored"
const val MARK_AS_COMPLETE = "com.thesunnahrevival.sunnahassitant.MARK_AS_COMPLETE"
const val DISABLE_NUDGE = "com.thesunnahrevival.sunnahassitant.DISABLE_NUDGE"
const val DISABLE_ALL_NUDGES = "com.thesunnahrevival.sunnahassitant.DISABLE_ALL_NUDGES"
const val SET_REMINDER_FROM_BROWSER =
    "com.thesunnahrevival.sunnahassistant.utilities.SET_REMINDER_FROM_BROWSER"
const val TO_DO_ID = "com.thesunnahrevival.sunnahassitant.TO_DO_ID"
const val NOTIFICATION_TITLE =
    "com.thesunnahrevival.sunnahassistant.utilities.notificationTitle"
const val NOTIFICATION_TEXT =
    "com.thesunnahrevival.sunnahassistant.utilities.notificationText"
const val NOTIFICATION_TONE_URI =
    "com.thesunnahrevival.sunnahassistant.utilities.notificationToneUri"
const val NOTIFICATION_VIBRATE =
    "com.thesunnahrevival.sunnahassistant.utilities.notificationVibrate"
const val NOTIFICATION_CATEGORY =
    "com.thesunnahrevival.sunnahassistant.utilities.notificationCategory"
const val NOTIFICATION_DND_MINUTES =
    "com.thesunnahrevival.sunnahassistant.utilities.dndMinutes"

const val TODO_REMINDER_SCHEDULER_WORK_TAG = "todo_reminder_scheduler_work"

const val TODO_NOTIFICATION_CHANNEL_PREFIX = "ToDo_"
const val PRAYER_NOTIFICATION_CHANNEL_PREFIX = "PrayerTimes_"
const val NUDGE_NOTIFICATION_CHANNEL_ID = "Nudges"

const val DEVELOPER_MESSAGES_CHANNEL_ID = "Developer"

const val LOW_PRIORITY_MAINTENANCE_NOTIFICATION_CHANNEL_ID = "Low Priority Maintenance"

const val TEXT_COLOR = "text_color"

const val THE_SUNNAH_REVIVAL_RSS_FEED = "https://thesunnahrevival.com/category/daily-hadith/feed"

const val DOWNLOADS_NOTIFICATION_CHANNEL_ID = "Downloads"
const val DOWNLOAD_COMPLETE_NOTIFICATION_CHANNEL_ID = "DownloadComplete"
const val QURAN_AUDIO_NOTIFICATION_CHANNEL_ID = "QuranAudio"

const val DOWNLOAD_WORK_TAG = "download_work"

const val PRAYER_TIMES_REMINDERS_ID = -1019700

// Tip IDs
const val TIP_PRAYER_TIME_ALERTS_ID = -900
const val TIP_UNRWA_GAZA_APPEAL_ID = -901
const val TIP_PRCS_PALESTINE_APPEAL_ID = -902
const val TIP_ISLAMIC_RELIEF_GAZA_APPEAL_ID = -903

val DONATION_APPEALS =  listOf(TIP_UNRWA_GAZA_APPEAL_ID, TIP_PRCS_PALESTINE_APPEAL_ID, TIP_ISLAMIC_RELIEF_GAZA_APPEAL_ID)

const val MORNING_ADHKAAR_CHAPTER_ID = 27
const val EVENING_ADHKAAR_CHAPTER_ID = 28
const val BEFORE_SLEEPING_ADHKAAR_CHAPTER_ID = 29

const val PRAYING_DHUHA_ID = -1001
const val READING_MORNING_ADHKAAR_ID = -1002
const val READING_EVENING_ADHKAAR_ID = -1003
const val TAHAJJUD_ID = -1004
const val READING_QURAN_ID = -1005
const val READING_SURATUL_KAHF_ID = -1006
const val FASTING_MONDAYS_THURSDAYS_ID = -1007
const val READING_SURATUL_MULK_ID = -1008
const val READING_ID = -1009
const val READING_SLEEPING_ADHKAAR_ID = -1010
const val EXERCISE_ID = -1011
const val PILL_ID = -1012
const val DRINK_WATER_ID = -1013
const val READING_DAILY_HADITH_ID = -1014

const val QURAN_PAGE_FROM_NOTIFICATION = "quran_page_from_notification"
const val ADHKAAR_CHAPTER_FROM_NOTIFICATION = "chapterId"
const val NOTIFICATION_ID = "notificationId"

const val REQUESTCODEFORUPDATE: Int = 1

const val FIREBASE_NOTIFICATION_ID = -2
const val REQUEST_ALARM_PERMISSION_CODE = -3
const val STICKY_NOTIFICATION_ID = -4
const val REFRESHING_NOTIFICATIONS_ID = -5
const val DOWNLOAD_NOTIFICATION_ID = -6
const val DOWNLOAD_COMPLETE_NOTIFICATION_ID = -7
const val AUDIO_DOWNLOAD_NOTIFICATION_ID = -8
const val QURAN_AUDIO_NOTIFICATION_ID = -9
const val RECITATION_DOWNLOAD_NOTIFICATION_ID = -10
const val RECITATION_READY_NOTIFICATION_ID = -11

fun getSunnahAssistantAppLink(
    utmSource: String = "Sunnah-Assistant-App",
    utmMedium: String = "share",
    utmCampaign: String? = null
): String {
    val baseUrl = SUNNAH_ASSISTANT_BASE_LINK
    val utmParams = mutableListOf<String>()

    utmSource.let { utmParams.add("utm_source=$it") }
    utmMedium.let { utmParams.add("utm_medium=$it") }
    utmCampaign?.let { utmParams.add("utm_campaign=$it") }

    return if (utmParams.isNotEmpty()) {
        "$baseUrl?${utmParams.joinToString("&")}"
    } else {
        baseUrl
    }
}
