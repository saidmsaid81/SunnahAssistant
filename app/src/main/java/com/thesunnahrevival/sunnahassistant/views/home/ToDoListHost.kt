package com.thesunnahrevival.sunnahassistant.views.home

import android.content.res.Resources
import androidx.compose.material.SnackbarDuration
import androidx.compose.material.SnackbarHostState
import androidx.compose.material.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.AppDestination
import com.thesunnahrevival.sunnahassistant.data.model.dto.HabitReading
import com.thesunnahrevival.sunnahassistant.data.model.dto.PracticeStep
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.model.entity.Frequency
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.utilities.cancelNotificationIfCompletedToday
import com.thesunnahrevival.sunnahassistant.utilities.formatDate
import com.thesunnahrevival.sunnahassistant.utilities.formatTimeInMilliseconds
import com.thesunnahrevival.sunnahassistant.utilities.isReminderDisabled
import com.thesunnahrevival.sunnahassistant.viewmodels.ToDoListViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.ToDoSession
import com.thesunnahrevival.sunnahassistant.views.dialogs.DeleteToDoDialog
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/**
 * The to-dos of the selected day, with everything that can be done to them. Today and Calendar share
 * it, and each puts what only it shows in [baseUiState].
 */
@Composable
fun ToDoListHost(
    viewModel: ToDoListViewModel,
    toDoSession: ToDoSession,
    settings: AppSettings?,
    baseUiState: TodayUiState,
    onNavigate: (AppDestination) -> Unit,
    onRead: (HabitReading) -> Unit,
    onNudgeClick: () -> Unit = {},
    onNudgeDismiss: () -> Unit = {},
    onPracticeStepDone: (PracticeStep) -> Unit = {},
    onPrayerCardDismiss: () -> Unit = {},
    onResourcesTipDismiss: () -> Unit = {},
    onCalendarDateSelected: (LocalDate) -> Unit = {},
    onCalendarVisibleMonthChanged: (Int, Int) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val resources = context.resources
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val filter by viewModel.filter.collectAsState()
    val selectedDate = filter.date
    val incompleteToDos = viewModel.incompleteToDos.collectAsLazyPagingItems()
    val completeToDos = viewModel.completeToDos.collectAsLazyPagingItems()
    var toDoToDelete by rememberSaveable { mutableStateOf<ToDo?>(null) }

    MalformedToDosCheck(viewModel) { onNavigate(AppDestination.MALFORMED_TO_DOS) }

    fun showUndoDeleteSnackbar(toDo: ToDo) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = resources.getString(R.string.delete_to_do),
                actionLabel = resources.getString(R.string.undo_delete),
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.undoDelete(toDo)
        }
    }

    /** One-time to-dos go at once, prayer times never, and for the rest a dialog opens. */
    fun delete(toDo: ToDo) {
        when {
            toDo.isAutomaticPrayerTime() -> scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(resources.getString(R.string.cannot_delete_prayer_time))
            }
            toDo.frequency == Frequency.OneTime -> {
                viewModel.delete(toDo)
                showUndoDeleteSnackbar(toDo)
            }
            else -> toDoToDelete = toDo
        }
    }

    fun setComplete(toDo: ToDo, isComplete: Boolean) {
        val updatedToDo = viewModel.setComplete(toDo, selectedDate, isComplete)
        cancelNotificationIfCompletedToday(context, updatedToDo)
    }

    fun openToDoDetails(toDo: ToDo) {
        toDoSession.selectToDo(toDo)
        onNavigate(AppDestination.TO_DO_DETAILS)
    }

    val sunriseTime = remember(settings, selectedDate) {
        if (settings?.isAutomaticPrayerAlertsEnabled == true) {
            viewModel.getSunriseTime(settings, selectedDate)
        } else {
            null
        }
    }
    TodayScreen(
        uiState = baseUiState.copy(
            categories = remember(settings?.categories, resources) {
                getCategoryChips(settings?.categories, resources)
            },
            selectedCategory = filter.category,
            sunriseTimeText = remember(sunriseTime) {
                sunriseTime?.let { formatTimeInMilliseconds(context, it) }
            },
            adhanTimes = remember(settings, selectedDate) {
                settings?.takeIf { it.isAutomaticPrayerAlertsEnabled }
                    ?.let { viewModel.getAdhanTimes(it, selectedDate) }
            }
        ),
        incompleteToDos = incompleteToDos,
        completeToDos = completeToDos,
        snackbarHostState = snackbarHostState,
        formatTime = { millis -> formatTimeInMilliseconds(context, millis) },
        isReminderDisabled = ::isReminderDisabled,
        onCategorySelected = viewModel::showCategory,
        onNudgeClick = onNudgeClick,
        onNudgeDismiss = onNudgeDismiss,
        onToDoClick = ::openToDoDetails,
        // Not ::setComplete, which can keep an old selectedDate. References to a local function are always equal.
        onToDoToggleComplete = { toDo, isComplete -> setComplete(toDo, isComplete) },
        onToDoSwipeComplete = { toDo -> setComplete(toDo, !toDo.isComplete(selectedDate)) },
        onToDoSwipeDelete = ::delete,
        onToDoReadClick = { toDo -> HabitReading.of(toDo.id)?.let(onRead) },
        onAddToDoClick = {
            toDoSession.selectNewToDo(settings?.categories)
            onNavigate(AppDestination.TO_DO_DETAILS)
        },
        onSetPrayerAlertsClick = { onNavigate(AppDestination.PRAYER_SETUP) },
        onBrowseHabitsClick = { onNavigate(AppDestination.HABITS) },
        onOpenResources = { onNavigate(AppDestination.RESOURCES) },
        onResourcesTipDismiss = onResourcesTipDismiss,
        onPracticeStepDone = onPracticeStepDone,
        onPrayerCardDismiss = onPrayerCardDismiss,
        onCalendarDateSelected = onCalendarDateSelected,
        onCalendarVisibleMonthChanged = onCalendarVisibleMonthChanged
    )
    toDoToDelete?.let { toDo ->
        DeleteToDoDialog(
            dateFormatted = selectedDate.formatDate(),
            showFutureRepetitions = toDo.endsOnDate != selectedDate.toString(),
            onDelete = { deletion ->
                toDoToDelete = null
                viewModel.deleteRepeating(toDo, deletion, selectedDate)
                showUndoDeleteSnackbar(toDo)
            },
            onDismiss = { toDoToDelete = null }
        )
    }
}

/** The current time, which changes at the start of every minute while the screen is in use. */
@Composable
fun rememberCurrentTimeMillis(): Long {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                currentTimeMillis = System.currentTimeMillis()
                delay(60_050L - currentTimeMillis % 60_000L)
            }
        }
    }
    return currentTimeMillis
}

@Composable
private fun MalformedToDosCheck(
    viewModel: ToDoListViewModel,
    onMalformedToDosFound: () -> Unit
) {
    val currentOnMalformedToDosFound by rememberUpdatedState(onMalformedToDosFound)
    LaunchedEffect(viewModel) {
        if (viewModel.hasMalformedToDos()) currentOnMalformedToDosFound()
    }
}

private fun getCategoryChips(categories: Set<String>?, resources: Resources): List<CategoryChipItem> {
    if (categories == null) return emptyList()
    val prayerCategory = resources.getStringArray(R.array.categories)[2]
    val sortedCategories = listOf(prayerCategory) + (categories - prayerCategory)
    return listOf(CategoryChipItem(resources.getString(R.string.display_all), filterValue = "")) +
        sortedCategories.map { CategoryChipItem(label = it, filterValue = it) }
}
