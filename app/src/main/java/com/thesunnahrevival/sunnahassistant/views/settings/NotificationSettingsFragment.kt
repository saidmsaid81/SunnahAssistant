package com.thesunnahrevival.sunnahassistant.views.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment

class NotificationSettingsFragment : SunnahAssistantFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ) = createRouteView {
        NotificationSettingsRoute(mainActivityViewModel)
    }
}
