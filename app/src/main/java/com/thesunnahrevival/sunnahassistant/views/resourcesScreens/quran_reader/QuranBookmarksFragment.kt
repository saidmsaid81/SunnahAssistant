package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.AppDestination
import com.thesunnahrevival.sunnahassistant.viewmodels.BookmarksViewModel
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment
import com.thesunnahrevival.sunnahassistant.views.shell.ScreenBars
import com.thesunnahrevival.sunnahassistant.views.shell.TopBarSearch
import com.thesunnahrevival.sunnahassistant.views.shell.open

class QuranBookmarksFragment : SunnahAssistantFragment() {

    private val viewModel by viewModels<BookmarksViewModel>()

    override fun createScreenBars(default: ScreenBars) = default.copy(
        search = TopBarSearch(R.string.search_bookmarks, viewModel::setSearchQuery)
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ) = createRouteView {
        QuranBookmarksRoute(
            mainViewModel = mainActivityViewModel,
            viewModel = viewModel,
            onOpenQuranReader = { findNavController().open(AppDestination.QURAN_READER) },
            onClose = { findNavController().navigateUp() }
        )
    }
}
