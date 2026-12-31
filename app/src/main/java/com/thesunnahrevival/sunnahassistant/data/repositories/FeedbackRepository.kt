package com.thesunnahrevival.sunnahassistant.data.repositories

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.google.gson.Gson
import com.thesunnahrevival.sunnahassistant.data.model.dto.FeedbackBatch
import com.thesunnahrevival.sunnahassistant.data.model.dto.FeedbackEntry
import com.thesunnahrevival.sunnahassistant.data.model.dto.FeedbackKind
import com.thesunnahrevival.sunnahassistant.data.model.dto.FeedbackQuestion
import com.thesunnahrevival.sunnahassistant.data.model.dto.FeedbackTopic
import com.thesunnahrevival.sunnahassistant.data.model.dto.ReportReason
import com.thesunnahrevival.sunnahassistant.data.model.dto.ReportedPassage
import com.thesunnahrevival.sunnahassistant.data.model.dto.SenderDetails
import com.thesunnahrevival.sunnahassistant.data.remote.FeedbackApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.IOException
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

private val UNSENT_ENTRIES = stringPreferencesKey("unsent-entries")

private const val MAX_UNSENT_ENTRIES = 50
private const val MAX_ENTRIES_AT_ONCE = 10

/** The backend cuts off what is longer. A passage can be an ayah with several translations. */
const val MAX_FEEDBACK_LENGTH = 4000
private const val MAX_PASSAGE_LENGTH = 12000

private const val TYPE_ANSWER = "answer"

/** The backend will never accept these entries: not valid, or too large. */
private val REFUSED_FOR_GOOD = setOf(400, 413)

interface FeedbackRepository {
    /** Comes with everything that the user writes. */
    fun getSenderDetails(): SenderDetails

    fun sendMessage(kind: FeedbackKind?, topic: FeedbackTopic?, message: String, contact: String)

    fun sendReport(passage: ReportedPassage, reason: ReportReason, message: String)

    fun sendAnswer(question: FeedbackQuestion, isGood: Boolean)

    /** For what could not be sent before, in case the work that waits for a connection was lost. */
    suspend fun startSendingIfNeeded()

    /** Returns false if something is left to send. */
    suspend fun sendUnsentEntries(): Boolean
}

/**
 * Keeps everything until it is sent, so that nothing is lost while the device is offline.
 * [startSending] must lead to [sendUnsentEntries] as soon as there is a connection.
 */
class DefaultFeedbackRepository(
    private val dataStore: DataStore<Preferences>,
    private val api: FeedbackApi,
    private val readSenderDetails: () -> SenderDetails,
    private val isTest: Boolean,
    private val startSending: () -> Unit,
    private val applicationScope: CoroutineScope
) : FeedbackRepository {

    private val gson = Gson()

    override fun getSenderDetails(): SenderDetails = readSenderDetails()

    override fun sendMessage(
        kind: FeedbackKind?,
        topic: FeedbackTopic?,
        message: String,
        contact: String
    ) = send(
        FeedbackEntry(
            id = createId(),
            type = "message",
            kind = kind?.code,
            topic = topic?.code,
            message = message.toEntryText(),
            contact = contact.toEntryText()
        )
    )

    override fun sendReport(passage: ReportedPassage, reason: ReportReason, message: String) = send(
        FeedbackEntry(
            id = createId(),
            type = "report",
            reason = reason.code,
            reference = passage.reference,
            passage = passage.text.toEntryText(MAX_PASSAGE_LENGTH),
            message = message.toEntryText()
        )
    )

    override fun sendAnswer(question: FeedbackQuestion, isGood: Boolean) = send(
        FeedbackEntry(
            id = createId(),
            type = TYPE_ANSWER,
            question = question.code,
            answer = if (isGood) "good" else "bad"
        )
    )

    private fun send(entry: FeedbackEntry) {
        applicationScope.launch {
            updateUnsentEntries { (it + entry).takeLast(MAX_UNSENT_ENTRIES) }
            startSending()
        }
    }

    override suspend fun startSendingIfNeeded() {
        if (parseEntries(dataStore.data.first()[UNSENT_ENTRIES]).isNotEmpty()) startSending()
    }

    override suspend fun sendUnsentEntries(): Boolean {
        while (true) {
            val unsentEntries = parseEntries(dataStore.data.first()[UNSENT_ENTRIES])
            val type = unsentEntries.firstOrNull()?.type ?: return true
            // One type at a time, because each comes with different details.
            val entries = unsentEntries.filter { it.type == type }.take(MAX_ENTRIES_AT_ONCE)
            if (!trySend(type, entries)) return false
            val sentIds = entries.map { it.id }.toSet()
            updateUnsentEntries { unsent -> unsent.filter { it.id !in sentIds } }
        }
    }

    /** Returns true if [entries] do not have to be sent again. */
    private suspend fun trySend(type: String, entries: List<FeedbackEntry>): Boolean = try {
        val response = api.send(createBatch(type, entries))
        response.isSuccessful || response.code() in REFUSED_FOR_GOOD
    } catch (_: IOException) {
        false
    }

    /** A tap on a card only comes with what it needs, because the card does not say what is sent. */
    private fun createBatch(type: String, entries: List<FeedbackEntry>): FeedbackBatch {
        val details = getSenderDetails()
        val isWritten = type != TYPE_ANSWER
        return FeedbackBatch(
            appVersion = details.appVersion,
            androidVersion = details.androidVersion.takeIf { isWritten },
            device = details.device.takeIf { isWritten },
            language = details.language,
            isTest = isTest,
            entries = entries
        )
    }

    private suspend fun updateUnsentEntries(change: (List<FeedbackEntry>) -> List<FeedbackEntry>) {
        dataStore.edit { it[UNSENT_ENTRIES] = gson.toJson(change(parseEntries(it[UNSENT_ENTRIES]))) }
    }

    private fun parseEntries(json: String?): List<FeedbackEntry> =
        json?.let { gson.fromJson(it, Array<FeedbackEntry>::class.java) }?.toList().orEmpty()

    @OptIn(ExperimentalUuidApi::class)
    private fun createId(): String = Uuid.random().toString()

    private fun String.toEntryText(maxLength: Int = MAX_FEEDBACK_LENGTH): String? =
        trim().take(maxLength).ifEmpty { null }
}
