package com.thesunnahrevival.sunnahassistant.recitation

/** What is to check at the end. The user can recite those ayahs again, which gives a new one. */
data class RecitationResult(
    val marks: List<WordMark>,
    /** What the user recited again. */
    val correctedMarks: List<WordMark>,
    val departures: List<Departure>,
    /** Empty when everything was recited once. */
    val rounds: List<RecitationRound> = emptyList()
) {
    /** The user went back on purpose. */
    fun accept(departure: Departure): RecitationResult = copy(departures = departures - departure)

    /** Whether [mark] was there, for each round in which the user came that far. */
    fun getRounds(mark: WordMark): List<Boolean> = rounds.mapNotNull { round ->
        val isMarked = round.marks.any { mark.word in it.word..it.lastWord }
        if (isMarked || mark.word in round.recitedWords) isMarked else null
    }

    /** The user knows better. */
    fun accept(mark: WordMark): RecitationResult = copy(marks = marks - mark)

    /** The ayahs of [marks] were recited again. What was not reached stays as it was. */
    fun repeat(progress: RecitationProgress): RecitationResult {
        // The user can have gone back at the end.
        val lastWord = progress.keepPlace().leftAt ?: return this
        val (repeated, left) = marks.partition { it.lastWord <= lastWord && it.lastWord in progress.revealedWords }
        return createResult(
            marks = progress.marks + left,
            correctedMarks = correctedMarks + repeated + progress.correctedMarks,
            departures = departures + progress.departures,
            rounds = if (rounds.isEmpty()) emptyList() else rounds + progress.toRound()
        )
    }
}

fun RecitationProgress.toResult(): RecitationResult {
    if (rounds.isEmpty()) return createResult(marks, correctedMarks, departures, rounds)
    // The next round may not have started yet.
    val allRounds = if (word == null) rounds else rounds + toRound()
    return createResult(
        marks = allRounds.reversed().flatMap { it.marks },
        correctedMarks = allRounds.flatMap { it.correctedMarks },
        departures = departures,
        rounds = allRounds
    )
}

/** With each word once. The first mark about it is kept, and one that is still open comes before a corrected one. */
private fun createResult(
    marks: List<WordMark>,
    correctedMarks: List<WordMark>,
    departures: List<Departure>,
    rounds: List<RecitationRound>
): RecitationResult {
    val openMarks = marks.distinctBy { it.word }.sortedBy { it.word }
    return RecitationResult(
        marks = openMarks,
        correctedMarks = correctedMarks
            .filterNot { corrected -> openMarks.any { it.word in corrected.word..corrected.lastWord } }
            .distinctBy { it.word }
            .sortedBy { it.word },
        departures = departures.distinct(),
        rounds = rounds
    )
}

/** The ayahs before those that were skipped, unless there is something to check in them too. */
fun getLeadIns(marks: List<WordMark>, words: QuranPageWords): List<RecitationPassage> = marks
    .filter { it.isWholeAyahs(words) && it.word.ayahNumber > 1 }
    .map { it.word.copy(ayahNumber = it.word.ayahNumber - 1) }
    .filterNot { start -> marks.any { it.word.isInSameAyahAs(start) || it.lastWord.isInSameAyahAs(start) } }
    .map { RecitationPassage(it.surahId, it.ayahNumber..it.ayahNumber) }

/** The ayahs of [marks]. Before an ayah that was skipped comes another one, to practise how they follow each other. */
fun getPassagesToRepeat(marks: List<WordMark>, words: QuranPageWords): List<RecitationPassage> {
    val passages = mutableListOf<RecitationPassage>()
    marks.sortedBy { it.word }.forEach { mark ->
        val firstAyah = mark.word.ayahNumber - if (mark.isWholeAyahs(words) && mark.word.ayahNumber > 1) 1 else 0
        val lastAyah = mark.lastWord.ayahNumber
        val last = passages.lastOrNull()
        if (last != null && last.surahId == mark.word.surahId && firstAyah <= last.ayahs.last + 1) {
            passages[passages.lastIndex] = last.copy(ayahs = last.ayahs.first..maxOf(last.ayahs.last, lastAyah))
        } else {
            passages += RecitationPassage(mark.word.surahId, firstAyah..lastAyah)
        }
    }
    return passages
}
