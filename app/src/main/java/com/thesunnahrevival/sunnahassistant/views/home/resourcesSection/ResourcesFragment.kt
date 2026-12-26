package com.thesunnahrevival.sunnahassistant.views.home.resourcesSection

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.thesunnahrevival.sunnahassistant.viewmodels.DownloadFileViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.ResourcesViewModel
import com.thesunnahrevival.sunnahassistant.views.home.MenuBarFragment
import com.thesunnahrevival.sunnahassistant.views.shell.AppTab
import com.thesunnahrevival.sunnahassistant.views.shell.open

class ResourcesFragment : MenuBarFragment() {

    override val tab = AppTab.RESOURCES
    private val viewModel by viewModels<ResourcesViewModel>()
    private val downloadFileViewModel by viewModels<DownloadFileViewModel>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ) = createRouteView {
        ResourcesRoute(
            mainViewModel = mainActivityViewModel,
            viewModel = viewModel,
            downloadFileViewModel = downloadFileViewModel,
            onNavigate = { destination -> findNavController().open(destination) },
            onOpenAdhkaarChapter = { chapterId ->
                findNavController().navigate(
                    ResourcesFragmentDirections.toAdhkaarReaderFragment(chapterId)
                )
            }
        )
    }
}
