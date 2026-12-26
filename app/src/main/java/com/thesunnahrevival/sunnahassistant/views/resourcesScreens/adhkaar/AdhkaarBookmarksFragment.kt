package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.adhkaar

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.viewmodels.AdhkaarBookmarksViewModel
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment
import com.thesunnahrevival.sunnahassistant.views.shell.ScreenBars
import com.thesunnahrevival.sunnahassistant.views.shell.TopBarSearch
import com.thesunnahrevival.sunnahassistant.views.shell.openAdhkaarReader

class AdhkaarBookmarksFragment : SunnahAssistantFragment() {

    private val viewModel by viewModels<AdhkaarBookmarksViewModel>()

    override fun createScreenBars(default: ScreenBars) = default.copy(
        search = TopBarSearch(R.string.search_adhkaar_bookmarks, viewModel::setSearchQuery)
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ) = createRouteView {
        AdhkaarBookmarksRoute(
            viewModel = viewModel,
            onOpenItem = { chapterId, itemId ->
                findNavController().openAdhkaarReader(chapterId, itemId)
            }
        )
    }
}
