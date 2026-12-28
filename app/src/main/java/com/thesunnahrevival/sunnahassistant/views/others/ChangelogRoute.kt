package com.thesunnahrevival.sunnahassistant.views.others

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.thesunnahrevival.sunnahassistant.BuildConfig
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.utilities.openPlayStore
import com.thesunnahrevival.sunnahassistant.viewmodels.SettingsViewModel
import com.thesunnahrevival.sunnahassistant.views.sendFeedbackEmail
import com.thesunnahrevival.sunnahassistant.views.translateLink

@Composable
fun ChangelogRoute(settingsViewModel: SettingsViewModel, onOpenPrivacyPolicy: () -> Unit) {
    val context = LocalContext.current
    AppUpdateEffect(settingsViewModel)

    ChangelogScreen(
        uiState = ChangelogUiState(
            versionLabel = stringResource(R.string.version, BuildConfig.VERSION_NAME)
        ),
        onHelpTranslateClick = { translateLink(context) },
        onSendFeedbackClick = { sendFeedbackEmail(context) },
        onRateAppClick = { openPlayStore(context, context.packageName) },
        onPrivacyPolicyClick = onOpenPrivacyPolicy
    )
}
