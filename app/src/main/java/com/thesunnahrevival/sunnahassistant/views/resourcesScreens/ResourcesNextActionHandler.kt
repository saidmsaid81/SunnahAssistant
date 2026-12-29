package com.thesunnahrevival.sunnahassistant.views.resourcesScreens

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Immutable
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository.ActionType
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository.NextAction
import com.thesunnahrevival.sunnahassistant.utilities.getSunnahAssistantAppLink
import com.thesunnahrevival.sunnahassistant.viewmodels.QuranSession
import com.thesunnahrevival.sunnahassistant.viewmodels.ToDoSession
import kotlinx.datetime.LocalDate

/** The screens that a [ResourcesNextActionSheet] leads to. */
@Immutable
class NextActionNavigation(
    val onOpenToDoDetails: () -> Unit,
    val onOpenQuranPage: (page: Int) -> Unit,
    val onOpenAdhkaarChapter: (chapterId: Int) -> Unit,
    val onOpenWebView: (link: String, predefinedToDoId: Int?) -> Unit
)

/** Does what is tapped in the suggested actions of the two readers. */
class ResourcesNextActionHandler(
    private val context: Context,
    private val toDoSession: ToDoSession,
    private val quranSession: QuranSession,
    private val navigation: NextActionNavigation,
    private val onMarkAsComplete: (toDoId: Int, date: LocalDate) -> Unit,
    private val onActionTapped: (NextAction) -> Unit,
    private val onLeave: () -> Unit = {}
) {
    fun onActionClick(action: NextAction) {
        onActionTapped(action)
        when (val actionType = action.actionType) {
            ActionType.NavigateToTodo -> openToDoTemplate(action.toDoId)
            ActionType.ShareText -> action.shareTextResId?.let { shareText(it, action.titleResId) }
            ActionType.NavigateToSurah -> {
                onLeave()
                action.surahPageNumber?.let(::openQuranPage)
            }
            ActionType.NavigateToAdhkaar -> {
                onLeave()
                action.adhkaarChapterNumber?.let(navigation.onOpenAdhkaarChapter)
            }
            is ActionType.MarkAsComplete ->
                action.toDoId?.let { onMarkAsComplete(it, actionType.date) }
        }
    }

    private fun openToDoTemplate(toDoId: Int?) {
        if (!toDoSession.selectTemplate(toDoId)) return
        onLeave()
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
