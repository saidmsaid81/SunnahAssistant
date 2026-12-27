package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.adhkaar

private val englishNumbers = mapOf(
    "once" to 1, "one" to 1,
    "twice" to 2, "two" to 2,
    "thrice" to 3, "three" to 3,
    "four" to 4,
    "five" to 5,
    "six" to 6,
    "seven" to 7,
    "eight" to 8,
    "nine" to 9,
    "ten" to 10,
    "eleven" to 11,
    "twelve" to 12,
    "thirteen" to 13,
    "fourteen" to 14,
    "fifteen" to 15,
    "sixteen" to 16,
    "seventeen" to 17,
    "eighteen" to 18,
    "nineteen" to 19,
    "twenty" to 20,
    "twenty-one" to 21,
    "twenty-two" to 22,
    "twenty-three" to 23,
    "twenty-four" to 24,
    "twenty-five" to 25,
    "twenty-six" to 26,
    "twenty-seven" to 27,
    "twenty-eight" to 28,
    "twenty-nine" to 29,
    "thirty" to 30,
    "thirty-one" to 31,
    "thirty-two" to 32,
    "thirty-three" to 33,
    "thirty-four" to 34,
    "thirty-five" to 35,
    "forty" to 40,
    "fifty" to 50,
    "sixty" to 60,
    "seventy" to 70,
    "eighty" to 80,
    "ninety" to 90,
    "hundred" to 100
)

private val arabicNumbers = mapOf(
    "واحدة" to 1, "واحد" to 1,
    "اثنان" to 2, "اثنتان" to 2,
    "ثلاث" to 3, "ثلاثة" to 3,
    "أربع" to 4, "أربعة" to 4,
    "خمس" to 5, "خمسة" to 5,
    "ست" to 6, "ستة" to 6,
    "سبع" to 7, "سبعة" to 7,
    "ثمان" to 8, "ثمانية" to 8,
    "تسع" to 9, "تسعة" to 9,
    "عشر" to 10, "عشرة" to 10
)

private val englishPatterns = listOf(
    Regex("\\b(\\d+) times?\\b", RegexOption.IGNORE_CASE),
    Regex(
        "\\b(thirty-five|thirty-four|thirty-three|thirty-two|thirty-one|twenty-nine|twenty-eight|twenty-seven|twenty-six|twenty-five|twenty-four|twenty-three|twenty-two|twenty-one) times?\\b",
        RegexOption.IGNORE_CASE
    ),
    Regex("\\b(once|one time?)s?\\b", RegexOption.IGNORE_CASE),
    Regex("\\b(twice|two times?)\\b", RegexOption.IGNORE_CASE),
    Regex("\\b(thrice|three times?)\\b", RegexOption.IGNORE_CASE),
    Regex(
        "\\b(eleven|twelve|thirteen|fourteen|fifteen|sixteen|seventeen|eighteen|nineteen|twenty|thirty|forty|fifty|sixty|seventy|eighty|ninety|hundred) times?\\b",
        RegexOption.IGNORE_CASE
    ),
    Regex("\\b(one|two|three|four|five|six|seven|eight|nine|ten) times?\\b", RegexOption.IGNORE_CASE)
)

private val arabicPatterns = listOf(
    Regex("مرة\\s*(واحدة)?|مرة"),
    Regex("مرتان|مرتين"),
    Regex("(\\d+)\\s*مرات?"),
    Regex("(أربع|خمس|ست|سبع|ثمان|تسع|عشر|ثلاث)\\s*مرات?")
)

private val timesSuffix = Regex(" times?")
private val digits = Regex("\\d+")
private val arabicNumberWord = Regex("(أربع|خمس|ست|سبع|ثمان|تسع|عشر)")

/** How often a dhikr is said according to its own [text], such as "3 Times". */
internal fun extractTimesFromText(text: String?): String {
    val number = text?.let { findEnglishFrequency(it) ?: findArabicFrequency(it) } ?: 1
    return if (number == 1) "1 Time" else "$number Times"
}

private fun findEnglishFrequency(text: String): Int? {
    val match = englishPatterns.firstNotNullOfOrNull { it.find(text) } ?: return null
    val number = match.groupValues[1].lowercase().replace(timesSuffix, "").trim()
    return number.toIntOrNull() ?: englishNumbers[number] ?: 1
}

private fun findArabicFrequency(text: String): Int? {
    val match = arabicPatterns.firstNotNullOfOrNull { it.find(text) }?.value ?: return null
    return when {
        "مرتان" in match || "مرتين" in match -> 2
        "مرة" in match -> 1
        "ثلاث" in match -> 3
        else -> digits.find(match)?.value?.toIntOrNull()
            ?: arabicNumberWord.find(match)?.value?.let(arabicNumbers::get)
            ?: 1
    }
}
