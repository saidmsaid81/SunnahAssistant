package com.thesunnahrevival.sunnahassistant.data.repositories

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.thesunnahrevival.sunnahassistant.data.model.dto.FeedbackBatch
import com.thesunnahrevival.sunnahassistant.data.model.dto.FeedbackEntry
import com.thesunnahrevival.sunnahassistant.data.model.dto.FeedbackIdea
import com.thesunnahrevival.sunnahassistant.data.model.dto.FeedbackIdeas
import com.thesunnahrevival.sunnahassistant.data.model.dto.FeedbackKind
import com.thesunnahrevival.sunnahassistant.data.model.dto.FeedbackQuestion
import com.thesunnahrevival.sunnahassistant.data.model.dto.FeedbackTopic
import com.thesunnahrevival.sunnahassistant.data.model.dto.ReportReason
import com.thesunnahrevival.sunnahassistant.data.model.dto.ReportedPassage
import com.thesunnahrevival.sunnahassistant.data.model.dto.SenderDetails
import com.thesunnahrevival.sunnahassistant.data.remote.FeedbackApi
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.io.IOException
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

private val INSTALL_ID = stringPreferencesKey("install-id")
private val UNSENT_ENTRIES = stringPreferencesKey("unsent-entries")
private val IDEAS = stringPreferencesKey("ideas")
private val IDEAS_LOADED_AT = longPreferencesKey("ideas-loaded-at")

private val IDEAS_LIFETIME = 24.hours
private const val MAX_UNSENT_ENTRIES = 50
private const val MAX_ENTRIES_AT_ONCE = 10

/** The backend cuts off what is longer. A passage can be an ayah with several translations. */
const val MAX_FEEDBACK_LENGTH = 4000
private const val MAX_PASSAGE_LENGTH = 12000

private const val TYPE_ANSWER = "answer"
private const val TYPE_VOTE = "vote"

/** The backend will never accept these entries: not valid, or too large. */
private val REFUSED_FOR_GOOD = setOf(400, 413)

interface FeedbackRepository {
    /** Never empty: the last list from the backend, or the one that comes with the app. */
    val ideas: Flow<List<FeedbackIdea>>

    /** Comes with everything that the user writes. */
    fun getSenderDetails(): SenderDetails

    /** The [count] ideas for the card, which differ from one user to the next. */
    suspend fun getIdeasForCard(count: Int): List<FeedbackIdea>

    fun sendMessage(kind: FeedbackKind?, topic: FeedbackTopic?, message: String, contact: String)

    fun sendReport(passage: ReportedPassage, reason: ReportReason, message: String)

    fun sendAnswer(question: FeedbackQuestion, isGood: Boolean)

    /** [shownIdeas] are those on the card, or empty if the user chose from the whole list. */
    fun sendVote(ideas: List<FeedbackIdea>, shownIdeas: List<FeedbackIdea> = emptyList())

    /** For what could not be sent before, in case the work that waits for a connection was lost. */
    suspend fun startSendingIfNeeded()

    /** Returns false if something is left to send. */
    suspend fun sendUnsentEntries(): Boolean

    suspend fun refreshIdeas()
}

/**
 * Keeps everything until it is sent, so that nothing is lost while the device is offline.
 * [startSending] must lead to [sendUnsentEntries] as soon as there is a connection.
 */
class DefaultFeedbackRepository(
    private val dataStore: DataStore<Preferences>,
    private val api: FeedbackApi,
    private val readBundledIdeas: () -> String,
    private val readSenderDetails: () -> SenderDetails,
    private val isTest: Boolean,
    private val appVersionCode: Int,
    private val startSending: () -> Unit,
    private val applicationScope: CoroutineScope,
    ioDispatcher: CoroutineDispatcher
) : FeedbackRepository {

    private val gson = Gson()
    private val bundledIdeas by lazy { parseIdeas(readBundledIdeas()) }

    override val ideas: Flow<List<FeedbackIdea>> = dataStore.data
        .map { it[IDEAS] }
        .distinctUntilChanged()
        .map { saved -> saved?.let(::parseIdeas).orEmpty().ifEmpty { bundledIdeas } }
        .flowOn(ioDispatcher)

    override fun getSenderDetails(): SenderDetails = readSenderDetails()

    override suspend fun getIdeasForCard(count: Int): List<FeedbackIdea> {
        // Seeded, so that the same user keeps seeing the same ideas until the next version.
        val seed = getInstallId().hashCode() * 31 + appVersionCode
        return ideas.first().shuffled(Random(seed)).take(count)
    }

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

    override fun sendVote(ideas: List<FeedbackIdea>, shownIdeas: List<FeedbackIdea>) = send(
        FeedbackEntry(
            id = createId(),
            type = TYPE_VOTE,
            source = if (shownIdeas.isEmpty()) "list" else "card",
            ideas = ideas.map { it.code },
            shown = shownIdeas.map { it.code }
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
    private suspend fun createBatch(type: String, entries: List<FeedbackEntry>): FeedbackBatch {
        val details = getSenderDetails()
        val isWritten = type != TYPE_ANSWER && type != TYPE_VOTE
        return FeedbackBatch(
            installId = if (type == TYPE_VOTE) getInstallId() else null,
            appVersion = details.appVersion,
            androidVersion = details.androidVersion.takeIf { isWritten },
            device = details.device.takeIf { isWritten },
            language = details.language,
            isTest = isTest,
            entries = entries
        )
    }

    override suspend fun refreshIdeas() {
        val now = Clock.System.now()
        val loadedAt = dataStore.data.first()[IDEAS_LOADED_AT]?.let(Instant::fromEpochMilliseconds)
        val isFresh = loadedAt != null && now - loadedAt in 0.hours..IDEAS_LIFETIME
        // A test build shows a change to the list at the next start.
        if (isFresh && !isTest) return
        val loadedIdeas = loadIdeas().ifEmpty { return }
        dataStore.edit {
            it[IDEAS] = gson.toJson(FeedbackIdeas(loadedIdeas))
            it[IDEAS_LOADED_AT] = now.toEpochMilliseconds()
        }
    }

    private suspend fun loadIdeas(): List<FeedbackIdea> = try {
        api.getIdeas().body()?.ideas.orEmpty()
    } catch (_: IOException) {
        emptyList()
    } catch (_: JsonParseException) {
        emptyList()
    }

    /** A random code that is only sent with votes, so that a new vote replaces the last one. */
    private suspend fun getInstallId(): String =
        dataStore.data.first()[INSTALL_ID]
            ?: dataStore.edit { if (it[INSTALL_ID] == null) it[INSTALL_ID] = createId() }
                .let { checkNotNull(it[INSTALL_ID]) }

    private suspend fun updateUnsentEntries(change: (List<FeedbackEntry>) -> List<FeedbackEntry>) {
        dataStore.edit { it[UNSENT_ENTRIES] = gson.toJson(change(parseEntries(it[UNSENT_ENTRIES]))) }
    }

    private fun parseEntries(json: String?): List<FeedbackEntry> =
        json?.let { gson.fromJson(it, Array<FeedbackEntry>::class.java) }?.toList().orEmpty()

    private fun parseIdeas(json: String): List<FeedbackIdea> =
        gson.fromJson(json, FeedbackIdeas::class.java)?.ideas.orEmpty()

    @OptIn(ExperimentalUuidApi::class)
    private fun createId(): String = Uuid.random().toString()

    private fun String.toEntryText(maxLength: Int = MAX_FEEDBACK_LENGTH): String? =
        trim().take(maxLength).ifEmpty { null }
}
