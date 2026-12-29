package com.thesunnahrevival.sunnahassistant.viewmodels

import com.thesunnahrevival.sunnahassistant.analytics.UsageAnalytics
import com.thesunnahrevival.sunnahassistant.data.repositories.QuranTranslationRepository
import kotlinx.coroutines.CoroutineDispatcher

class PageTranslationViewModel(
    quranTranslationRepository: QuranTranslationRepository,
    usageAnalytics: UsageAnalytics,
    ioDispatcher: CoroutineDispatcher
) : AyahTranslationViewModel(quranTranslationRepository, usageAnalytics, ioDispatcher) {

    suspend fun getFullAyahDetailsByPageNumber(pageNumber: Int) =
        quranTranslationRepository.getFullAyahDetailsByPageNumber(pageNumber)
}
