package com.thesunnahrevival.sunnahassistant.audio

/**
 * The [code] and the [folder] are saved on the phone, so do not change them. All recordings are in
 * the Murattal style and come from Quran Foundation, one file for each ayah.
 */
enum class Reciter(
    val code: Int,
    val folder: String,
    private val baseUrl: String,
    private val englishName: String,
    private val arabicName: String,
    private val shortEnglishName: String,
    private val shortArabicName: String
) {
    AYYOUB(
        1, "ayyoub", "$MIRROR/Muhammad_Ayyoub_128kbps",
        "Muhammad Ayyoub", "محمد أيوب", "Ayyoub", "أيوب"
    ),
    HUDHAIFY(
        2, "hudhaify", "$MIRROR/Hudhaify_128kbps",
        "Ali Al-Hudhaify", "علي الحذيفي", "Al-Hudhaify", "الحذيفي"
    ),
    HUSARY(
        3, "husary", "$MIRROR/Husary_128kbps",
        "Mahmoud Khalil Al-Husary", "محمود خليل الحصري", "Al-Husary", "الحصري"
    ),
    MINSHAWI(
        4, "minshawi", "$VERSES/Minshawi/Murattal/mp3",
        "Mohamed Siddiq Al-Minshawi", "محمد صديق المنشاوي", "Al-Minshawi", "المنشاوي"
    ),
    ABDUL_BASIT(
        5, "basit", "$VERSES/AbdulBaset/Murattal/mp3",
        "Abdul Basit Abdul Samad", "عبد الباسط عبد الصمد", "Abdul Basit", "عبد الباسط"
    ),
    ALAFASY(
        6, "alafasy", "$VERSES/Alafasy/mp3",
        "Mishary Rashid Alafasy", "مشاري راشد العفاسي", "Alafasy", "العفاسي"
    ),
    SUDAIS(
        7, "sudais", "$VERSES/Sudais/mp3",
        "Abdur-Rahman As-Sudais", "عبد الرحمن السديس", "As-Sudais", "السديس"
    ),
    SHURAYM(
        8, "shuraym", "$VERSES/Shuraym/mp3",
        "Saud Ash-Shuraym", "سعود الشريم", "Ash-Shuraym", "الشريم"
    ),
    MUAIQLY(
        9, "muaiqly", "$MIRROR/Maher_AlMuaiqly_64kbps",
        "Maher Al-Muaiqly", "ماهر المعيقلي", "Al-Muaiqly", "المعيقلي"
    );

    fun getName(isArabic: Boolean) = if (isArabic) arabicName else englishName

    fun getShortName(isArabic: Boolean) = if (isArabic) shortArabicName else shortEnglishName

    fun getUrl(surahId: Int, ayahNumber: Int): String =
        "$baseUrl/${surahId.toString().padStart(3, '0')}${ayahNumber.toString().padStart(3, '0')}.mp3"

    companion object {
        val DEFAULT = AYYOUB

        fun ofCode(code: Int?): Reciter = entries.find { it.code == code } ?: DEFAULT
    }
}

private const val MIRROR = "https://mirrors.quranicaudio.com/everyayah"
private const val VERSES = "https://verses.quran.com"
