package com.thesunnahrevival.sunnahassistant.views.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.navigation.fragment.findNavController
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import com.thesunnahrevival.sunnahassistant.views.MainActivity
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment

class PrivacySettingsFragment : SunnahAssistantFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        super.onCreateView(inflater, container, savedInstanceState)

        val (toggleTitle, toggleSubtitle) = parseUsageDataToggleText(
            getString(R.string.share_anonymous_usage_data)
        )

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val settings by mainActivityViewModel.getSettings().observeAsState()
                LaunchedEffect(settings) {
                    if (settings != null) {
                        mainActivityViewModel.settingsValue = settings
                    }
                }

                SunnahAssistantTheme {
                    PrivacySettingsScreen(
                        uiState = PrivacySettingsUiState(
                            shareAnonymousUsageData = settings?.shareAnonymousUsageData ?: true,
                            toggleTitle = toggleTitle,
                            toggleSubtitle = toggleSubtitle
                        ),
                        onShareUsageDataChange = { isChecked ->
                            val currentSettings = settings ?: mainActivityViewModel.settingsValue ?: return@PrivacySettingsScreen
                            (activity as? MainActivity)?.firebaseAnalytics
                                ?.setAnalyticsCollectionEnabled(isChecked)
                            val updated = currentSettings.copy(shareAnonymousUsageData = isChecked)
                            mainActivityViewModel.settingsValue = updated
                            mainActivityViewModel.updateSettings(updated)
                        },
                        onReadPrivacyPolicyClick = {
                            findNavController().navigate(R.id.privacyPolicyFragment)
                        }
                    )
                }
            }
        }
    }

    private fun parseUsageDataToggleText(rawHtml: String): Pair<String, String?> {
        val titleMatch = Regex("<b>(.*?)</b>", RegexOption.DOT_MATCHES_ALL).find(rawHtml)
        val subtitleMatch = Regex("<small>(.*?)</small>", RegexOption.DOT_MATCHES_ALL).find(rawHtml)
        if (titleMatch != null) {
            val title = titleMatch.groupValues[1].trim()
            val subtitle = subtitleMatch?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }
            return title to subtitle
        }
        val stripped = rawHtml.replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").trim()
        return stripped to null
    }
}