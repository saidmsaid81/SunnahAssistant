package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.AppDestination
import com.thesunnahrevival.sunnahassistant.viewmodels.PageTranslationViewModel
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment
import com.thesunnahrevival.sunnahassistant.views.shell.ScreenBars
import com.thesunnahrevival.sunnahassistant.views.shell.TopBarAction
import com.thesunnahrevival.sunnahassistant.views.shell.open

class PageTranslationFragment : SunnahAssistantFragment() {

    private val viewModel by viewModels<PageTranslationViewModel>()

    override fun createScreenBars(default: ScreenBars) = default.copy(
        actions = listOf(
            TopBarAction(R.string.font_settings, R.drawable.ic_settings) {
                findNavController().open(AppDestination.FONT_SETTINGS)
            }
        )
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ) = createRouteView {
        PageTranslationRoute(
            mainViewModel = mainActivityViewModel,
            viewModel = viewModel,
            onTitleChange = ::updateTitle
        )
    }
}
