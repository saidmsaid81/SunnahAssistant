package com.thesunnahrevival.sunnahassistant.analytics

import com.thesunnahrevival.sunnahassistant.data.repositories.ToDoNudgeRepository.NudgeActionType

/**
 * Something that is counted, at most once a day. It must never say what the user reads, recites,
 * plans or completes. Google Analytics knows the names and values by these texts, so they must
 * never change.
 */
data class UsageEvent(val name: String, val details: Map<String, String>) {

    /** The same for events that count as one. */
    val key: String = (listOf(name) + details.values).joinToString("-")

    companion object {
        /** The bar on Today that suggests prayer alerts or a habit. */
        fun todayBar(suggestion: NudgeActionType, isTapped: Boolean) = UsageEvent(
            "today_bar",
            mapOf(
                "bar_suggestion" to when (suggestion) {
                    NudgeActionType.NavigateToPrayerSetup -> "prayer_alerts"
                    NudgeActionType.NavigateToToDoDetails -> "habit"
                },
                "bar_action" to if (isTapped) "tapped" else "closed"
            )
        )
    }
}
