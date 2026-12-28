package com.thesunnahrevival.sunnahassistant.recitation

import com.thesunnahrevival.sunnahassistant.audio.QuranAudioRepository
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.transformWhile
import kotlinx.coroutines.launch

/** What is known about the ayah that is recited. The ayahs are given by their id. */
sealed interface AyahSearch {

    data object Listening : AyahSearch

    /** Nothing was recognized for a while. It still listens. */
    data object NotFoundYet : AyahSearch

    /** It is one of [ayahIds]. When [isSameText], only the ayah that comes next can tell which. */
    data class Possible(val ayahIds: List<Int>, val isSameText: Boolean) : AyahSearch

    data class Found(val ayahId: Int) : AyahSearch
}

/** Finds the ayah that someone recites near the phone. It only looks for the place, not for mistakes. */
class AyahFinder(
    private val engine: RecitationEngine,
    private val microphone: Microphone,
    private val wordRepository: QuranWordRepository,
    private val audioRepository: QuranAudioRepository
) {
    /**
     * Listens for as long as it is collected, until the ayah is found. The engine must be ready. Throws
     * [RecitationException] and [MicrophoneUnavailableException].
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun search(): Flow<AyahSearch> = hearPlaces()
        .map(::toSearch)
        .distinctUntilChanged()
        .transformLatest { search ->
            // It often guesses for a moment, also when something else is heard.
            if (search is AyahSearch.Possible) delay(GUESS_TIME)
            emit(search)
        }
        .onStart { emit(AyahSearch.Listening) }
        .distinctUntilChanged()
        .transformLatest { search ->
            emit(search)
            if (search == AyahSearch.Listening) {
                delay(NOT_FOUND_AFTER)
                emit(AyahSearch.NotFoundYet)
            }
        }
        .transformWhile { search ->
            emit(search)
            search !is AyahSearch.Found
        }

    private fun hearPlaces(): Flow<EngineEvent> = channelFlow {
        val session = engine.startSearch()
        try {
            launch(start = CoroutineStart.UNDISPATCHED) { session.events.collect(::send) }
            // A slow phone falls behind for a moment, but does not miss a word.
            microphone.listen().buffer(Channel.UNLIMITED).collect(session::listenTo)
        } finally {
            session.close()
        }
    }

    private suspend fun toSearch(event: EngineEvent): AyahSearch = when (event) {
        is EngineEvent.Heard -> AyahSearch.Found(getAyahId(event.word))
        is EngineEvent.Guess -> toPossibleAyahs(event.words)
        else -> AyahSearch.Listening
    }

    private suspend fun toPossibleAyahs(words: List<QuranWord>): AyahSearch {
        // Nearly every surah starts with it, so it does not tell anything yet.
        if (words.any { it.surahId == 1 && it.ayahNumber == 1 }) return AyahSearch.Listening
        val ayahIds = words.map { getAyahId(it) }.distinct()
        val isSameText = ayahIds.size > 1 && haveSameText(ayahIds)
        return if (isSameText || ayahIds.size <= MAX_POSSIBLE_AYAHS) {
            AyahSearch.Possible(ayahIds, isSameText)
        } else {
            AyahSearch.Listening
        }
    }

    private suspend fun haveSameText(ayahIds: List<Int>): Boolean {
        val letters = getLetters(ayahIds.first())
        return ayahIds.drop(1).all { getLetters(it) == letters }
    }

    /** Without the pause marks, which can differ. */
    private suspend fun getLetters(ayahId: Int): String =
        wordRepository.getWordTexts(ayahId).joinToString(" ") { it.filter(Char::isLetter) }

    private suspend fun getAyahId(word: QuranWord): Int =
        audioRepository.getIndex().getAyahId(word.surahId, word.ayahNumber)

    private companion object {
        const val MAX_POSSIBLE_AYAHS = 5
        val GUESS_TIME = 800.milliseconds
        val NOT_FOUND_AFTER = 20.seconds
    }
}
