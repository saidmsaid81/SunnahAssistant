package com.thesunnahrevival.sunnahassistant.views.settings

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import com.thesunnahrevival.sunnahassistant.utilities.InAppBrowser
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment
import java.net.MalformedURLException

private const val UMM_AL_QURA_INFO_URL =
    "https://en.wikipedia.org/wiki/Islamic_calendar#Saudi_Arabia's_Umm_al-Qura_calendar"

class HijriDateSettingsFragment : SunnahAssistantFragment() {

    private var inAppBrowser: InAppBrowser? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        super.onCreateView(inflater, container, savedInstanceState)
        inAppBrowser = InAppBrowser(requireContext(), lifecycleScope)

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
                    HijriDateSettingsScreen(
                        uiState = HijriDateSettingsUiState(
                            isDisplayHijriDate = settings?.isDisplayHijriDate ?: true,
                            includeHijriDateInCalendar = settings?.includeHijriDateInCalendar ?: true
                        ),
                        onDisplayHijriDateChange = { isChecked ->
                            val currentSettings = settings ?: mainActivityViewModel.settingsValue ?: return@HijriDateSettingsScreen
                            val updated = currentSettings.copy(isDisplayHijriDate = isChecked)
                            mainActivityViewModel.settingsValue = updated
                            mainActivityViewModel.updateSettings(updated)
                        },
                        onIncludeHijriDateInCalendarChange = { isChecked ->
                            val currentSettings = settings ?: mainActivityViewModel.settingsValue ?: return@HijriDateSettingsScreen
                            val updated = currentSettings.copy(includeHijriDateInCalendar = isChecked)
                            mainActivityViewModel.settingsValue = updated
                            mainActivityViewModel.updateSettings(updated)
                        },
                        onHijriInfoClick = { openHijriInfo() }
                    )
                }
            }
        }
    }

    private fun openHijriInfo() {
        try {
            inAppBrowser?.launchInAppBrowser(
                UMM_AL_QURA_INFO_URL,
                findNavController(),
                false
            )
        } catch (exception: MalformedURLException) {
            Log.e("MalformedURLException", exception.message.toString())
            Toast.makeText(
                requireContext(),
                getString(R.string.something_wrong),
                Toast.LENGTH_LONG
            ).show()
        }
    }
}