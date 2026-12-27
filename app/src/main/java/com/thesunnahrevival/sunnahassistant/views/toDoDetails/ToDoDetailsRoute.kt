package com.thesunnahrevival.sunnahassistant.views.toDoDetails

import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.asFlow
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.flowWithLifecycle
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.Frequency
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.data.model.entity.withCategory
import com.thesunnahrevival.sunnahassistant.utilities.SUPPORT_EMAIL
import com.thesunnahrevival.sunnahassistant.utilities.areNotificationsAllowed
import com.thesunnahrevival.sunnahassistant.utilities.cancelNotificationIfCompletedToday
import com.thesunnahrevival.sunnahassistant.utilities.formatDate
import com.thesunnahrevival.sunnahassistant.viewmodels.SettingsViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.SunnahAssistantViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.ToDoDetailsViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.ToDoForm
import com.thesunnahrevival.sunnahassistant.viewmodels.ToDoFormError
import com.thesunnahrevival.sunnahassistant.views.customviews.clampCalendarDate
import com.thesunnahrevival.sunnahassistant.views.shell.OverflowItem
import com.thesunnahrevival.sunnahassistant.views.shell.TopBarAction
import com.thesunnahrevival.sunnahassistant.views.utilities.CUSTOM_OFFSET_OPTION
import com.thesunnahrevival.sunnahassistant.views.utilities.NO_NOTIFICATION_OPTION
import com.thesunnahrevival.sunnahassistant.views.utilities.offsetByNotifyOption
import com.thesunnahrevival.sunnahassistant.views.utilities.rememberToDoLinkOpener
import java.time.LocalDate
import java.time.LocalTime

/** [onRequestNotificationPermission] must outlive this screen, which closes at the same moment. */
@Composable
fun ToDoDetailsRoute(
    mainViewModel: SunnahAssistantViewModel,
    settingsViewModel: SettingsViewModel,
    viewModel: ToDoDetailsViewModel,
    onTopBarChange: (title: String, actions: List<TopBarAction>, overflowItems: List<OverflowItem>) -> Unit,
    onOpenPrayerTimeSettings: () -> Unit,
    onOpenWebView: (link: String, predefinedToDoId: Int?) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onPrayerAlertsDisabled: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val openLink = rememberToDoLinkOpener(onOpenWebView)
    val mapper = remember(context) { ToDoDetailsMapper(context) }
    var openDialog by rememberSaveable {
        mutableStateOf(if (viewModel.isTemplate) ToDoDetailsDialog.TIME else null)
    }
    var snackbarMessage by remember { mutableStateOf<SnackbarMessage?>(null) }
    var nextSnackbarId by remember { mutableIntStateOf(1) }

    fun save(): Boolean {
        val errorMessage = when (viewModel.form.error) {
            ToDoFormError.NO_DAYS -> R.string.select_atleast_one_day
            ToDoFormError.NO_NAME -> R.string.name_cannot_be_empty
            null -> return saveToDo(
                context, mainViewModel, viewModel, onRequestNotificationPermission
            )
        }
        snackbarMessage = SnackbarMessage(nextSnackbarId++, context.getString(errorMessage))
        return false
    }

    ToDoDetailsTopBar(
        isNew = viewModel.isNew,
        canBeDeleted = viewModel.canBeDeleted,
        onTopBarChange = onTopBarChange,
        onSave = { if (save()) onClose() },
        onDelete = {
            openDialog = if (viewModel.toDo.frequency == Frequency.OneTime) {
                ToDoDetailsDialog.DELETE_ONE_TIME
            } else {
                ToDoDetailsDialog.DELETE_REPEATING
            }
        },
        onSaveAndShare = {
            if (save()) {
                shareText(context, mapper.getShareText(viewModel.form))
                onClose()
            }
        },
        onCancel = onClose
    )
    if (viewModel.toDo.isAutomaticPrayerTime()) {
        PrayerToDoUpdates(mainViewModel, viewModel, onPrayerAlertsDisabled)
    }

    val createNewCategoryLabel = stringResource(R.string.create_new_categories)
    val categoryOptions = remember(settings?.categories, createNewCategoryLabel) {
        settings?.categories.orEmpty().toList() + createNewCategoryLabel
    }
    ToDoDetailsScreen(
        uiState = remember(mapper, viewModel.toDo, viewModel.form, categoryOptions, snackbarMessage) {
            mapper.toUiState(viewModel.toDo, viewModel.form, categoryOptions, snackbarMessage)
        },
        onNameChange = { name -> viewModel.updateForm { copy(name = name) } },
        onFrequencySelected = { index ->
            viewModel.updateForm { withFrequency(Frequency.entries[index]) }
        },
        onDisabledFrequencyClick = { showToast(context, R.string.repeat_cannot_be_changed) },
        onCategorySelected = { index ->
            if (index == categoryOptions.lastIndex) {
                openDialog = ToDoDetailsDialog.ADD_CATEGORY
            } else {
                viewModel.updateForm { copy(category = categoryOptions[index]) }
            }
        },
        onDisabledCategoryClick = { showToast(context, R.string.category_cannot_be_changed) },
        onDateClick = { openDialog = ToDoDetailsDialog.DATE },
        onSelectDaysClick = { openDialog = ToDoDetailsDialog.DAYS },
        onTimeClick = {
            if (viewModel.toDo.isAutomaticPrayerTime()) {
                showToast(context, R.string.time_cannot_be_changed)
            } else {
                openDialog = ToDoDetailsDialog.TIME
            }
        },
        onNotifyOptionSelected = { index ->
            when (index) {
                NO_NOTIFICATION_OPTION -> viewModel.updateForm { withoutReminder() }
                CUSTOM_OFFSET_OPTION -> openDialog = ToDoDetailsDialog.CUSTOM_OFFSET
                else -> viewModel.updateForm { withReminder(offsetByNotifyOption.getValue(index)) }
            }
        },
        onMarkAsCompleteSelected = { index ->
            viewModel.updateForm { copy(isComplete = index == COMPLETE_OPTION) }
        },
        onAdditionalInfoChange = { info -> viewModel.updateForm { copy(additionalInfo = info) } },
        onTipClick = {
            if (viewModel.toDo.isAutomaticPrayerTime()) {
                onOpenPrayerTimeSettings()
            } else if (viewModel.toDo.hasTipLink) {
                openLink(viewModel.toDo.predefinedToDoLink, viewModel.toDo.id)
            }
        },
        onSnackbarShown = { shownId ->
            if (snackbarMessage?.id == shownId) snackbarMessage = null
        }
    )
    ToDoDetailsDialogs(
        uiState = getDialogsUiState(
            openDialog = openDialog,
            toDo = viewModel.toDo,
            form = viewModel.form,
            shownDate = viewModel.date,
            showHijriDate = settings?.includeHijriDateInCalendar ?: true
        ),
        onCategoryAdded = { name ->
            openDialog = null
            settingsViewModel.update { it.withCategory(name) }
            viewModel.updateForm { copy(category = name) }
        },
        onDateSelected = { date ->
            openDialog = null
            viewModel.updateForm { withDate(date.dayOfMonth, date.month.ordinal, date.year) }
        },
        onDaysSelected = { days ->
            if (days.isEmpty()) {
                Toast.makeText(context, R.string.select_atleast_one_day, Toast.LENGTH_SHORT).show()
            } else {
                openDialog = null
                viewModel.updateForm { copy(customScheduleDays = days.toSet()) }
            }
        },
        onTimeSelected = { time ->
            openDialog = null
            viewModel.updateForm { withTime(time) }
        },
        onOffsetSelected = { offsetInMinutes ->
            openDialog = null
            viewModel.updateForm { withReminder(offsetInMinutes) }
        },
        onDeleteOneTime = {
            openDialog = null
            mainViewModel.deleteToDo(viewModel.toDo)
            showToast(context, R.string.delete_to_do)
            onClose()
        },
        onDeleteRepeating = { deletion ->
            openDialog = null
            mainViewModel.deleteRepeatingToDo(viewModel.toDo, deletion, viewModel.date)
            onClose()
        },
        onDismiss = { openDialog = null }
    )
}

@Composable
private fun ToDoDetailsTopBar(
    isNew: Boolean,
    canBeDeleted: Boolean,
    onTopBarChange: (title: String, actions: List<TopBarAction>, overflowItems: List<OverflowItem>) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onSaveAndShare: () -> Unit,
    onCancel: () -> Unit
) {
    val title = stringResource(if (isNew) R.string.add_new_to_do else R.string.edit_to_do)
    val currentOnTopBarChange by rememberUpdatedState(onTopBarChange)
    val currentOnSave by rememberUpdatedState(onSave)
    val currentOnDelete by rememberUpdatedState(onDelete)
    val currentOnSaveAndShare by rememberUpdatedState(onSaveAndShare)
    val currentOnCancel by rememberUpdatedState(onCancel)

    LaunchedEffect(title, canBeDeleted) {
        currentOnTopBarChange(
            title,
            listOf(TopBarAction(R.string.save) { currentOnSave() }),
            listOf(
                if (canBeDeleted) {
                    OverflowItem(R.string.delete) { currentOnDelete() }
                } else {
                    OverflowItem(R.string.cancel) { currentOnCancel() }
                },
                OverflowItem(R.string.share_to_do) { currentOnSaveAndShare() }
            )
        )
    }
}

/** Follows the prayer times, which can change in Prayer Time Settings while this screen is open. */
@Composable
private fun PrayerToDoUpdates(
    mainViewModel: SunnahAssistantViewModel,
    viewModel: ToDoDetailsViewModel,
    onPrayerAlertsDisabled: () -> Unit
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val currentOnPrayerAlertsDisabled by rememberUpdatedState(onPrayerAlertsDisabled)
    LaunchedEffect(viewModel, lifecycle) {
        mainViewModel.getToDoLiveData(viewModel.toDo.id).asFlow().flowWithLifecycle(lifecycle)
            .collect { updatedToDo ->
                if (updatedToDo != null) {
                    viewModel.onPrayerTimeUpdated(updatedToDo)
                } else {
                    currentOnPrayerAlertsDisabled()
                    showToast(context, R.string.automatic_prayer_alerts_disabled)
                }
            }
    }
}

@Composable
private fun getDialogsUiState(
    openDialog: ToDoDetailsDialog?,
    toDo: ToDo,
    form: ToDoForm,
    shownDate: LocalDate,
    showHijriDate: Boolean
) = ToDoDetailsDialogsUiState(
    openDialog = openDialog,
    date = remember(form) { form.pickerDate },
    isMonthly = form.frequency == Frequency.Monthly,
    showHijriDate = showHijriDate,
    time = remember(form.time) { form.time ?: LocalTime.now() },
    customScheduleDays = form.customScheduleDays,
    offsetInMinutes = form.offsetInMinutes,
    deletionDateLabel = remember(shownDate) { shownDate.formatDate() },
    canDeleteFutureRepetitions = toDo.endsOnDate != shownDate.toString()
)

/** The monthly picker only shows days, in a month that has all 31 and starts on a Sunday. */
private val ToDoForm.pickerDate: LocalDate
    get() = if (frequency == Frequency.Monthly) {
        LocalDate.of(2017, 1, day.coerceIn(1, 31))
    } else {
        clampCalendarDate(LocalDate.of(year, 1, 1).plusMonths(month.toLong()).plusDays(day - 1L))
    }

/** Returns false if the to-do could not be saved. */
private fun saveToDo(
    context: Context,
    mainViewModel: SunnahAssistantViewModel,
    viewModel: ToDoDetailsViewModel,
    onRequestNotificationPermission: () -> Unit
): Boolean {
    val editedToDo = try {
        viewModel.createEditedToDo()
    } catch (exception: IllegalArgumentException) {
        Log.e("Exception", exception.toString())
        val message = context.getString(R.string.an_error_occurred, SUPPORT_EMAIL)
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        return false
    }
    if (viewModel.toDo.isAutomaticPrayerTime()) {
        savePrayerToDo(context, mainViewModel, viewModel.toDo, editedToDo)
    } else if (viewModel.isTemplate || editedToDo != viewModel.toDo) {
        mainViewModel.insertToDo(editedToDo)
        cancelNotificationIfCompletedToday(context, editedToDo)
        val isAdded = viewModel.isNew || viewModel.isTemplate
        showToast(
            context,
            if (isAdded) R.string.successfuly_added_sunnah_to_dos else R.string.successfully_updated
        )
        if (!areNotificationsAllowed(context)) {
            mainViewModel.incrementNotificationPermissionRequestsCount()
            onRequestNotificationPermission()
        }
    }
    return true
}

/** Only what can be changed for a single prayer time is saved. */
private fun savePrayerToDo(
    context: Context,
    mainViewModel: SunnahAssistantViewModel,
    savedToDo: ToDo,
    editedToDo: ToDo
) {
    val isChanged = editedToDo.additionalInfo != savedToDo.additionalInfo ||
        editedToDo.isReminderEnabled != savedToDo.isReminderEnabled ||
        editedToDo.offsetInMinutes != savedToDo.offsetInMinutes ||
        editedToDo.completedDates != savedToDo.completedDates
    if (!isChanged) return
    mainViewModel.updatePrayerTimeDetails(savedToDo, editedToDo)
    cancelNotificationIfCompletedToday(context, editedToDo)
    showToast(context, R.string.successfully_updated)
}

private fun shareText(context: Context, text: String) {
    val intent = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, text)
    runCatching {
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.share_to_do)))
    }
}

private fun showToast(context: Context, @StringRes message: Int) =
    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
