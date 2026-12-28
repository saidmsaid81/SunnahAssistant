package com.thesunnahrevival.sunnahassistant.audio

/**
 * The meaning of each ayah, read aloud. All come from QuranEnc.com, which asks for the [title] and the
 * version to be shown. The [folder] is also the key of the translation there. Only the languages that the
 * translations of the Quran in the app have too.
 */
enum class SpokenTranslation(
    override val code: Int,
    override val folder: String,
    /** In the language itself, so that everyone finds their own. */
    val languageName: String,
    private val title: String,
    private val version: String
) : AudioSource {
    ENGLISH(101, "english_rwwad", "English", "English Translation - Rowwad Translation Center", "1.0.22"),
    FRENCH(102, "french_rashid", "Français", "French Translation - Rachid Maach", "1.0.6"),
    SOMALI(105, "somali_yacob", "Soomaali", "Somali Translation - Abdullah Hasan Yaqoub", "1.0.28"),
    TAMIL(113, "tamil_omar_brief", "தமிழ்", "Tamil Translation - Omar Sharif - Abridged Version", "1.0.2");

    override val hasBasmalah get() = false

    val credit: String get() = "$title, v$version"

    override val provider get() = AudioProvider.QURANENC

    override val link: String get() = "https://quranenc.com/en/browse/$folder"

    override fun getUrl(surahId: Int, ayahNumber: Int): String =
        "https://d.quranenc.com/data/audio/$folder/${getAyahFileName(surahId, ayahNumber)}"

    companion object {
        fun ofCode(code: Int?): SpokenTranslation? = entries.find { it.code == code }
    }
}
