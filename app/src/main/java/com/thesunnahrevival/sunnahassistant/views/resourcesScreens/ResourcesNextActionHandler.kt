package com.thesunnahrevival.sunnahassistant.views.resourcesScreens

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Immutable
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository.ActionType
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository.NextAction
import com.thesunnahrevival.sunnahassistant.utilities.getSunnahAssistantAppLink
import com.thesunnahrevival.sunnahassistant.viewmodels.QuranSession
import com.thesunnahrevival.sunnahassistant.viewmodels.ResourcesNextActionViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.ToDoSession

/** The screens that a [ResourcesNextActionSheet] leads to. */
@Immutable
class NextActionNavigation(
    val onOpenToDoDetails: () -> Unit,
    val onOpenQuranPage: (page: Int) -> Unit,
    val onOpenAdhkaarChapter: (chapterId: Int) -> Unit,
    val onOpenWebView: (link: String, predefinedToDoId: Int?) -> Unit
)

/** Does what is tapped in a [ResourcesNextActionSheet], for the two readers that show one. */
class ResourcesNextActionHandler(
    private val context: Context,
    private val viewModel: ResourcesNextActionViewModel,
    private val toDoSession: ToDoSession,
    private val quranSession: QuranSession,
    private val navigation: NextActionNavigation
) {
    fun onActionClick(action: NextAction) {
        when (val actionType = action.actionType) {
            ActionType.NavigateToTodo -> openToDoTemplate(action.toDoId)
            ActionType.ShareText -> action.shareTextResId?.let { shareText(it, action.titleResId) }
            ActionType.NavigateToSurah -> {
                viewModel.closeSheet()
                action.surahPageNumber?.let(::openQuranPage)
            }
            ActionType.NavigateToAdhkaar -> {
                viewModel.closeSheet()
                action.adhkaarChapterNumber?.let(navigation.onOpenAdhkaarChapter)
            }
            is ActionType.MarkAsComplete ->
                action.toDoId?.let { viewModel.markToDoAsComplete(it, actionType.date) }
        }
    }

    private fun openToDoTemplate(toDoId: Int?) {
        if (!toDoSession.selectTemplate(toDoId)) return
        viewModel.closeSheet()
        navigation.onOpenToDoDetails()
    }

    private fun shareText(textResId: Int, titleResId: Int) {
        val promotionalMessage =
            context.getString(R.string.app_promotional_message, getSunnahAssistantAppLink())
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "${context.getString(textResId)}\n\n$promotionalMessage")
        }
        context.startActivity(Intent.createChooser(shareIntent, context.getString(titleResId)))
    }

    private fun openQuranPage(page: Int) {
        quranSession.updateCurrentPage(page)
        navigation.onOpenQuranPage(page)
    }
}
