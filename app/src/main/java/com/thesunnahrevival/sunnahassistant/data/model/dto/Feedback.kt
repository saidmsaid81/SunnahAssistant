package com.thesunnahrevival.sunnahassistant.data.model.dto

import androidx.compose.runtime.Immutable
import java.io.Serializable

/** What a message is about. The backend knows each [code], so these must not change. */
enum class FeedbackKind(val code: String) {
    PROBLEM("problem"),
    IDEA("idea"),
    QUESTION("question"),
    PRAISE("praise")
}

/** The part of the app that a message is about. */
enum class FeedbackTopic(val code: String) {
    PRAYER_TIMES("prayer_times"),
    REMINDERS("reminders"),
    QURAN("quran"),
    HADITH("hadith"),
    ADHKAAR("adhkaar"),
    OTHER("other")
}

/** What is wrong in a text. */
enum class ReportReason(val code: String) {
    ARABIC_TEXT("arabic_text"),
    TRANSLATION("translation"),
    FOOTNOTE("footnote"),
    OTHER("other")
}

/** A question that the app asks with a card. The first one that is due is asked. */
enum class FeedbackQuestion(val code: String) {
    RECITING("reciting"),
    LISTENING("listening"),
    READING("reading"),
    NEXT_IDEA("next_idea"),
    GENERAL("general");

    val isAboutQuran: Boolean
        get() = this == RECITING || this == LISTENING || this == READING
}

/** An ayah or dhikr with a mistake. */
@Immutable
data class ReportedPassage(
    val title: String,
    val reference: String,
    val arabicText: String,
    val translations: List<ReportedTranslation>
) : Serializable {
    /** Everything that the user sees about it before they send it. */
    val text: String
        get() = (listOf(arabicText) + translations.map { "${it.name}\n${it.text}" }).joinToString("\n\n")
}

/** With the footnotes or the reference in [text]. */
@Immutable
data class ReportedTranslation(val name: String, val text: String) : Serializable

/** What helps to understand a message. The user sees it before they send one. */
@Immutable
data class SenderDetails(
    val appVersion: String,
    val androidVersion: String,
    val device: String,
    val language: String
)

/** Something that could be built next, as the backend lists it, with its [text] by language. */
@Immutable
data class FeedbackIdea(val code: String, val text: Map<String, String>) {
    fun getText(language: String): String = text[language] ?: text["en"].orEmpty()
}

data class FeedbackIdeas(val ideas: List<FeedbackIdea>?)

/** One thing to send. Only what its [type] needs is set. */
data class FeedbackEntry(
    val id: String,
    val type: String,
    val kind: String? = null,
    val topic: String? = null,
    val message: String? = null,
    val contact: String? = null,
    val question: String? = null,
    val answer: String? = null,
    val reason: String? = null,
    val reference: String? = null,
    val passage: String? = null,
    val source: String? = null,
    val ideas: List<String>? = null,
    val shown: List<String>? = null
)

/** Everything that is sent, with what helps to understand it. What is null is not sent. */
data class FeedbackBatch(
    /** Only with votes. */
    val installId: String?,
    val appVersion: String,
    val androidVersion: String?,
    val device: String?,
    val language: String,
    val isTest: Boolean,
    val entries: List<FeedbackEntry>
)
