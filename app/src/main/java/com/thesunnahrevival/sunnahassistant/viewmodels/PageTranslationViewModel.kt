package com.thesunnahrevival.sunnahassistant.viewmodels

import com.thesunnahrevival.sunnahassistant.data.repositories.QuranTranslationRepository
import kotlinx.coroutines.CoroutineDispatcher

class PageTranslationViewModel(
    quranTranslationRepository: QuranTranslationRepository,
    ioDispatcher: CoroutineDispatcher
) : AyahTranslationViewModel(quranTranslationRepository, ioDispatcher) {

    suspend fun getFullAyahDetailsByPageNumber(pageNumber: Int) =
        quranTranslationRepository.getFullAyahDetailsByPageNumber(pageNumber)
}
