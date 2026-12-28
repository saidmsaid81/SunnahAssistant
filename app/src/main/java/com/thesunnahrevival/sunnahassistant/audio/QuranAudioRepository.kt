package com.thesunnahrevival.sunnahassistant.audio

interface QuranAudioRepository {

    /** Waits until the surahs are in the database, which takes a moment after the app is installed. */
    suspend fun getIndex(): QuranIndex

    /** Null while the pages are not in the database. */
    suspend fun getPlan(selection: ListeningSelection): ListeningPlan?

    /** The first ayah that is on [page], or null while the page is not in the database. */
    suspend fun getFirstAyahId(page: Int): Int?

    suspend fun getPage(ayahId: Int): Int?
}
