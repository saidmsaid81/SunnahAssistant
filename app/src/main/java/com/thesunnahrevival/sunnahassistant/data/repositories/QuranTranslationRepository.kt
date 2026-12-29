package com.thesunnahrevival.sunnahassistant.data.repositories

import android.content.Context
import androidx.room.withTransaction
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.reflect.TypeToken
import com.thesunnahrevival.sunnahassistant.data.local.AyahBookmarkDao
import com.thesunnahrevival.sunnahassistant.data.local.AyahDao
import com.thesunnahrevival.sunnahassistant.data.local.AyahTranslationDao
import com.thesunnahrevival.sunnahassistant.data.local.FootnoteDao
import com.thesunnahrevival.sunnahassistant.data.local.SunnahAssistantDatabase
import com.thesunnahrevival.sunnahassistant.data.local.TranslationDao
import com.thesunnahrevival.sunnahassistant.data.model.dto.FullAyahDetails
import com.thesunnahrevival.sunnahassistant.data.model.dto.TranslationMeta
import com.thesunnahrevival.sunnahassistant.data.model.dto.toGroupedFullAyahDetails
import com.thesunnahrevival.sunnahassistant.data.model.entity.AyahBookmark
import com.thesunnahrevival.sunnahassistant.data.model.entity.AyahTranslation
import com.thesunnahrevival.sunnahassistant.data.model.entity.Footnote
import com.thesunnahrevival.sunnahassistant.data.model.entity.Translation
import com.thesunnahrevival.sunnahassistant.data.remote.ResourceApiInterface
import com.thesunnahrevival.sunnahassistant.data.repositories.QuranTranslationRepository.TranslationBulkUpdateResult
import com.thesunnahrevival.sunnahassistant.data.repositories.QuranTranslationRepository.TranslationUpdateProgress
import com.thesunnahrevival.sunnahassistant.data.typeconverters.BooleanAsIntDeserializer
import com.thesunnahrevival.sunnahassistant.utilities.retrofit
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream
import kotlinx.coroutines.flow.Flow

private const val TRANSLATIONS_META_FILE_NAME = "translations_meta.json"
private const val TRANSLATION_VERSION_FLAG_PREFIX = "translation_version_"
private const val TRANSLATIONS_LAST_UPDATE_CHECK_MS_FLAG = "translations_last_update_check_ms"
private const val TRANSLATIONS_UPDATE_CHECK_INTERVAL_MS = 60 * 60 * 1000L
private const val DEFAULT_INSTALLED_TRANSLATION_VERSION = 1L

interface QuranTranslationRepository {

    fun getTranslations(): Flow<List<Translation>>

    /** Returns whether the ayah is bookmarked now. */
    suspend fun toggleAyahBookmarkStatus(ayahId: Int): Boolean

    /** Also downloads the text of a translation that is selected for the first time. */
    suspend fun updateTranslation(translation: Translation): Boolean

    /** The ids of the installed translations that have a newer version. */
    suspend fun getInstalledTranslationUpdates(forceNetwork: Boolean = false): Set<Int>

    suspend fun resetUpdateCheckCache()

    suspend fun updateInstalledTranslations(
        onProgress: (TranslationUpdateProgress) -> Unit = {}
    ): TranslationBulkUpdateResult

    suspend fun updateInstalledTranslation(translationId: Int): Boolean

    suspend fun getFullAyahDetailsById(ayahId: Int): FullAyahDetails?

    suspend fun getFullAyahDetailsByPageNumber(pageNumber: Int): List<FullAyahDetails>

    suspend fun getFootnote(ayahTranslationId: Int, number: Int): Footnote?

    data class TranslationUpdateProgress(
        val currentIndex: Int,
        val totalCount: Int,
        val translationName: String
    )

    data class TranslationBulkUpdateResult(
        val updatedTranslationIds: Set<Int> = emptySet(),
        val failedTranslationIds: Set<Int> = emptySet()
    )

    companion object {
        @Volatile
        private var instance: QuranTranslationRepository? = null

        fun getInstance(context: Context): QuranTranslationRepository =
            instance ?: synchronized(this) {
                instance ?: DefaultQuranTranslationRepository(context.applicationContext).also { instance = it }
            }
    }
}

private class DefaultQuranTranslationRepository(
    private val applicationContext: Context
) : QuranTranslationRepository {

    private val translationDao: TranslationDao
        get() = SunnahAssistantDatabase.getInstance(applicationContext).translationDao()

    private val ayahDao: AyahDao
        get() = SunnahAssistantDatabase.getInstance(applicationContext).ayahDao()

    private val footnoteDao: FootnoteDao
        get() = SunnahAssistantDatabase.getInstance(applicationContext).footnoteDao()

    private val ayahTranslationDao: AyahTranslationDao
        get() = SunnahAssistantDatabase.getInstance(applicationContext).ayahTranslationDao()

    private val ayahBookmarkDao: AyahBookmarkDao
        get() = SunnahAssistantDatabase.getInstance(applicationContext).ayahBookmarkDao()

    private val database: SunnahAssistantDatabase
        get() = SunnahAssistantDatabase.getInstance(applicationContext)

    private val flagRepository = FlagRepository.getInstance(applicationContext)
    private val resourceApiRestApi = retrofit.create(ResourceApiInterface::class.java)
    private val metadataCacheFile = File(applicationContext.filesDir, TRANSLATIONS_META_FILE_NAME)

    private var resourcesLink: String? = null
    private var cachedMetadataByKey: Map<String, TranslationMeta>? = null
    @Volatile
    private var hasCheckedMetadataThisLaunch: Boolean = false

    override fun getTranslations() = translationDao.getTranslations()

    override suspend fun toggleAyahBookmarkStatus(ayahId: Int): Boolean {
        val ayahBookmark = ayahBookmarkDao.getAyahBookmark(ayahId)
        when {
            ayahBookmark != null -> {
                ayahBookmarkDao.delete(ayahBookmark)
            }
            else -> {
                ayahBookmarkDao.insert(AyahBookmark(ayahId = ayahId))
            }
        }
        return ayahBookmark == null
    }

    override suspend fun updateTranslation(translation: Translation): Boolean {
        translationDao.updateTranslation(translation)
        if (translation.selected && !ayahTranslationDao.exists(translation.id)) {
            val metadata = getTranslationsMetadataByKey()[translation.key]
            val installedVersion = metadata?.version ?: DEFAULT_INSTALLED_TRANSLATION_VERSION
            val sourceVersion = metadata?.sourceVersion ?: translation.sourceVersion
            return downloadAndReplaceTranslationData(
                translation = translation,
                replaceExisting = false,
                installedVersion = installedVersion,
                sourceVersion = sourceVersion
            )
        }
        return true
    }

    override suspend fun getInstalledTranslationUpdates(forceNetwork: Boolean): Set<Int> {
        return try {
            val installedTranslationIds = ayahTranslationDao.getInstalledTranslationIds().toSet()
            if (installedTranslationIds.isEmpty()) {
                return emptySet()
            }

            val allTranslations = translationDao.getTranslationsList()
            val metaByKey = getTranslationsMetadataByKey(forceNetwork = forceNetwork)
            if (metaByKey.isEmpty()) {
                return emptySet()
            }

            syncSourceVersions(allTranslations, metaByKey)

            val translations = allTranslations
                .filter { installedTranslationIds.contains(it.id) }

            translations.filter { translation ->
                val metadata = metaByKey[translation.key] ?: return@filter false
                val currentVersion = resolveInstalledVersion(translation)
                metadata.version > currentVersion
            }.map { it.id }.toSet()
        } catch (exception: Exception) {
            exception.printStackTrace()
            emptySet()
        }
    }

    override suspend fun resetUpdateCheckCache() {
        cachedMetadataByKey = null
        hasCheckedMetadataThisLaunch = false
        flagRepository.clearLongFlag(TRANSLATIONS_LAST_UPDATE_CHECK_MS_FLAG)
        if (metadataCacheFile.exists()) {
            metadataCacheFile.delete()
        }
    }

    override suspend fun updateInstalledTranslations(
        onProgress: (TranslationUpdateProgress) -> Unit
    ): TranslationBulkUpdateResult {
        return try {
            val updatesAvailableIds = getInstalledTranslationUpdates()
            if (updatesAvailableIds.isEmpty()) {
                return TranslationBulkUpdateResult()
            }

            val translations = translationDao.getTranslationsList()
                .filter { updatesAvailableIds.contains(it.id) }
            val metaByKey = getTranslationsMetadataByKey()

            val updatedIds = mutableSetOf<Int>()
            val failedIds = mutableSetOf<Int>()

            translations.forEachIndexed { index, translation ->
                onProgress(
                    TranslationUpdateProgress(
                        currentIndex = index + 1,
                        totalCount = translations.size,
                        translationName = translation.name.trim()
                    )
                )
                val metadata = metaByKey[translation.key]
                val version = metadata?.version ?: DEFAULT_INSTALLED_TRANSLATION_VERSION
                val sourceVersion = metadata?.sourceVersion ?: translation.sourceVersion
                val didUpdate = downloadAndReplaceTranslationData(
                    translation = translation,
                    replaceExisting = true,
                    installedVersion = version,
                    sourceVersion = sourceVersion
                )
                if (didUpdate) {
                    flagRepository.clearLongFlag(getTranslationVersionFlagKey(translation.id))
                    updatedIds.add(translation.id)
                } else {
                    failedIds.add(translation.id)
                }
            }

            TranslationBulkUpdateResult(
                updatedTranslationIds = updatedIds,
                failedTranslationIds = failedIds
            )
        } catch (exception: Exception) {
            exception.printStackTrace()
            TranslationBulkUpdateResult()
        }
    }

    override suspend fun updateInstalledTranslation(translationId: Int): Boolean {
        return try {
            val translation = translationDao.getTranslationsList().firstOrNull { it.id == translationId } ?: return false
            val installedTranslationIds = ayahTranslationDao.getInstalledTranslationIds().toSet()
            if (!installedTranslationIds.contains(translationId)) {
                return false
            }

            val metadata = getTranslationsMetadataByKey()[translation.key] ?: return false
            val currentVersion = resolveInstalledVersion(translation)
            if (metadata.version <= currentVersion) {
                return true
            }

            val didUpdate = downloadAndReplaceTranslationData(
                translation = translation,
                replaceExisting = true,
                installedVersion = metadata.version,
                sourceVersion = metadata.sourceVersion ?: translation.sourceVersion
            )
            if (didUpdate) {
                flagRepository.clearLongFlag(getTranslationVersionFlagKey(translation.id))
            }
            didUpdate
        } catch (exception: Exception) {
            exception.printStackTrace()
            false
        }
    }

    private suspend fun resolveInstalledVersion(translation: Translation): Long {
        val dbVersion = translation.installedVersion
        val legacyFlagKey = getTranslationVersionFlagKey(translation.id)
        val legacyFlagVersion = flagRepository.getLongFlag(legacyFlagKey)
        if (legacyFlagVersion != null) {
            val resolved = maxOf(dbVersion ?: DEFAULT_INSTALLED_TRANSLATION_VERSION, legacyFlagVersion)
            if (dbVersion == null || resolved > dbVersion) {
                translationDao.updateInstalledVersion(translation.id, resolved)
            }
            flagRepository.clearLongFlag(legacyFlagKey)
            return resolved
        }
        return dbVersion ?: DEFAULT_INSTALLED_TRANSLATION_VERSION
    }

    private suspend fun syncSourceVersions(
        translations: List<Translation>,
        metaByKey: Map<String, TranslationMeta>
    ) {
        translations.forEach { translation ->
            val remoteSourceVersion = metaByKey[translation.key]?.sourceVersion?.takeIf { it.isNotBlank() }
                ?: return@forEach
            if (remoteSourceVersion != translation.sourceVersion) {
                translationDao.updateSourceVersion(translation.id, remoteSourceVersion)
            }
        }
    }

    private suspend fun downloadAndReplaceTranslationData(
        translation: Translation,
        replaceExisting: Boolean,
        installedVersion: Long,
        sourceVersion: String?
    ): Boolean {
        val zipFile = File(applicationContext.cacheDir, "${translation.key}.zip")

        try {
            if (resourcesLink == null) {
                resourcesLink = resourceApiRestApi.getResourceLinks().body()?.forCurrentBuild()?.translationLink ?: return false
            }

            val translationZipUrl = withCacheBuster("$resourcesLink/${translation.key}.zip")
            val responseBody = resourceApiRestApi.downloadFile(translationZipUrl)
            if (!responseBody.isSuccessful) {
                return false
            }

            responseBody.body()?.byteStream().use { inputStream ->
                FileOutputStream(zipFile).use { outputStream ->
                    inputStream?.copyTo(outputStream)
                }
            }

            var ayahTranslationsJson: String? = null
            var footnotesJson: String? = null

            ZipInputStream(zipFile.inputStream()).use { zipInputStream ->
                var entry = zipInputStream.nextEntry
                while (entry != null) {
                    when (entry.name) {
                        "AyahTranslations.json" -> {
                            ayahTranslationsJson = zipInputStream.readBytes().toString(Charsets.UTF_8)
                        }
                        "Footnotes.json" -> {
                            footnotesJson = zipInputStream.readBytes().toString(Charsets.UTF_8)
                        }
                    }
                    entry = zipInputStream.nextEntry
                }
            }

            val ayahTranslations = parseAyahTranslations(ayahTranslationsJson ?: return false)
            val footnotes = parseFootnotes(footnotesJson)
            if (ayahTranslations.isEmpty()) {
                return false
            }

            database.withTransaction {
                if (replaceExisting) {
                    footnoteDao.deleteByTranslationId(translation.id)
                    ayahTranslationDao.deleteByTranslationId(translation.id)
                }

                ayahTranslationDao.insertAll(ayahTranslations)

                if (footnotes.isNotEmpty()) {
                    footnoteDao.insertAll(footnotes)
                }

                translationDao.updateInstalledVersion(translation.id, installedVersion)
                if (!sourceVersion.isNullOrBlank()) {
                    translationDao.updateSourceVersion(translation.id, sourceVersion)
                }
            }
            return true
        } catch (exception: Exception) {
            exception.printStackTrace()
            return false
        } finally {
            if (zipFile.exists()) {
                zipFile.delete()
            }
        }
    }

    private fun parseAyahTranslations(jsonString: String): List<AyahTranslation> {
        try {
            val listType = object : TypeToken<List<AyahTranslation>>() {}.type
            val gson = getGson()
            return gson.fromJson<List<AyahTranslation>>(jsonString, listType) ?: emptyList()
        } catch (exception: Exception) {
            exception.printStackTrace()
            return emptyList()
        }
    }

    private fun parseFootnotes(jsonString: String?): List<Footnote> {
        if (jsonString == null) {
            return emptyList()
        }

        try {
            val listType = object : TypeToken<List<Footnote>>() {}.type
            val gson = getGson()
            return gson.fromJson<List<Footnote>>(jsonString, listType) ?: emptyList()
        } catch (exception: Exception) {
            exception.printStackTrace()
            return emptyList()
        }
    }

    private suspend fun getTranslationsMetadataByKey(
        forceNetwork: Boolean = false
    ): Map<String, TranslationMeta> {
        if (!forceNetwork && !shouldFetchMetadataFromNetwork()) {
            cachedMetadataByKey?.let { return it }
            val diskCached = readCachedMetadataFromDisk()
            if (diskCached != null) {
                cachedMetadataByKey = diskCached
                return diskCached
            }
        }

        val fetched = fetchMetadataFromNetwork()
        if (fetched != null) {
            cachedMetadataByKey = fetched
            hasCheckedMetadataThisLaunch = true
            flagRepository.setFlag(TRANSLATIONS_LAST_UPDATE_CHECK_MS_FLAG, System.currentTimeMillis())
            return fetched
        }

        cachedMetadataByKey?.let { return it }
        return readCachedMetadataFromDisk()?.also { cachedMetadataByKey = it } ?: emptyMap()
    }

    private suspend fun shouldFetchMetadataFromNetwork(): Boolean {
        if (!hasCheckedMetadataThisLaunch) {
            return true
        }
        val lastCheckMillis = flagRepository.getLongFlag(TRANSLATIONS_LAST_UPDATE_CHECK_MS_FLAG) ?: 0L
        if (lastCheckMillis <= 0L) {
            return true
        }
        return System.currentTimeMillis() - lastCheckMillis >= TRANSLATIONS_UPDATE_CHECK_INTERVAL_MS
    }

    private suspend fun fetchMetadataFromNetwork(): Map<String, TranslationMeta>? {
        return try {
            if (resourcesLink == null) {
                resourcesLink = resourceApiRestApi.getResourceLinks().body()?.forCurrentBuild()?.translationLink ?: return null
            }

            val metadataUrl = withCacheBuster("$resourcesLink/$TRANSLATIONS_META_FILE_NAME")
            val response = resourceApiRestApi.downloadFile(metadataUrl)
            if (!response.isSuccessful) {
                return null
            }

            val metadataJson = response.body()?.string() ?: return null
            val parsed = parseMetadataJson(metadataJson)
            if (parsed.isNotEmpty()) {
                metadataCacheFile.writeText(metadataJson)
            }
            parsed
        } catch (exception: Exception) {
            exception.printStackTrace()
            null
        }
    }

    private fun readCachedMetadataFromDisk(): Map<String, TranslationMeta>? {
        return try {
            if (!metadataCacheFile.exists()) return null
            parseMetadataJson(metadataCacheFile.readText()).takeIf { it.isNotEmpty() }
        } catch (exception: Exception) {
            exception.printStackTrace()
            null
        }
    }

    private fun parseMetadataJson(metadataJson: String): Map<String, TranslationMeta> {
        val listType = object : TypeToken<List<TranslationMeta>>() {}.type
        val metadataList: List<TranslationMeta> = Gson().fromJson(metadataJson, listType) ?: emptyList()
        return metadataList.associateBy { it.key }
    }

    private fun getTranslationVersionFlagKey(translationId: Int): String {
        return "$TRANSLATION_VERSION_FLAG_PREFIX$translationId"
    }

    private fun withCacheBuster(url: String): String {
        val separator = if (url.contains("?")) {
            "&"
        } else {
            "?"
        }
        return "$url${separator}t=${System.currentTimeMillis()}"
    }

    private fun getGson(): Gson = GsonBuilder()
        .registerTypeAdapter(Boolean::class.java, BooleanAsIntDeserializer())
        .create()

    override suspend fun getFullAyahDetailsById(ayahId: Int) = ayahDao.getFullAyahDetailsById(ayahId).toGroupedFullAyahDetails().firstOrNull()

    override suspend fun getFootnote(ayahTranslationId: Int, number: Int) =
        footnoteDao.getFootnote(ayahTranslationId, number)

    override suspend fun getFullAyahDetailsByPageNumber(pageNumber: Int) =
        ayahDao.getFullAyahDetailsByPageNumber(pageNumber).toGroupedFullAyahDetails()
}
