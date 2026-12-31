package com.thesunnahrevival.sunnahassistant.recitation

import android.content.Context
import android.util.Log
import com.thesunnahrevival.sunnahassistant.BuildConfig
import com.thesunnahrevival.sunnahassistant.recitation.debug.RecitationLog
import com.thesunnahrevival.sunnahassistant.recitation.debug.RecitationLogs
import dev.tilawa.Passage
import dev.tilawa.SessionPolicy
import dev.tilawa.Tilawa
import dev.tilawa.TilawaEvent
import dev.tilawa.TilawaException
import dev.tilawa.TilawaOptions
import dev.tilawa.TilawaSession
import dev.tilawa.WordRef
import kotlin.time.TimeSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray

private const val LOG_TAG = "RecitationEngine"

/** What Tilawa calls the mistakes in the pronunciation of a word. */
private const val OTHER_LETTER = "consonant_other"
private const val SHORT_VOWEL = "short_vowel"
private const val LONG_VOWEL = "long_vowel"
private val SIMILAR_LETTERS = listOf(
    "consonant_qaf_kaf", "consonant_sad_sin", "consonant_dad_dal", "consonant_ta_ta", "consonant_h_ha",
    "consonant_ain_hamza", "consonant_dhal_zay", "consonant_tha_sin", "consonant_zha_dhal",
    "consonant_kha_ha", "consonant_shin_sin", OTHER_LETTER
)

/** Comes from our own raw-sounds.js. */
private const val HEARD_LETTERS = "heard_letters"

/** The only place that uses Tilawa (tilawa.dev). Nothing that it hears leaves the phone. */
class TilawaRecitationEngine(
    private val applicationContext: Context,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher,
    private val logs: RecitationLogs
) : RecitationEngine {

    private val _state = MutableStateFlow<EngineState>(EngineState.NotLoaded)
    override val state: StateFlow<EngineState> = _state.asStateFlow()

    /** The engine is created and disposed one after the other, never at the same time. */
    private val mutex = Mutex()
    private var tilawa: Tilawa? = null
    private var letters: QuranLetters? = null
    private var preparing: Job? = null

    /** Who needs it. Without them, nothing stays in memory. */
    private val users = MutableStateFlow(emptySet<Any>())

    override fun prepare(user: Any) {
        users.update { it + user }
        if (preparing?.isActive == true || _state.value == EngineState.Ready) return
        _state.value = EngineState.Loading
        preparing = scope.launch { mutex.withLock { load() } }
    }

    private suspend fun load() {
        try {
            if (tilawa == null) tilawa = Tilawa.create(applicationContext, options)
            if (letters == null) letters = withContext(ioDispatcher) { readLetters() }
            _state.value = EngineState.Ready
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            Log.e(LOG_TAG, "Could not load the engine", exception)
            _state.value = EngineState.Failed
        }
    }

    override suspend fun start(
        passage: RecitationPassage,
        checks: RecitationChecks,
        checksStarts: Boolean
    ): EngineSession = mutex.withLock {
        val tilawa = checkNotNull(tilawa) { "The engine is not loaded" }
        val policy = SessionPolicy(
            // Sooner than Tilawa does by itself.
            confirm = SessionPolicy.Confirm.AfterNextWord,
            pronunciation = checks.toPronunciation()
        )
        // Otherwise a session that has just started could stay open, without anyone who closes it.
        val session = withContext(NonCancellable) {
            runTilawa {
                tilawa.startMemorization(Passage(passage.surahId, passage.ayahs.first, passage.ayahs.last), policy)
            }
        }
        val letters = checkNotNull(letters) { "The letters are not loaded" }
        val lastWord = letters.getLastWord(passage.surahId, passage.ayahs.last)
        TilawaEngineSession(
            session = session,
            letters = letters,
            letterCheck = if (checks.hasSimilarLetters) LetterCheck(letters) else null,
            startCheck = if (checksStarts && lastWord != null) AyahStartCheck(letters, end = lastWord) else null,
            log = logs.start("Following $passage, $checks")
        )
    }

    override suspend fun startSearch(): EngineSession = mutex.withLock {
        val tilawa = checkNotNull(tilawa) { "The engine is not loaded" }
        val session = withContext(NonCancellable) { runTilawa { tilawa.startFreeRecitation() } }
        TilawaEngineSession(
            session = session,
            letters = checkNotNull(letters) { "The letters are not loaded" },
            log = logs.start("Finding an ayah")
        )
    }

    private fun readLetters() =
        QuranLetters(applicationContext.assets.open(LETTERS_ASSET).use { it.readBytes() }.decodeToString())

    override fun release(user: Any) {
        users.update { it - user }
        scope.launch {
            mutex.withLock {
                if (users.value.isNotEmpty() || tilawa == null) return@withLock
                dispose()
                // Someone needed it again in the meantime.
                if (users.value.isNotEmpty()) load()
            }
        }
    }

    private suspend fun dispose() {
        _state.value = EngineState.NotLoaded
        tilawa?.dispose()
        tilawa = null
        letters = null
    }

    private fun RecitationChecks.toPronunciation(): SessionPolicy.Pronunciation? {
        val classes = buildList {
            if (hasSimilarLetters) addAll(SIMILAR_LETTERS)
            if (hasHarakat) addAll(listOf(SHORT_VOWEL, LONG_VOWEL))
        }
        return if (classes.isEmpty()) null else SessionPolicy.Pronunciation.Only(classes)
    }

    private companion object {
        const val LETTERS_ASSET = "Letters.txt"

        val options = TilawaOptions(
            // Tilawa would otherwise count how often it is used.
            telemetry = false,
            // For our own check of the letters, see raw-sounds.js.
            recordEvidence = true,
            assetBase = TilawaDownload.BASE_URL
        )
    }
}

private inline fun <T> runTilawa(action: () -> T): T = try {
    action()
} catch (exception: TilawaException) {
    Log.e(LOG_TAG, "Tilawa stopped", exception)
    throw RecitationException(exception)
}

private class TilawaEngineSession(
    private val session: TilawaSession,
    private val letters: QuranLetters,
    /** Null when similar letters are not checked. */
    private val letterCheck: LetterCheck? = null,
    private val startCheck: AyahStartCheck? = null,
    private val log: RecitationLog? = null
) : EngineSession {

    private var startedAt: TimeSource.Monotonic.ValueTimeMark? = null
    private var sampleCount = 0
    private var hasFoundPlace = false
    private var lastHeard: EngineEvent.Heard? = null
    private var wrongLetterCount = 0

    override val events: Flow<EngineEvent> = session.events.transform { event ->
        log?.add(event.json)
        when {
            event is TilawaEvent.Position -> event.toEngineEvent()?.let { engineEvent ->
                if (engineEvent is EngineEvent.Heard) {
                    emit(hearWords(engineEvent))
                } else {
                    startCheck?.losePlace()
                    emit(engineEvent)
                }
            }
            event is TilawaEvent.Checker && event.errorClass == HEARD_LETTERS ->
                hearLetters(event.getLetters(), isEnded = event.state == "confirmed").forEach { emit(it) }
            event is TilawaEvent.Checker -> event.toEngineEvent()?.let { emit(it) }
        }
    }.catch { exception ->
        throw if (exception is TilawaException) RecitationException(exception) else exception
    }

    private fun hearWords(event: EngineEvent.Heard): EngineEvent.Heard {
        logFirstPlace()
        lastHeard = event
        log?.hear(event.word)
        letterCheck?.moveTo(event.firstWord, event.word)
        startCheck?.moveTo(event.firstWord, event.word)
        return event.copy(unclearFrom = startCheck?.unclearFrom)
    }

    private fun hearLetters(letters: List<HeardLetter>, isEnded: Boolean): List<EngineEvent> {
        val clearWords = if (startCheck?.hear(letters) == true) lastHeard else null
        val wrongLetters = letterCheck?.hear(letters, isEnded).orEmpty().map { it.toDoubt() }
        return listOfNotNull(clearWords) + wrongLetters
    }

    override suspend fun listenTo(samples: FloatArray) {
        if (startedAt == null) startedAt = TimeSource.Monotonic.markNow()
        sampleCount += samples.size
        log?.addSound(samples)
        runTilawa { session.pushAudio(samples, Microphone.SAMPLE_RATE) }
    }

    override suspend fun finish() {
        if (!session.isEnded) runTilawa { session.end() }
    }

    override fun close() {
        log?.add("Closed")
        session.dispose()
    }

    /** When the two are far apart, the phone is too slow. */
    private fun logFirstPlace() {
        if (hasFoundPlace) return
        hasFoundPlace = true
        if (BuildConfig.DEBUG) {
            val soundMs = sampleCount * 1000L / Microphone.SAMPLE_RATE
            Log.d(LOG_TAG, "Found the place after $soundMs ms of sound, in ${startedAt?.elapsedNow()}")
        }
    }

    private fun TilawaEvent.Position.toEngineEvent(): EngineEvent? {
        val place = observed.firstOrNull()
        return when {
            state == "locked" && place != null -> EngineEvent.Heard(place.spanStart.toWord(), place.word.toWord())
            state == "lost" -> EngineEvent.PlaceLost
            place != null -> EngineEvent.Guess(observed.map { it.word.toWord() }, isClose = state == "acquiring")
            else -> null
        }
    }

    private fun TilawaEvent.Checker.getLetters(): List<HeardLetter> {
        if (letterCheck == null && startCheck == null) return emptyList()
        val sounds = JSONArray(observed ?: return emptyList())
        return List(sounds.length()) { index ->
            val sound = sounds.getJSONObject(index)
            val chances = sound.keys().asSequence().groupBy({ it.first().toPlainLetter() }, { sound.getDouble(it).toFloat() })
            // The first one is what the engine decided.
            HeardLetter(sound.keys().next().first().toPlainLetter(), chances.mapValues { it.value.max() })
        }
    }

    private fun WrongLetter.toDoubt() = EngineEvent.Doubt(
        id = "letter-${++wrongLetterCount}",
        word = word,
        kind = DoubtKind.DIFFERENT,
        status = DoubtStatus.OPEN,
        sound = heard?.let { SoundDifference.Letter(expected, it) } ?: SoundDifference.UnclearLetter(expected),
        check = RecitationCheck.SIMILAR_LETTERS
    )

    private fun Char.toPlainLetter(): Char = SAME_LETTERS[this] ?: this

    private fun TilawaEvent.Checker.toEngineEvent(): EngineEvent? {
        val status = when {
            state == "confirmed" || due -> DoubtStatus.OPEN
            state == "resolved" -> DoubtStatus.CORRECTED
            state == "suspected" -> return null
            else -> DoubtStatus.WITHDRAWN
        }
        val sound = getSoundDifference()
        if (status == DoubtStatus.OPEN && !isPlausible(sound)) return null
        val kind = when (errorClass) {
            "omitted_word" -> DoubtKind.MISSED
            "skipped_passage" -> DoubtKind.SKIPPED
            "added_word" -> DoubtKind.ADDED
            else -> DoubtKind.DIFFERENT
        }
        val word = location.toWord()
        if (!kind.isMissing) return EngineEvent.Doubt(id, word, kind, status, sound, check = getCheck())
        // Tilawa gives the first word, and the sounds of all of them. It also calls two words an omitted word.
        val lastWord = expected?.let { letters.findLastWord(word, countLetters(it)) } ?: word
        return EngineEvent.Doubt(id, word, if (lastWord == word) kind else DoubtKind.SKIPPED, status, sound, lastWord)
    }

    private fun TilawaEvent.Checker.getCheck(): RecitationCheck = when (errorClass) {
        SHORT_VOWEL, LONG_VOWEL -> RecitationCheck.HARAKAT
        in SIMILAR_LETTERS -> RecitationCheck.SIMILAR_LETTERS
        else -> RecitationCheck.WORDS
    }

    private fun TilawaEvent.Checker.getSoundDifference(): SoundDifference? = when (errorClass) {
        "omitted_word", "skipped_passage", "added_word" -> null
        "wrong_word" -> findSoundDifference(expected, observed, maxDistance = 1) ?: findHeardWord()
        else -> findSoundDifference(expected, observed, maxDistance = 2)
    }

    private fun TilawaEvent.Checker.findHeardWord(): SoundDifference? =
        letters.findWord(location.toWord(), getLetters(observed.orEmpty()))?.let { SoundDifference.Word(it) }

    /**
     * In correct recitations, almost all doubts about these came from a sound that was not heard at
     * all, and not from another sound that was heard instead.
     */
    private fun TilawaEvent.Checker.isPlausible(sound: SoundDifference?): Boolean = when (errorClass) {
        OTHER_LETTER -> sound is SoundDifference.Letter
        SHORT_VOWEL -> sound is SoundDifference.Haraka
        LONG_VOWEL -> sound is SoundDifference.VowelLength || sound is SoundDifference.Letter
        else -> true
    }

    private fun WordRef.toWord() = QuranWord(surah, ayah, word)
}
