package com.thesunnahrevival.sunnahassistant.data.repositories

import android.content.Context
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.reflect.TypeToken
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.AppDestination
import com.thesunnahrevival.sunnahassistant.data.local.AdhkaarChapterDao
import com.thesunnahrevival.sunnahassistant.data.local.AyahDao
import com.thesunnahrevival.sunnahassistant.data.local.LanguageDao
import com.thesunnahrevival.sunnahassistant.data.local.LineDao
import com.thesunnahrevival.sunnahassistant.data.local.SunnahAssistantDatabase
import com.thesunnahrevival.sunnahassistant.data.local.SurahDao
import com.thesunnahrevival.sunnahassistant.data.local.TranslationDao
import com.thesunnahrevival.sunnahassistant.data.model.entity.AdhkaarChapter
import com.thesunnahrevival.sunnahassistant.data.model.entity.Ayah
import com.thesunnahrevival.sunnahassistant.data.model.entity.Language
import com.thesunnahrevival.sunnahassistant.data.model.entity.Line
import com.thesunnahrevival.sunnahassistant.data.model.entity.ResourceItem
import com.thesunnahrevival.sunnahassistant.data.model.entity.Surah
import com.thesunnahrevival.sunnahassistant.data.model.entity.Translation
import com.thesunnahrevival.sunnahassistant.data.typeconverters.BooleanAsIntDeserializer
import com.thesunnahrevival.sunnahassistant.utilities.QuranPageProfile
import com.thesunnahrevival.sunnahassistant.utilities.hasDownloadedPages
import com.thesunnahrevival.sunnahassistant.utilities.isTallUpgradeAvailable
import com.thesunnahrevival.sunnahassistant.utilities.resolveQuranPageProfile
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private const val QURAN_DATA_PREPOPULATED_FLAG = "quran_data_prepopulated"
private const val QURAN_LINES_PROFILE_FLAG = "quran_lines_profile"
private const val HIDE_TALL_QURAN_UPGRADE_PROMPT_FLAG = "hide_tall_quran_upgrade_prompt"

/** How many each file in the assets has. Update them together with the files. */
private const val SURAH_COUNT = 114
private const val AYAH_COUNT = 6236
private const val LANGUAGE_COUNT = 15
private const val TRANSLATION_COUNT = 16
private const val ADHKAAR_CHAPTER_COUNT = 266

interface ResourcesRepository {

    fun resourceItems(): List<ResourceItem>

    fun isQuranDataPrepopulatedFlow(): Flow<Boolean>

    suspend fun prepopulateResourcesData()

    /** Makes the saved ayah positions match the pages of [targetProfile]. */
    suspend fun ensureQuranLinesForProfile(targetProfile: QuranPageProfile)

    suspend fun getActiveQuranPageProfile(): QuranPageProfile

    fun getActiveQuranPageProfileFlow(): Flow<QuranPageProfile>

    fun isTallUpgradeAvailableFlow(): Flow<Boolean>

    suspend fun isTallUpgradeAvailable(): Boolean

    suspend fun isHideTallUpgradePrompt(): Boolean

    suspend fun setHideTallUpgradePrompt(hide: Boolean)

    companion object {
        @Volatile
        private var instance: ResourcesRepository? = null

        fun getInstance(context: Context): ResourcesRepository =
            instance ?: synchronized(this) {
                instance ?: DefaultResourcesRepository(context.applicationContext).also { instance = it }
            }
    }
}

private class DefaultResourcesRepository(
    private val applicationContext: Context
) : ResourcesRepository {

    private val surahDao: SurahDao
        get() = SunnahAssistantDatabase.getInstance(applicationContext).surahDao()

    private val translationDao: TranslationDao
        get() = SunnahAssistantDatabase.getInstance(applicationContext).translationDao()

    private val ayahDao: AyahDao
        get() = SunnahAssistantDatabase.getInstance(applicationContext).ayahDao()

    private val lineDao: LineDao
        get() = SunnahAssistantDatabase.getInstance(applicationContext).lineDao()

    private val languageDao: LanguageDao
        get() = SunnahAssistantDatabase.getInstance(applicationContext).languageDao()

    private val adhkaarChapterDao: AdhkaarChapterDao
        get() = SunnahAssistantDatabase.getInstance(applicationContext).adhkaarChapterDao()

    private val flagRepository = FlagRepository.getInstance(applicationContext)

    override fun resourceItems(): List<ResourceItem> {
        return listOf(
            ResourceItem(
                1,
                R.string.daily_hadith,
                R.string.from_the_sunnah_revival_blog,
                AppDestination.DAILY_HADITH
            )
        )
    }

    override fun isQuranDataPrepopulatedFlow(): Flow<Boolean> {
        return flagRepository.getIntFlagFlow(QURAN_DATA_PREPOPULATED_FLAG)
            .map { value -> value == 1 }
            .distinctUntilChanged()
    }

    override suspend fun prepopulateResourcesData() = coroutineScope {
        val targetProfile = resolveTargetProfile()
        updateQuranDataPrepopulatedFlag(targetProfile)

        val surahJob = launch {
            addMissingFromAssets("Surahs.json", SURAH_COUNT, surahDao::countSurah, surahDao::insertMissing)
            addMissingFromAssets("Ayahs.json", AYAH_COUNT, ayahDao::countAyahs, ayahDao::insertMissing)
            ensureQuranLinesForProfile(targetProfile)
            addMissingFromAssets(
                "Languages.json", LANGUAGE_COUNT, languageDao::countLanguages, languageDao::insertMissing
            )
            addMissingFromAssets(
                "Translations.json", TRANSLATION_COUNT,
                translationDao::countTranslations, translationDao::insertMissing
            )
        }

        val adhkaarJob = launch {
            addMissingFromAssets(
                "adhkaar_chapters.json", ADHKAAR_CHAPTER_COUNT,
                adhkaarChapterDao::countAdhkaarChapters, adhkaarChapterDao::insertMissing
            )
        }

        surahJob.join()
        adhkaarJob.join()
        updateQuranDataPrepopulatedFlag(targetProfile)
    }

    private suspend fun resolveTargetProfile(): QuranPageProfile {
        val deviceProfile = resolveQuranPageProfile(applicationContext)
        if (deviceProfile == QuranPageProfile.CLASSIC) {
            return QuranPageProfile.CLASSIC
        }
        val hasTall = hasDownloadedPages(applicationContext, QuranPageProfile.TALL)
        val hasClassic = hasDownloadedPages(applicationContext, QuranPageProfile.CLASSIC)
        if (hasTall) return QuranPageProfile.TALL
        if (hasClassic) return QuranPageProfile.CLASSIC
        val stored = QuranPageProfile.fromFlagValue(flagRepository.getIntFlag(QURAN_LINES_PROFILE_FLAG))
        return stored ?: QuranPageProfile.TALL
    }

    override suspend fun ensureQuranLinesForProfile(targetProfile: QuranPageProfile) {
        val currentProfileFlag = flagRepository.getIntFlag(QURAN_LINES_PROFILE_FLAG)
        if (lineDao.countLines() > 0 && currentProfileFlag == targetProfile.flagValue) {
            return
        }
        try {
            val jsonString = applicationContext.assets.open(targetProfile.linesAssetName)
                .bufferedReader()
                .use { it.readText() }

            val listType = TypeToken.getParameterized(List::class.java, Line::class.java).type
            val items: List<Line> = getGson().fromJson(jsonString, listType)
            lineDao.replaceAll(items)
            flagRepository.setFlag(QURAN_LINES_PROFILE_FLAG, targetProfile.flagValue)
        } catch (exception: Exception) {
            exception.printStackTrace()
        }
    }

    override suspend fun getActiveQuranPageProfile(): QuranPageProfile = resolveTargetProfile()

    override fun getActiveQuranPageProfileFlow(): Flow<QuranPageProfile> {
        return flagRepository.getIntFlagFlow(QURAN_LINES_PROFILE_FLAG)
            .map { storedValue ->
                val deviceProfile = resolveQuranPageProfile(applicationContext)
                if (deviceProfile == QuranPageProfile.CLASSIC) {
                    QuranPageProfile.CLASSIC
                } else if (hasDownloadedPages(applicationContext, QuranPageProfile.TALL)) {
                    QuranPageProfile.TALL
                } else if (hasDownloadedPages(applicationContext, QuranPageProfile.CLASSIC)) {
                    QuranPageProfile.CLASSIC
                } else {
                    QuranPageProfile.fromFlagValue(storedValue) ?: QuranPageProfile.TALL
                }
            }
            .distinctUntilChanged()
    }

    override fun isTallUpgradeAvailableFlow(): Flow<Boolean> {
        return getActiveQuranPageProfileFlow()
            .map { activeProfile -> isTallUpgradeAvailable(applicationContext, activeProfile) }
            .distinctUntilChanged()
    }

    override suspend fun isTallUpgradeAvailable(): Boolean =
        isTallUpgradeAvailable(applicationContext, getActiveQuranPageProfile())

    override suspend fun isHideTallUpgradePrompt(): Boolean =
        flagRepository.getIntFlag(HIDE_TALL_QURAN_UPGRADE_PROMPT_FLAG) == 1

    override suspend fun setHideTallUpgradePrompt(hide: Boolean) {
        flagRepository.setFlag(HIDE_TALL_QURAN_UPGRADE_PROMPT_FLAG, if (hide) 1 else 0)
    }

    private suspend fun updateQuranDataPrepopulatedFlag(
        expectedProfile: QuranPageProfile
    ) {
        val daosCounts = listOf(
            surahDao.countSurah(),
            ayahDao.countAyahs(),
            lineDao.countLines(),
            languageDao.countLanguages(),
            translationDao.countTranslations()
        )
        val hasMatchingLinesProfile =
            flagRepository.getIntFlag(QURAN_LINES_PROFILE_FLAG) == expectedProfile.flagValue
        val isQuranDataReady = daosCounts.all { it > 0 } && hasMatchingLinesProfile

        flagRepository.setFlag(
            QURAN_DATA_PREPOPULATED_FLAG,
            if (isQuranDataReady) 1 else 0
        )
    }

    /**
     * Some rows can be missing: older versions saved them one by one, so closing the app during its
     * first launch, or restoring a backup made at that moment, left a table half filled.
     */
    private suspend inline fun <reified T> addMissingFromAssets(
        fileName: String,
        expectedCount: Int,
        countSaved: suspend () -> Int,
        insertMissing: suspend (List<T>) -> Unit
    ) {
        if (countSaved() >= expectedCount) return
        try {
            val jsonString = applicationContext.assets.open(fileName)
                .bufferedReader()
                .use { it.readText() }

            val listType = TypeToken.getParameterized(List::class.java, T::class.java).type
            insertMissing(getGson().fromJson(jsonString, listType))
        } catch (exception: Exception) {
            exception.printStackTrace()
        }
    }

    private fun getGson(): Gson = GsonBuilder()
        .registerTypeAdapter(Boolean::class.java, BooleanAsIntDeserializer())
        .create()
}
