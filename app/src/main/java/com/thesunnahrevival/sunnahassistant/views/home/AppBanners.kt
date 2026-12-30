package com.thesunnahrevival.sunnahassistant.views.home

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.AppDestination
import com.thesunnahrevival.sunnahassistant.utilities.areNotificationsAllowed
import com.thesunnahrevival.sunnahassistant.viewmodels.AppBannerType
import com.thesunnahrevival.sunnahassistant.viewmodels.AppViewModel
import com.thesunnahrevival.sunnahassistant.views.shareApp
import com.thesunnahrevival.sunnahassistant.views.translateLink
import java.util.Locale

/** The banner to show, if it is one of [allowedTypes]. */
@Composable
fun rememberAppBanner(
    appViewModel: AppViewModel,
    allowedTypes: Collection<AppBannerType>,
    onNavigate: (AppDestination) -> Unit
): AppBannerState? {
    val context = LocalContext.current
    val type by appViewModel.banner.collectAsState()

    LaunchedEffect(appViewModel, context) {
        appViewModel.updateNotificationsBanner(areNotificationsAllowed(context))
    }

    return when (type?.takeIf { it in allowedTypes }) {
        AppBannerType.PRIVACY_POLICY_UPDATED -> AppBannerState(
            message = stringResource(R.string.privacy_policy_updated),
            iconRes = R.drawable.ic_privacy_banner,
            positiveLabel = stringResource(R.string.read_it),
            negativeLabel = stringResource(R.string.dismiss),
            onPositiveClick = {
                onNavigate(AppDestination.PRIVACY_POLICY)
                appViewModel.closePrivacyNotice()
            },
            onNegativeClick = appViewModel::closePrivacyNotice
        )
        AppBannerType.SHARING_TURNED_OFF -> AppBannerState(
            message = stringResource(R.string.privacy_policy_updated_sharing_off),
            iconRes = R.drawable.ic_privacy_banner,
            positiveLabel = stringResource(R.string.privacy_settings),
            negativeLabel = stringResource(R.string.dismiss),
            onPositiveClick = {
                onNavigate(AppDestination.PRIVACY_SETTINGS)
                appViewModel.closePrivacyNotice()
            },
            onNegativeClick = appViewModel::closePrivacyNotice
        )
        AppBannerType.FIX_NOTIFICATIONS -> AppBannerState(
            message = stringResource(R.string.fix_notifications),
            iconRes = R.drawable.ic_notifications_banner,
            positiveLabel = stringResource(R.string.go_to_settings),
            negativeLabel = stringResource(R.string.don_t_show_this),
            onPositiveClick = {
                openNotificationSettings(context)
                appViewModel.dismissBanner()
            },
            onNegativeClick = appViewModel::hideNotificationsBannerForever
        )
        AppBannerType.HELP_TRANSLATE -> AppBannerState(
            message = stringResource(R.string.help_translate_app, Locale.getDefault().displayLanguage),
            iconRes = R.drawable.help_translate,
            positiveLabel = stringResource(R.string.translate),
            negativeLabel = stringResource(R.string.dismiss),
            onPositiveClick = {
                translateLink(context)
                appViewModel.dismissBanner()
            },
            onNegativeClick = appViewModel::dismissBanner
        )
        AppBannerType.SHARE_APP -> AppBannerState(
            message = stringResource(R.string.help_us_grow),
            iconRes = R.drawable.social_media,
            positiveLabel = stringResource(R.string.share_app),
            negativeLabel = stringResource(R.string.dismiss),
            onPositiveClick = {
                shareApp(context)
                appViewModel.dismissBanner()
            },
            onNegativeClick = appViewModel::dismissBanner
        )
        null -> null
    }
}

private fun openNotificationSettings(context: Context) = context.startActivity(
    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
)
