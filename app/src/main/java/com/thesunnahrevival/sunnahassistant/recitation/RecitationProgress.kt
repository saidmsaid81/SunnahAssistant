package com.thesunnahrevival.sunnahassistant.recitation

/** A word that may be wrong. */
data class WordMark(val word: QuranWord, val kind: DoubtKind)

private const val WORDS_BEFORE_SHOWN = 3

/** It is shown after [wordsLeft] more words. */
data class LikelyDoubt(val mark: WordMark, val wordsLeft: Int = WORDS_BEFORE_SHOWN)

/** What was heard so far. Each event gives a new one. */
data class RecitationProgress(
    /** The last one that was heard. */
    val word: QuranWord? = null,
    /** False while it does not know where the user recites. */
    val hasPlace: Boolean = false,
    /** Heard, or shown as a hint. */
    val revealedWords: Set<QuranWord> = emptySet(),
    /** The user has just listened to this word, and now recites it again. */
    val retryWord: QuranWord? = null,
    /** By the id of the doubt, because there can be more than one about the same word. */
    private val doubts: Map<String, WordMark> = emptyMap(),
    /** Not shown yet, because the user may be about to correct them. */
    private val likelyDoubts: Map<String, LikelyDoubt> = emptyMap(),
    /** Recited again, or correct according to the user. */
    private val closedDoubts: Set<String> = emptySet()
) {
    /** In the order of the Quran. */
    val marks: List<WordMark> by lazy { doubts.values.distinctBy { it.word }.sortedBy { it.word } }

    fun hear(event: EngineEvent.Heard, words: QuranPageWords): RecitationProgress {
        val retried = retryWord?.takeIf { word != null && event.word in it..word }
        val isGoingBack = retried != null || (word != null && event.word < word)
        val first = when {
            retried != null -> minOf(event.firstWord, retried)
            word == null || isGoingBack -> event.firstWord
            else -> maxOf(event.firstWord, words.getNext(word) ?: word)
        }
        return closeDoubts { it.word in first..event.word }.copy(
            word = event.word,
            hasPlace = true,
            revealedWords = revealedWords + words.getRange(first, event.word),
            retryWord = null
        ).countDownLikelyDoubts()
    }

    private fun countDownLikelyDoubts(): RecitationProgress {
        if (likelyDoubts.isEmpty()) return this
        val left = likelyDoubts.mapValues { (_, doubt) -> doubt.copy(wordsLeft = doubt.wordsLeft - 1) }
        val (shown, waiting) = left.entries.partition { it.value.wordsLeft <= 0 }
        return shown.fold(copy(likelyDoubts = waiting.associate { it.key to it.value })) { progress, (id, doubt) ->
            progress.show(id, doubt.mark)
        }
    }

    fun losePlace(): RecitationProgress = copy(hasPlace = false)

    fun doubt(event: EngineEvent.Doubt): RecitationProgress {
        val mark = WordMark(event.word, event.kind)
        return when {
            event.id in closedDoubts -> this
            event.certainty == DoubtCertainty.WITHDRAWN ->
                copy(doubts = doubts - event.id, likelyDoubts = likelyDoubts - event.id)
            event.certainty == DoubtCertainty.CERTAIN -> show(event.id, mark)
            event.id in doubts || event.id in likelyDoubts -> this
            else -> copy(likelyDoubts = likelyDoubts + (event.id to LikelyDoubt(mark)))
        }
    }

    private fun show(id: String, mark: WordMark): RecitationProgress = copy(
        doubts = doubts + (id to mark),
        likelyDoubts = likelyDoubts - id,
        // It was not heard after all.
        revealedWords = if (mark.kind.isMissing) revealedWords - mark.word else revealedWords
    )

    /** The user knows better. */
    fun accept(word: QuranWord): RecitationProgress =
        closeDoubts { it.word == word }.reveal(listOf(word))

    fun retry(word: QuranWord): RecitationProgress = copy(retryWord = word)

    fun reveal(words: List<QuranWord>): RecitationProgress = copy(revealedWords = revealedWords + words)

    private fun closeDoubts(isClosed: (WordMark) -> Boolean): RecitationProgress {
        val closed = doubts.filterValues(isClosed).keys + likelyDoubts.filterValues { isClosed(it.mark) }.keys
        if (closed.isEmpty()) return this
        return copy(
            doubts = doubts - closed,
            likelyDoubts = likelyDoubts - closed,
            closedDoubts = closedDoubts + closed
        )
    }
}

val DoubtKind.isMissing: Boolean get() = this == DoubtKind.MISSED || this == DoubtKind.SKIPPED
