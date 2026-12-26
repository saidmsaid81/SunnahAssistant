package com.thesunnahrevival.sunnahassistant.views.resourcesScreens

import android.content.Intent
import android.util.Log
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.AppDestination
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository.ActionType
import com.thesunnahrevival.sunnahassistant.utilities.InAppBrowser
import com.thesunnahrevival.sunnahassistant.utilities.QURAN_PAGE_FROM_NOTIFICATION
import com.thesunnahrevival.sunnahassistant.utilities.getSunnahAssistantAppLink
import com.thesunnahrevival.sunnahassistant.viewmodels.ResourcesNextActionViewModel
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment
import com.thesunnahrevival.sunnahassistant.views.shell.open
import com.thesunnahrevival.sunnahassistant.views.shell.openWebView
import java.net.MalformedURLException

/** Does what is tapped in a [ResourcesNextActionSheet], for the two readers that show one. */
class ResourcesNextActionHandler(
    private val fragment: SunnahAssistantFragment,
    private val viewModel: ResourcesNextActionViewModel,
    private val onMarkedAsComplete: () -> Unit
) {
    private val navController get() = fragment.findNavController()

    fun onActionClick(action: ResourcesNextActionRepository.NextAction) {
        when (action.actionType) {
            ActionType.NavigateToTodo -> openToDoTemplate(action.toDoId)
            ActionType.ShareText -> action.shareTextResId?.let { shareText(it, action.titleResId) }
            ActionType.NavigateToSurah -> {
                viewModel.closeSheet()
                action.surahPageNumber?.let(::openQuranPage)
            }
            ActionType.NavigateToAdhkaar -> {
                viewModel.closeSheet()
                action.adhkaarChapterNumber?.let { chapterNumber ->
                    navController.navigate(
                        R.id.adhkaarReaderFragment,
                        bundleOf("chapterId" to chapterNumber)
                    )
                }
            }
            ActionType.MarkAsComplete -> action.toDoId?.let { toDoId ->
                viewModel.markToDoAsComplete(toDoId, onMarkedAsComplete)
            }
        }
    }

    fun onInfoClick(link: String, toDoId: Int?) {
        try {
            InAppBrowser(fragment.requireContext(), fragment.lifecycleScope)
                .launchInAppBrowser(link, navController::openWebView, predefinedToDoId = toDoId)
        } catch (exception: MalformedURLException) {
            Log.e("MalformedURLException", exception.message.toString())
            Toast.makeText(fragment.requireContext(), R.string.something_wrong, Toast.LENGTH_LONG)
                .show()
        }
    }

    private fun openToDoTemplate(toDoId: Int?) {
        if (!fragment.mainActivityViewModel.selectTemplateToDo(toDoId)) return
        viewModel.closeSheet()
        navController.open(AppDestination.TO_DO_DETAILS)
    }

    private fun shareText(textResId: Int, titleResId: Int) {
        val promotionalMessage =
            fragment.getString(R.string.app_promotional_message, getSunnahAssistantAppLink())
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "${fragment.getString(textResId)}\n\n$promotionalMessage")
        }
        fragment.startActivity(Intent.createChooser(shareIntent, fragment.getString(titleResId)))
    }

    private fun openQuranPage(page: Int) {
        fragment.mainActivityViewModel.updateCurrentPage(page)
        navController.navigate(
            R.id.quranReaderFragment,
            bundleOf(QURAN_PAGE_FROM_NOTIFICATION to page),
            NavOptions.Builder().setPopUpTo(R.id.quranReaderFragment, inclusive = true).build()
        )
    }
}
