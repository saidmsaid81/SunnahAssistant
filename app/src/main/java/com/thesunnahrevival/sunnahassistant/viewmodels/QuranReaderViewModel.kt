package com.thesunnahrevival.sunnahassistant.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.thesunnahrevival.sunnahassistant.data.model.entity.Line
import com.thesunnahrevival.sunnahassistant.data.repositories.BookmarksRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.FlagRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.QuranPageRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository.NextAction
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.SurahRepository
import com.thesunnahrevival.sunnahassistant.utilities.QuranPageProfile
import com.thesunnahrevival.sunnahassistant.utilities.getQuranPageFile
import com.thesunnahrevival.sunnahassistant.utilities.getQuranPagesDir
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

class QuranReaderViewModel(application: Application) : AndroidViewModel(application) {

    private val quranPageRepository = QuranPageRepository.getInstance(getApplication())
    private val bookmarksRepository = BookmarksRepository.getInstance(getApplication())
    private val flagRepository = FlagRepository.getInstance(getApplication())
    private val resourcesRepository = ResourcesRepository.getInstance(getApplication())
    private val resourcesNextActionRepository = ResourcesNextActionRepository.getInstance(getApplication())
    private val surahRepository = SurahRepository.getInstance(getApplication())

    private var _lines = listOf<Line>()
    val lines: List<Line>
        get() = _lines

    private var currentJob: Job? = null
    var hasSeenDownloadFilesDialog = false

    fun getLinesByPageNumber(pageNumber: Int) {
        currentJob?.cancel()
        currentJob = viewModelScope.launch(Dispatchers.IO) {
            repeat(3) { attempt ->
                val result = quranPageRepository.getLinesByPageNumber(pageNumber)
                if (result.isNotEmpty() || attempt == 2) {
                    _lines = result
                    return@launch
                }
                if (attempt < 2) {
                    delay(50)
                }
            }
        }
    }

    suspend fun getLinesByAyahId(ayahId: Int) = quranPageRepository.getLinesByAyahId(ayahId)


    suspend fun downloadQuranPage(pageNumber: Int): QuranPageProfile? {
        val activeProfile = resourcesRepository.getActiveQuranPageProfile()
        val result = quranPageRepository.downloadQuranPage(pageNumber, activeProfile)
        val response = result.response

        if (response?.isSuccessful == true) {
            resourcesRepository.ensureQuranLinesForProfile(result.profile)
            val quranPagesDir = getQuranPagesDir(getApplication(), result.profile)
            if (!quranPagesDir.exists()) {
                quranPagesDir.mkdirs()
            }
            val file = getQuranPageFile(getApplication(), pageNumber, result.profile)

            response.body()?.let { responseBody ->
                FileOutputStream(file).use { output ->
                    responseBody.byteStream().use { input ->
                        input.copyTo(output)
                    }
                }
                return result.profile
            }
        }

        return null
    }

    suspend fun getActiveQuranPageProfile(): QuranPageProfile =
        resourcesRepository.getActiveQuranPageProfile()

    fun getActiveQuranPageProfileFlow() = resourcesRepository.getActiveQuranPageProfileFlow()

    suspend fun isTallUpgradeAvailable() = resourcesRepository.isTallUpgradeAvailable()

    suspend fun isHideTallUpgradePrompt() = resourcesRepository.isHideTallUpgradePrompt()

    suspend fun isHideDownloadFilePrompt() = quranPageRepository.isHideDownloadFilePrompt()

    suspend fun isPageBookmarked(pageNumber: Int) = bookmarksRepository.isPageBookmarked(pageNumber)

    suspend fun togglePageBookmark(pageNumber: Int) = bookmarksRepository.togglePageBookmark(pageNumber)

    suspend fun hasSeenTapTutorial(): Boolean {
        return flagRepository.getIntFlag("has_seen_tap_tutorial") == 1
    }

    suspend fun setHasSeenTapTutorial() {
        flagRepository.setFlag("has_seen_tap_tutorial", 1)
    }

    suspend fun hasSeenLongPressTutorial(): Boolean {
        return flagRepository.getIntFlag("has_seen_long_press_tutorial") == 1
    }

    suspend fun setHasSeenLongPressTutorial() {
        flagRepository.setFlag("has_seen_long_press_tutorial", 1)
    }

    suspend fun getNextAction(page: Int): NextAction? {
        val nextActions = resourcesNextActionRepository.getNextActions(page)
        return nextActions.nextActions.firstOrNull()
    }

    fun isQuranDataPrepopulatedFlow() = resourcesRepository.isQuranDataPrepopulatedFlow()

    suspend fun getSurahByPage(pageNumber: Int) = surahRepository.getSurahByPage(pageNumber)
}
