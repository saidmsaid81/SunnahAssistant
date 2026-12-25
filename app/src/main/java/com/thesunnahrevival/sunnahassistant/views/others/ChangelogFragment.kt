package com.thesunnahrevival.sunnahassistant.views.others

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.navigation.fragment.findNavController
import com.thesunnahrevival.sunnahassistant.BuildConfig
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import com.thesunnahrevival.sunnahassistant.utilities.generateEmailIntent
import com.thesunnahrevival.sunnahassistant.utilities.openPlayStore
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment
import com.thesunnahrevival.sunnahassistant.views.translateLink

class ChangelogFragment : SunnahAssistantFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        super.onCreateView(inflater, container, savedInstanceState)

        mainActivityViewModel.settingsValue?.let { currentSettings ->
            if (
                currentSettings.appVersionCode < BuildConfig.VERSION_CODE ||
                currentSettings.appVersion != BuildConfig.VERSION_NAME
            ) {
                val updatedCategories = currentSettings.categories?.let { existing ->
                    java.util.TreeSet(existing).apply {
                        addAll(requireContext().resources.getStringArray(R.array.categories))
                    }
                }
                val updatedSettings = currentSettings.copy(
                    appVersion = BuildConfig.VERSION_NAME,
                    appVersionCode = BuildConfig.VERSION_CODE,
                    categories = updatedCategories
                )
                mainActivityViewModel.settingsValue = updatedSettings
                mainActivityViewModel.updateSettings(updatedSettings)
            }
        }

        val versionLabel = getString(R.string.version, BuildConfig.VERSION_NAME)

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SunnahAssistantTheme {
                    ChangelogScreen(
                        uiState = ChangelogUiState(versionLabel = versionLabel),
                        onHelpTranslateClick = { translateLink(this@ChangelogFragment) },
                        onSendFeedbackClick = { openFeedbackEmail() },
                        onRateAppClick = {
                            openPlayStore(requireActivity(), requireActivity().packageName)
                        },
                        onPrivacyPolicyClick = {
                            findNavController().navigate(R.id.privacyPolicyFragment)
                        }
                    )
                }
            }
        }
    }

    private fun openFeedbackEmail() {
        val intent = generateEmailIntent()
        if (intent.resolveActivity(requireActivity().packageManager) != null) {
            startActivity(intent)
        } else {
            Toast.makeText(
                requireContext(),
                getString(R.string.no_email_app_installed),
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
