package com.thesunnahrevival.sunnahassistant.views.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.navigation.fragment.findNavController
import com.thesunnahrevival.sunnahassistant.views.shell.AppTab
import com.thesunnahrevival.sunnahassistant.views.shell.open
import com.thesunnahrevival.sunnahassistant.views.shell.openWebView

class TipsFragment : MenuBarFragment() {

    override val tab = AppTab.TIPS

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ) = createRouteView {
        TipsRoute(
            mainViewModel = mainActivityViewModel,
            onNavigate = { destination -> findNavController().open(destination) },
            onOpenWebView = { link, toDoId -> findNavController().openWebView(link, toDoId) }
        )
    }
}
