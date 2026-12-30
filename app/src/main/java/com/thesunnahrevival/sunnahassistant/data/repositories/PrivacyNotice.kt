package com.thesunnahrevival.sunnahassistant.data.repositories

import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private const val NOTICE_KEY = "privacy-policy-3.0-notice"
private const val POLICY_UPDATED = 1
private const val SHARING_TURNED_OFF = 2
private const val CLOSED = 3

enum class PrivacyNoticeType { POLICY_UPDATED, SHARING_TURNED_OFF }

/**
 * Tells people who used an earlier version about the new privacy policy. Sharing usage data used to
 * be on from the start, so it is turned off where it needs a clear yes.
 */
class PrivacyNotice(
    private val flagRepository: FlagRepository,
    private val settingsRepository: SettingsRepository,
    private val canSuggestSharing: () -> Boolean,
    private val applicationScope: CoroutineScope
) {
    /** Known before the flag has been saved. */
    private val isClosed = MutableStateFlow(false)

    /** Null if there is nothing to tell. */
    val due: Flow<PrivacyNoticeType?> = combine(
        flagRepository.getIntFlagFlow(NOTICE_KEY),
        isClosed,
        settingsRepository.settings
    ) { flag, isClosed, settings ->
        when {
            isClosed -> null
            flag == POLICY_UPDATED -> PrivacyNoticeType.POLICY_UPDATED
            flag == SHARING_TURNED_OFF ->
                // The user may have turned it on again in the settings.
                if (settings?.shareAnonymousUsageData == true) PrivacyNoticeType.POLICY_UPDATED
                else PrivacyNoticeType.SHARING_TURNED_OFF
            else -> null
        }
    }.distinctUntilChanged()

    /** Call it before anything is shared. Returns whether it has turned sharing off. */
    suspend fun prepare(settings: AppSettings): Boolean {
        if (settings.isFirstLaunch || flagRepository.getIntFlag(NOTICE_KEY) != null) return false

        val turnsSharingOff = settings.shareAnonymousUsageData && !canSuggestSharing()
        if (turnsSharingOff) settingsRepository.update { it.copy(shareAnonymousUsageData = false) }
        flagRepository.setFlag(NOTICE_KEY, if (turnsSharingOff) SHARING_TURNED_OFF else POLICY_UPDATED)
        return turnsSharingOff
    }

    /** Also for new users, who make their choice on the Welcome screen. */
    fun close() {
        isClosed.value = true
        applicationScope.launch { flagRepository.setFlag(NOTICE_KEY, CLOSED) }
    }
}
