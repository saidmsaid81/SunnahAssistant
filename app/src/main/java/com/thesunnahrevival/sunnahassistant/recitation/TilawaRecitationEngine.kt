package com.thesunnahrevival.sunnahassistant.recitation

import android.content.Context
import android.util.Log
import dev.tilawa.Passage
import dev.tilawa.SessionPolicy
import dev.tilawa.Tilawa
import dev.tilawa.TilawaEvent
import dev.tilawa.TilawaException
import dev.tilawa.TilawaOptions
import dev.tilawa.TilawaSession
import dev.tilawa.WordRef
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val LOG_TAG = "RecitationEngine"

/** The only place that uses Tilawa (tilawa.dev). Nothing that it hears leaves the phone. */
class TilawaRecitationEngine(
    private val applicationContext: Context,
    private val scope: CoroutineScope
) : RecitationEngine {

    private val _state = MutableStateFlow<EngineState>(EngineState.NotLoaded)
    override val state: StateFlow<EngineState> = _state.asStateFlow()

    /** The engine is created and disposed one after the other, never at the same time. */
    private val mutex = Mutex()
    private var tilawa: Tilawa? = null
    private var preparing: Job? = null

    /** False when the reader was closed. The download then goes on, but nothing stays in memory. */
    private var isNeeded = false

    /** Next to the files of Tilawa, which are not in a backup either. */
    private val downloadedMarker = File(applicationContext.noBackupFilesDir, "recite_engine_downloaded")

    override suspend fun isDownloaded(): Boolean = withContext(Dispatchers.IO) { downloadedMarker.exists() }

    override fun prepare() {
        isNeeded = true
        if (preparing?.isActive == true || _state.value == EngineState.Ready) return
        _state.value = EngineState.Loading
        preparing = scope.launch {
            // An earlier download that was cancelled ends first.
            mutex.withLock {
                _state.value = EngineState.Loading
                load(coroutineContext.job)
            }
        }
    }

    private suspend fun load(job: Job) {
        try {
            // Tilawa frees its memory only when it is not cancelled itself. onProgress stops the download.
            withContext(NonCancellable) {
                if (tilawa == null) tilawa = Tilawa.create(applicationContext, createOptions(job))
                if (!job.isActive) dispose()
            }
            job.ensureActive()
            withContext(Dispatchers.IO) { downloadedMarker.createNewFile() }
            if (isNeeded) {
                _state.value = EngineState.Ready
            } else {
                dispose()
                // The reader was opened again in the meantime.
                if (isNeeded) load(job)
            }
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            job.ensureActive()
            Log.e(LOG_TAG, "Could not load the engine", exception)
            _state.value = EngineState.Failed
        }
    }

    private fun createOptions(job: Job): TilawaOptions {
        val loadedBytes = mutableMapOf<String, Long>()
        return TilawaOptions(
            // Tilawa would otherwise count how often it is used.
            telemetry = false,
            assetBase = DOWNLOAD_URL,
            onProgress = { (file, loaded, total) ->
                // Tilawa would otherwise finish the file.
                job.ensureActive()
                loadedBytes[file] = loaded
                val progress = loadedBytes.values.sum().toFloat() / DOWNLOAD_BYTES
                // Each file is checked and opened before the next one starts.
                val isLastFile = progress >= 0.999f && loaded == total
                _state.value = if (isLastFile) EngineState.Loading else EngineState.Downloading(progress.coerceAtMost(1f))
            }
        )
    }

    override fun cancelDownload() {
        if (_state.value == EngineState.Ready) return
        preparing?.cancel()
        _state.value = EngineState.NotLoaded
    }

    override suspend fun start(passage: RecitationPassage?, checks: RecitationChecks): EngineSession = mutex.withLock {
        val tilawa = checkNotNull(tilawa) { "The engine is not loaded" }
        val policy = SessionPolicy(pronunciation = checks.toPronunciation())
        val session = runTilawa {
            if (passage == null) {
                tilawa.startFreeRecitation(policy)
            } else {
                tilawa.startMemorization(Passage(passage.surahId, passage.ayahs.first, passage.ayahs.last), policy)
            }
        }
        TilawaEngineSession(session)
    }

    override fun release() {
        isNeeded = false
        if (_state.value != EngineState.Ready) return
        scope.launch {
            mutex.withLock {
                // It may have been opened again in the meantime.
                if (!isNeeded && _state.value == EngineState.Ready) dispose()
            }
        }
    }

    private suspend fun dispose() {
        _state.value = EngineState.NotLoaded
        tilawa?.dispose()
        tilawa = null
    }

    private fun RecitationChecks.toPronunciation(): SessionPolicy.Pronunciation? {
        val classes = buildList {
            if (hasSimilarLetters) addAll(SIMILAR_LETTERS)
            if (hasHarakat) add(HARAKAT)
        }
        return if (classes.isEmpty()) null else SessionPolicy.Pronunciation.Only(classes)
    }

    companion object {
        const val DOWNLOAD_MEGABYTES = 42
        const val NAME = "Tilawa"
        const val LINK = "https://tilawa.dev"

        /** Our own copy, because the server of Tilawa is slow. Tilawa checks that each file is the original. */
        private const val DOWNLOAD_URL =
            "https://raw.githubusercontent.com/saidmsaid81/Sunnah-Assistant-Resources/main/tilawa/v6/"
        private const val DOWNLOAD_BYTES = 41_700_000L
        private const val HARAKAT = "short_vowel"
        private val SIMILAR_LETTERS = listOf(
            "consonant_qaf_kaf", "consonant_sad_sin", "consonant_dad_dal", "consonant_ta_ta", "consonant_h_ha",
            "consonant_ain_hamza", "consonant_dhal_zay", "consonant_tha_sin", "consonant_zha_dhal",
            "consonant_kha_ha", "consonant_shin_sin"
        )
    }
}

private inline fun <T> runTilawa(action: () -> T): T = try {
    action()
} catch (exception: TilawaException) {
    Log.e(LOG_TAG, "Tilawa stopped", exception)
    throw RecitationException(exception)
}

private class TilawaEngineSession(private val session: TilawaSession) : EngineSession {

    override val events: Flow<EngineEvent> = session.events.mapNotNull { event ->
        when (event) {
            is TilawaEvent.Position -> event.toEngineEvent()
            is TilawaEvent.Checker -> event.toEngineEvent()
            else -> null
        }
    }.catch { exception ->
        throw if (exception is TilawaException) RecitationException(exception) else exception
    }

    override suspend fun listenTo(samples: FloatArray) {
        runTilawa { session.pushAudio(samples, Microphone.SAMPLE_RATE) }
    }

    override suspend fun finish() {
        if (!session.isEnded) runTilawa { session.end() }
    }

    override fun close() = session.dispose()

    private fun TilawaEvent.Position.toEngineEvent(): EngineEvent? {
        val place = observed.firstOrNull()
        return when {
            state == "locked" && place != null -> EngineEvent.Heard(place.spanStart.toWord(), place.word.toWord())
            state == "lost" -> EngineEvent.PlaceLost
            else -> null
        }
    }

    private fun TilawaEvent.Checker.toEngineEvent(): EngineEvent? {
        val kind = when (errorClass) {
            "omitted_word" -> DoubtKind.MISSED
            "skipped_passage" -> DoubtKind.SKIPPED
            "added_word" -> DoubtKind.ADDED
            else -> DoubtKind.DIFFERENT
        }
        val certainty = when {
            state == "confirmed" || due -> DoubtCertainty.CERTAIN
            state != "suspected" -> DoubtCertainty.WITHDRAWN
            kind.isMissing && confidence >= LIKELY_CONFIDENCE -> DoubtCertainty.LIKELY
            else -> return null
        }
        return EngineEvent.Doubt(id, location.toWord(), kind, certainty)
    }

    private fun WordRef.toWord() = QuranWord(surah, ayah, word)

    private companion object {
        /** Correct recitations stay below it, and words that were left out are above it. */
        const val LIKELY_CONFIDENCE = 0.9
    }
}
