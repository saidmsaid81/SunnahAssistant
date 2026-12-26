package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.adhkaar

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.thesunnahrevival.sunnahassistant.data.model.dto.AppDestination
import com.thesunnahrevival.sunnahassistant.viewmodels.AdhkaarViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.ResourcesNextActionViewModel
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment
import com.thesunnahrevival.sunnahassistant.views.shell.nextActionNavigation
import com.thesunnahrevival.sunnahassistant.views.shell.open

class AdhkaarReaderFragment : SunnahAssistantFragment() {

    private val viewModel by viewModels<AdhkaarViewModel>()
    private val nextActionViewModel by viewModels<ResourcesNextActionViewModel>()
    private val args by navArgs<AdhkaarReaderFragmentArgs>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ) = createRouteView {
        AdhkaarReaderRoute(
            mainViewModel = mainActivityViewModel,
            viewModel = viewModel,
            nextActionViewModel = nextActionViewModel,
            initialChapterId = args.chapterId,
            scrollToItemId = args.scrollToItemId.takeIf { it != -1 },
            notificationId = args.notificationId.takeIf { it != -1 },
            onTopBarChange = ::updateTopBar,
            onOpenFontSettings = { findNavController().open(AppDestination.FONT_SETTINGS) },
            nextActionNavigation = findNavController().nextActionNavigation()
        )
    }
}
