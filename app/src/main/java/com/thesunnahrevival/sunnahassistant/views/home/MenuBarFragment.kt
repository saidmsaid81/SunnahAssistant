package com.thesunnahrevival.sunnahassistant.views.home

import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO
import androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES
import androidx.navigation.fragment.findNavController
import com.google.android.gms.oss.licenses.OssLicensesMenuActivity
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.utilities.generateEmailIntent
import com.thesunnahrevival.sunnahassistant.utilities.openDeveloperPage
import com.thesunnahrevival.sunnahassistant.utilities.openPlayStore
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment
import com.thesunnahrevival.sunnahassistant.views.shareAppIntent
import com.thesunnahrevival.sunnahassistant.views.shell.AppTab
import com.thesunnahrevival.sunnahassistant.views.shell.OverflowItem
import com.thesunnahrevival.sunnahassistant.views.shell.ScreenBars
import com.thesunnahrevival.sunnahassistant.views.shell.TopBarAction
import com.thesunnahrevival.sunnahassistant.views.translateLink

/** A bottom bar tab, with the app's main menu in the top bar. */
abstract class MenuBarFragment : SunnahAssistantFragment() {

    protected abstract val tab: AppTab

    override fun createScreenBars(default: ScreenBars) = default.copy(
        showUpArrow = false,
        selectedTab = tab,
        backExitsApp = true,
        actions = listOf(
            TopBarAction(R.string.settings, R.drawable.ic_settings) {
                findNavController().navigate(R.id.settingsListFragment)
            }
        ),
        overflowItems = buildList {
            // Newer versions have a system-wide setting for this.
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                add(OverflowItem(R.string.switch_to_dark_mode, ::toggleDarkMode))
            }
            add(OverflowItem(R.string.backup_restore_data_menu) {
                findNavController().navigate(R.id.backupRestoreFragment)
            })
            add(OverflowItem(R.string.share_app, ::shareApp))
            add(OverflowItem(R.string.send_feedback, ::sendFeedback))
            add(OverflowItem(R.string.about_app) {
                findNavController().navigate(R.id.aboutAppFragment)
            })
            add(OverflowItem(R.string.rate_this_app) {
                openPlayStore(requireContext(), "com.thesunnahrevival.sunnahassistant")
            })
            add(OverflowItem(R.string.help_translate_app_button) {
                translateLink(this@MenuBarFragment)
            })
            add(OverflowItem(R.string.more_apps) { openDeveloperPage(requireContext()) })
            add(OverflowItem(R.string.open_source_licenses) {
                startActivity(Intent(context, OssLicensesMenuActivity::class.java))
            })
        }
    )

    private fun toggleDarkMode() {
        val switchToDark = AppCompatDelegate.getDefaultNightMode() == MODE_NIGHT_NO
        AppCompatDelegate.setDefaultNightMode(if (switchToDark) MODE_NIGHT_YES else MODE_NIGHT_NO)
        mainActivityViewModel.settingsValue?.let { settings ->
            val updated = settings.copy(
                themeMode = if (switchToDark) {
                    AppSettings.THEME_MODE_DARK
                } else {
                    AppSettings.THEME_MODE_LIGHT
                }
            )
            mainActivityViewModel.settingsValue = updated
            mainActivityViewModel.updateSettings(updated)
        }
    }

    private fun shareApp() {
        startActivity(
            Intent.createChooser(shareAppIntent(requireContext()), getString(R.string.share_app))
        )
    }

    private fun sendFeedback() {
        val intent = generateEmailIntent()
        if (intent.resolveActivity(requireActivity().packageManager) != null) {
            startActivity(intent)
        } else {
            Toast.makeText(context, getString(R.string.no_email_app_installed), Toast.LENGTH_LONG)
                .show()
        }
    }
}
