package com.thesunnahrevival.sunnahassistant.recitation

/** A word that may be wrong, or several that may have been left out. */
data class WordMark(
    val word: QuranWord,
    val kind: DoubtKind,
    /** Null when it cannot be said what was heard. */
    val sound: SoundDifference? = null,
    val lastWord: QuranWord = word,
    /** The words before this one were recited in the meantime. */
    private val openFrom: QuranWord = word,
    val check: RecitationCheck = RecitationCheck.WORDS
) {
    /** What is still to check. */
    val openWords: ClosedRange<QuranWord> get() = openFrom..lastWord

    /** Null when it is not another word of the surah. */
    val heardWord: QuranWord? get() = (sound as? SoundDifference.Word)?.heard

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

/** The user recited all passages once. */
data class RecitationRound(val recitedWords: Set<QuranWord>, val marks: List<WordMark>, val correctedMarks: List<WordMark>)

/** The user seems to have gone back, from [leftAt] to [start]. */
data class Repetition(val start: QuranWord, val leftAt: QuranWord, val wordCount: Int = 1)

/** The engine suddenly heard the user further on, at [start]. Before that, it had followed them from [firstWord] to [word]. */
data class Jump(
    val start: QuranWord,
    val firstWord: QuranWord,
    val word: QuranWord,
    val revealedWords: Set<QuranWord>,
    /** The ids of those from before. */
    val doubts: Set<String>
)

/** One or two words can be a wrong guess of the engine. */
private const val WORDS_TO_BE_SURE = 3

/** The engine can follow what comes next for up to this many words, after the user has gone somewhere else. */
private const val MAX_GUESSED_WORDS = 4

/** The engine has never heard more words than this, when it notices that the user has gone back. */
private const val MAX_FIRST_WORDS = 8

/** Going back this many ayahs or fewer is only a run-up. */
internal const val RUN_UP_AYAHS = 2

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
    /** Until something else is heard than what comes after it. */
    private val jump: Jump? = null,
    /** By the id of the doubt, because there can be more than one about the same word. */
    private val doubts: Map<String, WordMark> = emptyMap(),
    /** Recited again, or correct according to the user. */
    private val closedDoubts: Set<String> = emptySet(),
    private val corrections: List<WordMark> = emptyList(),
    /** The user said that they recited these correctly. */
    val acceptedMarks: List<WordMark> = emptyList(),
    val departures: List<Departure> = emptyList(),
    /** The user went back far, and is not yet where they were before. */
    val wentBack: Departure? = null,
    /** The first words of the ayahs that the user goes back to on purpose. */
    private val chosenStarts: Set<QuranWord> = emptySet(),
    /** Words of [revealedWords] that are tested once more, because the user went back on purpose. */
    private val hiddenAgain: Set<QuranWord> = emptySet(),
    /** The furthest place that the user has gone back from. */
    val leftAt: QuranWord? = null,
    /** Those before this one. */
    val rounds: List<RecitationRound> = emptyList()
) {
    /** In the order of the Quran. Several checks can have marked the same word. */
    val marks: List<WordMark> by lazy { sort(doubts.values) }

    /** What the user recited again by themselves, in the order of the Quran. */
    val correctedMarks: List<WordMark> by lazy {
        val markedWords = doubts.values.map { it.word }.toSet()
        sort(corrections.filterNot { it.word in markedWords })
    }

    /** In all rounds. */
    val recitedWordCount: Int get() = rounds.sumOf { it.recitedWords.size } + revealedWords.size

    fun isRevealed(word: QuranWord): Boolean = word in revealedWords && word !in hiddenAgain

    /** When the user goes back and then on again, what is in between is not left out. */
    fun isRecitedBefore(word: QuranWord): Boolean = leftAt != null && word <= leftAt && word !in hiddenAgain

    /** The engine starts again, and does not know what was recited before. */
    fun keepPlace(): RecitationProgress = copy(leftAt = listOfNotNull(leftAt, word).maxOrNull())

    /** One for each word and check. The one that says what was heard comes first, and one for more words before all. */
    private fun sort(marks: Collection<WordMark>): List<WordMark> {
        val (skips, others) = marks.partition { it.word != it.lastWord }
        return (skips + others.filterNot { mark -> skips.any { mark.word in it.openWords } }.sortedBy { it.sound == null })
            .distinctBy { it.word to it.check }
            .sortedBy { it.word }
    }

    /** In a [round], going back to its start is the next one. When [isClear], the words are certainly recited. */
    fun hear(
        event: EngineEvent.Heard,
        words: QuranPageWords,
        isClear: Boolean = false,
        round: ClosedRange<QuranWord>? = null
    ): RecitationProgress {
        if (jump != null && isJumpTakenBack(jump, event, words)) return undo(jump, words).hearAfterUndo(event, words, isClear, round)
        val here = withoutGuess()
            .copy(hasPlace = true, elsewhere = null, firstWord = event.firstWord, jump = findJump(event))
        val previous = word ?: return here.goOn(event.firstWord, event.word, words)
        val isSameRun = event.firstWord == firstWord
        val retried = retryWord?.takeIf { event.word in it..previous }
        return when {
            retried != null -> here.goOn(retried, event.word, words)
            event.word == previous -> here
            // Only a second guess of the engine. The user did not recite anything again.
            isSameRun && words.getNext(event.word) == previous -> here
            event.word < previous && isClear -> here.goBackSurely(event, isSameRun, words, round)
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

    private fun findJump(event: EngineEvent.Heard): Jump? = when {
        event.firstWord == firstWord -> jump
        word == null || firstWord == null || retryWord != null || repetition != null || event.firstWord <= word -> null
        else -> Jump(event.firstWord, firstWord, word, revealedWords, doubts.keys)
    }

    /**
     * The same words are often in several ayahs. When the user confuses two of them, the engine can hear them at the
     * wrong place for a moment, and then follow them again from where they really are.
     */
    private fun isJumpTakenBack(jump: Jump, event: EngineEvent.Heard, words: QuranPageWords): Boolean =
        word != null && event.firstWord == jump.firstWord && event.word < word &&
            words.getRange(jump.start, word).size <= MAX_GUESSED_WORDS

    /** What is before the wrong place was not skipped. */
    private fun undo(jump: Jump, words: QuranPageWords): RecitationProgress = copy(
        word = jump.word,
        firstWord = jump.firstWord,
        jump = null,
        revealedWords = revealedWords.filter { it < jump.start || it in jump.revealedWords }.toSet(),
        doubts = doubts.filter { (id, mark) ->
            id in jump.doubts || mark.kind != DoubtKind.SKIPPED || words.getNext(mark.lastWord) != jump.start
        }
    )

    /** What the engine did not say in the meantime was recited for the first time, so it corrects no marks. */
    private fun hearAfterUndo(
        event: EngineEvent.Heard,
        words: QuranPageWords,
        isClear: Boolean,
        round: ClosedRange<QuranWord>?
    ): RecitationProgress {
        val next = word?.let(words::getNext)
        if (next == null || event.word < next) return hear(event, words, isClear, round)
        return withoutGuess().copy(hasPlace = true, elsewhere = null).endWith(event.word, words.getRange(next, event.word))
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
            repetition = null,
            hiddenAgain = getStillHidden(first, last, words),
            wentBack = wentBack?.takeIf { isFarBack(last, it.from, words) }
        )

    private fun goBackSurely(
        event: EngineEvent.Heard,
        isSameRun: Boolean,
        words: QuranPageWords,
        round: ClosedRange<QuranWord>?
    ): RecitationProgress {
        val previous = word ?: event.word
        val start = findStart(event, isSameRun, words)
        // The app itself has sent them back.
        if (retryWord != null) return keepPlace().goOn(start, event.word, words)
        if (round != null && isRoundStart(start, previous, round)) {
            return startRound().copy(hasPlace = true, firstWord = event.firstWord).goOn(start, event.word, words)
        }
        val back = keepPlace().goOn(start, event.word, words)
        val startOfAyah = start.copy(number = 1)
        return when {
            startOfAyah in chosenStarts && !previous.isInSameAyahAs(start) -> back.copy(wentBack = null).hideAgain(words)
            wentBack != null && wentBack.to <= startOfAyah -> back
            wentBack == null && (!isFarBack(start, previous, words) || isBackAtSkip(start, words)) -> back
            else -> {
                val departure = Departure(from = wentBack?.from ?: previous.copy(number = 1), to = startOfAyah)
                back.copy(wentBack = departure, departures = departures.filterNot { it == wentBack } + departure)
            }
        }
    }

    private fun findStart(event: EngineEvent.Heard, isSameRun: Boolean, words: QuranPageWords): QuranWord {
        // Then the engine only says where the user is by now.
        if (isSameRun) {
            return generateSequence(event.word, words::getPrevious).take(WORDS_TO_BE_SURE).last()
                .coerceAtLeast(event.firstWord)
        }
        // It can count the last word of the ayah before to it, when that sounds alike.
        return words.getNext(event.firstWord)
            ?.takeIf { event.firstWord.number > 1 && it.number == 1 && it <= event.word } ?: event.firstWord
    }

    /** A user who is still in the first ayah only recites a part of it again. */
    private fun isRoundStart(start: QuranWord, previous: QuranWord, round: ClosedRange<QuranWord>): Boolean = when {
        !start.isInSameAyahAs(round.start) -> false
        !previous.isInSameAyahAs(round.start) -> true
        else -> previous == round.endInclusive && start.number <= WORDS_TO_BE_SURE
    }

    /** The user recites what they were told that they have skipped, perhaps with a run-up. */
    private fun isBackAtSkip(start: QuranWord, words: QuranPageWords): Boolean = marks.any {
        it.kind.isMissing && start <= it.openWords.endInclusive && !isFarBack(start, it.openWords.start, words)
    }

    private fun isFarBack(word: QuranWord, leftAt: QuranWord, words: QuranPageWords): Boolean =
        words.getRange(word, leftAt).distinctBy { it.copy(number = 1) }.size > RUN_UP_AYAHS + 1

    /** What comes next is hidden, until the place that the user has gone back from. */
    private fun hideAgain(words: QuranPageWords): RecitationProgress {
        val next = word?.let(words::getNext) ?: return this
        return copy(hiddenAgain = hiddenAgain + words.getRange(next, leftAt ?: return this))
    }

    /** When the user is again in the last ayah that is hidden, they do not recite those before it anymore. */
    private fun getStillHidden(first: QuranWord, last: QuranWord, words: QuranPageWords): Set<QuranWord> {
        val lastHidden = hiddenAgain.maxOrNull() ?: return emptySet()
        val isThere = last >= lastHidden.copy(number = 1)
        return if (isThere) hiddenAgain.filter { it > last }.toSet() else hiddenAgain - words.getRange(first, last).toSet()
    }

    /** The user went back on purpose, and can do that again without being told. */
    fun acceptGoingBack(words: QuranPageWords): RecitationProgress {
        val departure = wentBack ?: return this
        return copy(
            wentBack = null,
            departures = departures.filterNot { it == departure },
            chosenStarts = chosenStarts + departure.to
        ).hideAgain(words)
    }

    /** All words are hidden again, without marks. */
    fun startRound(): RecitationProgress = RecitationProgress(
        departures = departures,
        chosenStarts = chosenStarts,
        acceptedMarks = acceptedMarks,
        // The engine can still say something about them.
        closedDoubts = closedDoubts + doubts.keys,
        rounds = rounds + toRound()
    )

    fun toRound() = RecitationRound(revealedWords, marks, correctedMarks)

    /** Goes on until [word]. The [recitedWords] can already have marks, which stay. */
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
        doubts = if (word == null) emptyMap() else doubts.filterValues { it.lastWord <= word && !isOnlyGuessed(it.lastWord) }
    )

    /** For its first words, the engine takes the next ayah for granted when the user goes somewhere else. */
    private fun isOnlyGuessed(word: QuranWord): Boolean =
        this.word != null && this.word.number <= MAX_GUESSED_WORDS && word.isInSameAyahAs(this.word)

    fun doubt(event: EngineEvent.Doubt): RecitationProgress {
        val mark = doubts[event.id]
        return when {
            event.id in closedDoubts -> this
            event.status == DoubtStatus.OPEN -> show(event)
            mark == null -> this
            // It is not taken back: the engine now knows that even more was left out.
            event.status == DoubtStatus.WITHDRAWN && mark.lastWord < event.lastWord ->
                copy(doubts = doubts + (event.id to mark.copy(lastWord = event.lastWord)))
            else -> copy(
                doubts = doubts - event.id,
                corrections = if (event.status == DoubtStatus.CORRECTED) corrections + mark else corrections
            )
        }
    }

    private fun show(event: EngineEvent.Doubt): RecitationProgress {
        // The user may have recited a part of it in the meantime.
        if (doubts[event.id]?.kind == DoubtKind.SKIPPED) return this
        val mark = WordMark(event.word, event.kind, event.sound, event.lastWord, check = event.check)
        return copy(
            doubts = doubts + (event.id to mark),
            // It was not heard after all.
            revealedWords =
                if (mark.kind.isMissing) revealedWords.filterNot { it in mark.openWords }.toSet() else revealedWords
        )
    }

    /** The user knows better. */
    fun accept(mark: WordMark, words: QuranPageWords): RecitationProgress =
        closeDoubts(doubts.filterValues { it.word == mark.word })
            .copy(acceptedMarks = acceptedMarks + marks.filter { it.word == mark.word })
            .reveal(words.getRange(mark.word, mark.lastWord))

    fun retry(word: QuranWord): RecitationProgress = withoutGuess().copy(retryWord = word)

    fun reveal(words: List<QuranWord>): RecitationProgress =
        copy(revealedWords = revealedWords + words, hiddenAgain = hiddenAgain - words.toSet())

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

/** Those that the user wants to see, and only the first one about each word. */
fun List<WordMark>.getShown(checks: RecitationChecks): List<WordMark> =
    filter { checks.isOn(it.check) }.distinctBy { it.word }

val DoubtKind.isMissing: Boolean get() = this == DoubtKind.MISSED || this == DoubtKind.SKIPPED
