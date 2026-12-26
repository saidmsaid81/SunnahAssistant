package com.thesunnahrevival.sunnahassistant.views.home

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.material.SnackbarDuration
import androidx.compose.material.SnackbarHostState
import androidx.compose.material.SnackbarResult
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.ContextCompat
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.paging.compose.collectAsLazyPagingItems
import com.thesunnahrevival.sunnahassistant.BuildConfig
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.model.entity.Frequency
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.data.repositories.ToDoNudgeRepository
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import com.thesunnahrevival.sunnahassistant.utilities.cancelNotificationIfCompletedToday
import com.thesunnahrevival.sunnahassistant.utilities.formatTimeInMilliseconds
import com.thesunnahrevival.sunnahassistant.utilities.generateDateText
import com.thesunnahrevival.sunnahassistant.utilities.generateLocalDatefromDate
import com.thesunnahrevival.sunnahassistant.utilities.isReminderDisabled
import com.thesunnahrevival.sunnahassistant.viewmodels.TodayViewModel
import com.thesunnahrevival.sunnahassistant.views.customviews.clampCalendarDate
import com.thesunnahrevival.sunnahassistant.views.dialogs.DeleteToDoFragment
import com.thesunnahrevival.sunnahassistant.views.listeners.ToDoItemInteractionListener
import com.thesunnahrevival.sunnahassistant.views.shell.AppTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.Date
import java.util.GregorianCalendar
import java.util.TreeSet

open class TodayFragment : MenuBarFragment(), ToDoItemInteractionListener {

    private val todayViewModel: TodayViewModel by viewModels()
    private var appBannerState by mutableStateOf<AppBannerState?>(null)
    private var showOnboardingCoach by mutableStateOf(false)
    private var snackbarHostState: SnackbarHostState? = null

    override val tab: AppTab = AppTab.TODAY
    private var mAppSettings: AppSettings? = null

    protected open val showCalendar: Boolean = false
    protected open val calendarEventDates: Set<LocalDate> = emptySet()

    protected open fun onCalendarDateSelected(date: LocalDate) = Unit
    protected open fun onCalendarVisibleMonthChanged(year: Int, monthNumber: Int) = Unit

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        super.onCreateView(inflater, container, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            checkIfThereAreMalformedToDos()
            showNotificationRequestBanner()
        }

        val appContext = requireContext().applicationContext
        val hostState = SnackbarHostState()
        snackbarHostState = hostState

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SunnahAssistantTheme {
                    val settings by mainActivityViewModel.getSettings().observeAsState(
                        initial = mainActivityViewModel.settingsValue
                    )
                    val reminderParams by mainActivityViewModel.reminderParametersFlow.collectAsState()
                    val selectedDate = remember(reminderParams.first) {
                        generateLocalDatefromDate(Date(reminderParams.first))
                    }
                    val selectedCategory = reminderParams.second

                    val nudge by todayViewModel.nudge.collectAsState()
                    val incompleteToDos = mainActivityViewModel.incompleteToDosFlow.collectAsLazyPagingItems()
                    val completeToDos = mainActivityViewModel.completeToDosFlow.collectAsLazyPagingItems()

                    LaunchedEffect(settings) {
                        settings?.let { currentSettings ->
                            handleSettingsUpdate(currentSettings)
                        }
                    }

                    val sunriseTimeMillis = remember(settings, selectedDate) {
                        if (settings?.isAutomaticPrayerAlertsEnabled == true) {
                            mainActivityViewModel.getSunriseTime(settings = settings, date = selectedDate)
                        } else {
                            null
                        }
                    }
                    val sunriseTimeText = remember(sunriseTimeMillis) {
                        sunriseTimeMillis?.let { formatTimeInMilliseconds(appContext, it) }
                    }
                    val adhanTimes = remember(settings, selectedDate) {
                        mainActivityViewModel.getAdhanTimes(settings = settings, date = selectedDate)
                    }

                    var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
                    val lifecycleOwner = viewLifecycleOwner
                    LaunchedEffect(lifecycleOwner, adhanTimes) {
                        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                            while (true) {
                                val now = System.currentTimeMillis()
                                currentTimeMillis = now
                                val untilNextMinute = 60_000L - (now % 60_000L)
                                delay(untilNextMinute + 50L)
                            }
                        }
                    }

                    val categories = remember(settings) {
                        buildCategoryChips(settings)
                    }

                    val includeHijriDate = settings?.isDisplayHijriDate ?: true
                    val todayDate = remember(currentTimeMillis) { LocalDate.now() }
                    val dateHeaderHtml = remember(includeHijriDate, todayDate) {
                        if (!showCalendar) {
                            getString(
                                R.string.hijri_date,
                                generateDateText(includeHijriDate = includeHijriDate)
                            )
                        } else {
                            ""
                        }
                    }

                    val selectedDateText = remember(selectedDate, includeHijriDate, showCalendar) {
                        if (showCalendar) {
                            val gregorianCalendar = GregorianCalendar(
                                selectedDate.year,
                                selectedDate.month.ordinal,
                                selectedDate.dayOfMonth
                            )
                            generateDateText(gregorianCalendar, includeHijriDate)
                        } else {
                            ""
                        }
                    }

                    val nudgeText = remember(nudge, showCalendar) {
                        if (showCalendar || nudge == null) {
                            null
                        } else if (nudge!!.textArg != null) {
                            getString(nudge!!.textResId, nudge!!.textArg)
                        } else {
                            getString(nudge!!.textResId)
                        }
                    }

                    val uiState = TodayUiState(
                        showCalendar = showCalendar,
                        dateHeaderHtml = dateHeaderHtml,
                        isHijriDateShown = includeHijriDate,
                        selectedDateText = selectedDateText,
                        categories = categories,
                        selectedCategory = selectedCategory,
                        nudgeText = nudgeText,
                        banner = appBannerState,
                        sunriseTimeText = sunriseTimeText,
                        adhanTimes = adhanTimes,
                        currentTimeMillis = currentTimeMillis,
                        showOnboardingCoach = showOnboardingCoach && !showCalendar,
                        calendarSelectedDate = clampCalendarDate(selectedDate, todayDate),
                        calendarToday = todayDate,
                        includeHijriDateInCalendar = settings?.includeHijriDateInCalendar ?: true,
                        calendarEventDates = calendarEventDates
                    )

                    TodayScreen(
                        uiState = uiState,
                        incompleteToDos = incompleteToDos,
                        completeToDos = completeToDos,
                        snackbarHostState = hostState,
                        formatTime = { millis -> formatTimeInMilliseconds(appContext, millis) },
                        isReminderDisabled = { toDo -> isReminderDisabled(appContext, toDo) },
                        formatAdhanCountdown = { minutes ->
                            getString(R.string.adhan_in, formatDuration(minutes))
                        },
                        onCategorySelected = { category ->
                            mainActivityViewModel.setToDoParameters(category = category)
                        },
                        onNudgeClick = {
                            nudge?.let { handleNudgeAction(it) }
                        },
                        onNudgeDismiss = {
                            todayViewModel.dismissNudgesForToday()
                        },
                        onToDoClick = { toDo ->
                            openToDoDetails(toDo)
                        },
                        onToDoToggleComplete = { toDo, isChecked ->
                            onMarkAsComplete(userInitiated = true, isChecked = isChecked, toDo = toDo)
                        },
                        onToDoSwipeComplete = { toDo ->
                            onSwipeToMarkAsComplete(toDo)
                        },
                        onToDoSwipeDelete = { toDo ->
                            onSwipeToDelete(0, toDo)
                        },
                        onAddToDoClick = {
                            openToDoDetails(null)
                        },
                        onOnboardingFinish = {
                            showOnboardingCoach = false
                            if (incompleteToDos.itemCount > 0) {
                                incompleteToDos.peek(0)?.let { demoToDo ->
                                    onSwipeToDelete(0, demoToDo)
                                }
                            }
                        },
                        onCalendarDateSelected = ::onCalendarDateSelected,
                        onCalendarVisibleMonthChanged = ::onCalendarVisibleMonthChanged
                    )
                }
            }
        }
    }

    override fun onDestroyView() {
        snackbarHostState = null
        super.onDestroyView()
    }

    private fun handleSettingsUpdate(settings: AppSettings) {
        mAppSettings = settings
        mainActivityViewModel.settingsValue = settings

        todayViewModel.updateSettings(
            isPrayerAlertsEnabled = settings.isAutomaticPrayerAlertsEnabled,
            hasLocation = !settings.formattedAddress.isNullOrBlank()
        )

        if (!showCalendar) {
            val navController = findNavController()
            when {
                settings.isFirstLaunch -> {
                    if (navController.currentDestination?.id == R.id.todayFragment) {
                        navController.navigate(R.id.welcomeFragment)
                    }
                }
                settings.appVersionCode < BuildConfig.VERSION_CODE -> {
                    if (navController.currentDestination?.id == R.id.todayFragment) {
                        navController.navigate(R.id.changelogFragment)
                    }
                }
                settings.showOnBoardingTutorial -> {
                    showOnboardingCoach = true
                    val updated = settings.copy(showOnBoardingTutorial = false)
                    mAppSettings = updated
                    mainActivityViewModel.settingsValue = updated
                    mainActivityViewModel.updateSettings(updated)
                }
            }
        }
    }

    private fun buildCategoryChips(settings: AppSettings?): List<CategoryChipItem> {
        val categories = settings?.categories ?: return emptyList()
        val displayAllLabel = getString(R.string.display_all)
        val prayerCategory = resources.getStringArray(R.array.categories)[2]

        return buildList {
            add(CategoryChipItem(label = displayAllLabel, filterValue = ""))
            add(CategoryChipItem(label = prayerCategory, filterValue = prayerCategory))
            for (category in categories) {
                if (category != prayerCategory) {
                    add(CategoryChipItem(label = category, filterValue = category))
                }
            }
        }
    }

    private fun handleNudgeAction(nudge: ToDoNudgeRepository.Nudge) {
        when (nudge.actionType) {
            is ToDoNudgeRepository.NudgeActionType.NavigateToPrayerSettings -> {
                findNavController().navigate(R.id.prayerTimeSettingsFragment)
            }
            is ToDoNudgeRepository.NudgeActionType.NavigateToToDoDetails -> {
                nudge.toDoId?.let { toDoId ->
                    val templateToDos = mainActivityViewModel.getTemplateToDos()
                    templateToDos[toDoId]?.let { template ->
                        mainActivityViewModel.selectedToDo = template.second
                        mainActivityViewModel.isToDoTemplate = true
                        findNavController().navigate(R.id.toDoDetailsFragment)
                    }
                }
            }
        }
    }

    fun showAppBanner(banner: AppBannerState) {
        appBannerState = banner
    }

    fun dismissAppBanner() {
        appBannerState = null
    }

    override fun onSwipeToDelete(position: Int, toDo: ToDo) {
        val dialogFragment = DeleteToDoFragment()
        dialogFragment.arguments = Bundle().apply {
            putSerializable(DeleteToDoFragment.TODO, toDo)
        }
        dialogFragment.setOnToDoDeleteListener(this)
        dialogFragment.show(requireActivity().supportFragmentManager, "dialog")
    }

    override fun showUndoDeleteSnackbar(toDo: ToDo) {
        val hostState = snackbarHostState ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            hostState.currentSnackbarData?.dismiss()
            val result = hostState.showSnackbar(
                message = getString(R.string.delete_to_do),
                actionLabel = getString(R.string.undo_delete),
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                mainActivityViewModel.insertToDo(toDo.copy())
            }
        }
    }

    override fun showPrayerTimeDeletionError() {
        val hostState = snackbarHostState ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            hostState.currentSnackbarData?.dismiss()
            hostState.showSnackbar(
                message = getString(R.string.cannot_delete_prayer_time),
                duration = SnackbarDuration.Short
            )
        }
    }

    override fun onMarkAsComplete(
        userInitiated: Boolean,
        isChecked: Boolean?,
        toDo: ToDo
    ) {
        if (!userInitiated) return
        val completedDates = TreeSet(toDo.completedDates)
        val dateKey = mainActivityViewModel.selectedToDoDate.toString()
        when (isChecked) {
            true -> completedDates.add(dateKey)
            false -> completedDates.remove(dateKey)
            null -> {
                if (completedDates.contains(dateKey)) {
                    completedDates.remove(dateKey)
                } else {
                    completedDates.add(dateKey)
                }
            }
        }

        val toDoCopy = toDo.copy(completedDates = completedDates)
        mainActivityViewModel.updateToDo(toDoCopy)
        cancelNotificationIfCompletedToday(requireContext(), toDoCopy)
    }

    override fun launchToDoDetailsFragment(v: View, toDo: ToDo?) {
        openToDoDetails(toDo)
    }

    private fun openToDoDetails(toDo: ToDo?) {
        val categoriesTreeSet = mAppSettings?.categories
        val uncategorized = resources.getStringArray(R.array.categories).getOrNull(0)
        val category = if (mainActivityViewModel.categoryToDisplay.isBlank()) {
            categoriesTreeSet?.find { it == uncategorized }
        } else {
            categoriesTreeSet?.find { it == mainActivityViewModel.categoryToDisplay } ?: uncategorized
        }
        if (category != null) {
            mainActivityViewModel.selectedToDo = toDo
                ?: ToDo(
                    name = "",
                    frequency = Frequency.OneTime,
                    category = category,
                    day = mainActivityViewModel.selectedToDoDate.dayOfMonth,
                    month = mainActivityViewModel.selectedToDoDate.month.ordinal,
                    year = mainActivityViewModel.selectedToDoDate.year
                )

            findNavController().navigate(R.id.toDoDetailsFragment)
        }
    }

    private suspend fun checkIfThereAreMalformedToDos() {
        val malformedToDos = mainActivityViewModel.getMalformedToDos().firstOrNull()
        if (!malformedToDos.isNullOrEmpty()) {
            withContext(Dispatchers.Main) {
                if (isAdded) {
                    findNavController().navigate(R.id.resolveMalformedToDosFragment)
                }
            }
        }
    }

    private suspend fun showNotificationRequestBanner() {
        val ctx = context ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                ctx,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_DENIED
        ) {
            val notificationPermissionRequestsCount =
                mainActivityViewModel.getNotificationPermissionRequestsCount()
            if (notificationPermissionRequestsCount > 0) {
                withContext(Dispatchers.Main) {
                    if (!isAdded) return@withContext
                    showAppBanner(
                        AppBannerState(
                            message = getString(R.string.fix_notifications),
                            iconRes = R.drawable.ic_notifications_banner,
                            positiveLabel = getString(R.string.go_to_settings),
                            negativeLabel = getString(R.string.don_t_show_this),
                            onPositiveClick = {
                                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, requireActivity().packageName)
                                }
                                startActivity(intent)
                                dismissAppBanner()
                            },
                            onNegativeClick = {
                                mainActivityViewModel.hideFixNotificationsBanner()
                                dismissAppBanner()
                            }
                        )
                    )
                }
            }
        }
    }

    private fun formatDuration(totalMinutes: Int): String {
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return when {
            hours == 0 -> getString(R.string.duration_minutes, minutes)
            minutes == 0 -> getString(R.string.duration_hours, hours)
            else -> getString(R.string.duration_hours_minutes, hours, minutes)
        }
    }

    override fun onResume() {
        super.onResume()
        if (!showCalendar) {
            mainActivityViewModel.setToDoParameters(System.currentTimeMillis())
        }
    }
}