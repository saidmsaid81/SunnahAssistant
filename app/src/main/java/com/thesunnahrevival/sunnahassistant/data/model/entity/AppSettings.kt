package com.thesunnahrevival.sunnahassistant.data.model.entity

import android.net.Uri
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.thesunnahrevival.sunnahassistant.BuildConfig
import com.thesunnahrevival.sunnahassistant.utilities.currentInstant
import java.util.TreeSet
import kotlin.time.Instant

@Entity(tableName = "app_settings")
data class AppSettings(
    @PrimaryKey(autoGenerate = true) var id: Int = 1,
    var formattedAddress: String? = "",
    var latitude: Float = 0F,
    var longitude: Float = 0F,
    @ColumnInfo(name = "method") var calculationMethod: CalculationMethod = CalculationMethod.MUSLIM_WORLD_LEAGUE,
    var asrCalculationMethod: Madhab = Madhab.SHAFI,
    @ColumnInfo(name = "isAutomatic") var isAutomaticPrayerAlertsEnabled: Boolean = false,
    var enablePrayerTimeAlertsFor: BooleanArray = BooleanArray(5) { true },
    var prayerTimeOffsetsInMinutes: IntArray = IntArray(5) { 0 },
    var month: Int = 12,
    var hijriOffSet: Int = 0,
    @ColumnInfo(defaultValue = "2")
    var themeMode: Int = THEME_MODE_FOLLOW_SYSTEM,
    var isFirstLaunch: Boolean = true,
    @ColumnInfo(name = "showNextReminderNotification") var showNextToDoNotification: Boolean = true,
    var showOnBoardingTutorial: Boolean = true,
    var isDisplayHijriDate: Boolean = true,
    var savedSpinnerPosition: Int = 0,
    var isExpandedLayout: Boolean = true,
    var notificationToneUri: Uri? = null,
    var isVibrate: Boolean = false,
    var priority: Int = 3,
    var latitudeAdjustmentMethod: Int = 2,
    var isShowHijriDateWidget: Boolean = true,
    @ColumnInfo(name = "isShowNextReminderWidget") var isShowNextToDoWidget: Boolean = true,
    var isAfterUpdate: Boolean = false,
    var appVersionCode: Int = BuildConfig.VERSION_CODE,
    var appVersion: String = BuildConfig.VERSION_NAME,
    var categories: TreeSet<String>? = null,
    var language: String = "en",
    var doNotDisturbMinutes: Int = 0,
    var useReliableAlarms: Boolean = true,
    var numberOfLaunches: Int = 0,
    var shareAnonymousUsageData: Boolean = true,
    @ColumnInfo(name = "generatePrayerRemindersAfter") var generatePrayerToDosAfter: Instant = currentInstant(),
    var includeHijriDateInCalendar: Boolean = true,
    @ColumnInfo(defaultValue = "0")
    var hideDownloadFilePrompt: Boolean = false,
    @ColumnInfo(name = "lastReadPage",defaultValue = "null")
    var lastReadPage: Int? = null,
    @ColumnInfo(defaultValue = "18")
    var arabicTextFontSize: Int = 18,
    @ColumnInfo(defaultValue = "16")
    var translationTextFontSize: Int = 16,
    @ColumnInfo(defaultValue = "12")
    var footnoteTextFontSize: Int = 12,
    @ColumnInfo(defaultValue = "null")
    var fajrCustomTime: String? = null,
    @ColumnInfo(defaultValue = "null")
    var dhuhrCustomTime: String? = null,
    @ColumnInfo(defaultValue = "null")
    var asrCustomTime: String? = null,
    @ColumnInfo(defaultValue = "null")
    var maghribCustomTime: String? = null,
    @ColumnInfo(defaultValue = "null")
    var ishaCustomTime: String? = null,
    @ColumnInfo(defaultValue = "null")
    var prayerNotificationTone: String? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as AppSettings

        if (id != other.id) return false
        if (formattedAddress != other.formattedAddress) return false
        if (latitude != other.latitude) return false
        if (longitude != other.longitude) return false
        if (calculationMethod != other.calculationMethod) return false
        if (asrCalculationMethod != other.asrCalculationMethod) return false
        if (isAutomaticPrayerAlertsEnabled != other.isAutomaticPrayerAlertsEnabled) return false
        if (!enablePrayerTimeAlertsFor.contentEquals(other.enablePrayerTimeAlertsFor)) return false
        if (!prayerTimeOffsetsInMinutes.contentEquals(other.prayerTimeOffsetsInMinutes)) return false
        if (month != other.month) return false
        if (hijriOffSet != other.hijriOffSet) return false
        if (themeMode != other.themeMode) return false
        if (isFirstLaunch != other.isFirstLaunch) return false
        if (showNextToDoNotification != other.showNextToDoNotification) return false
        if (showOnBoardingTutorial != other.showOnBoardingTutorial) return false
        if (isDisplayHijriDate != other.isDisplayHijriDate) return false
        if (savedSpinnerPosition != other.savedSpinnerPosition) return false
        if (isExpandedLayout != other.isExpandedLayout) return false
        if (notificationToneUri != other.notificationToneUri) return false
        if (isVibrate != other.isVibrate) return false
        if (priority != other.priority) return false
        if (latitudeAdjustmentMethod != other.latitudeAdjustmentMethod) return false
        if (isShowHijriDateWidget != other.isShowHijriDateWidget) return false
        if (isShowNextToDoWidget != other.isShowNextToDoWidget) return false
        if (isAfterUpdate != other.isAfterUpdate) return false
        if (appVersionCode != other.appVersionCode) return false
        if (appVersion != other.appVersion) return false
        if (categories != other.categories) return false
        if (language != other.language) return false
        if (doNotDisturbMinutes != other.doNotDisturbMinutes) return false
        if (useReliableAlarms != other.useReliableAlarms) return false
        if (numberOfLaunches != other.numberOfLaunches) return false
        if (shareAnonymousUsageData != other.shareAnonymousUsageData) return false
        if (generatePrayerToDosAfter != other.generatePrayerToDosAfter) return false
        if (includeHijriDateInCalendar != other.includeHijriDateInCalendar) return false
        if (hideDownloadFilePrompt != other.hideDownloadFilePrompt) return false
        if (lastReadPage != other.lastReadPage) return false
        if (arabicTextFontSize != other.arabicTextFontSize) return false
        if (translationTextFontSize != other.translationTextFontSize) return false
        if (footnoteTextFontSize != other.footnoteTextFontSize) return false
        if (fajrCustomTime != other.fajrCustomTime) return false
        if (dhuhrCustomTime != other.dhuhrCustomTime) return false
        if (asrCustomTime != other.asrCustomTime) return false
        if (maghribCustomTime != other.maghribCustomTime) return false
        if (ishaCustomTime != other.ishaCustomTime) return false
        if (prayerNotificationTone != other.prayerNotificationTone) return false

        return true
    }

    override fun hashCode(): Int {
        var result = id
        result = 31 * result + (formattedAddress?.hashCode() ?: 0)
        result = 31 * result + latitude.hashCode()
        result = 31 * result + longitude.hashCode()
        result = 31 * result + calculationMethod.hashCode()
        result = 31 * result + asrCalculationMethod.hashCode()
        result = 31 * result + isAutomaticPrayerAlertsEnabled.hashCode()
        result = 31 * result + enablePrayerTimeAlertsFor.contentHashCode()
        result = 31 * result + prayerTimeOffsetsInMinutes.contentHashCode()
        result = 31 * result + month
        result = 31 * result + hijriOffSet
        result = 31 * result + themeMode
        result = 31 * result + isFirstLaunch.hashCode()
        result = 31 * result + showNextToDoNotification.hashCode()
        result = 31 * result + showOnBoardingTutorial.hashCode()
        result = 31 * result + isDisplayHijriDate.hashCode()
        result = 31 * result + savedSpinnerPosition
        result = 31 * result + isExpandedLayout.hashCode()
        result = 31 * result + (notificationToneUri?.hashCode() ?: 0)
        result = 31 * result + isVibrate.hashCode()
        result = 31 * result + priority
        result = 31 * result + latitudeAdjustmentMethod
        result = 31 * result + isShowHijriDateWidget.hashCode()
        result = 31 * result + isShowNextToDoWidget.hashCode()
        result = 31 * result + isAfterUpdate.hashCode()
        result = 31 * result + appVersionCode
        result = 31 * result + appVersion.hashCode()
        result = 31 * result + (categories?.hashCode() ?: 0)
        result = 31 * result + language.hashCode()
        result = 31 * result + doNotDisturbMinutes
        result = 31 * result + useReliableAlarms.hashCode()
        result = 31 * result + numberOfLaunches
        result = 31 * result + shareAnonymousUsageData.hashCode()
        result = 31 * result + generatePrayerToDosAfter.hashCode()
        result = 31 * result + includeHijriDateInCalendar.hashCode()
        result = 31 * result + hideDownloadFilePrompt.hashCode()
        result = 31 * result + (lastReadPage?.hashCode() ?: 0)
        result = 31 * result + arabicTextFontSize
        result = 31 * result + translationTextFontSize
        result = 31 * result + footnoteTextFontSize
        result = 31 * result + (fajrCustomTime?.hashCode() ?: 0)
        result = 31 * result + (dhuhrCustomTime?.hashCode() ?: 0)
        result = 31 * result + (asrCustomTime?.hashCode() ?: 0)
        result = 31 * result + (maghribCustomTime?.hashCode() ?: 0)
        result = 31 * result + (ishaCustomTime?.hashCode() ?: 0)
        result = 31 * result + (prayerNotificationTone?.hashCode() ?: 0)
        return result
    }

    companion object {
        const val THEME_MODE_LIGHT = 0
        const val THEME_MODE_DARK = 1
        const val THEME_MODE_FOLLOW_SYSTEM = 2

        const val PRAYER_TONE_MAKKAH_SHORT = "adhan_makkah_short"
        const val PRAYER_TONE_MADINAH_SHORT = "adhan_madinah_short"
    }
}

/** Prayers start with the adhan for people who set them up now. Others keep the sound they know. */
fun AppSettings.withFirstPrayerTone(): AppSettings =
    if (formattedAddress.isNullOrBlank() && prayerNotificationTone == null) {
        copy(prayerNotificationTone = AppSettings.PRAYER_TONE_MAKKAH_SHORT)
    } else {
        this
    }

fun AppSettings.withCategory(name: String): AppSettings =
    copy(categories = TreeSet(categories.orEmpty()).apply { add(name) })

fun AppSettings.withoutCategory(name: String): AppSettings =
    copy(categories = TreeSet(categories.orEmpty()).apply { remove(name) })
