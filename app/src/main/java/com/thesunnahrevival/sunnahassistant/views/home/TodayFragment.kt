package com.thesunnahrevival.sunnahassistant.views.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.viewmodels.TodayViewModel
import com.thesunnahrevival.sunnahassistant.views.shell.AppTab
import com.thesunnahrevival.sunnahassistant.views.shell.open
import com.thesunnahrevival.sunnahassistant.views.shell.openWebView

class TodayFragment : MenuBarFragment() {

    override val tab = AppTab.TODAY
    private val viewModel by viewModels<TodayViewModel>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ) = createRouteView {
        TodayRoute(
            mainViewModel = mainActivityViewModel,
            viewModel = viewModel,
            onOpenStartScreen = { destination ->
                val navController = findNavController()
                if (navController.currentDestination?.id == R.id.todayFragment) {
                    navController.open(destination)
                }
            },
            onNavigate = { destination -> findNavController().open(destination) },
            onOpenWebView = { link -> findNavController().openWebView(link) }
        )
    }
}
