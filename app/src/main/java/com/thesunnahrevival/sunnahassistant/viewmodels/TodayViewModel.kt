package com.thesunnahrevival.sunnahassistant.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesunnahrevival.sunnahassistant.analytics.UsageAnalytics
import com.thesunnahrevival.sunnahassistant.analytics.UsageEvent
import com.thesunnahrevival.sunnahassistant.data.model.dto.FirstRunGuideState
import com.thesunnahrevival.sunnahassistant.data.model.dto.PracticeStep
import com.thesunnahrevival.sunnahassistant.data.repositories.FirstRunGuide
import com.thesunnahrevival.sunnahassistant.data.repositories.NewFeatureGuide
import com.thesunnahrevival.sunnahassistant.data.repositories.ToDoNudgeRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.ToDoNudgeRepository.Nudge
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TodayViewModel(
    private val toDoNudgeRepository: ToDoNudgeRepository,
    private val firstRunGuide: FirstRunGuide,
    newFeatureGuide: NewFeatureGuide,
    private val usageAnalytics: UsageAnalytics,
    private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    /** Null until it has been read. */
    val firstRunGuideState: StateFlow<FirstRunGuideState?> = firstRunGuide.state.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    /** Null until it has been read. */
    val isNewFeaturesIntroDue: StateFlow<Boolean?> = newFeatureGuide.isIntroDue.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    private val _settingsState = MutableStateFlow<SettingsState?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val nudge: StateFlow<Nudge?> = _settingsState.flatMapLatest { state ->
        if (state != null) {
            toDoNudgeRepository.getNudge(
                isPrayerAlertsEnabled = state.isPrayerAlertsEnabled,
                hasLocation = state.hasLocation
            )
        } else {
            flowOf(null)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    fun updateSettings(isPrayerAlertsEnabled: Boolean, hasLocation: Boolean) {
        _settingsState.value = SettingsState(isPrayerAlertsEnabled, hasLocation)
        // Or it would ask again when the user turns the alerts off later.
        if (isPrayerAlertsEnabled && hasLocation) firstRunGuide.dismissPrayerCard()
    }

    fun onPracticeStepDone(step: PracticeStep) = firstRunGuide.onPracticeStepDone(step)

    /** Also keeps the usual nudge from asking the same thing right after. */
    fun dismissPrayerCard() {
        dismissNudgesForToday()
        firstRunGuide.dismissPrayerCard()
    }

    /** Also keeps a nudge from taking its place at once. */
    fun dismissResourcesTip() {
        viewModelScope.launch(ioDispatcher) {
            toDoNudgeRepository.dismissNudgesForToday()
            firstRunGuide.dismissResourcesTip()
        }
    }

    fun onNudgeTapped(nudge: Nudge) = usageAnalytics.count(UsageEvent.todayBar(nudge.actionType, isTapped = true))

    fun closeNudge(nudge: Nudge) {
        usageAnalytics.count(UsageEvent.todayBar(nudge.actionType, isTapped = false))
        dismissNudgesForToday()
    }

    private fun dismissNudgesForToday() {
        viewModelScope.launch(ioDispatcher) {
            toDoNudgeRepository.dismissNudgesForToday()
        }
    }

    private data class SettingsState(
        val isPrayerAlertsEnabled: Boolean,
        val hasLocation: Boolean
    )
}
