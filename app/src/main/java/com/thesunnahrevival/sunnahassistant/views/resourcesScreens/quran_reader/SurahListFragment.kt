package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.AppDestination
import com.thesunnahrevival.sunnahassistant.viewmodels.DownloadFileViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.SurahListViewModel
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment
import com.thesunnahrevival.sunnahassistant.views.shell.ScreenBars
import com.thesunnahrevival.sunnahassistant.views.shell.TopBarAction
import com.thesunnahrevival.sunnahassistant.views.shell.TopBarSearch
import com.thesunnahrevival.sunnahassistant.views.shell.open
import com.thesunnahrevival.sunnahassistant.views.shell.replaceQuranReader

class SurahListFragment : SunnahAssistantFragment() {

    private val viewModel by viewModels<SurahListViewModel>()
    private val downloadFileViewModel by viewModels<DownloadFileViewModel>()

    override fun createScreenBars(default: ScreenBars) = default.copy(
        actions = listOf(
            TopBarAction(R.string.bookmarks, R.drawable.ic_bookmark) {
                findNavController().open(AppDestination.QURAN_BOOKMARKS)
            }
        ),
        search = TopBarSearch(R.string.search_surah, viewModel::setSearchQuery)
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ) = createRouteView {
        SurahListRoute(
            mainViewModel = mainActivityViewModel,
            viewModel = viewModel,
            downloadFileViewModel = downloadFileViewModel,
            onOpenQuranReader = { findNavController().replaceQuranReader() }
        )
    }
}
