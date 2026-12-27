package com.thesunnahrevival.sunnahassistant.data.model.dto

/** Saved by position, so do not change the order. */
enum class PracticeStep { WAITING_FOR_TO_DO, SWIPE_TO_COMPLETE, SWIPE_TO_DELETE }

/** What the app still wants to show to someone who has just started using it. */
data class FirstRunGuideState(
    val practiceStep: PracticeStep? = null,
    val isPrayerCardDue: Boolean = false,
    val isResourcesTipDue: Boolean = false
) {
    /** The step to show now. The first practice waits until there is a real to-do. */
    fun getVisiblePracticeStep(hasToDos: Boolean): PracticeStep? = when (practiceStep) {
        PracticeStep.WAITING_FOR_TO_DO -> PracticeStep.SWIPE_TO_COMPLETE.takeIf { hasToDos }
        else -> practiceStep
    }
}
