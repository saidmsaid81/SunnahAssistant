package com.thesunnahrevival.sunnahassistant.views.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.navigation.fragment.findNavController
import com.thesunnahrevival.sunnahassistant.utilities.openWebView
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment

class HijriDateSettingsFragment : SunnahAssistantFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ) = createRouteView {
        HijriDateSettingsRoute(
            mainViewModel = mainActivityViewModel,
            onOpenWebView = { link -> findNavController().openWebView(link) }
        )
    }
}
