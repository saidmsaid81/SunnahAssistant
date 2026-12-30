package com.thesunnahrevival.sunnahassistant.data.repositories

import com.thesunnahrevival.sunnahassistant.audio.PlaybackStatus
import com.thesunnahrevival.sunnahassistant.data.model.dto.FeedbackQuestion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlin.time.TimeSource

private const val FIRST_OPENED_AT_KEY = "feedback-first-opened-at"
private const val LAST_ASKED_AT_KEY = "feedback-last-asked-at"
private const val DUE_QUESTION_KEY = "feedback-due"
private const val ASKED_AT_KEY = "feedback-asked-at"
private const val NEXT_IDEA_VERSION_KEY = "feedback-next-idea-version"

private const val PAGES_TO_READ = 3

/** Less than the first surah, but enough that a quick try does not count. */
private const val WORDS_TO_RECITE = 20
private val LISTENING_TIME = 5.minutes

/** Enough for an opinion, if all the chosen ayahs were played. */
private val MIN_LISTENING_TIME = 1.minutes

private val TIME_BETWEEN_QUESTIONS = 30.days
private val TIME_BETWEEN_GENERAL_QUESTIONS = 90.days
private val TIME_BEFORE_NEXT_IDEA = 14.days

/**
 * Decides when to ask for feedback: after the user has finished something, and only one question in
 * [TIME_BETWEEN_QUESTIONS]. It works in [applicationScope], because a screen often closes at the
 * same moment.
 */
class FeedbackPrompter(
    private val flagRepository: FlagRepository,
    private val appVersionCode: Int,
    private val applicationScope: CoroutineScope
) {
    private val readPages = mutableSetOf<Int>()

    /** Stays the same until the user has answered or closed it. */
    val dueQuestion: Flow<FeedbackQuestion?> = combine(
        flagRepository.getLongFlagFlow(FIRST_OPENED_AT_KEY),
        flagRepository.getLongFlagFlow(LAST_ASKED_AT_KEY),
        flagRepository.getLongFlagFlow(NEXT_IDEA_VERSION_KEY),
        combine(FeedbackQuestion.entries.map(::getDueFlow)) { it.filterNotNull() }
    ) { firstOpenedAt, lastAskedAt, nextIdeaVersion, dueQuestions ->
        val isNextIdeaDue = firstOpenedAt != null && nextIdeaVersion != appVersionCode.toLong() &&
            getTimeSince(firstOpenedAt) >= TIME_BEFORE_NEXT_IDEA
        when {
            isAskedLately(lastAskedAt) -> null
            isNextIdeaDue -> (dueQuestions + FeedbackQuestion.NEXT_IDEA).min()
            else -> dueQuestions.minOrNull()
        }
    }.distinctUntilChanged()

    private fun getDueFlow(question: FeedbackQuestion): Flow<FeedbackQuestion?> =
        flagRepository.getLongFlagFlow(question.dueKey).map { due -> question.takeIf { due != null } }

    suspend fun onAppOpened() {
        if (flagRepository.getLongFlag(FIRST_OPENED_AT_KEY) == null) saveTime(FIRST_OPENED_AT_KEY)
    }

    /** Call it when the user has been on [page] long enough to read it. */
    fun onQuranPageRead(page: Int) {
        val isEnough = synchronized(readPages) { readPages.add(page) && readPages.size >= PAGES_TO_READ }
        if (isEnough) makeDue(FeedbackQuestion.READING)
    }

    /** Call it when the user stops reciting, after [wordCount] words. */
    fun onRecited(wordCount: Int) {
        if (wordCount >= WORDS_TO_RECITE) makeDue(FeedbackQuestion.RECITING)
    }

    /** Call it when the user has completed several to-dos. */
    fun onToDosCompleted() = makeDue(FeedbackQuestion.GENERAL)

    /** Follows the recitation for as long as the app runs. */
    fun watchListening(status: Flow<PlaybackStatus?>) {
        applicationScope.launch {
            var listenedFor = Duration.ZERO
            status.distinctUntilChanged().collectLatest { currentStatus ->
                if (currentStatus == PlaybackStatus.PLAYING) {
                    val startedAt = TimeSource.Monotonic.markNow()
                    try {
                        delay(LISTENING_TIME - listenedFor)
                    } finally {
                        listenedFor += startedAt.elapsedNow()
                    }
                }
                val isEnough = listenedFor >= LISTENING_TIME ||
                    currentStatus == PlaybackStatus.FINISHED && listenedFor >= MIN_LISTENING_TIME
                if (isEnough) {
                    listenedFor = Duration.ZERO
                    makeDue(FeedbackQuestion.LISTENING)
                }
            }
        }
    }

    /** The user has answered or closed the card with [question]. */
    fun onQuestionDone(question: FeedbackQuestion) {
        applicationScope.launch {
            saveTime(LAST_ASKED_AT_KEY)
            saveTime(question.askedAtKey)
            if (question == FeedbackQuestion.NEXT_IDEA) {
                flagRepository.setFlag(NEXT_IDEA_VERSION_KEY, appVersionCode.toLong())
            }
            // Later they would come long after what they are about.
            FeedbackQuestion.entries.forEach { flagRepository.clearLongFlag(it.dueKey) }
        }
    }

    suspend fun isQuestionDue(): Boolean = dueQuestion.first() != null

    private fun makeDue(question: FeedbackQuestion) {
        applicationScope.launch { if (mayAsk(question)) saveTime(question.dueKey) }
    }

    private suspend fun mayAsk(question: FeedbackQuestion): Boolean {
        if (isAskedLately(flagRepository.getLongFlag(LAST_ASKED_AT_KEY))) return false
        val askedAt = flagRepository.getLongFlag(question.askedAtKey) ?: return true
        return question == FeedbackQuestion.GENERAL &&
            getTimeSince(askedAt) >= TIME_BETWEEN_GENERAL_QUESTIONS
    }

    private fun isAskedLately(lastAskedAt: Long?): Boolean =
        lastAskedAt != null && getTimeSince(lastAskedAt) < TIME_BETWEEN_QUESTIONS

    private fun getTimeSince(epochMilliseconds: Long): Duration =
        Clock.System.now() - Instant.fromEpochMilliseconds(epochMilliseconds)

    private suspend fun saveTime(key: String) =
        flagRepository.setFlag(key, Clock.System.now().toEpochMilliseconds())

    private val FeedbackQuestion.dueKey: String
        get() = "$DUE_QUESTION_KEY-$code"

    private val FeedbackQuestion.askedAtKey: String
        get() = "$ASKED_AT_KEY-$code"
}
