package com.thesunnahrevival.sunnahassistant.views.resourcesScreens

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.thesunnahrevival.sunnahassistant.data.model.dto.AppDestination
import com.thesunnahrevival.sunnahassistant.viewmodels.DailyHadithViewModel
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment
import com.thesunnahrevival.sunnahassistant.views.shell.getNotificationId
import com.thesunnahrevival.sunnahassistant.views.shell.open

class DailyHadithFragment : SunnahAssistantFragment() {

    private val viewModel by viewModels<DailyHadithViewModel>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ) = createRouteView {
        DailyHadithRoute(
            mainViewModel = mainActivityViewModel,
            viewModel = viewModel,
            notificationId = arguments?.getNotificationId(),
            onTopBarChange = ::updateTopBarActions,
            onOpenToDoDetails = { findNavController().open(AppDestination.TO_DO_DETAILS) }
        )
    }
}
