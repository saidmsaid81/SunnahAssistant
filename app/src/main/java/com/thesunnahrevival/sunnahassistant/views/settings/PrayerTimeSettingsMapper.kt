package com.thesunnahrevival.sunnahassistant.views.settings

import android.content.res.Resources
import android.net.Uri
import android.os.Build
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.utilities.extractNumber
import com.thesunnahrevival.sunnahassistant.utilities.getFormattedOffset
import java.time.LocalTime
import java.util.Locale

private const val LEGACY_MAKKAH_FULL = "adhan_makkah_full"
private const val LEGACY_MADINAH_FULL = "adhan_madinah_full"
private const val PRAYER_COUNT = 5

/** The options of [PrayerTimeSettingsScreen], in the order in which it shows them. */
const val AUTOMATIC_TIME_OPTION = 0
const val CUSTOM_OFFSET_OPTION = 5
private const val NO_NOTIFICATION_OPTION = 0
private val offsetByNotifyOption = mapOf(1 to 0, 2 to -5, 3 to -15, 4 to -30)

enum class AdhanTone(val key: String, val rawRes: Int, val label: Int) {
    MAKKAH(AppSettings.PRAYER_TONE_MAKKAH_SHORT, R.raw.adhan_makkah_short, R.string.adhan_makkah_short),
    MADINAH(AppSettings.PRAYER_TONE_MADINAH_SHORT, R.raw.adhan_madinah_short, R.string.adhan_madinah_short)
}

/** The adhan used for prayer notifications, or null if it is a sound of the phone. */
val AppSettings.adhanTone: AdhanTone?
    get() = when (prayerNotificationTone) {
        AppSettings.PRAYER_TONE_MAKKAH_SHORT, LEGACY_MAKKAH_FULL -> AdhanTone.MAKKAH
        AppSettings.PRAYER_TONE_MADINAH_SHORT, LEGACY_MADINAH_FULL -> AdhanTone.MADINAH
        else -> null
    }

/** The phone sound to select in the picker: the general one until prayers have their own. */
val AppSettings.prayerRingtoneUri: Uri?
    get() = prayerNotificationTone
        ?.takeIf { it.isNotEmpty() && adhanTone == null }
        ?.let(Uri::parse)
        ?: notificationToneUri

fun AppSettings.getPrayerCustomTime(prayerIndex: Int): LocalTime? =
    getPrayerCustomTimeText(prayerIndex)?.let { runCatching { LocalTime.parse(it) }.getOrNull() }

private fun AppSettings.getPrayerCustomTimeText(prayerIndex: Int): String? = when (prayerIndex) {
    0 -> fajrCustomTime
    1 -> dhuhrCustomTime
    2 -> asrCustomTime
    3 -> maghribCustomTime
    4 -> ishaCustomTime
    else -> null
}

/** A null [time] goes back to the calculated time. */
fun AppSettings.withPrayerCustomTime(prayerIndex: Int, time: LocalTime?): AppSettings {
    val text = time?.let { "%02d:%02d".format(Locale.ENGLISH, it.hour, it.minute) }
    return when (prayerIndex) {
        0 -> copy(fajrCustomTime = text)
        1 -> copy(dhuhrCustomTime = text)
        2 -> copy(asrCustomTime = text)
        3 -> copy(maghribCustomTime = text)
        4 -> copy(ishaCustomTime = text)
        else -> this
    }
}

/** For every option except [CUSTOM_OFFSET_OPTION], which needs [withPrayerOffset]. */
fun AppSettings.withPrayerNotifyOption(prayerIndex: Int, optionIndex: Int): AppSettings {
    if (optionIndex != NO_NOTIFICATION_OPTION) {
        return withPrayerOffset(prayerIndex, offsetByNotifyOption[optionIndex] ?: return this)
    }
    if (prayerIndex !in enablePrayerTimeAlertsFor.indices) return this
    return copy(
        enablePrayerTimeAlertsFor = enablePrayerTimeAlertsFor.copyOf().also { it[prayerIndex] = false }
    )
}

/** Also turns the notification of that prayer on. */
fun AppSettings.withPrayerOffset(prayerIndex: Int, offsetInMinutes: Int): AppSettings {
    if (prayerIndex !in enablePrayerTimeAlertsFor.indices ||
        prayerIndex !in prayerTimeOffsetsInMinutes.indices
    ) return this
    return copy(
        enablePrayerTimeAlertsFor = enablePrayerTimeAlertsFor.copyOf().also { it[prayerIndex] = true },
        prayerTimeOffsetsInMinutes = prayerTimeOffsetsInMinutes.copyOf()
            .also { it[prayerIndex] = offsetInMinutes }
    )
}

/** Turns [AppSettings] into what [PrayerTimeSettingsScreen] shows. */
class PrayerTimeSettingsMapper(private val resources: Resources) {
    private val prayerNames = resources.getStringArray(R.array.prayer_names)
    private val beforeAndAfterLabels = resources.getStringArray(R.array.offset_options)
    private val notifyOptions = resources.getStringArray(R.array.notify_options).toList()
    private val timeModeOptions = resources.getStringArray(R.array.prayer_time_mode_options).toList()
    private val calculationMethodOptions = resources.getStringArray(R.array.calculation_methods).toList()
    private val asrMethodOptions = resources.getStringArray(R.array.asr_juristic_method).toList()
    private val highLatitudeOptions = resources.getStringArray(R.array.latitude_options).toList()
    private val doNotDisturbOptions = resources.getStringArray(R.array.do_not_disturb_minutes).toList()

    fun getDoNotDisturbMinutes(optionIndex: Int): Int =
        doNotDisturbOptions.getOrNull(optionIndex)?.extractNumber() ?: 0

    fun toUiState(
        settings: AppSettings?,
        prayerNotificationToneLabel: String,
        isDndPolicyGranted: Boolean,
        showToneDialog: Boolean
    ): PrayerTimeSettingsUiState {
        val address = settings?.formattedAddress
        val doNotDisturbMinutes = settings?.doNotDisturbMinutes ?: 0
        return PrayerTimeSettingsUiState(
            isAutomaticPrayerAlertsEnabled = settings?.isAutomaticPrayerAlertsEnabled ?: false,
            hasValidLocation = !address.isNullOrBlank(),
            locationLabel = address?.takeIf { it.isNotBlank() }
                ?: resources.getString(R.string.location_cannot_be_empty),
            calculationMethodOptions = calculationMethodOptions,
            selectedCalculationMethodIndex =
                (settings?.calculationMethod?.ordinal ?: 0).coerceIn(calculationMethodOptions.indices),
            asrMethodOptions = asrMethodOptions,
            selectedAsrMethodIndex =
                (settings?.asrCalculationMethod?.ordinal ?: 0).coerceIn(asrMethodOptions.indices),
            highLatitudeOptions = highLatitudeOptions,
            selectedHighLatitudeIndex =
                (settings?.latitudeAdjustmentMethod ?: 2).coerceIn(highLatitudeOptions.indices),
            prayerNotificationToneLabel = prayerNotificationToneLabel,
            selectedToneOptionIndex = settings?.adhanTone?.ordinal ?: AdhanTone.entries.size,
            timeModeOptions = timeModeOptions,
            notifyOptions = notifyOptions,
            prayers = List(PRAYER_COUNT) { index -> toPrayerConfig(settings, index) },
            showDoNotDisturb = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M,
            doNotDisturbValueLabel = resources.getString(R.string.dnd_minutes, doNotDisturbMinutes),
            doNotDisturbOptions = doNotDisturbOptions,
            selectedDoNotDisturbIndex = doNotDisturbOptions
                .indexOfFirst { it.extractNumber() == doNotDisturbMinutes }
                .coerceAtLeast(0),
            isDndPolicyGranted = isDndPolicyGranted,
            showToneDialog = showToneDialog
        )
    }

    private fun toPrayerConfig(settings: AppSettings?, prayerIndex: Int): PrayerConfigUiModel {
        val customTime = settings?.getPrayerCustomTimeText(prayerIndex)
        val isEnabled = settings?.enablePrayerTimeAlertsFor?.getOrNull(prayerIndex) ?: true
        val offset = settings?.prayerTimeOffsetsInMinutes?.getOrNull(prayerIndex) ?: 0
        return PrayerConfigUiModel(
            index = prayerIndex,
            prayerName = prayerNames.getOrElse(prayerIndex) { "" },
            isCustomTimeMode = customTime != null,
            customTime = customTime,
            notificationValueLabel = if (isEnabled) {
                getFormattedOffset(
                    offset,
                    beforeAndAfterLabels,
                    resources.getString(R.string.hours),
                    resources.getString(R.string.minutes),
                    notifyOptions.getOrElse(1) { "" }
                )
            } else {
                resources.getString(R.string.no_notification)
            },
            selectedNotifyOptionIndex = if (isEnabled) {
                offsetByNotifyOption.entries.find { it.value == offset }?.key ?: CUSTOM_OFFSET_OPTION
            } else {
                NO_NOTIFICATION_OPTION
            }
        )
    }
}
