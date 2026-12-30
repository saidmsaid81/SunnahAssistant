package com.thesunnahrevival.sunnahassistant.di

import android.content.Context
import android.os.Build
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.SavedStateHandle
import com.thesunnahrevival.sunnahassistant.BuildConfig
import com.thesunnahrevival.sunnahassistant.SunnahAssistantApplication
import com.thesunnahrevival.sunnahassistant.analytics.UsageAnalytics
import com.thesunnahrevival.sunnahassistant.audio.ClipPlayer
import com.thesunnahrevival.sunnahassistant.audio.DefaultQuranAudioRepository
import com.thesunnahrevival.sunnahassistant.audio.FileQuranAudioFiles
import com.thesunnahrevival.sunnahassistant.audio.LocalizedTrackTexts
import com.thesunnahrevival.sunnahassistant.audio.Media3ClipPlayer
import com.thesunnahrevival.sunnahassistant.audio.Media3TrackPlayer
import com.thesunnahrevival.sunnahassistant.audio.QuranAudioController
import com.thesunnahrevival.sunnahassistant.audio.QuranAudioDownloads
import com.thesunnahrevival.sunnahassistant.audio.QuranAudioFiles
import com.thesunnahrevival.sunnahassistant.audio.QuranAudioRepository
import com.thesunnahrevival.sunnahassistant.data.model.dto.SenderDetails
import com.thesunnahrevival.sunnahassistant.data.remote.FeedbackApi
import com.thesunnahrevival.sunnahassistant.data.remote.GeocodingInterface
import com.thesunnahrevival.sunnahassistant.data.repositories.AdhkaarChapterRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.AdhkaarItemRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.AdhkaarResourcesNextActionRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.AppLanguageRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.BackupRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.BookmarksRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.DailyHadithRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.DefaultAppLanguageRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.DefaultFeedbackRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.DefaultLocationRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.DefaultStoredNamesRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.DefaultToDoTemplateRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.DownloadFileRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.FeedbackPrompter
import com.thesunnahrevival.sunnahassistant.data.repositories.FeedbackRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.FirstRunGuide
import com.thesunnahrevival.sunnahassistant.data.repositories.FlagRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.LocationRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.NewFeatureGuide
import com.thesunnahrevival.sunnahassistant.data.repositories.PrivacyNotice
import com.thesunnahrevival.sunnahassistant.data.repositories.QuranPageRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.QuranTranslationRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.SettingsRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.StoredNamesRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.SurahRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.ToDoEditor
import com.thesunnahrevival.sunnahassistant.data.repositories.ToDoNudgeRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.ToDoRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.ToDoTemplateRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.TrainingInfoRepository
import com.thesunnahrevival.sunnahassistant.recitation.AyahFinder
import com.thesunnahrevival.sunnahassistant.recitation.DefaultQuranWordRepository
import com.thesunnahrevival.sunnahassistant.recitation.Microphone
import com.thesunnahrevival.sunnahassistant.recitation.PhoneMicrophone
import com.thesunnahrevival.sunnahassistant.recitation.PhoneRecitationAlerter
import com.thesunnahrevival.sunnahassistant.recitation.QuranWordRepository
import com.thesunnahrevival.sunnahassistant.recitation.RecitationAlerter
import com.thesunnahrevival.sunnahassistant.recitation.RecitationDownload
import com.thesunnahrevival.sunnahassistant.recitation.RecitationEngine
import com.thesunnahrevival.sunnahassistant.recitation.RecitationOptionsRepository
import com.thesunnahrevival.sunnahassistant.recitation.RecitationSwitches
import com.thesunnahrevival.sunnahassistant.recitation.TilawaDownload
import com.thesunnahrevival.sunnahassistant.recitation.TilawaRecitationEngine
import com.thesunnahrevival.sunnahassistant.recitation.debug.RecitationLogs
import com.thesunnahrevival.sunnahassistant.utilities.AdhkaarLanguageProvider
import com.thesunnahrevival.sunnahassistant.utilities.AlarmReminderScheduler
import com.thesunnahrevival.sunnahassistant.utilities.DefaultNetworkManager
import com.thesunnahrevival.sunnahassistant.utilities.DownloadManager
import com.thesunnahrevival.sunnahassistant.utilities.NetworkManager
import com.thesunnahrevival.sunnahassistant.utilities.ReminderScheduler
import com.thesunnahrevival.sunnahassistant.utilities.canSuggestSharingUsageData
import com.thesunnahrevival.sunnahassistant.utilities.getAppLanguages
import com.thesunnahrevival.sunnahassistant.utilities.getLocale
import com.thesunnahrevival.sunnahassistant.utilities.loadText
import com.thesunnahrevival.sunnahassistant.utilities.okHttpClient
import com.thesunnahrevival.sunnahassistant.utilities.retrofit
import com.thesunnahrevival.sunnahassistant.viewmodels.AdhkaarBookmarksViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.AdhkaarChapterListViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.AdhkaarViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.AppViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.AyahTranslationViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.BackupRestoreViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.BookmarksViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.CategoriesViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.DailyHadithViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.DefaultQuranSession
import com.thesunnahrevival.sunnahassistant.viewmodels.DownloadFileViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.FeedbackCardViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.FeedbackFormViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.FeedbackIdeasViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.FindAyahViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.HabitsViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.MalformedToDosViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.NewFeaturesViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.PageTranslationViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.PrayerTimeSettingsViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.QuranAudioViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.QuranReaderViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.QuranSession
import com.thesunnahrevival.sunnahassistant.viewmodels.RecitationViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.ReportMistakeViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.ResourcesNextActionViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.ResourcesViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.SettingsListViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.SettingsViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.SurahListViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.TipsViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.ToDoDetailsViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.ToDoListViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.ToDoSession
import com.thesunnahrevival.sunnahassistant.viewmodels.TodayViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.WelcomeViewModel
import com.thesunnahrevival.sunnahassistant.workers.AudioDownloadWorker
import com.thesunnahrevival.sunnahassistant.workers.FeedbackWorker
import com.thesunnahrevival.sunnahassistant.workers.RecitationDownloadWorker
import com.thesunnahrevival.sunnahassistant.workers.QuranDownloader
import com.thesunnahrevival.sunnahassistant.workers.WorkManagerQuranDownloader
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.map
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.parameter.parametersOf
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module

private val Context.feedbackDataStore by preferencesDataStore(name = "feedback")

/** For work that must be finished when its screen is already closed. */
private val APPLICATION_SCOPE = named("applicationScope")

fun appModules(application: SunnahAssistantApplication) =
    listOf(
        languageModule(application), dataModule(application), audioModule(application),
        recitationModule(application), sessionModule, viewModelModule
    )

private fun languageModule(application: SunnahAssistantApplication) = module {
    single<AppLanguageRepository> { DefaultAppLanguageRepository(application) }
}

/**
 * Receivers, workers and widgets call `getInstance` themselves, so Koin must hand out those same
 * instances. Do not add the database or its DAOs here: restoring a backup closes the database, and
 * a DAO kept by Koin would still belong to the closed one.
 */
private fun dataModule(applicationContext: Context) = module {
    single<CoroutineDispatcher> { Dispatchers.IO }
    single {
        AdhkaarLanguageProvider(applicationContext.getAppLanguages()) {
            applicationContext.getLocale().language
        }
    }
    single(APPLICATION_SCOPE) { CoroutineScope(SupervisorJob() + get<CoroutineDispatcher>()) }
    single<NetworkManager> { DefaultNetworkManager(applicationContext) }
    single<QuranDownloader> {
        WorkManagerQuranDownloader(applicationContext, DownloadManager.getInstance())
    }

    single { AdhkaarChapterRepository.getInstance(applicationContext) }
    single { AdhkaarItemRepository.getInstance(applicationContext) }
    single { AdhkaarResourcesNextActionRepository.getInstance(applicationContext) }
    single { BackupRepository.getInstance(applicationContext) }
    single { BookmarksRepository.getInstance(applicationContext) }
    single { DailyHadithRepository.getInstance(applicationContext) }
    single { DownloadFileRepository.getInstance(applicationContext) }
    single<FeedbackRepository> {
        DefaultFeedbackRepository(
            dataStore = applicationContext.feedbackDataStore,
            api = retrofit.create(FeedbackApi::class.java),
            readBundledIdeas = {
                applicationContext.assets.open("feedback_ideas.json").bufferedReader().use { it.readText() }
            },
            readSenderDetails = {
                SenderDetails(
                    appVersion = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    androidVersion = Build.VERSION.RELEASE,
                    device = "${Build.MANUFACTURER} ${Build.MODEL}",
                    language = applicationContext.getLocale().language
                )
            },
            isTest = BuildConfig.BUILD_TYPE != "release",
            appVersionCode = BuildConfig.VERSION_CODE,
            startSending = { FeedbackWorker.start(applicationContext) },
            applicationScope = get(APPLICATION_SCOPE),
            ioDispatcher = get()
        )
    }
    single { FeedbackPrompter(get(), BuildConfig.VERSION_CODE, get(APPLICATION_SCOPE)) }
    single { FirstRunGuide(get(), get(APPLICATION_SCOPE)) }
    single { FlagRepository.getInstance(applicationContext) }
    single { NewFeatureGuide(get(), get(APPLICATION_SCOPE)) }
    single {
        PrivacyNotice(get(), get(), { canSuggestSharingUsageData(applicationContext) }, get(APPLICATION_SCOPE))
    }
    single<GeocodingInterface> { retrofit.create(GeocodingInterface::class.java) }
    singleOf(::DefaultLocationRepository) bind LocationRepository::class
    single { ToDoRepository.getPrayerTimesRepository(applicationContext) }
    single { QuranPageRepository.getInstance(applicationContext) }
    single { QuranTranslationRepository.getInstance(applicationContext) }
    single { ResourcesNextActionRepository.getInstance(applicationContext) }
    single { ResourcesRepository.getInstance(applicationContext) }
    single { SettingsRepository.getInstance(applicationContext) }
    single<StoredNamesRepository> { DefaultStoredNamesRepository(applicationContext, get()) }
    single { SurahRepository.getInstance(applicationContext) }
    single<ReminderScheduler> { AlarmReminderScheduler(applicationContext, get(), get()) }
    single { ToDoEditor(get(), get(), get(), get(APPLICATION_SCOPE)) }
    single { ToDoNudgeRepository.getInstance(applicationContext) }
    single { ToDoRepository.getInstance(applicationContext) }
    single<ToDoTemplateRepository> { DefaultToDoTemplateRepository(applicationContext) }
    single { TrainingInfoRepository.getInstance(applicationContext) }
    single { UsageAnalytics.getInstance(applicationContext) }
}

private fun audioModule(applicationContext: Context) = module {
    single<QuranAudioFiles> { FileQuranAudioFiles(applicationContext, okHttpClient, get()) }
    single<QuranAudioRepository> {
        DefaultQuranAudioRepository(applicationContext, get<ResourcesRepository>()::isQuranDataPrepopulatedFlow)
    }
    single {
        QuranAudioDownloads(
            audioFiles = get(),
            quranAudioRepository = get(),
            startInBackground = { AudioDownloadWorker.start(applicationContext) },
            isOffline = get<NetworkManager>()::isOffline,
            scope = get(APPLICATION_SCOPE)
        )
    }
    single { Media3TrackPlayer(applicationContext) }
    single {
        QuranAudioController(
            player = get<Media3TrackPlayer>(),
            audioFiles = get(),
            texts = LocalizedTrackTexts(applicationContext),
            isOffline = get<NetworkManager>()::isOffline
        ).also { controller ->
            get<FeedbackPrompter>().watchListening(controller.playback.map { it?.status })
        }
    }
}

private fun recitationModule(applicationContext: Context) = module {
    single {
        // Not part of the backup of the phone, and a computer that the user has allowed can copy the files.
        val folder = if (BuildConfig.DEBUG) applicationContext.externalCacheDir?.resolve("recitation_logs") else null
        RecitationLogs(folder, get(), get(APPLICATION_SCOPE), get())
    }
    single<RecitationEngine> { TilawaRecitationEngine(applicationContext, get(APPLICATION_SCOPE), get(), get()) }
    single<RecitationDownload> {
        TilawaDownload(
            applicationContext = applicationContext,
            okHttpClient = okHttpClient,
            isOffline = get<NetworkManager>()::isOffline,
            startInBackground = { RecitationDownloadWorker.start(applicationContext) },
            stopInBackground = { RecitationDownloadWorker.stop(applicationContext) },
            scope = get(APPLICATION_SCOPE),
            ioDispatcher = get()
        )
    }
    single {
        RecitationSwitches(
            flagRepository = get(),
            // Debug builds read it each time, to try the switches.
            interval = if (BuildConfig.DEBUG) Duration.ZERO else 1.days,
            loadFile = { okHttpClient.loadText(RecitationSwitches.URL, get()) }
        )
    }
    singleOf(::RecitationOptionsRepository)
    single<Microphone> { PhoneMicrophone(applicationContext, get()) }
    singleOf(::AyahFinder)
    single<RecitationAlerter> { PhoneRecitationAlerter(applicationContext) }
    single<ClipPlayer> { Media3ClipPlayer(applicationContext) }
    single<QuranWordRepository> { DefaultQuranWordRepository(applicationContext, get()) }
}

/** The caller keeps the sessions. The Quran session ends with the scope that it is given. */
private val sessionModule = module {
    factoryOf(::ToDoSession)
    factory<QuranSession> { (scope: CoroutineScope) ->
        DefaultQuranSession(get(), get(), scope, get())
    }
}

/** Factories, because the screen's `ViewModelStore` keeps the ViewModel, not Koin. See [injectedViewModel]. */
private val viewModelModule = module {
    factoryOf(::AdhkaarBookmarksViewModel)
    factoryOf(::AdhkaarChapterListViewModel)
    factoryOf(::AdhkaarViewModel)
    factory {
        AppViewModel(
            settingsRepository = get(),
            backupRepository = get(),
            flagRepository = get(),
            firstRunGuide = get(),
            resourcesRepository = get(),
            toDoRepository = get(),
            storedNamesRepository = get(),
            reminderScheduler = get(),
            usageAnalytics = get(),
            feedbackRepository = get(),
            feedbackPrompter = get(),
            privacyNotice = get(),
            toDoSession = get(),
            createQuranSession = { scope -> get { parametersOf(scope) } },
            ioDispatcher = get(),
            applicationScope = get(APPLICATION_SCOPE)
        )
    }
    factoryOf(::AyahTranslationViewModel)
    factoryOf(::BackupRestoreViewModel)
    factoryOf(::BookmarksViewModel)
    factoryOf(::CategoriesViewModel)
    factoryOf(::DailyHadithViewModel)
    factoryOf(::DownloadFileViewModel)
    factoryOf(::FeedbackCardViewModel)
    factoryOf(::FeedbackFormViewModel)
    factoryOf(::FeedbackIdeasViewModel)
    factoryOf(::FindAyahViewModel)
    factoryOf(::HabitsViewModel)
    factoryOf(::MalformedToDosViewModel)
    factoryOf(::PageTranslationViewModel)
    factory {
        PrayerTimeSettingsViewModel(
            get(), get(), get(), get(), get(), get(), get(APPLICATION_SCOPE)
        )
    }
    factoryOf(::NewFeaturesViewModel)
    factoryOf(::QuranAudioViewModel)
    factoryOf(::QuranReaderViewModel)
    factoryOf(::ReportMistakeViewModel)
    factoryOf(::RecitationViewModel)
    factoryOf(::ResourcesNextActionViewModel)
    factoryOf(::ResourcesViewModel)
    factoryOf(::SettingsListViewModel)
    factoryOf(::SettingsViewModel)
    factoryOf(::SurahListViewModel)
    factory { (savedState: SavedStateHandle, session: ToDoSession) ->
        ToDoDetailsViewModel(savedState, session, get(), get(), get())
    }
    factory { (session: ToDoSession) ->
        ToDoListViewModel(session, get(), get(), get(), get(), get(), get())
    }
    factoryOf(::TipsViewModel)
    factoryOf(::TodayViewModel)
    factoryOf(::WelcomeViewModel)
}
