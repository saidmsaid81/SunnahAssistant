package com.thesunnahrevival.sunnahassistant.views.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.navigation.fragment.findNavController
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment

class PrivacySettingsFragment : SunnahAssistantFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ) = createRouteView {
        PrivacySettingsRoute(
            mainViewModel = mainActivityViewModel,
            onOpenPrivacyPolicy = { findNavController().navigate(R.id.privacyPolicyFragment) }
        )
    }
}
