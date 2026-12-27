package com.thesunnahrevival.sunnahassistant.views.home

import android.content.res.Resources
import androidx.compose.material.SnackbarDuration
import androidx.compose.material.SnackbarHostState
import androidx.compose.material.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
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
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.model.entity.Frequency
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.utilities.cancelNotificationIfCompletedToday
import com.thesunnahrevival.sunnahassistant.utilities.formatDate
import com.thesunnahrevival.sunnahassistant.utilities.formatTimeInMilliseconds
import com.thesunnahrevival.sunnahassistant.utilities.generateLocalDatefromDate
import com.thesunnahrevival.sunnahassistant.utilities.isReminderDisabled
import com.thesunnahrevival.sunnahassistant.viewmodels.SunnahAssistantViewModel
import com.thesunnahrevival.sunnahassistant.views.dialogs.DeleteToDoDialog
import java.time.LocalDate
import java.util.Date
import java.util.TreeSet
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

/**
 * The to-dos of [selectedDate], with everything that can be done to them. Today and Calendar share
 * it, and each puts what only it shows in [baseUiState].
 */
@Composable
fun ToDoListHost(
    mainViewModel: SunnahAssistantViewModel,
    settings: AppSettings?,
    selectedDate: LocalDate,
    baseUiState: TodayUiState,
    onNavigate: (AppDestination) -> Unit,
    onNudgeClick: () -> Unit = {},
    onNudgeDismiss: () -> Unit = {},
    onOnboardingFinish: () -> Unit = {},
    onCalendarDateSelected: (LocalDate) -> Unit = {},
    onCalendarVisibleMonthChanged: (Int, Int) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val resources = context.resources
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val reminderParameters by mainViewModel.reminderParametersFlow.collectAsState()
    val incompleteToDos = mainViewModel.incompleteToDosFlow.collectAsLazyPagingItems()
    val completeToDos = mainViewModel.completeToDosFlow.collectAsLazyPagingItems()
    var toDoToDelete by rememberSaveable { mutableStateOf<ToDo?>(null) }

    MalformedToDosCheck(mainViewModel) { onNavigate(AppDestination.MALFORMED_TO_DOS) }

    fun showUndoDeleteSnackbar(toDo: ToDo) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = resources.getString(R.string.delete_to_do),
                actionLabel = resources.getString(R.string.undo_delete),
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) mainViewModel.insertToDo(toDo)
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
                mainViewModel.deleteToDo(toDo)
                showUndoDeleteSnackbar(toDo)
            }
            else -> toDoToDelete = toDo
        }
    }

    fun setComplete(toDo: ToDo, isComplete: Boolean) {
        val date = selectedDate.toString()
        val updatedToDo = toDo.copy(
            completedDates = TreeSet(toDo.completedDates).apply {
                if (isComplete) add(date) else remove(date)
            }
        )
        mainViewModel.updateToDo(updatedToDo)
        cancelNotificationIfCompletedToday(context, updatedToDo)
    }

    fun openToDoDetails(toDo: ToDo) {
        mainViewModel.selectToDo(toDo)
        onNavigate(AppDestination.TO_DO_DETAILS)
    }

    val sunriseTime = remember(settings, selectedDate) {
        if (settings?.isAutomaticPrayerAlertsEnabled == true) {
            mainViewModel.getSunriseTime(settings, selectedDate)
        } else {
            null
        }
    }
    TodayScreen(
        uiState = baseUiState.copy(
            categories = remember(settings?.categories, resources) {
                getCategoryChips(settings?.categories, resources)
            },
            selectedCategory = reminderParameters.second,
            sunriseTimeText = remember(sunriseTime) {
                sunriseTime?.let { formatTimeInMilliseconds(context, it) }
            },
            adhanTimes = remember(settings, selectedDate) {
                settings?.takeIf { it.isAutomaticPrayerAlertsEnabled }
                    ?.let { mainViewModel.getAdhanTimes(it, selectedDate) }
            }
        ),
        incompleteToDos = incompleteToDos,
        completeToDos = completeToDos,
        snackbarHostState = snackbarHostState,
        formatTime = { millis -> formatTimeInMilliseconds(context, millis) },
        isReminderDisabled = { toDo -> isReminderDisabled(context, toDo) },
        formatAdhanCountdown = { minutes ->
            resources.getString(R.string.adhan_in, formatDuration(resources, minutes))
        },
        onCategorySelected = { category -> mainViewModel.setToDoParameters(category = category) },
        onNudgeClick = onNudgeClick,
        onNudgeDismiss = onNudgeDismiss,
        onToDoClick = ::openToDoDetails,
        onToDoToggleComplete = ::setComplete,
        onToDoSwipeComplete = { toDo -> setComplete(toDo, !toDo.isComplete(selectedDate)) },
        onToDoSwipeDelete = ::delete,
        onAddToDoClick = {
            openToDoDetails(
                createEmptyToDo(selectedDate, reminderParameters.second, settings?.categories, resources)
            )
        },
        onOnboardingFinish = {
            onOnboardingFinish()
            // The tutorial explains deleting, so it ends with deleting the example.
            if (incompleteToDos.itemCount > 0) incompleteToDos.peek(0)?.let(::delete)
        },
        onCalendarDateSelected = onCalendarDateSelected,
        onCalendarVisibleMonthChanged = onCalendarVisibleMonthChanged
    )
    toDoToDelete?.let { toDo ->
        DeleteToDoDialog(
            dateFormatted = selectedDate.formatDate(),
            showFutureRepetitions = toDo.endsOnDate != selectedDate.toString(),
            onDelete = { deletion ->
                toDoToDelete = null
                mainViewModel.deleteRepeatingToDo(toDo, deletion, selectedDate)
                showUndoDeleteSnackbar(toDo)
            },
            onDismiss = { toDoToDelete = null }
        )
    }
}

/** The day whose to-dos are shown, on Today and Calendar alike. */
@Composable
fun rememberSelectedDate(mainViewModel: SunnahAssistantViewModel): State<LocalDate> {
    val reminderParameters = mainViewModel.reminderParametersFlow.collectAsState()
    return remember(reminderParameters) {
        derivedStateOf { generateLocalDatefromDate(Date(reminderParameters.value.first)) }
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
    mainViewModel: SunnahAssistantViewModel,
    onMalformedToDosFound: () -> Unit
) {
    val currentOnMalformedToDosFound by rememberUpdatedState(onMalformedToDosFound)
    LaunchedEffect(mainViewModel) {
        val malformedToDos = mainViewModel.getMalformedToDos().firstOrNull()
        if (!malformedToDos.isNullOrEmpty()) currentOnMalformedToDosFound()
    }
}

private fun getCategoryChips(categories: Set<String>?, resources: Resources): List<CategoryChipItem> {
    if (categories == null) return emptyList()
    val prayerCategory = resources.getStringArray(R.array.categories)[2]
    val sortedCategories = listOf(prayerCategory) + (categories - prayerCategory)
    return listOf(CategoryChipItem(resources.getString(R.string.display_all), filterValue = "")) +
        sortedCategories.map { CategoryChipItem(label = it, filterValue = it) }
}

private fun createEmptyToDo(
    date: LocalDate,
    selectedCategory: String,
    categories: Set<String>?,
    resources: Resources
): ToDo {
    val uncategorized = resources.getStringArray(R.array.categories)[0]
    return ToDo(
        name = "",
        frequency = Frequency.OneTime,
        category = categories?.find { it == selectedCategory } ?: uncategorized,
        day = date.dayOfMonth,
        month = date.month.ordinal,
        year = date.year
    )
}

private fun formatDuration(resources: Resources, totalMinutes: Int): String {
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours == 0 -> resources.getString(R.string.duration_minutes, minutes)
        minutes == 0 -> resources.getString(R.string.duration_hours, hours)
        else -> resources.getString(R.string.duration_hours_minutes, hours, minutes)
    }
}
