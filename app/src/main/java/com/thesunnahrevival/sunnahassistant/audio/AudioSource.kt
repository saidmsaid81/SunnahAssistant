package com.thesunnahrevival.sunnahassistant.audio

/** Who offers the recordings, to credit them. */
enum class AudioProvider(val title: String, val link: String) {
    QURAN_FOUNDATION("Quran Foundation", "https://quran.foundation"),
    EVERY_AYAH("EveryAyah.com", "https://everyayah.com"),
    QURANENC("QuranEnc.com", "https://quranenc.com")
}

/** Where recordings come from, with one file for each ayah. */
sealed interface AudioSource {

    /** Saved on the phone, like [folder], so neither may change. Different for every source. */
    val code: Int

    val folder: String

    val provider: AudioProvider

    /** The page to credit. */
    val link: String get() = provider.link

    /** Whether the basmalah is played before a surah. */
    val hasBasmalah: Boolean

    fun getUrl(surahId: Int, ayahNumber: Int): String

    companion object {
        val entries: List<AudioSource> get() = Reciter.entries + SpokenTranslation.entries
    }
}

/** Like 002255.mp3. */
internal fun getAyahFileName(surahId: Int, ayahNumber: Int): String =
    "${surahId.toString().padStart(3, '0')}${ayahNumber.toString().padStart(3, '0')}.mp3"
