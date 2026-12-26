package com.thesunnahrevival.sunnahassistant.views.others

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.navigation.fragment.findNavController
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment
import com.thesunnahrevival.sunnahassistant.views.shell.ScreenBars

class WelcomeFragment : SunnahAssistantFragment() {

    override fun createScreenBars(default: ScreenBars) =
        default.copy(showUpArrow = false, backExitsApp = true)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ) = createRouteView {
        WelcomeRoute(
            mainViewModel = mainActivityViewModel,
            onSetupFinished = { findNavController().navigate(R.id.todayFragment) },
            onOpenBackupRestore = { findNavController().navigate(R.id.backupRestoreFragment) },
            onOpenPrivacyPolicy = { findNavController().navigate(R.id.privacyPolicyFragment) }
        )
    }
}
