package com.thesunnahrevival.sunnahassistant.recitation

/** A part of the page image, in its pixels. */
data class WordArea(val x: Int, val y: Int, val width: Int, val height: Int) {

    val right: Int get() = x + width

    val bottom: Int get() = y + height
}

/** Where a word is on its page. The [areas] together cover its letters, but not those of its neighbours. */
data class PageWord(val word: QuranWord, val baseline: Int, val areas: List<WordArea>) {

    val left: Int get() = areas.minOf { it.x }

    val right: Int get() = areas.maxOf { it.right }

    val top: Int get() = areas.minOf { it.y }

    val bottom: Int get() = areas.maxOf { it.bottom }
}

/**
 * Where all the words of the Quran are, for one set of page images. [data] is made together with the
 * images: the offset of each page, and for each page its words with their areas. All numbers are
 * little endian.
 */
class QuranPageWords(private val data: ByteArray) {

    /** The last word of each page. */
    private val lastWords = IntArray(PAGE_COUNT)
    private val wordCounts = HashMap<Int, Int>()

    init {
        for (page in 1..PAGE_COUNT) {
            readPage(page) { word, _, _ ->
                lastWords[page - 1] = word.toKey()
                wordCounts[word.copy(number = 0).toKey()] = word.number
            }
        }
    }

    fun getWords(page: Int): List<PageWord> {
        val words = mutableListOf<PageWord>()
        readPage(page) { word, baseline, areasOffset ->
            words += PageWord(word, baseline, readAreas(areasOffset))
        }
        return words
    }

    fun getPage(word: QuranWord): Int {
        val index = lastWords.binarySearch(word.toKey())
        return (if (index >= 0) index else -index - 1).coerceAtMost(PAGE_COUNT - 1) + 1
    }

    fun getWordCount(surahId: Int, ayahNumber: Int): Int =
        wordCounts[QuranWord(surahId, ayahNumber, 0).toKey()] ?: 0

    /** Until the end of the surah. */
    fun getRestOfSurah(surahId: Int, firstAyah: Int): RecitationPassage {
        val lastAyah = generateSequence(firstAyah) { it + 1 }.takeWhile { getWordCount(surahId, it) > 0 }.last()
        return RecitationPassage(surahId, firstAyah..lastAyah)
    }

    fun getAyahWords(surahId: Int, ayahNumber: Int): List<QuranWord> =
        (1..getWordCount(surahId, ayahNumber)).map { QuranWord(surahId, ayahNumber, it) }

    /** Null after the last word of the Quran. */
    fun getNext(word: QuranWord): QuranWord? = listOf(
        word.copy(number = word.number + 1),
        QuranWord(word.surahId, word.ayahNumber + 1, 1),
        QuranWord(word.surahId + 1, 1, 1)
    ).find { it.number <= getWordCount(it.surahId, it.ayahNumber) }

    /** Null before the first word of the surah. */
    fun getPrevious(word: QuranWord): QuranWord? = when {
        word.number > 1 -> word.copy(number = word.number - 1)
        word.ayahNumber > 1 ->
            QuranWord(word.surahId, word.ayahNumber - 1, getWordCount(word.surahId, word.ayahNumber - 1))
        else -> null
    }

    /** Both [first] and [last] are part of it. */
    fun getRange(first: QuranWord, last: QuranWord): List<QuranWord> =
        generateSequence(first, ::getNext).takeWhile { it <= last }.toList()

    private inline fun readPage(page: Int, onWord: (word: QuranWord, baseline: Int, areasOffset: Int) -> Unit) {
        val pageOffset = readShort((page - 1) * 4) or (readShort((page - 1) * 4 + 2) shl 16)
        var offset = pageOffset + 2
        repeat(readShort(pageOffset)) {
            val word = QuranWord(readByte(offset), readShort(offset + 1), readByte(offset + 3))
            onWord(word, readShort(offset + 4), offset + 6)
            offset += 7 + readByte(offset + 6) * AREA_BYTES
        }
    }

    private fun readAreas(offset: Int): List<WordArea> = List(readByte(offset)) { index ->
        val start = offset + 1 + index * AREA_BYTES
        WordArea(readShort(start), readShort(start + 2), readShort(start + 4), readShort(start + 6))
    }

    private fun readByte(offset: Int): Int = data[offset].toInt() and 0xFF

    private fun readShort(offset: Int): Int = readByte(offset) or (readByte(offset + 1) shl 8)

    /** Keeps the order of the words. */
    private fun QuranWord.toKey(): Int = (surahId * 1000 + ayahNumber) * 1000 + number

    private companion object {
        const val PAGE_COUNT = 604
        const val AREA_BYTES = 8
    }
}

/** The word at this place of the image, or the closest one that a finger may have meant. */
fun List<PageWord>.findWordAt(x: Float, y: Float): PageWord? = this
    .associateWith { word ->
        val distanceX = maxOf(word.left - x, x - word.right, 0f)
        val distanceY = maxOf(word.top - y, y - word.bottom, 0f)
        maxOf(distanceX, distanceY)
    }
    .filterValues { it <= TAP_TOLERANCE }
    .minByOrNull { it.value }?.key

/** In pixels of the page image, which is about 1300 wide. */
private const val TAP_TOLERANCE = 25f
