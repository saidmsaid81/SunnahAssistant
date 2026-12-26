package com.thesunnahrevival.sunnahassistant.views.toDoDetails

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.navigation.fragment.findNavController
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.views.MainActivity
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment
import com.thesunnahrevival.sunnahassistant.views.shell.ScreenBars

class ResolveMalformedToDosFragment : SunnahAssistantFragment() {

    override fun createScreenBars(default: ScreenBars) =
        default.copy(showUpArrow = false, backExitsApp = true)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ) = createRouteView {
        ResolveMalformedToDosRoute(
            mainViewModel = mainActivityViewModel,
            onOpenToDoDetails = { findNavController().navigate(R.id.toDoDetailsFragment) },
            onShowSnackbar = { message, actionLabel, onAction ->
                (activity as? MainActivity)?.showSnackbar(message, actionLabel, onAction)
            },
            onFinished = { findNavController().navigateUp() }
        )
    }
}
