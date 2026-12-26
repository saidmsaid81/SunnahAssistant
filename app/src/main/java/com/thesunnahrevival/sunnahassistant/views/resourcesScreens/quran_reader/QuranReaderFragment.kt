package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.thesunnahrevival.sunnahassistant.data.model.dto.AppDestination
import com.thesunnahrevival.sunnahassistant.viewmodels.AyahTranslationViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.DownloadFileViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.QuranReaderViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.ResourcesNextActionViewModel
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment
import com.thesunnahrevival.sunnahassistant.views.shell.ScreenBars
import com.thesunnahrevival.sunnahassistant.views.shell.getNotificationId
import com.thesunnahrevival.sunnahassistant.views.shell.nextActionNavigation
import com.thesunnahrevival.sunnahassistant.views.shell.open
import com.thesunnahrevival.sunnahassistant.views.shell.openOrReturnToSurahList

class QuranReaderFragment : SunnahAssistantFragment() {

    private val viewModel by viewModels<QuranReaderViewModel>()
    private val ayahTranslationViewModel by viewModels<AyahTranslationViewModel>()
    private val downloadFileViewModel by viewModels<DownloadFileViewModel>()
    private val nextActionViewModel by viewModels<ResourcesNextActionViewModel>()

    // The dock replaces the top bar in the reader.
    override fun createScreenBars(default: ScreenBars) =
        default.copy(showUpArrow = false, isFullScreen = true)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ) = createRouteView {
        QuranReaderRoute(
            mainViewModel = mainActivityViewModel,
            viewModel = viewModel,
            ayahTranslationViewModel = ayahTranslationViewModel,
            downloadFileViewModel = downloadFileViewModel,
            nextActionViewModel = nextActionViewModel,
            notificationId = arguments?.getNotificationId(),
            onOpenPageTranslation = { findNavController().open(AppDestination.PAGE_TRANSLATION) },
            onOpenSurahList = { findNavController().openOrReturnToSurahList() },
            onOpenFontSettings = { findNavController().open(AppDestination.FONT_SETTINGS) },
            onOpenResources = { findNavController().open(AppDestination.RESOURCES) },
            nextActionNavigation = findNavController().nextActionNavigation()
        )
    }
}
