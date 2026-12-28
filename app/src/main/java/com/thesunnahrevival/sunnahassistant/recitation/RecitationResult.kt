package com.thesunnahrevival.sunnahassistant.recitation

/** What is to check at the end. The user can recite those ayahs again, which gives a new one. */
data class RecitationResult(
    val marks: List<WordMark>,
    /** What the user recited again. */
    val correctedMarks: List<WordMark>,
    val departures: List<Departure>
) {
    constructor(progress: RecitationProgress) : this(progress.marks, progress.correctedMarks, progress.departures)

    /** The user knows better. */
    fun accept(mark: WordMark): RecitationResult = copy(marks = marks - mark)

    /** The ayahs of [marks] were recited again. What was not reached stays as it was. */
    fun repeat(progress: RecitationProgress): RecitationResult {
        val lastWord = progress.word
        val (repeated, left) = marks.partition { mark ->
            lastWord != null && mark.lastWord <= lastWord && mark.lastWord in progress.revealedWords
        }
        val newMarks = (progress.marks + left).distinctBy { it.word }.sortedBy { it.word }
        return RecitationResult(
            marks = newMarks,
            correctedMarks = (correctedMarks + repeated + progress.correctedMarks)
                .filterNot { corrected -> newMarks.any { it.word in corrected.word..corrected.lastWord } }
                .distinctBy { it.word }
                .sortedBy { it.word },
            departures = departures + progress.departures
        )
    }
}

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
