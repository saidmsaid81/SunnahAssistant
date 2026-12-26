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
import com.thesunnahrevival.sunnahassistant.utilities.areNotificationsAllowed
import com.thesunnahrevival.sunnahassistant.viewmodels.AppBannerType
import com.thesunnahrevival.sunnahassistant.viewmodels.SunnahAssistantViewModel
import com.thesunnahrevival.sunnahassistant.views.shareApp
import com.thesunnahrevival.sunnahassistant.views.translateLink
import com.thesunnahrevival.sunnahassistant.views.utilities.rememberLinkOpener
import java.util.Locale

private const val FEEDBACK_FORM_URL = "https://forms.gle/78xZW7hqSE6SS4Ko6"

/** The banner to show, if it is one of [allowedTypes]. */
@Composable
fun rememberAppBanner(
    mainViewModel: SunnahAssistantViewModel,
    allowedTypes: Collection<AppBannerType>,
    onOpenWebView: (link: String) -> Unit
): AppBannerState? {
    val context = LocalContext.current
    val openLink = rememberLinkOpener(onOpenWebView)
    val type by mainViewModel.banner.collectAsState()

    LaunchedEffect(mainViewModel, context) {
        mainViewModel.updateNotificationsBanner(areNotificationsAllowed(context))
    }

    return when (type?.takeIf { it in allowedTypes }) {
        AppBannerType.FIX_NOTIFICATIONS -> AppBannerState(
            message = stringResource(R.string.fix_notifications),
            iconRes = R.drawable.ic_notifications_banner,
            positiveLabel = stringResource(R.string.go_to_settings),
            negativeLabel = stringResource(R.string.don_t_show_this),
            onPositiveClick = {
                openNotificationSettings(context)
                mainViewModel.dismissBanner()
            },
            onNegativeClick = {
                mainViewModel.hideFixNotificationsBanner()
                mainViewModel.dismissBanner()
            }
        )
        AppBannerType.HELP_TRANSLATE -> AppBannerState(
            message = stringResource(R.string.help_translate_app, Locale.getDefault().displayLanguage),
            iconRes = R.drawable.help_translate,
            positiveLabel = stringResource(R.string.translate),
            negativeLabel = stringResource(R.string.dismiss),
            onPositiveClick = {
                translateLink(context)
                mainViewModel.dismissBanner()
            },
            onNegativeClick = mainViewModel::dismissBanner
        )
        AppBannerType.SEND_FEEDBACK -> AppBannerState(
            message = stringResource(R.string.help_improve_app),
            iconRes = R.drawable.feedback,
            positiveLabel = stringResource(R.string.send_feedback),
            negativeLabel = stringResource(R.string.dismiss),
            onPositiveClick = {
                openLink(FEEDBACK_FORM_URL)
                mainViewModel.dismissBanner()
            },
            onNegativeClick = mainViewModel::dismissBanner
        )
        AppBannerType.SHARE_APP -> AppBannerState(
            message = stringResource(R.string.help_us_grow),
            iconRes = R.drawable.social_media,
            positiveLabel = stringResource(R.string.share_app),
            negativeLabel = stringResource(R.string.dismiss),
            onPositiveClick = {
                shareApp(context)
                mainViewModel.dismissBanner()
            },
            onNegativeClick = mainViewModel::dismissBanner
        )
        null -> null
    }
}

private fun openNotificationSettings(context: Context) = context.startActivity(
    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
)
