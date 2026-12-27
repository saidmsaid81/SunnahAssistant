package com.thesunnahrevival.sunnahassistant.views.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.firebase.analytics.FirebaseAnalytics
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.viewmodels.SettingsViewModel

@Composable
fun PrivacySettingsRoute(
    settingsViewModel: SettingsViewModel,
    onOpenPrivacyPolicy: () -> Unit
) {
    val context = LocalContext.current
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val toggleHtml = stringResource(R.string.share_anonymous_usage_data)
    val (toggleTitle, toggleSubtitle) = remember(toggleHtml) { parseUsageDataToggleText(toggleHtml) }

    PrivacySettingsScreen(
        uiState = PrivacySettingsUiState(
            shareAnonymousUsageData = settings?.shareAnonymousUsageData ?: true,
            toggleTitle = toggleTitle,
            toggleSubtitle = toggleSubtitle
        ),
        onShareUsageDataChange = { isChecked ->
            if (settingsViewModel.update { it.copy(shareAnonymousUsageData = isChecked) } != null) {
                FirebaseAnalytics.getInstance(context).setAnalyticsCollectionEnabled(isChecked)
            }
        },
        onReadPrivacyPolicyClick = onOpenPrivacyPolicy
    )
}

private fun parseUsageDataToggleText(html: String): Pair<String, String?> {
    val title = Regex("<b>(.*?)</b>", RegexOption.DOT_MATCHES_ALL).find(html)
    if (title == null) {
        val text = html.replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").trim()
        return text to null
    }
    val subtitle = Regex("<small>(.*?)</small>", RegexOption.DOT_MATCHES_ALL).find(html)
    return title.groupValues[1].trim() to
        subtitle?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }
}
