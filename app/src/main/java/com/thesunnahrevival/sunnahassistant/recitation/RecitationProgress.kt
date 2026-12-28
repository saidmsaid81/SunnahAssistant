package com.thesunnahrevival.sunnahassistant.recitation

/** A word that may be wrong. [sound] is null when it cannot be said what was heard. */
data class WordMark(val word: QuranWord, val kind: DoubtKind, val sound: SoundDifference? = null)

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
    private val corrections: List<WordMark> = emptyList()
) {
    /** In the order of the Quran. */
    val marks: List<WordMark> by lazy { sort(doubts.values) }

    /** What the user recited again by themselves, in the order of the Quran. */
    val correctedMarks: List<WordMark> by lazy {
        val markedWords = doubts.values.map { it.word }.toSet()
        sort(corrections.filterNot { it.word in markedWords })
    }

    /** One for each word. The one that says what was heard comes first. */
    private fun sort(marks: Collection<WordMark>): List<WordMark> =
        marks.sortedBy { it.sound == null }.distinctBy { it.word }.sortedBy { it.word }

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
        closeDoubts(isCorrected = true) { it.word in first..last }.copy(
            word = last,
            revealedWords = revealedWords + words.getRange(first, last),
            retryWord = null,
            repetition = null
        )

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
            event.status == DoubtStatus.OPEN -> show(event.id, WordMark(event.word, event.kind, event.sound))
            mark == null -> this
            else -> copy(
                doubts = doubts - event.id,
                corrections = if (event.status == DoubtStatus.CORRECTED) corrections + mark else corrections
            )
        }
    }

    private fun show(id: String, mark: WordMark): RecitationProgress = copy(
        doubts = doubts + (id to mark),
        // It was not heard after all.
        revealedWords = if (mark.kind.isMissing) revealedWords - mark.word else revealedWords
    )

    /** The user knows better. */
    fun accept(word: QuranWord): RecitationProgress =
        closeDoubts(isCorrected = false) { it.word == word }.reveal(listOf(word))

    fun retry(word: QuranWord): RecitationProgress = withoutGuess().copy(retryWord = word)

    fun reveal(words: List<QuranWord>): RecitationProgress = copy(revealedWords = revealedWords + words)

    private fun closeDoubts(isCorrected: Boolean, isClosed: (WordMark) -> Boolean): RecitationProgress {
        val closed = doubts.filterValues(isClosed)
        if (closed.isEmpty()) return this
        return copy(
            doubts = doubts - closed.keys,
            closedDoubts = closedDoubts + closed.keys,
            corrections = if (isCorrected) corrections + closed.values else corrections
        )
    }
}

val DoubtKind.isMissing: Boolean get() = this == DoubtKind.MISSED || this == DoubtKind.SKIPPED
