package com.thesunnahrevival.sunnahassistant.views.settings

import androidx.compose.runtime.Composable
import com.thesunnahrevival.sunnahassistant.viewmodels.SunnahAssistantViewModel
import com.thesunnahrevival.sunnahassistant.views.utilities.rememberLinkOpener
import com.thesunnahrevival.sunnahassistant.views.utilities.rememberSettingsState

private const val UMM_AL_QURA_INFO_URL = "https://ummulqura.org.sa/en/about-calendar"

@Composable
fun HijriDateSettingsRoute(
    mainViewModel: SunnahAssistantViewModel,
    onOpenWebView: (link: String) -> Unit
) {
    val settings = rememberSettingsState(mainViewModel)
    val openLink = rememberLinkOpener(onOpenWebView)

    HijriDateSettingsScreen(
        uiState = HijriDateSettingsUiState(
            isDisplayHijriDate = settings.value?.isDisplayHijriDate ?: true,
            includeHijriDateInCalendar = settings.value?.includeHijriDateInCalendar ?: true
        ),
        onDisplayHijriDateChange = { isChecked ->
            settings.update { it.copy(isDisplayHijriDate = isChecked) }
        },
        onIncludeHijriDateInCalendarChange = { isChecked ->
            settings.update { it.copy(includeHijriDateInCalendar = isChecked) }
        },
        onHijriInfoClick = { openLink(UMM_AL_QURA_INFO_URL) }
    )
}
