package com.thesunnahrevival.sunnahassistant.views.others

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.navigation.fragment.findNavController
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.utilities.PREDEFINED_TO_DO_ID
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment
import com.thesunnahrevival.sunnahassistant.views.shell.openWebView

class WebViewFragment : SunnahAssistantFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ) = createRouteView {
        WebViewRoute(
            mainViewModel = mainActivityViewModel,
            link = arguments?.getString("link") ?: "https://thesunnahrevival.com",
            predefinedToDoId = arguments?.takeIf { it.containsKey(PREDEFINED_TO_DO_ID) }
                ?.getInt(PREDEFINED_TO_DO_ID),
            onTopBarChange = ::updateTopBarActions,
            onOpenWebView = { link -> findNavController().openWebView(link) },
            onOpenToDoDetails = { findNavController().navigate(R.id.toDoDetailsFragment) }
        )
    }
}
