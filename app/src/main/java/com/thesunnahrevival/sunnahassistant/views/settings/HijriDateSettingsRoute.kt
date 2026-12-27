package com.thesunnahrevival.sunnahassistant.views.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thesunnahrevival.sunnahassistant.viewmodels.SettingsViewModel
import com.thesunnahrevival.sunnahassistant.views.utilities.rememberLinkOpener

private const val UMM_AL_QURA_INFO_URL = "https://ummulqura.org.sa/en/about-calendar"

@Composable
fun HijriDateSettingsRoute(
    settingsViewModel: SettingsViewModel,
    onOpenWebView: (link: String) -> Unit
) {
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val openLink = rememberLinkOpener(onOpenWebView)

    HijriDateSettingsScreen(
        uiState = HijriDateSettingsUiState(
            isDisplayHijriDate = settings?.isDisplayHijriDate ?: true,
            includeHijriDateInCalendar = settings?.includeHijriDateInCalendar ?: true
        ),
        onDisplayHijriDateChange = { isChecked ->
            settingsViewModel.update { it.copy(isDisplayHijriDate = isChecked) }
        },
        onIncludeHijriDateInCalendarChange = { isChecked ->
            settingsViewModel.update { it.copy(includeHijriDateInCalendar = isChecked) }
        },
        onHijriInfoClick = { openLink(UMM_AL_QURA_INFO_URL) }
    )
}
