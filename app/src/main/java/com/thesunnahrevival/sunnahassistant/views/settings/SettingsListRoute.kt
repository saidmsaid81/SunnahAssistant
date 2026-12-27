package com.thesunnahrevival.sunnahassistant.views.settings

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import com.thesunnahrevival.sunnahassistant.BuildConfig
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.viewmodels.SettingsListViewModel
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

private sealed interface SettingsListItem {
    data class Open(val destination: SettingsDestination) : SettingsListItem
    data object SwipePractice : SettingsListItem
    data object ContactUs : SettingsListItem
}

/** In the order of `R.array.settings_lists`. */
private val settingsListItems = listOf(
    SettingsListItem.Open(SettingsDestination.HIJRI_DATE),
    SettingsListItem.Open(SettingsDestination.PRAYER_TIMES),
    SettingsListItem.Open(SettingsDestination.CATEGORIES),
    SettingsListItem.Open(SettingsDestination.NOTIFICATIONS),
    SettingsListItem.Open(SettingsDestination.LAYOUT),
    SettingsListItem.Open(SettingsDestination.FONT),
    SettingsListItem.Open(SettingsDestination.BACKUP_RESTORE),
    SettingsListItem.Open(SettingsDestination.PRIVACY),
    SettingsListItem.SwipePractice,
    SettingsListItem.ContactUs,
    SettingsListItem.Open(SettingsDestination.ABOUT),
    SettingsListItem.Open(SettingsDestination.CHANGELOG)
)

@Composable
fun SettingsListRoute(
    viewModel: SettingsListViewModel,
    onOpenSettings: (SettingsDestination) -> Unit,
    onOpenToday: () -> Unit
) {
    val context = LocalContext.current
    SettingsListScreen(
        uiState = SettingsListUiState(
            items = stringArrayResource(R.array.settings_lists).toList(),
            versionLabel = stringResource(R.string.version, BuildConfig.VERSION_NAME)
        ),
        onItemClick = { position ->
            when (val item = settingsListItems[position]) {
                is SettingsListItem.Open -> onOpenSettings(item.destination)
                SettingsListItem.ContactUs -> sendFeedbackEmail(context)
                SettingsListItem.SwipePractice -> {
                    viewModel.restartSwipePractice()
                    onOpenToday()
                }
            }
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
