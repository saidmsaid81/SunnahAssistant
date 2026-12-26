package com.thesunnahrevival.sunnahassistant.views.others

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.navigation.fragment.findNavController
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment

class AboutAppFragment : SunnahAssistantFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ) = createRouteView {
        AboutAppRoute(
            onOpenPrivacyPolicy = { findNavController().navigate(R.id.privacyPolicyFragment) }
        )
    }
}
