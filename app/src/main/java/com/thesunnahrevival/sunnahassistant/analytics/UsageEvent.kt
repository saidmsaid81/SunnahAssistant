package com.thesunnahrevival.sunnahassistant.analytics

import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository.ActionType
import com.thesunnahrevival.sunnahassistant.data.repositories.ToDoNudgeRepository.NudgeActionType
import com.thesunnahrevival.sunnahassistant.utilities.PRAYER_TIMES_REMINDERS_ID

/**
 * Something that is counted, at most once a day. It must never say what the user reads, recites,
 * plans or completes. Google Analytics knows the names and values by these texts, so they must
 * never change.
 */
data class UsageEvent(val name: String, val details: Map<String, String>) {

    /** The same for events that count as one. */
    val key: String = (listOf(name) + details.values).joinToString("-")

    companion object {
        fun opened(feature: AppFeature) = UsageEvent("feature_opened", mapOf("feature" to feature.key))

        fun used(feature: AppFeature) = UsageEvent("feature_used", mapOf("feature" to feature.key))

        /** Null for a prayer that is completed, which is not our business. */
        fun reminder(toDoId: Int, action: ReminderAction): UsageEvent? {
            val type = ReminderType.of(toDoId)
            if (type == ReminderType.PRAYER && action == ReminderAction.COMPLETED) return null
            return UsageEvent(
                "reminder_action", mapOf("reminder_type" to type.key, "reminder_action" to action.key)
            )
        }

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

        /** Send it with [UsageAnalytics.countLater], because it follows only a few readings. */
        fun nextAction(action: ActionType, isTapped: Boolean) = nextAction(NextActionKind.of(action), isTapped)

        /** All that [nextAction] can return. */
        val nextActions: List<UsageEvent> =
            NextActionKind.entries.flatMap { listOf(nextAction(it, isTapped = false), nextAction(it, isTapped = true)) }

        private fun nextAction(kind: NextActionKind, isTapped: Boolean) = UsageEvent(
            if (isTapped) "next_action_tapped" else "next_action_shown", mapOf("next_action" to kind.key)
        )
    }
}

enum class AppFeature(val key: String) {
    READ_QURAN("read_quran"),
    AYAH_TRANSLATION("ayah_translation"),
    LISTEN("listen"),
    SPOKEN_TRANSLATION("spoken_translation"),
    AUDIO_DOWNLOAD("audio_download"),

    /** Both modes together. Only this one is also counted when it is opened. */
    RECITE("recite"),
    READ_WITH_ME("read_with_me"),
    HIFDH_TEST("hifdh_test"),
    FIND_AYAH("find_ayah"),
    QURAN_BOOKMARK("quran_bookmark"),
    ADHKAAR_BOOKMARK("adhkaar_bookmark"),
    ADD_TO_DO("add_to_do"),
    ADD_HABIT("add_habit"),

    /** Never counted for prayers. */
    COMPLETE_TO_DO("complete_to_do"),
    BACK_UP("back_up"),
    RESTORE("restore")
}

enum class ReminderAction(val key: String) {
    OPENED("opened"), COMPLETED("completed"), SNOOZED("snoozed")
}

private enum class ReminderType(val key: String) {
    PRAYER("prayer"), HABIT("habit"), OWN_TO_DO("own_to_do");

    companion object {
        fun of(toDoId: Int): ReminderType = when {
            toDoId <= PRAYER_TIMES_REMINDERS_ID -> PRAYER
            toDoId < 0 -> HABIT
            else -> OWN_TO_DO
        }
    }
}

private enum class NextActionKind(val key: String) {
    SET_REMINDER("set_reminder"),
    SHARE("share"),

    /** A surah or adhkaar, because each follows only a few readings and would tell which one it was. */
    READ_NEXT("read_next"),
    MARK_AS_COMPLETE("mark_as_complete");

    companion object {
        fun of(action: ActionType): NextActionKind = when (action) {
            ActionType.NavigateToTodo -> SET_REMINDER
            ActionType.ShareText -> SHARE
            ActionType.NavigateToSurah, ActionType.NavigateToAdhkaar -> READ_NEXT
            is ActionType.MarkAsComplete -> MARK_AS_COMPLETE
        }
    }
}
