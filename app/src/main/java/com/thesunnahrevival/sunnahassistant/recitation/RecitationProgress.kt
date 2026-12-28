package com.thesunnahrevival.sunnahassistant.recitation

/** A word that may be wrong, or several that may have been left out. */
data class WordMark(
    val word: QuranWord,
    val kind: DoubtKind,
    /** Null when it cannot be said what was heard. */
    val sound: SoundDifference? = null,
    val lastWord: QuranWord = word,
    /** The words before this one were recited in the meantime. */
    private val openFrom: QuranWord = word
) {
    /** What is still to check. */
    val openWords: ClosedRange<QuranWord> get() = openFrom..lastWord

    /** Null when all of it is now recited. */
    fun withoutRecited(first: QuranWord, last: QuranWord, words: QuranPageWords): WordMark? = when {
        openFrom !in first..last -> this
        lastWord <= last -> null
        else -> copy(openFrom = words.getNext(last) ?: lastWord)
    }

    fun isWholeAyahs(words: QuranPageWords): Boolean = kind == DoubtKind.SKIPPED && word.number == 1 &&
        lastWord.number == words.getWordCount(lastWord.surahId, lastWord.ayahNumber)
}

/** The user went on with something else after [from], and it started with [to]. */
data class Departure(val from: QuranWord, val to: QuranWord)

/** The user seems to have gone back, from [leftAt] to [start]. */
data class Repetition(val start: QuranWord, val leftAt: QuranWord, val wordCount: Int = 1)

/** One or two words can be a wrong guess of the engine. */
private const val WORDS_TO_BE_SURE = 3

/** The engine has never heard more words than this, when it notices that the user has gone back. */
private const val MAX_FIRST_WORDS = 8

/** What was heard so far. Each event gives a new one. */
data class RecitationProgress(
    /** The last one that was heard. */
    val word: QuranWord? = null,
    /** False while it does not know where the user recites. */
    val hasPlace: Boolean = false,
    /** What the user may be reciting, while there is no place yet. */
    val candidates: List<QuranWord> = emptyList(),
    /** The most likely one of [candidates]. */
    val guess: QuranWord? = null,
    /** The user seems to recite this word, which is not on the page that is followed. */
    val elsewhere: QuranWord? = null,
    /** Heard, or shown as a hint. */
    val revealedWords: Set<QuranWord> = emptySet(),
    /** The user has just listened to this word, and now recites it again. */
    val retryWord: QuranWord? = null,
    /** Where the words that were heard without a gap start. */
    private val firstWord: QuranWord? = null,
    private val repetition: Repetition? = null,
    /** By the id of the doubt, because there can be more than one about the same word. */
    private val doubts: Map<String, WordMark> = emptyMap(),
    /** Recited again, or correct according to the user. */
    private val closedDoubts: Set<String> = emptySet(),
    private val corrections: List<WordMark> = emptyList(),
    val departures: List<Departure> = emptyList()
) {
    /** In the order of the Quran. */
    val marks: List<WordMark> by lazy { sort(doubts.values) }

    /** What the user recited again by themselves, in the order of the Quran. */
    val correctedMarks: List<WordMark> by lazy {
        val markedWords = doubts.values.map { it.word }.toSet()
        sort(corrections.filterNot { it.word in markedWords })
    }

    /** One for each word. The one that says what was heard comes first, and one for more words before all. */
    private fun sort(marks: Collection<WordMark>): List<WordMark> {
        val (skips, others) = marks.partition { it.word != it.lastWord }
        return (skips + others.filterNot { mark -> skips.any { mark.word in it.openWords } }.sortedBy { it.sound == null })
            .distinctBy { it.word }
            .sortedBy { it.word }
    }

    fun hear(event: EngineEvent.Heard, words: QuranPageWords): RecitationProgress {
        val here = withoutGuess().copy(hasPlace = true, elsewhere = null, firstWord = event.firstWord)
        val previous = word ?: return here.goOn(event.firstWord, event.word, words)
        val isSameRun = event.firstWord == firstWord
        val retried = retryWord?.takeIf { event.word in it..previous }
        return when {
            retried != null -> here.goOn(retried, event.word, words)
            event.word == previous -> here
            // Only a second guess of the engine. The user did not recite anything again.
            isSameRun && words.getNext(event.word) == previous -> here
            event.word < previous -> here.goBack(event, words)
            repetition == null -> here.goOn(event.firstWord.orAfter(previous, words), event.word, words)
            // It was a wrong guess.
            !isSameRun && event.word >= repetition.leftAt ->
                here.goOn(event.firstWord.orAfter(repetition.leftAt, words), event.word, words)
            repetition.wordCount + 1 < WORDS_TO_BE_SURE -> here.copy(
                word = event.word,
                revealedWords = revealedWords + event.word,
                repetition = repetition.copy(wordCount = repetition.wordCount + 1)
            )
            else -> here.goOn(repetition.start, event.word, words)
        }
    }

    /** This word, or the one after [previous] if that is later. */
    private fun QuranWord.orAfter(previous: QuranWord, words: QuranPageWords): QuranWord =
        maxOf(this, words.getNext(previous) ?: previous)

    /** The words from [first] to [last] are now recited. */
    private fun goOn(first: QuranWord, last: QuranWord, words: QuranPageWords): RecitationProgress =
        closeRecited(first, last, words).copy(
            word = last,
            revealedWords = revealedWords + words.getRange(first, last),
            retryWord = null,
            repetition = null
        )

    /** The last word of all. It can already have a mark, which stays. */
    fun endWith(word: QuranWord, recitedWords: List<QuranWord>): RecitationProgress {
        val missingWords = marks.filter { it.kind.isMissing }.map { it.openWords }
        return copy(
            word = word,
            revealedWords = revealedWords + recitedWords.filterNot { recited -> missingWords.any { recited in it } },
            retryWord = null
        )
    }

    /** Marks stay until it is sure. */
    private fun goBack(event: EngineEvent.Heard, words: QuranPageWords): RecitationProgress {
        val isShort = words.getRange(event.firstWord, event.word).size <= MAX_FIRST_WORDS
        val start = if (isShort) event.firstWord else event.word
        return copy(
            word = event.word,
            revealedWords = revealedWords + words.getRange(start, event.word),
            retryWord = null,
            repetition = Repetition(
                start = start,
                leftAt = maxOf(repetition?.leftAt ?: event.word, word ?: event.word)
            )
        )
    }

    fun losePlace(): RecitationProgress = withoutGuess().copy(hasPlace = false)

    /** Without a new [likely] one, the last one stays. */
    fun guess(candidates: List<QuranWord>, likely: QuranWord?): RecitationProgress =
        if (hasPlace) this else copy(candidates = candidates, guess = likely ?: guess)

    private fun withoutGuess(): RecitationProgress = copy(candidates = emptyList(), guess = null)

    fun hearElsewhere(word: QuranWord): RecitationProgress = withoutGuess().copy(elsewhere = word)

    /** Like [hearElsewhere], when the user should not be there. It started with [start]. */
    fun leave(start: QuranWord, word: QuranWord): RecitationProgress {
        val departure = if (elsewhere == null) this.word?.let { Departure(it, start) } else null
        return hearElsewhere(word).copy(departures = departures + listOfNotNull(departure))
    }

    /** The user goes on somewhere else, and has not left out what is in between. */
    fun moveTo(target: QuranWord): RecitationProgress = withoutGuess().copy(
        word = target,
        hasPlace = true,
        elsewhere = null,
        retryWord = null,
        firstWord = null,
        repetition = null,
        doubts = if (word == null) emptyMap() else doubts.filterValues { it.word <= word }
    )

    fun doubt(event: EngineEvent.Doubt): RecitationProgress {
        val mark = doubts[event.id]
        return when {
            event.id in closedDoubts -> this
            event.status == DoubtStatus.OPEN -> show(event)
            mark == null -> this
            else -> copy(
                doubts = doubts - event.id,
                corrections = if (event.status == DoubtStatus.CORRECTED) corrections + mark else corrections
            )
        }
    }

    private fun show(event: EngineEvent.Doubt): RecitationProgress {
        // The user may have recited a part of it in the meantime.
        if (doubts[event.id]?.kind == DoubtKind.SKIPPED) return this
        val mark = WordMark(event.word, event.kind, event.sound, event.lastWord)
        return copy(
            doubts = doubts + (event.id to mark),
            // It was not heard after all.
            revealedWords =
                if (mark.kind.isMissing) revealedWords.filterNot { it in mark.openWords }.toSet() else revealedWords
        )
    }

    /** The user knows better. */
    fun accept(mark: WordMark, words: QuranPageWords): RecitationProgress =
        closeDoubts(doubts.filterValues { it.word == mark.word }).reveal(words.getRange(mark.word, mark.lastWord))

    fun retry(word: QuranWord): RecitationProgress = withoutGuess().copy(retryWord = word)

    fun reveal(words: List<QuranWord>): RecitationProgress = copy(revealedWords = revealedWords + words)

    private fun closeRecited(first: QuranWord, last: QuranWord, words: QuranPageWords): RecitationProgress {
        val open = doubts.mapValues { (_, mark) -> mark.withoutRecited(first, last, words) }
        val corrected = doubts.filterKeys { open[it] == null }
        return closeDoubts(corrected).copy(
            doubts = open.mapNotNull { (id, mark) -> mark?.let { id to it } }.toMap(),
            corrections = corrections + corrected.values
        )
    }

    private fun closeDoubts(closed: Map<String, WordMark>): RecitationProgress =
        copy(doubts = doubts - closed.keys, closedDoubts = closedDoubts + closed.keys)
}

val DoubtKind.isMissing: Boolean get() = this == DoubtKind.MISSED || this == DoubtKind.SKIPPED
