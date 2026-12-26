package com.thesunnahrevival.sunnahassistant.views.settings

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import com.thesunnahrevival.sunnahassistant.BuildConfig
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.views.getWebsiteLink
import com.thesunnahrevival.sunnahassistant.views.openLinkOutsideApp
import com.thesunnahrevival.sunnahassistant.views.sendFeedbackEmail

/** The screens that the settings list opens. */
enum class SettingsDestination {
    HIJRI_DATE,
    PRAYER_TIMES,
    CATEGORIES,
    NOTIFICATIONS,
    LAYOUT,
    FONT,
    BACKUP_RESTORE,
    PRIVACY,
    ABOUT,
    CHANGELOG
}

/** In the order of `R.array.settings_lists`. Null is Contact Us, which opens an email instead. */
private val settingsListDestinations = listOf(
    SettingsDestination.HIJRI_DATE,
    SettingsDestination.PRAYER_TIMES,
    SettingsDestination.CATEGORIES,
    SettingsDestination.NOTIFICATIONS,
    SettingsDestination.LAYOUT,
    SettingsDestination.FONT,
    SettingsDestination.BACKUP_RESTORE,
    SettingsDestination.PRIVACY,
    null,
    SettingsDestination.ABOUT,
    SettingsDestination.CHANGELOG
)

@Composable
fun SettingsListRoute(onOpenSettings: (SettingsDestination) -> Unit) {
    val context = LocalContext.current
    SettingsListScreen(
        uiState = SettingsListUiState(
            items = stringArrayResource(R.array.settings_lists).toList(),
            versionLabel = stringResource(R.string.version, BuildConfig.VERSION_NAME)
        ),
        onItemClick = { position ->
            val destination = settingsListDestinations[position]
            if (destination != null) onOpenSettings(destination) else sendFeedbackEmail(context)
        },
        onSocialClick = { channel -> openLinkOutsideApp(context, getSocialLink(context, channel)) }
    )
}

private fun getSocialLink(context: Context, channel: SettingsSocialChannel): String =
    when (channel) {
        SettingsSocialChannel.Website -> getWebsiteLink(context, campaign = "settings_list")
        SettingsSocialChannel.WhatsApp -> "https://whatsapp.com/channel/0029Va5ijm7DOQIV2hEgwu39"
        SettingsSocialChannel.Facebook -> "https://www.facebook.com/thesunnahrevival"
        SettingsSocialChannel.Twitter -> "https://www.twitter.com/thesunahrevival"
        SettingsSocialChannel.Instagram -> "https://www.instagram.com/thesunnahrevival"
        SettingsSocialChannel.Telegram -> "https://t.me/thesunnahrevival"
    }
