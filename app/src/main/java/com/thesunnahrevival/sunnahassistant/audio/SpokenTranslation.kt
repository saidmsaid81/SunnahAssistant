package com.thesunnahrevival.sunnahassistant.audio

/**
 * The meaning of each ayah, read aloud. All come from QuranEnc.com, which asks for the [title] and the
 * version to be shown. The [folder] is also the key of the translation there.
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
    PORTUGUESE(103, "portuguese_nasr", "Português", "Portuguese Translation - Helmi Nasr", "1.4.1"),
    DUTCH(104, "dutch_center", "Nederlands", "Dutch Translation - Rowwad Translation Center", "2.0.10"),
    SOMALI(105, "somali_yacob", "Soomaali", "Somali Translation - Abdullah Hasan Yaqoub", "1.0.28"),
    TAGALOG(106, "tagalog_rwwad", "Filipino", "Filipino Translation (Tagalog) - Rowwad Translation Center", "1.1.4"),
    VIETNAMESE(107, "vietnamese_rwwad", "Tiếng Việt", "Vietnamese Translation - Rowwad Translation Center", "1.0.10"),
    AZERBAIJANI(108, "azeri_musayev", "Azərbaycanca", "Azerbaijani Translation - Ali Khan Musayev", "1.0.4"),
    PERSIAN(109, "persian_ih", "فارسی", "Persian Translation - Rowwad Translation Center", "1.1.3"),
    CHINESE(110, "chinese_suliman", "中文", "Chinese Translation - Muhammad Suleiman", "1.0.8"),
    ASSAMESE(111, "assamese_rafeeq", "অসমীয়া", "Assamese Translation - Rafiqul Islam Habibur-Rahman", "1.0.5"),
    SINHALESE(112, "sinhalese_mahir", "සිංහල", "Sinhalese Translation - Rowwad Translation Center", "1.0.6"),
    TAMIL(113, "tamil_omar_brief", "தமிழ்", "Tamil Translation - Omar Sharif - Abridged Version", "1.0.2");

    override val hasBasmalah get() = false

    val credit: String get() = "$title, v$version"

    val link: String get() = "https://quranenc.com/en/browse/$folder"

    override fun getUrl(surahId: Int, ayahNumber: Int): String =
        "https://d.quranenc.com/data/audio/$folder/${getAyahFileName(surahId, ayahNumber)}"

    companion object {
        fun ofCode(code: Int?): SpokenTranslation? = entries.find { it.code == code }
    }
}
