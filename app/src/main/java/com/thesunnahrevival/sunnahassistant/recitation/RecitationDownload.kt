package com.thesunnahrevival.sunnahassistant.recitation

import kotlinx.coroutines.flow.StateFlow

/** The files that the engine needs. They are downloaded once, also while the app is closed. */
interface RecitationDownload {

    val state: StateFlow<RecitationDownloadState>

    suspend fun isDone(): Boolean

    /** Whether some of it is on the phone, because the user did not cancel it. */
    suspend fun isStarted(): Boolean

    /** Goes on with what is already on the phone. */
    fun start()

    /** Also deletes what is already on the phone. */
    fun cancel()

    /** Does the work in the background. */
    suspend fun run(): Result

    enum class Result {
        DONE, FAILED,

        /** There is no internet. It has to run again later. */
        WAITING,

        /** Everything was there already, or the user cancelled it. */
        NOTHING_TO_DO
    }
}

sealed interface RecitationDownloadState {

    data object NotStarted : RecitationDownloadState

    /** [bytes] includes the files that were already on the phone. */
    data class Running(
        val bytes: Long,
        val totalBytes: Long,
        val isWaitingForInternet: Boolean = false
    ) : RecitationDownloadState {

        /** From 0 to 1. */
        val progress: Float get() = bytes.toFloat() / totalBytes

        val megabytes: Int get() = (bytes / BYTES_IN_MEGABYTE).toInt()

        val totalMegabytes: Int get() = ((totalBytes + BYTES_IN_MEGABYTE / 2) / BYTES_IN_MEGABYTE).toInt()
    }

    data class Failed(val problem: Problem) : RecitationDownloadState

    data object Done : RecitationDownloadState

    enum class Problem { CONNECTION, NO_SPACE, OTHER }

    private companion object {
        const val BYTES_IN_MEGABYTE = 1_000_000L
    }
}
