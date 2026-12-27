package com.thesunnahrevival.sunnahassistant.viewmodels

import android.net.NetworkCapabilities
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thesunnahrevival.sunnahassistant.data.repositories.DownloadFileRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.FlagRepository
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesRepository
import com.thesunnahrevival.sunnahassistant.utilities.DownloadManager.Cancelled
import com.thesunnahrevival.sunnahassistant.utilities.DownloadManager.Completed
import com.thesunnahrevival.sunnahassistant.utilities.DownloadManager.Error
import com.thesunnahrevival.sunnahassistant.utilities.DownloadManager.NetworkError
import com.thesunnahrevival.sunnahassistant.utilities.DownloadManager.NotInitiated
import com.thesunnahrevival.sunnahassistant.utilities.NOTIFICATION_PERMISSION_REQUESTS_COUNT_KEY
import com.thesunnahrevival.sunnahassistant.utilities.NetworkManager
import com.thesunnahrevival.sunnahassistant.viewmodels.state.DownloadCancelledState
import com.thesunnahrevival.sunnahassistant.viewmodels.state.DownloadCompleteState
import com.thesunnahrevival.sunnahassistant.viewmodels.state.DownloadErrorState
import com.thesunnahrevival.sunnahassistant.viewmodels.state.DownloadInProgressState
import com.thesunnahrevival.sunnahassistant.viewmodels.state.DownloadNetworkErrorState
import com.thesunnahrevival.sunnahassistant.viewmodels.state.DownloadPromptState
import com.thesunnahrevival.sunnahassistant.viewmodels.state.DownloadUIState
import com.thesunnahrevival.sunnahassistant.workers.QuranDownloader
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DownloadFileViewModel(
    private val quranDownloader: QuranDownloader,
    private val downloadFileRepository: DownloadFileRepository,
    private val flagRepository: FlagRepository,
    private val resourcesRepository: ResourcesRepository,
    networkManager: NetworkManager,
    private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    val networkCapabilities: StateFlow<NetworkCapabilities?> = networkManager.networkCapabilitiesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )
    val downloadUIState: StateFlow<DownloadUIState> =
        quranDownloader.progress.map { downloadProgress ->
            when (downloadProgress) {
                NotInitiated -> DownloadPromptState

                Completed -> DownloadCompleteState

                Cancelled -> DownloadCancelledState

                Error -> DownloadErrorState

                NetworkError -> DownloadNetworkErrorState

                else -> DownloadInProgressState(downloadProgress)
            }
        }.stateIn(
            scope = viewModelScope,
            // Forgets the last state, so that a sheet never opens on the end of an earlier download.
            started = SharingStarted.WhileSubscribed(5000, replayExpirationMillis = 0),
            initialValue = DownloadInProgressState(NotInitiated)
        )

    var openSheet by mutableStateOf<DownloadSheet?>(null)
        private set

    /** Does nothing while a sheet is open. Returns whether it opened. */
    fun openSheet(sheet: DownloadSheet): Boolean {
        if (openSheet != null) return false
        resetDownloadStateIfTerminal()
        openSheet = sheet
        return true
    }

    /** From here on the sheet follows the download, and must not start it again. */
    fun onStartedAtOnce() {
        openSheet = DownloadSheet.OFFER
    }

    fun closeSheet() {
        resetDownloadStateIfTerminal()
        openSheet = null
    }

    fun disableDownloadFilesPrompt() {
        viewModelScope.launch(ioDispatcher) {
            downloadFileRepository.updateHideDownloadFilePrompt(true)
        }
    }

    fun enableDownloadFilesPrompt() {
        viewModelScope.launch(ioDispatcher) {
            downloadFileRepository.updateHideDownloadFilePrompt(false)
        }
    }

    fun disableTallUpgradePrompt() {
        viewModelScope.launch(ioDispatcher) {
            resourcesRepository.setHideTallUpgradePrompt(true)
        }
    }

    fun enableTallUpgradePrompt() {
        viewModelScope.launch(ioDispatcher) {
            resourcesRepository.setHideTallUpgradePrompt(false)
        }
    }

    private fun resetDownloadStateIfTerminal() {
        when (quranDownloader.latestProgress) {
            Completed, Cancelled, Error, NetworkError -> quranDownloader.resetToNotInitiated()
            else -> Unit
        }
    }

    fun downloadQuranFiles() = quranDownloader.start()

    fun cancelDownload() = quranDownloader.cancel()

    fun incrementNotificationRequestCount() {
        viewModelScope.launch(ioDispatcher) {
            val notificationPermissionRequestCount =
                flagRepository.getLongFlag(NOTIFICATION_PERMISSION_REQUESTS_COUNT_KEY) ?: 0
            if (notificationPermissionRequestCount != -1L) {
                flagRepository.setFlag(
                    NOTIFICATION_PERMISSION_REQUESTS_COUNT_KEY,
                    (notificationPermissionRequestCount + 1)
                )
            }
        }
    }
}

enum class DownloadSheet { OFFER, OFFER_TALL_UPGRADE, START_AT_ONCE }
