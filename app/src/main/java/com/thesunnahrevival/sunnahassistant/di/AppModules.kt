package com.thesunnahrevival.sunnahassistant.di

import android.content.Context
import com.thesunnahrevival.sunnahassistant.data.repositories.AdhkaarChapterRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.AdhkaarItemRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.BookmarksRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.DailyHadithRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.SurahRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.ToDoNudgeRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.TrainingInfoRepository
import com.thesunnahrevival.sunnahassistant.utilities.AdhkaarLanguageProvider
import com.thesunnahrevival.sunnahassistant.utilities.getLocale
import com.thesunnahrevival.sunnahassistant.viewmodels.AdhkaarBookmarksViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.AdhkaarChapterListViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.BookmarksViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.DailyHadithViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.ResourcesViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.SurahListViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.TodayViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

fun appModules(applicationContext: Context) =
    listOf(dataModule(applicationContext), viewModelModule)

/**
 * Receivers, workers and widgets call `getInstance` themselves, so Koin must hand out those same
 * instances. Do not add the database or its DAOs here: restoring a backup closes the database, and
 * a DAO kept by Koin would still belong to the closed one.
 */
private fun dataModule(applicationContext: Context) = module {
    single<CoroutineDispatcher> { Dispatchers.IO }
    single { AdhkaarLanguageProvider { applicationContext.getLocale().language } }

    single { AdhkaarChapterRepository.getInstance(applicationContext) }
    single { AdhkaarItemRepository.getInstance(applicationContext) }
    single { BookmarksRepository.getInstance(applicationContext) }
    single { DailyHadithRepository.getInstance(applicationContext) }
    single { ResourcesRepository.getInstance(applicationContext) }
    single { SurahRepository.getInstance(applicationContext) }
    single { ToDoNudgeRepository.getInstance(applicationContext) }
    single { TrainingInfoRepository.getInstance(applicationContext) }
}

/** Factories, because the screen's `ViewModelStore` keeps the ViewModel, not Koin. See [injectedViewModel]. */
private val viewModelModule = module {
    factoryOf(::AdhkaarBookmarksViewModel)
    factoryOf(::AdhkaarChapterListViewModel)
    factoryOf(::BookmarksViewModel)
    factoryOf(::DailyHadithViewModel)
    factoryOf(::ResourcesViewModel)
    factoryOf(::SurahListViewModel)
    factoryOf(::TodayViewModel)
}
