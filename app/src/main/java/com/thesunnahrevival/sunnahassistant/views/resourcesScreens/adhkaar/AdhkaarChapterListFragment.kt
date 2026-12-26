package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.adhkaar

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.AppDestination
import com.thesunnahrevival.sunnahassistant.viewmodels.AdhkaarChapterListViewModel
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment
import com.thesunnahrevival.sunnahassistant.views.shell.ScreenBars
import com.thesunnahrevival.sunnahassistant.views.shell.TopBarAction
import com.thesunnahrevival.sunnahassistant.views.shell.TopBarSearch
import com.thesunnahrevival.sunnahassistant.views.shell.open
import com.thesunnahrevival.sunnahassistant.views.shell.openAdhkaarReader

class AdhkaarChapterListFragment : SunnahAssistantFragment() {

    private val viewModel by viewModels<AdhkaarChapterListViewModel>()

    override fun createScreenBars(default: ScreenBars) = default.copy(
        actions = listOf(
            TopBarAction(R.string.bookmarks, R.drawable.ic_bookmark) {
                findNavController().open(AppDestination.ADHKAAR_BOOKMARKS)
            }
        ),
        search = TopBarSearch(R.string.search_chapter_or_category, viewModel::setSearchQuery)
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ) = createRouteView {
        AdhkaarChapterListRoute(
            viewModel = viewModel,
            onOpenChapter = { chapterId -> findNavController().openAdhkaarReader(chapterId) }
        )
    }
}
