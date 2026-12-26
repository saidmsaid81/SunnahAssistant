package com.thesunnahrevival.sunnahassistant.views.navigation

import androidx.compose.ui.res.stringArrayResource
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.dialog
import androidx.navigation.navArgument
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.views.dialogs.SnoozeOptionsDialog
import com.thesunnahrevival.sunnahassistant.views.dialogs.SunnahAssistantDialogWindow
import com.thesunnahrevival.sunnahassistant.views.dialogs.sunnahAssistantDialogProperties

private const val ARG_TO_DO_ID = "toDoId"
private const val SNOOZE_OPTIONS_PATTERN = "snooze_options/{$ARG_TO_DO_ID}"

/** In the order of `R.array.snooze_options`. */
private val snoozeMinutes = listOf(5, 15, 30, 45, 60)

/** Opens above the current screen, and replaces the options for another to-do. */
internal fun NavController.openSnoozeOptions(toDoId: Int) = navigate("snooze_options/$toDoId") {
    popUpTo(SNOOZE_OPTIONS_PATTERN) { inclusive = true }
}

internal fun NavGraphBuilder.snoozeOptions(app: AppState) = dialog(
    route = SNOOZE_OPTIONS_PATTERN,
    arguments = listOf(navArgument(ARG_TO_DO_ID) { type = NavType.IntType }),
    dialogProperties = sunnahAssistantDialogProperties
) { entry ->
    val navigator = rememberScreenNavigator(app, entry)
    SunnahAssistantDialogWindow {
        SnoozeOptionsDialog(
            options = stringArrayResource(R.array.snooze_options).toList(),
            onOptionClick = { position ->
                val toDoId = entry.arguments?.getInt(ARG_TO_DO_ID) ?: 0
                app.mainViewModel.snoozeNotification(toDoId, snoozeMinutes[position])
                navigator.close()
            },
            onCancel = navigator::close
        )
    }
}
