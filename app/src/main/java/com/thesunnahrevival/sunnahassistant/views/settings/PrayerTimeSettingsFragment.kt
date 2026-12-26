package com.thesunnahrevival.sunnahassistant.views.settings

import android.app.Activity
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Madhab
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.PrayerTimeCalculator
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.model.entity.Frequency
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import com.thesunnahrevival.sunnahassistant.utilities.FASTING_MONDAYS_THURSDAYS_ID
import com.thesunnahrevival.sunnahassistant.utilities.PRAYING_DHUHA_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_EVENING_ADHKAAR_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_MORNING_ADHKAAR_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_QURAN_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_SURATUL_KAHF_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_SURATUL_MULK_ID
import com.thesunnahrevival.sunnahassistant.utilities.REQUEST_NOTIFICATION_PERMISSION_CODE
import com.thesunnahrevival.sunnahassistant.utilities.TemplateToDos
import com.thesunnahrevival.sunnahassistant.utilities.extractNumber
import com.thesunnahrevival.sunnahassistant.utilities.getFormattedOffset
import com.thesunnahrevival.sunnahassistant.utilities.getTimestampInSeconds
import com.thesunnahrevival.sunnahassistant.utilities.resolvePrayerNotificationToneUri
import com.thesunnahrevival.sunnahassistant.utilities.updatePrayerNotificationChannel
import com.thesunnahrevival.sunnahassistant.viewmodels.LocationUpdate
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment
import java.time.LocalTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Date
import java.util.Locale
import java.util.TreeSet

open class PrayerTimeSettingsFragment : SunnahAssistantFragment() {

    private var pendingPrayerAlertsActivation = false
    private var openDialog by mutableStateOf<PrayerTimeSettingsDialog?>(null)
    private var dialogPrayerIndex by mutableIntStateOf(0)
    private var previewPlayer: MediaPlayer? = null
    private var isDndPolicyGranted by mutableStateOf(false)
    private var showToneDialog by mutableStateOf(false)

    private val ringtonePickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val pickedUri = extractPickedRingtoneUri(result.data)
            val currentSettings = mainActivityViewModel.settingsValue ?: return@registerForActivityResult
            val updated = currentSettings.copy(prayerNotificationTone = pickedUri?.toString() ?: "")
            persistSettings(updated)
            syncPrayerNotificationChannel(updated)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) {
            pendingPrayerAlertsActivation =
                savedInstanceState.getBoolean(STATE_PENDING_ACTIVATION, false)
            openDialog = savedInstanceState.getString(STATE_OPEN_DIALOG)
                ?.let(PrayerTimeSettingsDialog::valueOf)
            dialogPrayerIndex = savedInstanceState.getInt(STATE_DIALOG_PRAYER_INDEX, 0)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(STATE_PENDING_ACTIVATION, pendingPrayerAlertsActivation)
        outState.putString(STATE_OPEN_DIALOG, openDialog?.name)
        outState.putInt(STATE_DIALOG_PRAYER_INDEX, dialogPrayerIndex)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        super.onCreateView(inflater, container, savedInstanceState)
        mainActivityViewModel.isPrayerSettingsUpdated = false
        isDndPolicyGranted = checkNotificationPolicyGranted()

        val prayerNames = resources.getStringArray(R.array.prayer_names)
        val offsetOptions = resources.getStringArray(R.array.offset_options)
        val hoursLabel = getString(R.string.hours)
        val minutesLabel = getString(R.string.minutes)
        val notifyOptions = resources.getStringArray(R.array.notify_options)
        val notifyOptionsList = notifyOptions.toList()
        val onTimeLabel = notifyOptions.getOrElse(1) { "" }
        val timeModeOptions = resources.getStringArray(R.array.prayer_time_mode_options).toList()
        val calculationMethodOptions = resources.getStringArray(R.array.calculation_methods).toList()
        val asrMethodOptions = resources.getStringArray(R.array.asr_juristic_method).toList()
        val highLatitudeOptions = resources.getStringArray(R.array.latitude_options).toList()
        val dndOptions = resources.getStringArray(R.array.do_not_disturb_minutes).toList()
        val showDoNotDisturb = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
        val noNotificationLabel = getString(R.string.no_notification)
        val emptyLocationLabel = getString(R.string.location_cannot_be_empty)
        val settingsLiveData = mainActivityViewModel.getSettings()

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

                val locationUpdate by mainActivityViewModel.locationUpdate.collectAsState()
                LaunchedEffect(locationUpdate) {
                    if (locationUpdate is LocationUpdate.Saved) onLocationSaved()
                }

                val currentSettings = settings ?: mainActivityViewModel.settingsValue
                val toneLabel = remember(
                    currentSettings?.prayerNotificationTone,
                    currentSettings?.notificationToneUri
                ) {
                    currentSettings?.let { getPrayerToneDisplayName(it) } ?: ""
                }
                val baseUiState = remember(currentSettings, toneLabel) {
                    buildUiState(
                        settings = currentSettings,
                        prayerNotificationToneLabel = toneLabel,
                        prayerNames = prayerNames,
                        offsetOptions = offsetOptions,
                        hoursLabel = hoursLabel,
                        minutesLabel = minutesLabel,
                        onTimeLabel = onTimeLabel,
                        noNotificationLabel = noNotificationLabel,
                        emptyLocationLabel = emptyLocationLabel,
                        timeModeOptions = timeModeOptions,
                        notifyOptions = notifyOptionsList,
                        calculationMethodOptions = calculationMethodOptions,
                        asrMethodOptions = asrMethodOptions,
                        highLatitudeOptions = highLatitudeOptions,
                        dndOptions = dndOptions,
                        showDoNotDisturb = showDoNotDisturb,
                        isDndGranted = false,
                        isToneDialogVisible = false
                    )
                }
                val uiState = remember(baseUiState, isDndPolicyGranted, showToneDialog) {
                    baseUiState.copy(
                        isDndPolicyGranted = isDndPolicyGranted,
                        showToneDialog = showToneDialog
                    )
                }

                fun withLatestSettings(block: (AppSettings) -> Unit) {
                    val latest = settings ?: mainActivityViewModel.settingsValue ?: return
                    block(latest)
                }

                SunnahAssistantTheme {
                    PrayerTimeSettingsScreen(
                        uiState = uiState,
                        onAutomaticPrayerAlertsToggle = { isChecked ->
                            withLatestSettings { latest ->
                                if (isChecked && latest.formattedAddress.isNullOrBlank()) {
                                    pendingPrayerAlertsActivation = true
                                    openDialog = PrayerTimeSettingsDialog.LOCATION
                                } else {
                                    activatePrayerTimeAlerts(latest, isChecked)
                                }
                            }
                        },
                        onLocationClick = { openDialog = PrayerTimeSettingsDialog.LOCATION },
                        onCalculationMethodSelected = { index ->
                            withLatestSettings { latest ->
                                val method = CalculationMethod.values().getOrNull(index) ?: return@withLatestSettings
                                persistSettings(latest.copy(calculationMethod = method))
                            }
                        },
                        onAsrMethodSelected = { index ->
                            withLatestSettings { latest ->
                                val madhab = Madhab.values().getOrNull(index) ?: return@withLatestSettings
                                persistSettings(latest.copy(asrCalculationMethod = madhab))
                            }
                        },
                        onHighLatitudeMethodSelected = { index ->
                            withLatestSettings { latest ->
                                persistSettings(latest.copy(latitudeAdjustmentMethod = index))
                            }
                        },
                        onNotificationToneClick = {
                            withLatestSettings { showToneDialog = true }
                        },
                        onPreviewBuiltInTone = { optionIndex ->
                            val rawRes = if (optionIndex == 0) {
                                R.raw.adhan_makkah_short
                            } else {
                                R.raw.adhan_madinah_short
                            }
                            playPreview(rawRes)
                        },
                        onConfirmBuiltInTone = { optionIndex ->
                            stopPreview()
                            showToneDialog = false
                            val toneKey = if (optionIndex == 0) {
                                AppSettings.PRAYER_TONE_MAKKAH_SHORT
                            } else {
                                AppSettings.PRAYER_TONE_MADINAH_SHORT
                            }
                            withLatestSettings { latest ->
                                applyBuiltInPrayerTone(latest, toneKey)
                            }
                        },
                        onPickPhoneRingtone = {
                            stopPreview()
                            showToneDialog = false
                            withLatestSettings { latest ->
                                launchPhoneRingtonePicker(latest)
                            }
                        },
                        onOpenAdhanAudioCredit = {
                            stopPreview()
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse(ADHAN_AUDIO_CREDIT_URL)
                            )
                            runCatching { startActivity(intent) }
                        },
                        onDismissToneDialog = {
                            stopPreview()
                            showToneDialog = false
                        },
                        onPrayerTimeModeSelected = { prayerIndex, optionIndex ->
                            withLatestSettings { latest ->
                                if (optionIndex == 0) {
                                    persistSettings(copyWithCustomTime(latest, prayerIndex, null))
                                } else if (optionIndex == 1) {
                                    openPrayerDialog(PrayerTimeSettingsDialog.CUSTOM_TIME, prayerIndex)
                                }
                            }
                        },
                        onPrayerCustomTimeClick = { prayerIndex ->
                            openPrayerDialog(PrayerTimeSettingsDialog.CUSTOM_TIME, prayerIndex)
                        },
                        onPrayerNotifyOptionSelected = { prayerIndex, optionIndex ->
                            withLatestSettings { latest ->
                                handlePrayerNotifyOptionSelected(latest, prayerIndex, optionIndex)
                            }
                        },
                        onDoNotDisturbSelected = { index ->
                            withLatestSettings { latest ->
                                val minutes = dndOptions.getOrNull(index)?.extractNumber() ?: 0
                                persistSettings(latest.copy(doNotDisturbMinutes = minutes))
                            }
                        },
                        onRequestDndPermission = {
                            openDialog = PrayerTimeSettingsDialog.DND_PERMISSION
                        }
                    )
                    PrayerTimeSettingsDialogs(
                        uiState = PrayerTimeSettingsDialogsUiState(
                            openDialog = openDialog,
                            savedLocation = currentSettings?.formattedAddress.orEmpty(),
                            locationUpdate = locationUpdate,
                            customTime = remember(currentSettings, dialogPrayerIndex) {
                                getCustomTimeForPrayer(currentSettings, dialogPrayerIndex)
                                    ?.let { runCatching { LocalTime.parse(it) }.getOrNull() }
                                    ?: LocalTime.now()
                            },
                            offsetInMinutes = currentSettings?.prayerTimeOffsetsInMinutes
                                ?.getOrNull(dialogPrayerIndex) ?: 0
                        ),
                        onLocationInputChange = {
                            if (locationUpdate is LocationUpdate.Failed) {
                                mainActivityViewModel.resetLocationUpdate()
                            }
                        },
                        onSaveLocation = mainActivityViewModel::updateLocation,
                        onCustomTimeSelected = { time ->
                            openDialog = null
                            withLatestSettings { latest ->
                                val timeIn24Hour = "%02d:%02d".format(Locale.ENGLISH, time.hour, time.minute)
                                persistSettings(copyWithCustomTime(latest, dialogPrayerIndex, timeIn24Hour))
                            }
                        },
                        onOffsetSelected = ::onOffsetSelected,
                        onOpenDndSettings = {
                            openDialog = null
                            startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                        },
                        onDismiss = {
                            openDialog = null
                            pendingPrayerAlertsActivation = false
                            mainActivityViewModel.resetLocationUpdate()
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        isDndPolicyGranted = checkNotificationPolicyGranted()
    }

    override fun onPause() {
        super.onPause()
        stopPreview()
        if (mainActivityViewModel.isPrayerSettingsUpdated) {
            mainActivityViewModel.updatePrayerTimesData()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        stopPreview()
    }

    private fun buildUiState(
        settings: AppSettings?,
        prayerNotificationToneLabel: String,
        prayerNames: Array<String>,
        offsetOptions: Array<String>,
        hoursLabel: String,
        minutesLabel: String,
        onTimeLabel: String,
        noNotificationLabel: String,
        emptyLocationLabel: String,
        timeModeOptions: List<String>,
        notifyOptions: List<String>,
        calculationMethodOptions: List<String>,
        asrMethodOptions: List<String>,
        highLatitudeOptions: List<String>,
        dndOptions: List<String>,
        showDoNotDisturb: Boolean,
        isDndGranted: Boolean,
        isToneDialogVisible: Boolean
    ): PrayerTimeSettingsUiState {
        val address = settings?.formattedAddress
        val hasValidLocation = !address.isNullOrBlank()
        val locationLabel = if (address.isNullOrBlank()) emptyLocationLabel else address
        val alerts = settings?.enablePrayerTimeAlertsFor ?: BooleanArray(5) { true }
        val offsets = settings?.prayerTimeOffsetsInMinutes ?: IntArray(5) { 0 }

        val prayers = (0 until 5).map { index ->
            val customTime = getCustomTimeForPrayer(settings, index)
            val alertEnabled = alerts.getOrElse(index) { true }
            val offset = offsets.getOrElse(index) { 0 }
            val notificationLabel = if (!alertEnabled) {
                noNotificationLabel
            } else {
                getFormattedOffset(offset, offsetOptions, hoursLabel, minutesLabel, onTimeLabel)
            }
            PrayerConfigUiModel(
                index = index,
                prayerName = prayerNames.getOrElse(index) { "" },
                isCustomTimeMode = customTime != null,
                customTime = customTime,
                notificationValueLabel = notificationLabel,
                selectedNotifyOptionIndex = mapNotifyOptionIndex(alertEnabled, offset)
            )
        }

        val dndMinutes = settings?.doNotDisturbMinutes ?: 0
        val selectedDndIndex = dndOptions.indexOfFirst { it.extractNumber() == dndMinutes }
            .coerceAtLeast(0)

        return PrayerTimeSettingsUiState(
            isAutomaticPrayerAlertsEnabled = settings?.isAutomaticPrayerAlertsEnabled ?: false,
            hasValidLocation = hasValidLocation,
            locationLabel = locationLabel,
            calculationMethodOptions = calculationMethodOptions,
            selectedCalculationMethodIndex = settings?.calculationMethod?.ordinal
                ?.coerceIn(0, (calculationMethodOptions.size - 1).coerceAtLeast(0)) ?: 0,
            asrMethodOptions = asrMethodOptions,
            selectedAsrMethodIndex = settings?.asrCalculationMethod?.ordinal
                ?.coerceIn(0, (asrMethodOptions.size - 1).coerceAtLeast(0)) ?: 0,
            highLatitudeOptions = highLatitudeOptions,
            selectedHighLatitudeIndex = (settings?.latitudeAdjustmentMethod ?: 2)
                .coerceIn(0, (highLatitudeOptions.size - 1).coerceAtLeast(0)),
            prayerNotificationToneLabel = prayerNotificationToneLabel,
            selectedToneOptionIndex = mapToneOptionIndex(settings?.prayerNotificationTone),
            timeModeOptions = timeModeOptions,
            notifyOptions = notifyOptions,
            prayers = prayers,
            showDoNotDisturb = showDoNotDisturb,
            doNotDisturbValueLabel = getString(R.string.dnd_minutes, dndMinutes),
            doNotDisturbOptions = dndOptions,
            selectedDoNotDisturbIndex = selectedDndIndex,
            isDndPolicyGranted = isDndGranted,
            showToneDialog = isToneDialogVisible
        )
    }

    private fun mapNotifyOptionIndex(alertEnabled: Boolean, offsetInMinutes: Int): Int {
        if (!alertEnabled) return 0
        return when (offsetInMinutes) {
            0 -> 1
            -5 -> 2
            -15 -> 3
            -30 -> 4
            else -> 5
        }
    }

    private fun mapToneOptionIndex(tone: String?): Int {
        return when (tone) {
            AppSettings.PRAYER_TONE_MAKKAH_SHORT, LEGACY_MAKKAH_FULL -> 0
            AppSettings.PRAYER_TONE_MADINAH_SHORT, LEGACY_MADINAH_FULL -> 1
            else -> 2
        }
    }

    private fun openPrayerDialog(dialog: PrayerTimeSettingsDialog, prayerIndex: Int) {
        dialogPrayerIndex = prayerIndex
        openDialog = dialog
    }

    private fun getCustomTimeForPrayer(settings: AppSettings?, prayerIndex: Int): String? {
        return when (prayerIndex) {
            0 -> settings?.fajrCustomTime
            1 -> settings?.dhuhrCustomTime
            2 -> settings?.asrCustomTime
            3 -> settings?.maghribCustomTime
            4 -> settings?.ishaCustomTime
            else -> null
        }
    }

    private fun copyWithCustomTime(
        settings: AppSettings,
        prayerIndex: Int,
        time: String?
    ): AppSettings {
        return when (prayerIndex) {
            0 -> settings.copy(fajrCustomTime = time)
            1 -> settings.copy(dhuhrCustomTime = time)
            2 -> settings.copy(asrCustomTime = time)
            3 -> settings.copy(maghribCustomTime = time)
            4 -> settings.copy(ishaCustomTime = time)
            else -> settings
        }
    }

    private fun handlePrayerNotifyOptionSelected(
        settings: AppSettings,
        prayerIndex: Int,
        optionIndex: Int
    ) {
        if (optionIndex == 5) {
            openPrayerDialog(PrayerTimeSettingsDialog.CUSTOM_OFFSET, prayerIndex)
            return
        }

        val updatedAlerts = settings.enablePrayerTimeAlertsFor.copyOf()
        val updatedOffsets = settings.prayerTimeOffsetsInMinutes.copyOf()
        if (prayerIndex !in updatedAlerts.indices || prayerIndex !in updatedOffsets.indices) {
            return
        }

        when (optionIndex) {
            0 -> updatedAlerts[prayerIndex] = false
            1 -> {
                updatedAlerts[prayerIndex] = true
                updatedOffsets[prayerIndex] = 0
            }
            2 -> {
                updatedAlerts[prayerIndex] = true
                updatedOffsets[prayerIndex] = -5
            }
            3 -> {
                updatedAlerts[prayerIndex] = true
                updatedOffsets[prayerIndex] = -15
            }
            4 -> {
                updatedAlerts[prayerIndex] = true
                updatedOffsets[prayerIndex] = -30
            }
        }

        persistSettings(
            settings.copy(
                enablePrayerTimeAlertsFor = updatedAlerts,
                prayerTimeOffsetsInMinutes = updatedOffsets
            )
        )
    }

    private fun onOffsetSelected(offsetInMinutes: Int) {
        openDialog = null
        val index = dialogPrayerIndex
        val latest = mainActivityViewModel.settingsValue ?: return
        if (index in latest.prayerTimeOffsetsInMinutes.indices &&
            index in latest.enablePrayerTimeAlertsFor.indices
        ) {
            val updatedAlerts = latest.enablePrayerTimeAlertsFor.copyOf().apply {
                this[index] = true
            }
            val updatedOffsets = latest.prayerTimeOffsetsInMinutes.copyOf().apply {
                this[index] = offsetInMinutes
            }
            persistSettings(
                latest.copy(
                    enablePrayerTimeAlertsFor = updatedAlerts,
                    prayerTimeOffsetsInMinutes = updatedOffsets
                )
            )
        }
    }

    private fun persistSettings(updated: AppSettings) {
        mainActivityViewModel.settingsValue = updated
        mainActivityViewModel.updateSettings(updated)
        mainActivityViewModel.isPrayerSettingsUpdated = true
    }

    private fun activatePrayerTimeAlerts(settingsValue: AppSettings, isChecked: Boolean) {
        val updated = if (isChecked) {
            settingsValue.copy(
                isAutomaticPrayerAlertsEnabled = true,
                generatePrayerToDosAfter = Date(System.currentTimeMillis() - ONE_DAY_MILLIS)
            )
        } else {
            settingsValue.copy(isAutomaticPrayerAlertsEnabled = false)
        }

        if (isChecked) {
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
            createAutomaticSunnahToDos(updated)
        }
        persistSettings(updated)
    }

    private fun createAutomaticSunnahToDos(settingsValue: AppSettings) {
        val appContext = requireContext().applicationContext
        val prayerNames = resources.getStringArray(R.array.prayer_names)
        val categoryName = resources.getStringArray(R.array.categories).getOrNull(2) ?: return

        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            val prayerTimes = getPrayerTimesForToday(settingsValue, prayerNames, categoryName)
                ?: return@launch
            val today = LocalDate.now()
            val templateToDos = TemplateToDos().getTemplateToDos(appContext)

            val fajrTime = prayerTimes[0]
            val dhuhrTime = prayerTimes[1]
            val asrTime = prayerTimes[2]
            val maghribTime = prayerTimes[3]
            val ishaTime = prayerTimes[4]

            val dhuhaTime = getDhuhaTime(fajrTime, dhuhrTime)

            val timeByTemplateId = mutableMapOf(
                READING_QURAN_ID to addMinutes(fajrTime, 30),
                FASTING_MONDAYS_THURSDAYS_ID to addMinutes(maghribTime, 30),
                READING_MORNING_ADHKAAR_ID to addMinutes(fajrTime, 25),
                READING_EVENING_ADHKAAR_ID to addMinutes(asrTime, 25),
                READING_SURATUL_KAHF_ID to addMinutes(fajrTime, 45),
                READING_SURATUL_MULK_ID to addMinutes(ishaTime, 30)
            )

            if (dhuhaTime != null) {
                timeByTemplateId[PRAYING_DHUHA_ID] = dhuhaTime
            }

            for ((templateId, timeInSeconds) in timeByTemplateId) {
                val existingToDo = mainActivityViewModel.getToDoById(templateId)
                if (existingToDo != null) {
                    continue
                }

                val template = templateToDos[templateId]?.second ?: continue
                val endsOnDate =
                    calculateEndsOnDate(today, template.frequency, template.customScheduleDays)

                val automaticToDo = template.copy(
                    timeInSeconds = timeInSeconds,
                    isReminderEnabled = true,
                    offsetInMinutes = 0,
                    repeatsFromDate = today.toString(),
                    endsOnDate = endsOnDate,
                    completedDates = TreeSet(),
                    deletedDates = TreeSet(),
                    isAutomaticToDo = true
                )
                mainActivityViewModel.insertToDo(automaticToDo)
            }
        }
    }

    private fun getPrayerTimesForToday(
        settingsValue: AppSettings,
        prayerNames: Array<String>,
        categoryName: String
    ): List<Long>? {
        val calculator = PrayerTimeCalculator(settingsValue, prayerNames, categoryName)
        val today = LocalDate.now()
        val prayerToDos = calculator.getPrayerTimeToDos(
            today.dayOfMonth,
            today.month.ordinal,
            today.year,
            BooleanArray(5) { true },
            IntArray(5)
        )
        if (prayerToDos.size < 5) {
            return null
        }
        return prayerToDos.map { it.timeInSeconds }
    }

    private fun addMinutes(timeInSeconds: Long, minutes: Int): Long {
        return timeInSeconds + (minutes * 60L)
    }

    private fun getDhuhaTime(fajrTime: Long, dhuhrTime: Long): Long? {
        val eightAmTime = getTimestampInSeconds("08:00")
        return if (eightAmTime in fajrTime..dhuhrTime) eightAmTime else null
    }

    private fun calculateEndsOnDate(
        startDate: LocalDate,
        frequency: Frequency?,
        customScheduleDays: TreeSet<Int>?
    ): String {
        if (frequency == Frequency.Daily) {
            return startDate.plusDays(2).toString()
        }

        if (frequency == Frequency.Weekly && !customScheduleDays.isNullOrEmpty()) {
            var currentDate = startDate
            var occurrences = 0
            while (occurrences < 3) {
                val dayOfWeek = ((currentDate.dayOfWeek.value % 7) + 1)
                if (customScheduleDays.contains(dayOfWeek)) {
                    occurrences += 1
                    if (occurrences == 3) {
                        return currentDate.toString()
                    }
                }
                currentDate = currentDate.plusDays(1)
            }
        }

        return startDate.plusDays(2).toString()
    }

    private fun onLocationSaved() {
        openDialog = null
        mainActivityViewModel.resetLocationUpdate()
        Toast.makeText(requireContext(), R.string.location_updated_successfully, Toast.LENGTH_LONG)
            .show()
        if (pendingPrayerAlertsActivation) {
            pendingPrayerAlertsActivation = false
            mainActivityViewModel.settingsValue?.let { settingsValue ->
                activatePrayerTimeAlerts(settingsValue, true)
            }
        }
    }

    private fun checkNotificationPolicyGranted(): Boolean {
        val ctx = context ?: return false
        val notificationManager =
            ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            notificationManager.isNotificationPolicyAccessGranted
        } else {
            false
        }
    }

    private fun getPrayerToneDisplayName(settings: AppSettings): String {
        val ctx = context ?: return ""
        return when (val tone = settings.prayerNotificationTone) {
            AppSettings.PRAYER_TONE_MAKKAH_SHORT, LEGACY_MAKKAH_FULL ->
                getString(R.string.adhan_makkah_short)
            AppSettings.PRAYER_TONE_MADINAH_SHORT, LEGACY_MADINAH_FULL ->
                getString(R.string.adhan_madinah_short)
            "" -> getString(R.string.silent)
            null -> resolveRingtoneTitle(ctx, settings.notificationToneUri)
            else -> resolveRingtoneTitle(ctx, Uri.parse(tone))
        }
    }

    private fun resolveRingtoneTitle(context: Context, uri: Uri?): String {
        if (uri == null || uri.toString().isBlank()) {
            return getString(R.string.unavialable)
        }
        return runCatching {
            RingtoneManager.getRingtone(context, uri)?.getTitle(context)
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: getString(R.string.unavialable)
    }

    private fun applyBuiltInPrayerTone(settings: AppSettings, toneKey: String) {
        val updated = settings.copy(prayerNotificationTone = toneKey)
        persistSettings(updated)
        syncPrayerNotificationChannel(updated)
    }

    private fun launchPhoneRingtonePicker(settings: AppSettings) {
        val currentPhoneUri: Uri? = when (val tone = settings.prayerNotificationTone) {
            null,
            "",
            AppSettings.PRAYER_TONE_MAKKAH_SHORT,
            LEGACY_MAKKAH_FULL,
            AppSettings.PRAYER_TONE_MADINAH_SHORT,
            LEGACY_MADINAH_FULL -> settings.notificationToneUri
            else -> Uri.parse(tone)
        }
        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
            putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, currentPhoneUri)
        }
        ringtonePickerLauncher.launch(intent)
    }

    @Suppress("DEPRECATION")
    private fun extractPickedRingtoneUri(data: Intent?): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
        } else {
            data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
        }
    }

    private fun syncPrayerNotificationChannel(settings: AppSettings) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            updatePrayerNotificationChannel(
                requireContext(),
                resolvePrayerNotificationToneUri(requireContext(), settings),
                settings.isVibrate,
                settings.priority
            )
        }
    }

    private fun playPreview(rawResId: Int) {
        stopPreview()
        previewPlayer = MediaPlayer.create(requireContext(), rawResId)?.apply {
            setOnCompletionListener { stopPreview() }
            setOnErrorListener { _, _, _ ->
                stopPreview()
                true
            }
            start()
        }
    }

    private fun stopPreview() {
        previewPlayer?.let { player ->
            try {
                if (player.isPlaying) {
                    player.stop()
                }
            } catch (_: IllegalStateException) {
            }
            player.release()
        }
        previewPlayer = null
    }

    companion object {
        private const val ONE_DAY_MILLIS = 86_400_000L
        private const val LEGACY_MAKKAH_FULL = "adhan_makkah_full"
        private const val LEGACY_MADINAH_FULL = "adhan_madinah_full"
        private const val ADHAN_AUDIO_CREDIT_URL =
            "https://archive.org/details/azaan-of-world-mosques-english"
        private const val STATE_PENDING_ACTIVATION = "pending_prayer_alerts_activation"
        private const val STATE_OPEN_DIALOG = "open_dialog"
        private const val STATE_DIALOG_PRAYER_INDEX = "dialog_prayer_index"
    }
}
