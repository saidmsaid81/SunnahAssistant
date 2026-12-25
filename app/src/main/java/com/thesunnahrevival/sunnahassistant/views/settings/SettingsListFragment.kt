package com.thesunnahrevival.sunnahassistant.views.settings

import android.content.Intent
import android.net.Uri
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
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment

class SettingsListFragment : SunnahAssistantFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        super.onCreateView(inflater, container, savedInstanceState)

        val settingsItems = resources.getStringArray(R.array.settings_lists).toList()
        val versionLabel = String.format(getString(R.string.version), BuildConfig.VERSION_NAME)

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SunnahAssistantTheme {
                    SettingsListScreen(
                        uiState = SettingsListUiState(
                            items = settingsItems,
                            versionLabel = versionLabel
                        ),
                        onItemClick = { position -> handleItemClick(position) },
                        onSocialClick = { channel -> openSocialChannel(channel) }
                    )
                }
            }
        }
    }

    private fun handleItemClick(position: Int) {
        when (position) {
            0 -> findNavController().navigate(R.id.hijriDateSettingsFragment)
            1 -> findNavController().navigate(R.id.prayerTimeSettingsFragment)
            2 -> findNavController().navigate(R.id.customizeCategoriesFragment)
            3 -> findNavController().navigate(R.id.notificationSettingsFragment)
            4 -> findNavController().navigate(R.id.layoutSettingsFragment)
            5 -> findNavController().navigate(R.id.fontSettingsFragment)
            6 -> findNavController().navigate(R.id.backupRestoreFragment)
            7 -> findNavController().navigate(R.id.privacySettingsFragment)
            8 -> {
                val intent = generateEmailIntent()
                if (intent.resolveActivity(requireActivity().packageManager) != null) {
                    startActivity(intent)
                } else {
                    Toast.makeText(
                        context,
                        getString(R.string.no_email_app_installed),
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
            9 -> findNavController().navigate(R.id.aboutAppFragment)
            10 -> findNavController().navigate(R.id.changelogFragment)
        }
    }

    private fun openSocialChannel(channel: SettingsSocialChannel) {
        val url = when (channel) {
            SettingsSocialChannel.Website ->
                "https://www.thesunnahrevival.com?" +
                    "utm_source=${Uri.encode("${getString(R.string.app_name)}-Android-App")}" +
                    "&utm_medium=social_icon" +
                    "&utm_campaign=settings_list"
            SettingsSocialChannel.WhatsApp -> "https://whatsapp.com/channel/0029Va5ijm7DOQIV2hEgwu39"
            SettingsSocialChannel.Facebook -> "https://www.facebook.com/thesunnahrevival"
            SettingsSocialChannel.Twitter -> "https://www.twitter.com/thesunahrevival"
            SettingsSocialChannel.Instagram -> "https://www.instagram.com/thesunnahrevival"
            SettingsSocialChannel.Telegram -> "https://t.me/thesunnahrevival"
        }
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}