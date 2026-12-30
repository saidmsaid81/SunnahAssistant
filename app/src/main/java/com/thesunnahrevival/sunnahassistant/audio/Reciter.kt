package com.thesunnahrevival.sunnahassistant.audio

/** All recordings are in the Murattal style. */
enum class Reciter(
    override val code: Int,
    override val folder: String,
    private val baseUrl: String,
    private val englishName: String,
    private val arabicName: String,
    override val provider: AudioProvider = AudioProvider.QURAN_FOUNDATION
) : AudioSource {
    AYYOUB(
        1, "ayyoub", "$MIRROR/Muhammad_Ayyoub_128kbps",
        "Muhammad Ayyoub", "محمد أيوب"
    ),
    HUDHAIFY(
        2, "hudhaify", "$MIRROR/Hudhaify_128kbps",
        "Ali Al-Hudhaify", "علي الحذيفي"
    ),
    HUSARY(
        3, "husary", "$MIRROR/Husary_128kbps",
        "Mahmoud Khalil Al-Husary", "محمود خليل الحصري"
    ),
    MINSHAWI(
        4, "minshawi", "$VERSES/Minshawi/Murattal/mp3",
        "Mohamed Siddiq Al-Minshawi", "محمد صديق المنشاوي"
    ),
    ABDUL_BASIT(
        5, "basit", "$VERSES/AbdulBaset/Murattal/mp3",
        "Abdul Basit Abdul Samad", "عبد الباسط عبد الصمد"
    ),
    ALAFASY(
        6, "alafasy", "$VERSES/Alafasy/mp3",
        "Mishary Rashid Alafasy", "مشاري راشد العفاسي"
    ),
    SUDAIS(
        7, "sudais", "$VERSES/Sudais/mp3",
        "Abdur-Rahman As-Sudais", "عبد الرحمن السديس"
    ),
    SHURAYM(
        8, "shuraym", "$VERSES/Shuraym/mp3",
        "Saud Ash-Shuraym", "سعود الشريم"
    ),
    MUAIQLY(
        9, "muaiqly", "$MIRROR/Maher_AlMuaiqly_64kbps",
        "Maher Al-Muaiqly", "ماهر المعيقلي"
    ),
    DOSRY(
        10, "dosry", "$MIRROR/Yasser_Ad-Dussary_128kbps",
        "Yassir Al-Dosry", "ياسر الدوسري"
    ),
    GHAMIDI(
        11, "ghamidi", "$MIRROR/Ghamadi_40kbps",
        "Saad Al-Ghamidi", "سعد الغامدي"
    ),
    AJMY(
        12, "ajmy", "https://everyayah.com/data/ahmed_ibn_ali_al_ajamy_128kbps",
        "Ahmad Al-Ajmy", "أحمد العجمي", AudioProvider.EVERY_AYAH
    );

    fun getName(isArabic: Boolean) = if (isArabic) arabicName else englishName

    override val hasBasmalah get() = true

    override fun getUrl(surahId: Int, ayahNumber: Int): String =
        "$baseUrl/${getAyahFileName(surahId, ayahNumber)}"

    companion object {
        /** Where the choice of the user is saved. */
        const val FLAG = "quran_audio_reciter"

        val DEFAULT = AYYOUB

        fun ofCode(code: Int?): Reciter = entries.find { it.code == code } ?: DEFAULT
    }
}

private const val MIRROR = "https://mirrors.quranicaudio.com/everyayah"
private const val VERSES = "https://verses.quran.com"
