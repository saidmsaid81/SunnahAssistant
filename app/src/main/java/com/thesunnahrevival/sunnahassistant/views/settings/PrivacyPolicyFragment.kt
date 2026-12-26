package com.thesunnahrevival.sunnahassistant.views.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.navigation.fragment.findNavController
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment
import com.thesunnahrevival.sunnahassistant.views.others.PrivacyPolicyRoute
import com.thesunnahrevival.sunnahassistant.views.shell.openWebView

class PrivacyPolicyFragment : SunnahAssistantFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ) = createRouteView {
        PrivacyPolicyRoute(onOpenWebView = { link -> findNavController().openWebView(link) })
    }
}
