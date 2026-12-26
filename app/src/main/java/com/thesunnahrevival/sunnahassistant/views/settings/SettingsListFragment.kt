package com.thesunnahrevival.sunnahassistant.views.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.navigation.fragment.findNavController
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment

class SettingsListFragment : SunnahAssistantFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ) = createRouteView {
        SettingsListRoute(onOpenSettings = ::openSettings)
    }

    private fun openSettings(destination: SettingsDestination) = findNavController().navigate(
        when (destination) {
            SettingsDestination.HIJRI_DATE -> R.id.hijriDateSettingsFragment
            SettingsDestination.PRAYER_TIMES -> R.id.prayerTimeSettingsFragment
            SettingsDestination.CATEGORIES -> R.id.customizeCategoriesFragment
            SettingsDestination.NOTIFICATIONS -> R.id.notificationSettingsFragment
            SettingsDestination.LAYOUT -> R.id.layoutSettingsFragment
            SettingsDestination.FONT -> R.id.fontSettingsFragment
            SettingsDestination.BACKUP_RESTORE -> R.id.backupRestoreFragment
            SettingsDestination.PRIVACY -> R.id.privacySettingsFragment
            SettingsDestination.ABOUT -> R.id.aboutAppFragment
            SettingsDestination.CHANGELOG -> R.id.changelogFragment
        }
    )
}
