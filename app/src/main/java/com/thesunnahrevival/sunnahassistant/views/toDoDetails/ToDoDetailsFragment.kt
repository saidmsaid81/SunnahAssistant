package com.thesunnahrevival.sunnahassistant.views.toDoDetails

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.util.Patterns
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.ContextCompat
import androidx.core.view.MenuHost
import androidx.core.view.MenuProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.Frequency
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import com.thesunnahrevival.sunnahassistant.utilities.InAppBrowser
import com.thesunnahrevival.sunnahassistant.utilities.REQUEST_NOTIFICATION_PERMISSION_CODE
import com.thesunnahrevival.sunnahassistant.utilities.SUPPORT_EMAIL
import com.thesunnahrevival.sunnahassistant.utilities.cancelNotificationIfCompletedToday
import com.thesunnahrevival.sunnahassistant.utilities.daySuffixes
import com.thesunnahrevival.sunnahassistant.utilities.formatTimeInMilliseconds
import com.thesunnahrevival.sunnahassistant.utilities.getFormattedOffset
import com.thesunnahrevival.sunnahassistant.utilities.getLocale
import com.thesunnahrevival.sunnahassistant.utilities.getSunnahAssistantAppLink
import com.thesunnahrevival.sunnahassistant.utilities.getTimestampInSeconds
import com.thesunnahrevival.sunnahassistant.views.MainActivity
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment
import com.thesunnahrevival.sunnahassistant.views.dialogs.AddCategoryDialogFragment
import com.thesunnahrevival.sunnahassistant.views.dialogs.DatePickerFragment
import com.thesunnahrevival.sunnahassistant.views.dialogs.DeleteToDoFragment
import com.thesunnahrevival.sunnahassistant.views.dialogs.EnterOffsetFragment
import com.thesunnahrevival.sunnahassistant.views.dialogs.SelectDaysDialogFragment
import com.thesunnahrevival.sunnahassistant.views.dialogs.TimePickerFragment
import java.net.MalformedURLException
import java.text.DateFormatSymbols
import java.text.ParseException
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.GregorianCalendar
import java.util.TreeSet

open class ToDoDetailsFragment : SunnahAssistantFragment(),
    SelectDaysDialogFragment.SelectDaysDialogListener,
    DatePickerFragment.OnDateSelectedListener,
    TimePickerFragment.OnTimeSetListener,
    MenuProvider,
    EnterOffsetFragment.EnterOffsetFragmentListener {

    private lateinit var mToDo: ToDo
    private var inAppBrowser: InAppBrowser? = null
    private var hasInitializedForm = false
    private var hasShownTemplateTimePicker = false
    private var nextSnackbarId = 1

    private var name by mutableStateOf("")
    private var additionalInfo by mutableStateOf("")
    private var frequency by mutableStateOf(Frequency.OneTime)
    private var category by mutableStateOf("")
    private var day by mutableIntStateOf(LocalDate.now().dayOfMonth)
    private var month by mutableIntStateOf(LocalDate.now().month.ordinal)
    private var year by mutableIntStateOf(LocalDate.now().year)
    private var customScheduleDays by mutableStateOf<Set<Int>>(emptySet())
    private var timeString by mutableStateOf("")
    private var isReminderEnabled by mutableStateOf(false)
    private var offsetInMinutes by mutableIntStateOf(0)
    private var isComplete by mutableStateOf(false)
    private var showDeleteOneTimeDialog by mutableStateOf(false)
    private var snackbarMessage by mutableStateOf<SnackbarMessage?>(null)

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (!hasInitializedForm) return
        outState.putString(STATE_NAME, name)
        outState.putString(STATE_ADDITIONAL_INFO, additionalInfo)
        outState.putInt(STATE_FREQUENCY, frequency.ordinal)
        outState.putString(STATE_CATEGORY, category)
        outState.putInt(STATE_DAY, day)
        outState.putInt(STATE_MONTH, month)
        outState.putInt(STATE_YEAR, year)
        outState.putIntArray(STATE_CUSTOM_DAYS, customScheduleDays.sorted().toIntArray())
        outState.putString(STATE_TIME_STRING, timeString)
        outState.putBoolean(STATE_REMINDER_ENABLED, isReminderEnabled)
        outState.putInt(STATE_OFFSET_MINUTES, offsetInMinutes)
        outState.putBoolean(STATE_IS_COMPLETE, isComplete)
        outState.putBoolean(STATE_SHOW_DELETE_DIALOG, showDeleteOneTimeDialog)
        outState.putBoolean(STATE_SHOWN_TEMPLATE_TIME_PICKER, hasShownTemplateTimePicker)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        super.onCreateView(inflater, container, savedInstanceState)

        mToDo = mainActivityViewModel.selectedToDo
        (requireActivity() as MainActivity).supportActionBar?.setTitle(
            if (mToDo.id == 0) R.string.add_new_to_do else R.string.edit_to_do
        )

        if (!hasInitializedForm) {
            initializeFormState(savedInstanceState)
            hasInitializedForm = true
        }

        val frequencyOptions = resources.getStringArray(R.array.frequency).toList()
        val notifyOptions = resources.getStringArray(R.array.notify_options)
        val notifyOptionsList = notifyOptions.toList()
        val offsetOptions = resources.getStringArray(R.array.offset_options)
        val markAsCompleteOptions = resources.getStringArray(R.array.mark_as_complete_options).toList()
        val createNewCategoryLabel = getString(R.string.create_new_categories)
        val timeNotSetLabel = getString(R.string.time_not_set)
        val hoursLabel = getString(R.string.hours)
        val minutesLabel = getString(R.string.minutes)
        val onTimeLabel = notifyOptions.getOrElse(1) { "" }
        val selectAtLeastOneDayLabel = getString(R.string.select_atleast_one_day)
        val settingsLiveData = mainActivityViewModel.getSettings()
        val isAutomaticPrayer = mToDo.isAutomaticPrayerTime()
        val tipInfo = buildTipInfo(isAutomaticPrayer)

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val settings by settingsLiveData.observeAsState(
                    initial = mainActivityViewModel.settingsValue
                )
                LaunchedEffect(settings) {
                    if (settings != null) {
                        mainActivityViewModel.settingsValue = settings
                    }
                }

                val currentSettings = settings ?: mainActivityViewModel.settingsValue
                val categoryOptions = remember(currentSettings?.categories, createNewCategoryLabel) {
                    buildCategoryOptions(currentSettings?.categories, createNewCategoryLabel)
                }

                val isTimeSet = timeString != timeNotSetLabel && timeString.isNotBlank()
                val effectiveReminderEnabled = isTimeSet && isReminderEnabled
                val effectiveOffset = if (effectiveReminderEnabled) offsetInMinutes else 0
                val dateLabel = remember(frequency, day, month, year) {
                    formatDateLabel(frequency, day, month, year)
                }
                val selectedDaysLabel = remember(frequency, customScheduleDays) {
                    formatSelectedDaysLabel(frequency, customScheduleDays, selectAtLeastOneDayLabel)
                }
                val notifyLabel = remember(effectiveReminderEnabled, effectiveOffset) {
                    formatNotifyLabel(
                        isEnabled = effectiveReminderEnabled,
                        offset = effectiveOffset,
                        notifyOptions = notifyOptions,
                        offsetOptions = offsetOptions,
                        hoursLabel = hoursLabel,
                        minutesLabel = minutesLabel,
                        onTimeLabel = onTimeLabel
                    )
                }
                val selectedNotifyOptionIndex = remember(effectiveReminderEnabled, effectiveOffset) {
                    mapNotifyOptionIndex(effectiveReminderEnabled, effectiveOffset)
                }

                val uiState = ToDoDetailsUiState(
                    name = name,
                    additionalInfo = additionalInfo,
                    frequency = frequency,
                    frequencyOptions = frequencyOptions,
                    category = category,
                    categoryOptions = categoryOptions,
                    dateLabel = dateLabel,
                    selectedDaysLabel = selectedDaysLabel,
                    timeLabel = timeString,
                    isTimeSet = isTimeSet,
                    notifyLabel = notifyLabel,
                    notifyOptions = notifyOptionsList,
                    selectedNotifyOptionIndex = selectedNotifyOptionIndex,
                    isComplete = isComplete,
                    markAsCompleteOptions = markAsCompleteOptions,
                    isAutomaticPrayerTime = isAutomaticPrayer,
                    tipText = tipInfo.first,
                    isTipClickable = tipInfo.second,
                    showDeleteOneTimeDialog = showDeleteOneTimeDialog,
                    snackbarMessage = snackbarMessage
                )

                SunnahAssistantTheme {
                    ToDoDetailsScreen(
                        uiState = uiState,
                        onNameChange = { name = it },
                        onFrequencySelected = { index ->
                            val selected = Frequency.values().getOrNull(index)
                                ?: return@ToDoDetailsScreen
                            frequency = selected
                            normalizeDateForFrequency(selected, day, month, year)
                        },
                        onDisabledFrequencyClick = {
                            showToast(R.string.repeat_cannot_be_changed)
                        },
                        onCategorySelected = { index ->
                            val selected = categoryOptions.getOrNull(index)
                                ?: return@ToDoDetailsScreen
                            if (selected == createNewCategoryLabel) {
                                AddCategoryDialogFragment().show(
                                    requireActivity().supportFragmentManager,
                                    "addCategoryDialog"
                                )
                            } else {
                                category = selected
                            }
                        },
                        onDisabledCategoryClick = {
                            showToast(R.string.category_cannot_be_changed)
                        },
                        onDateClick = {
                            showDatePicker(
                                showHijriDate = currentSettings?.includeHijriDateInCalendar ?: true
                            )
                        },
                        onSelectDaysClick = {
                            showSelectDaysDialog()
                        },
                        onTimeClick = {
                            if (isAutomaticPrayer) {
                                showToast(R.string.time_cannot_be_changed)
                            } else {
                                showTimePicker()
                            }
                        },
                        onNotifyOptionSelected = { index ->
                            handleNotifyOptionSelected(index)
                        },
                        onMarkAsCompleteSelected = { index ->
                            isComplete = index == 1
                        },
                        onAdditionalInfoChange = { additionalInfo = it },
                        onTipClick = {
                            handleTipClick(isAutomaticPrayer)
                        },
                        onConfirmDeleteOneTime = {
                            showDeleteOneTimeDialog = false
                            mainActivityViewModel.deleteToDo(mToDo)
                            showToast(R.string.delete_to_do)
                            findNavController().navigateUp()
                        },
                        onDismissDeleteOneTime = {
                            showDeleteOneTimeDialog = false
                        },
                        onSnackbarShown = { shownId ->
                            if (snackbarMessage?.id == shownId) {
                                snackbarMessage = null
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val menuHost: MenuHost = requireActivity()
        menuHost.addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.STARTED)

        if (savedInstanceState == null) {
            AddCategoryDialogFragment.category.value = ""
        }
        AddCategoryDialogFragment.category.observe(viewLifecycleOwner) { createdCategory ->
            if (!createdCategory.isNullOrBlank()) {
                category = createdCategory
                AddCategoryDialogFragment.category.value = ""
            }
        }

        if (mToDo.predefinedToDoInfo.isNotBlank()) {
            inAppBrowser = InAppBrowser(requireContext(), viewLifecycleOwner.lifecycleScope)
        }

        if (mToDo.isAutomaticPrayerTime()) {
            observeAutomaticPrayerToDo()
        }

        if (!hasShownTemplateTimePicker && mainActivityViewModel.isToDoTemplate) {
            hasShownTemplateTimePicker = true
            showTimePicker()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        inAppBrowser = null
    }

    override fun onDestroy() {
        super.onDestroy()
        if (activity?.isChangingConfigurations == false) {
            mainActivityViewModel.isToDoTemplate = false
        }
    }

    private fun initializeFormState(savedInstanceState: Bundle?) {
        if (savedInstanceState != null) {
            name = savedInstanceState.getString(STATE_NAME, mToDo.name.orEmpty())
            additionalInfo =
                savedInstanceState.getString(STATE_ADDITIONAL_INFO, mToDo.additionalInfo.orEmpty())
            val savedFreqOrdinal = savedInstanceState.getInt(
                STATE_FREQUENCY,
                mToDo.frequency?.ordinal ?: Frequency.OneTime.ordinal
            )
            frequency = Frequency.values().getOrElse(savedFreqOrdinal) { Frequency.OneTime }
            category = savedInstanceState.getString(STATE_CATEGORY, mToDo.category.orEmpty())
            day = savedInstanceState.getInt(STATE_DAY, mToDo.day)
            month = savedInstanceState.getInt(STATE_MONTH, mToDo.month)
            year = savedInstanceState.getInt(STATE_YEAR, mToDo.year)
            customScheduleDays =
                savedInstanceState.getIntArray(STATE_CUSTOM_DAYS)?.toSet() ?: emptySet()
            timeString = savedInstanceState.getString(
                STATE_TIME_STRING,
                formatTimeInMilliseconds(requireContext(), mToDo.timeInMilliseconds)
            )
            isReminderEnabled = savedInstanceState.getBoolean(STATE_REMINDER_ENABLED, false)
            offsetInMinutes = savedInstanceState.getInt(STATE_OFFSET_MINUTES, mToDo.offsetInMinutes)
            isComplete = savedInstanceState.getBoolean(STATE_IS_COMPLETE, false)
            showDeleteOneTimeDialog = savedInstanceState.getBoolean(STATE_SHOW_DELETE_DIALOG, false)
            hasShownTemplateTimePicker =
                savedInstanceState.getBoolean(STATE_SHOWN_TEMPLATE_TIME_PICKER, false)
            return
        }

        name = mToDo.name.orEmpty()
        additionalInfo = mToDo.additionalInfo.orEmpty()
        frequency = mToDo.frequency ?: Frequency.OneTime
        category = mToDo.category.orEmpty()
        customScheduleDays = mToDo.customScheduleDays?.toSet() ?: emptySet()
        normalizeDateForFrequency(frequency, mToDo.day, mToDo.month, mToDo.year)
        timeString = formatTimeInMilliseconds(requireContext(), mToDo.timeInMilliseconds)
        if (mToDo.id == 0) {
            isReminderEnabled = false
            offsetInMinutes = 0
        } else {
            isReminderEnabled = mToDo.isReminderEnabled || mToDo.offsetInMinutes != 0
            offsetInMinutes = mToDo.offsetInMinutes
        }
        isComplete = mToDo.isComplete(mainActivityViewModel.selectedToDoDate)
    }

    private fun observeAutomaticPrayerToDo() {
        mainActivityViewModel.getToDoLiveData(mToDo.id).observe(viewLifecycleOwner) { liveToDo ->
            if (liveToDo != null) {
                timeString = formatTimeInMilliseconds(requireContext(), liveToDo.timeInMilliseconds)
                if (liveToDo.isReminderEnabled != mToDo.isReminderEnabled ||
                    liveToDo.offsetInMinutes != mToDo.offsetInMinutes
                ) {
                    isReminderEnabled = liveToDo.isReminderEnabled
                    offsetInMinutes = liveToDo.offsetInMinutes
                }
                mToDo = liveToDo
                mainActivityViewModel.selectedToDo = liveToDo
            } else {
                findNavController().popBackStack(R.id.todayFragment, false)
                showToast(R.string.automatic_prayer_alerts_disabled)
            }
        }
    }

    private fun buildCategoryOptions(
        categories: TreeSet<String>?,
        createNewCategoryLabel: String
    ): List<String> {
        val result = ArrayList<String>(categories ?: emptySet())
        if (result.lastOrNull() != createNewCategoryLabel) {
            result.add(createNewCategoryLabel)
        }
        return result
    }

    private fun buildTipInfo(isAutomaticPrayer: Boolean): Pair<String, Boolean> {
        if (isAutomaticPrayer) {
            val timeInMillis = GregorianCalendar.getInstance()
                .apply { set(mToDo.year, mToDo.month, mToDo.day) }
                .timeInMillis
            val formattedDate = SimpleDateFormat("EEEE d MMMM, yyyy", getLocale())
                .format(Date(timeInMillis))
            val text = getString(
                R.string.automatic_prayer_time_info,
                mToDo.name.orEmpty(),
                formattedDate
            )
            return text to true
        }
        if (mToDo.predefinedToDoInfo.isNotBlank()) {
            val clickable = Patterns.WEB_URL.matcher(mToDo.predefinedToDoLink).matches()
            return mToDo.predefinedToDoInfo to clickable
        }
        return "" to false
    }

    private fun normalizeDateForFrequency(
        targetFrequency: Frequency,
        candidateDay: Int,
        candidateMonth: Int,
        candidateYear: Int
    ) {
        val today = LocalDate.now()
        when (targetFrequency) {
            Frequency.OneTime -> {
                if (candidateYear >= 1970) {
                    val normalizedMonth =
                        if (candidateMonth in 0..11) candidateMonth else today.month.ordinal
                    val lengthOfMonth =
                        LocalDate.of(candidateYear, normalizedMonth + 1, 1).lengthOfMonth()
                    year = candidateYear
                    month = normalizedMonth
                    day = if (candidateDay in 1..lengthOfMonth) candidateDay else 1
                } else {
                    day = today.dayOfMonth
                    month = today.month.ordinal
                    year = today.year
                }
            }
            Frequency.Monthly -> {
                day = if (candidateDay in 1..31) candidateDay else today.dayOfMonth
            }
            Frequency.Daily, Frequency.Weekly -> Unit
        }
    }

    private fun formatDateLabel(
        currentFrequency: Frequency,
        currentDay: Int,
        currentMonth: Int,
        currentYear: Int
    ): String {
        val daySuffix = daySuffixes[currentDay.coerceIn(0, daySuffixes.lastIndex)]
        return when (currentFrequency) {
            Frequency.OneTime -> {
                val locale = getLocale()
                val date = try {
                    SimpleDateFormat("dd/MM/yyyy", locale)
                        .parse("$currentDay/${currentMonth + 1}/$currentYear") ?: Date()
                } catch (_: ParseException) {
                    Date()
                }
                val monthYear = SimpleDateFormat("MMM, yyyy", locale).format(date)
                getString(R.string.one_time_frequency_display, "$daySuffix $monthYear")
            }
            Frequency.Monthly -> {
                getString(R.string.monthly_frequency_display, daySuffix)
            }
            Frequency.Daily, Frequency.Weekly -> ""
        }
    }

    private fun formatSelectedDaysLabel(
        currentFrequency: Frequency,
        days: Set<Int>,
        emptyPrompt: String
    ): String {
        if (currentFrequency != Frequency.Weekly) return ""
        val sortedDays = days.sorted()
        if (sortedDays.isEmpty()) return emptyPrompt
        val shortWeekdays = DateFormatSymbols.getInstance(getLocale()).shortWeekdays
        return sortedDays.mapNotNull { dayIndex ->
            shortWeekdays.getOrNull(dayIndex)?.takeIf { it.isNotBlank() }
        }.joinToString(", ").ifBlank { emptyPrompt }
    }

    private fun formatNotifyLabel(
        isEnabled: Boolean,
        offset: Int,
        notifyOptions: Array<String>,
        offsetOptions: Array<String>,
        hoursLabel: String,
        minutesLabel: String,
        onTimeLabel: String
    ): String {
        if (!isEnabled) {
            return notifyOptions.getOrElse(0) { "" }
        }
        return when (offset) {
            0 -> notifyOptions.getOrElse(1) { "" }
            -5 -> notifyOptions.getOrElse(2) { "" }
            -15 -> notifyOptions.getOrElse(3) { "" }
            -30 -> notifyOptions.getOrElse(4) { "" }
            else -> getFormattedOffset(offset, offsetOptions, hoursLabel, minutesLabel, onTimeLabel)
        }
    }

    private fun mapNotifyOptionIndex(isEnabled: Boolean, offset: Int): Int {
        if (!isEnabled) return 0
        return when (offset) {
            0 -> 1
            -5 -> 2
            -15 -> 3
            -30 -> 4
            else -> 5
        }
    }

    private fun handleNotifyOptionSelected(optionIndex: Int) {
        when (optionIndex) {
            0 -> {
                isReminderEnabled = false
                offsetInMinutes = 0
            }
            1 -> {
                isReminderEnabled = true
                offsetInMinutes = 0
            }
            2 -> {
                isReminderEnabled = true
                offsetInMinutes = -5
            }
            3 -> {
                isReminderEnabled = true
                offsetInMinutes = -15
            }
            4 -> {
                isReminderEnabled = true
                offsetInMinutes = -30
            }
            else -> {
                val enterOffsetFragment = EnterOffsetFragment()
                enterOffsetFragment.setListener(this, -1)
                enterOffsetFragment.arguments = Bundle().apply {
                    putInt(EnterOffsetFragment.CURRENT_VALUE, offsetInMinutes)
                }
                enterOffsetFragment.show(requireActivity().supportFragmentManager, "$-1")
            }
        }
    }

    private fun handleTipClick(isAutomaticPrayer: Boolean) {
        if (isAutomaticPrayer) {
            findNavController().navigate(R.id.prayerTimeSettingsFragment)
            return
        }
        if (mToDo.predefinedToDoInfo.isNotBlank() &&
            Patterns.WEB_URL.matcher(mToDo.predefinedToDoLink).matches()
        ) {
            try {
                inAppBrowser?.launchInAppBrowser(
                    mToDo.predefinedToDoLink,
                    findNavController(),
                    predefinedToDoId = mToDo.id
                )
            } catch (exception: MalformedURLException) {
                Log.e("MalformedURLException", exception.message.toString())
                showToast(R.string.something_wrong)
            }
        }
    }

    private fun showDatePicker(showHijriDate: Boolean) {
        val datePickerFragment = DatePickerFragment().apply {
            arguments = Bundle().apply {
                putInt(DatePickerFragment.DAY, day)
                putInt(DatePickerFragment.MONTH, month)
                putInt(DatePickerFragment.YEAR, year)
                putBoolean(DatePickerFragment.SHOWALLMONTHS, frequency == Frequency.OneTime)
                putBoolean(DatePickerFragment.SHOWHIJRIDATE, showHijriDate)
            }
            setListener(this@ToDoDetailsFragment)
        }
        datePickerFragment.show(requireActivity().supportFragmentManager, "datePicker")
    }

    private fun showSelectDaysDialog() {
        val dialogFragment = SelectDaysDialogFragment.newInstance(TreeSet(customScheduleDays))
        dialogFragment.setListener(this)
        dialogFragment.show(requireActivity().supportFragmentManager, "selectDays")
    }

    private fun showTimePicker() {
        val timePickerFragment = TimePickerFragment.newInstance(timeString)
        timePickerFragment.setListener(this)
        val fragmentManager = activity?.supportFragmentManager ?: return
        timePickerFragment.show(fragmentManager, "timePicker")
    }

    override fun onSelectDaysDialogPositiveClick(checkedDays: TreeSet<Int>) {
        if (checkedDays.isNotEmpty()) {
            customScheduleDays = checkedDays.toSet()
        }
    }

    override fun onDateSelected(day: Int, month: Int, year: Int) {
        normalizeDateForFrequency(frequency, day, month, year)
    }

    override fun onTimeSet(timeString: String) {
        val timeNotSetLabel = getString(R.string.time_not_set)
        val wasTimeNotSet = this.timeString == timeNotSetLabel
        this.timeString = timeString
        if (wasTimeNotSet && timeString != timeNotSetLabel) {
            isReminderEnabled = true
            offsetInMinutes = 0
        }
    }

    override fun onOffsetSave(offsetInMinutes: Int, index: Int) {
        this.isReminderEnabled = true
        this.offsetInMinutes = offsetInMinutes
    }

    private fun shareToDoText(): String {
        val frequencyOptions = resources.getStringArray(R.array.frequency)
        val frequencyValue = frequencyOptions.getOrElse(frequency.ordinal) { "" }
        val dateText = when (frequency) {
            Frequency.OneTime, Frequency.Monthly -> formatDateLabel(frequency, day, month, year)
            Frequency.Daily -> frequencyValue
            Frequency.Weekly -> formatSelectedDaysLabel(
                frequency,
                customScheduleDays,
                getString(R.string.select_atleast_one_day)
            )
        }
        val completedText = resources.getStringArray(R.array.mark_as_complete_options)
            .getOrElse(if (isComplete) 1 else 0) { "" }

        return "${getString(R.string.to_do)}: $name\n" +
            "${getString(R.string.to_do_category)}: $category\n" +
            "${getString(R.string.date)}: $dateText\n" +
            "${getString(R.string.time_label)}: $timeString\n" +
            "${getString(R.string.completed)}: $completedText\n\n" +
            getString(
                R.string.app_promotional_message,
                getSunnahAssistantAppLink(utmCampaign = "Share-To-Do")
            )
    }

    private fun deleteToDo() {
        if (mToDo.frequency == Frequency.OneTime) {
            showDeleteOneTimeDialog = true
        } else {
            val dialogFragment = DeleteToDoFragment().apply {
                arguments = Bundle().apply {
                    putSerializable(DeleteToDoFragment.TODO, mToDo)
                }
            }
            dialogFragment.show(requireActivity().supportFragmentManager, "dialog")
            dialogFragment.setOnDismissListener(object : DeleteToDoFragment.OnDismissListener {
                override fun onDismiss() {
                    findNavController().navigateUp()
                }
            })
        }
    }

    private fun saveToDo(navigateUpAfterSave: Boolean = true): Boolean {
        val newToDo = createNewToDo() ?: return false
        if (mToDo.isAutomaticPrayerTime()) {
            if (newToDo.additionalInfo != mToDo.additionalInfo ||
                mToDo.isReminderEnabled != newToDo.isReminderEnabled ||
                mToDo.offsetInMinutes != newToDo.offsetInMinutes ||
                mToDo.completedDates != newToDo.completedDates
            ) {
                mainActivityViewModel.updatePrayerTimeDetails(mToDo, newToDo)
                cancelNotificationIfCompletedToday(requireContext(), newToDo)
                showToast(R.string.successfully_updated)
            }
        } else if (mToDo != newToDo || mainActivityViewModel.isToDoTemplate) {
            mainActivityViewModel.insertToDo(newToDo)
            cancelNotificationIfCompletedToday(requireContext(), newToDo)
            if (newToDo.id == 0 || mainActivityViewModel.isToDoTemplate) {
                mainActivityViewModel.isToDoTemplate = false
                showToast(R.string.successfuly_added_sunnah_to_dos)
            } else {
                showToast(R.string.successfully_updated)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    requireContext(),
                    android.Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_DENIED
            ) {
                mainActivityViewModel.incrementNotificationPermissionRequestsCount()
                requireActivity().requestPermissions(
                    arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                    REQUEST_NOTIFICATION_PERMISSION_CODE
                )
            }
        }
        if (navigateUpAfterSave) {
            findNavController().navigateUp()
        }
        return true
    }

    private fun createNewToDo(): ToDo? {
        if (frequency == Frequency.Weekly && customScheduleDays.isEmpty()) {
            showValidationSnackbar(R.string.select_atleast_one_day)
            return null
        }

        if (name.isBlank()) {
            showValidationSnackbar(R.string.name_cannot_be_empty)
            return null
        }

        val completedDates = TreeSet(mToDo.completedDates)
        val selectedDateKey = mainActivityViewModel.selectedToDoDate.toString()
        if (isComplete) {
            completedDates.add(selectedDateKey)
        } else {
            completedDates.remove(selectedDateKey)
        }

        val timeNotSetLabel = getString(R.string.time_not_set)
        val isTimeSet = timeString != timeNotSetLabel && timeString.isNotBlank()
        val effectiveReminderEnabled = isTimeSet && isReminderEnabled
        val effectiveOffset = if (effectiveReminderEnabled) offsetInMinutes else 0

        return try {
            ToDo(
                name = name,
                additionalInfo = additionalInfo,
                timeInSeconds = getTimestampInSeconds(requireContext(), timeString),
                category = category,
                frequency = frequency,
                isReminderEnabled = effectiveReminderEnabled,
                day = day,
                month = month,
                year = year,
                offsetInMinutes = effectiveOffset,
                id = mToDo.id,
                customScheduleDays = TreeSet(customScheduleDays),
                completedDates = completedDates,
                predefinedToDoInfo = mToDo.predefinedToDoInfo,
                predefinedToDoLink = mToDo.predefinedToDoLink,
                repeatsFromDate = mToDo.repeatsFromDate,
                endsOnDate = mToDo.endsOnDate,
                deletedDates = TreeSet(mToDo.deletedDates),
                isAutomaticToDo = mToDo.isAutomaticToDo
            )
        } catch (exception: IllegalArgumentException) {
            Log.e("Exception", exception.toString())
            Toast.makeText(
                requireContext(),
                getString(R.string.an_error_occurred, SUPPORT_EMAIL),
                Toast.LENGTH_LONG
            ).show()
            null
        }
    }

    private fun showValidationSnackbar(stringResId: Int) {
        snackbarMessage = SnackbarMessage(
            id = nextSnackbarId++,
            message = getString(stringResId)
        )
    }

    private fun showToast(stringResId: Int) {
        Toast.makeText(requireContext(), stringResId, Toast.LENGTH_LONG).show()
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        menuInflater.inflate(R.menu.to_do_menu, menu)
        if (mToDo.id == 0 || mToDo.isAutomaticPrayerTime()) {
            menu.findItem(R.id.delete_to_do).title = getString(R.string.cancel)
        }
    }

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        return when (menuItem.itemId) {
            R.id.delete_to_do -> {
                if (mToDo.isAutomaticPrayerTime() || mToDo.id == 0) {
                    mainActivityViewModel.isToDoTemplate = false
                    findNavController().navigateUp()
                } else {
                    deleteToDo()
                }
                true
            }
            R.id.save_to_do -> {
                saveToDo()
                true
            }
            R.id.share_to_do -> {
                if (saveToDo(navigateUpAfterSave = false)) {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareToDoText())
                    }
                    val chooserIntent = Intent.createChooser(
                        shareIntent,
                        getString(R.string.share_to_do)
                    )
                    runCatching { requireContext().startActivity(chooserIntent) }
                    findNavController().navigateUp()
                }
                true
            }
            else -> false
        }
    }

    companion object {
        private const val STATE_NAME = "todo_name"
        private const val STATE_ADDITIONAL_INFO = "todo_additional_info"
        private const val STATE_FREQUENCY = "todo_frequency"
        private const val STATE_CATEGORY = "todo_category"
        private const val STATE_DAY = "todo_day"
        private const val STATE_MONTH = "todo_month"
        private const val STATE_YEAR = "todo_year"
        private const val STATE_CUSTOM_DAYS = "todo_custom_days"
        private const val STATE_TIME_STRING = "todo_time_string"
        private const val STATE_REMINDER_ENABLED = "todo_reminder_enabled"
        private const val STATE_OFFSET_MINUTES = "todo_offset_minutes"
        private const val STATE_IS_COMPLETE = "todo_is_complete"
        private const val STATE_SHOW_DELETE_DIALOG = "todo_show_delete_dialog"
        private const val STATE_SHOWN_TEMPLATE_TIME_PICKER = "todo_shown_template_time_picker"
    }
}
