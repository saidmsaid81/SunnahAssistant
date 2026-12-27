package com.thesunnahrevival.sunnahassistant.data.repositories

import com.thesunnahrevival.sunnahassistant.data.model.dto.FirstRunGuideState
import com.thesunnahrevival.sunnahassistant.data.model.dto.PracticeStep
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private const val PRACTICE_STEP_KEY = "first-run-practice-step"
private const val PRAYER_CARD_KEY = "first-run-prayer-card"
private const val RESOURCES_TIP_KEY = "first-run-resources-tip"
private const val DUE = 1

/**
 * Remembers what a new user has not seen yet. Nothing is due for those who already used the app,
 * because only [start] saves something. It works in [applicationScope], because a screen often
 * closes at the same moment.
 */
class FirstRunGuide(
    private val flagRepository: FlagRepository,
    private val applicationScope: CoroutineScope
) {
    val state: Flow<FirstRunGuideState> = combine(
        flagRepository.getIntFlagFlow(PRACTICE_STEP_KEY),
        flagRepository.getIntFlagFlow(PRAYER_CARD_KEY),
        flagRepository.getIntFlagFlow(RESOURCES_TIP_KEY)
    ) { practiceStep, prayerCard, resourcesTip ->
        FirstRunGuideState(
            practiceStep = practiceStep?.let(PracticeStep.entries::getOrNull),
            isPrayerCardDue = prayerCard == DUE,
            isResourcesTipDue = resourcesTip == DUE
        )
    }.distinctUntilChanged()

    fun start() {
        applicationScope.launch {
            savePracticeStep(PracticeStep.WAITING_FOR_TO_DO)
            flagRepository.setFlag(PRAYER_CARD_KEY, DUE)
            flagRepository.setFlag(RESOURCES_TIP_KEY, DUE)
        }
    }

    /** Shows the practice again, even if there are no to-dos. */
    fun restartPractice() {
        applicationScope.launch { savePracticeStep(PracticeStep.SWIPE_TO_COMPLETE) }
    }

    fun onPracticeStepDone(step: PracticeStep) {
        applicationScope.launch {
            if (step == PracticeStep.SWIPE_TO_DELETE) {
                flagRepository.clearIntFlag(PRACTICE_STEP_KEY)
            } else {
                savePracticeStep(PracticeStep.SWIPE_TO_DELETE)
            }
        }
    }

    fun dismissPrayerCard() {
        applicationScope.launch { flagRepository.clearIntFlag(PRAYER_CARD_KEY) }
    }

    fun dismissResourcesTip() {
        applicationScope.launch { flagRepository.clearIntFlag(RESOURCES_TIP_KEY) }
    }

    private suspend fun savePracticeStep(step: PracticeStep) =
        flagRepository.setFlag(PRACTICE_STEP_KEY, step.ordinal)
}
