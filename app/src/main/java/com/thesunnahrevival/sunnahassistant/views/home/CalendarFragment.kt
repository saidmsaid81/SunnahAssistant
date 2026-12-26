package com.thesunnahrevival.sunnahassistant.views.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.navigation.fragment.findNavController
import com.thesunnahrevival.sunnahassistant.views.shell.AppTab
import com.thesunnahrevival.sunnahassistant.views.shell.open
import com.thesunnahrevival.sunnahassistant.views.shell.openWebView

class CalendarFragment : MenuBarFragment() {

    override val tab = AppTab.CALENDAR

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ) = createRouteView {
        CalendarRoute(
            mainViewModel = mainActivityViewModel,
            onNavigate = { destination -> findNavController().open(destination) },
            onOpenWebView = { link -> findNavController().openWebView(link) }
        )
    }
}
