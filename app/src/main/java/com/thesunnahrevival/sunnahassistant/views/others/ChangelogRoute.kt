package com.thesunnahrevival.sunnahassistant.views.others

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import com.thesunnahrevival.sunnahassistant.BuildConfig
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.utilities.openPlayStore
import com.thesunnahrevival.sunnahassistant.viewmodels.SunnahAssistantViewModel
import com.thesunnahrevival.sunnahassistant.views.sendFeedbackEmail
import com.thesunnahrevival.sunnahassistant.views.translateLink
import com.thesunnahrevival.sunnahassistant.views.utilities.rememberSettingsState
import java.util.TreeSet

@Composable
fun ChangelogRoute(mainViewModel: SunnahAssistantViewModel, onOpenPrivacyPolicy: () -> Unit) {
    val context = LocalContext.current
    val settings = rememberSettingsState(mainViewModel)
    val defaultCategories = stringArrayResource(R.array.categories)

    val isAppUpdated = settings.value?.isFromOtherAppVersion() == true
    LaunchedEffect(isAppUpdated) {
        if (!isAppUpdated) return@LaunchedEffect
        settings.update {
            it.copy(
                appVersion = BuildConfig.VERSION_NAME,
                appVersionCode = BuildConfig.VERSION_CODE,
                categories = it.categories?.let { saved -> TreeSet(saved + defaultCategories) }
            )
        }
    }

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

private fun AppSettings.isFromOtherAppVersion(): Boolean =
    appVersionCode < BuildConfig.VERSION_CODE || appVersion != BuildConfig.VERSION_NAME
