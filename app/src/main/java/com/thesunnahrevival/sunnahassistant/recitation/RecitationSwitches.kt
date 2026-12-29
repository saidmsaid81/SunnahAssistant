package com.thesunnahrevival.sunnahassistant.recitation

import com.thesunnahrevival.sunnahassistant.data.repositories.FlagRepository
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

data class RecitationAvailability(val isOn: Boolean, val checks: RecitationChecks)

/**
 * A small file on our server can turn off Recite or one of its checks, when it makes too many mistakes. It has a
 * line for each, such as "harakat=off". Until it is read for the first time, everything is on.
 */
class RecitationSwitches(
    private val flagRepository: FlagRepository,
    private val download: RecitationDownload,
    /** How long to wait before the file is read again. */
    private val interval: Duration,
    /** Gives null when the file cannot be reached. */
    private val loadFile: suspend () -> String?
) {

    val availability: Flow<RecitationAvailability> = combine(
        isOn(RECITE), isOn(SIMILAR_LETTERS), isOn(HARAKAT)
    ) { isReciteOn, hasSimilarLetters, hasHarakat ->
        RecitationAvailability(isReciteOn, RecitationChecks(hasSimilarLetters, hasHarakat))
    }

    /** Who has used it still sees it when it is off, and is told that when they open it. */
    val isShown: Flow<Boolean> = availability.map { it.isOn || download.isStarted() }

    private fun isOn(name: String): Flow<Boolean> = flagRepository.getIntFlagFlow(getFlag(name)).map { it != OFF }

    /** Reads the file when [interval] has passed. What it said before stays when it cannot be read. */
    suspend fun refresh() {
        val now = Clock.System.now()
        val readAt = flagRepository.getLongFlag(READ_AT_FLAG)?.let(Instant::fromEpochMilliseconds)
        if (readAt != null && now - readAt in Duration.ZERO..<interval) return

        val lines = loadFile()?.lowercase()?.lines()?.map { it.filterNot(Char::isWhitespace) } ?: return
        for (name in listOf(RECITE, SIMILAR_LETTERS, HARAKAT)) {
            if ("$name=on" in lines) flagRepository.setFlag(getFlag(name), ON)
            if ("$name=off" in lines) flagRepository.setFlag(getFlag(name), OFF)
        }
        flagRepository.setFlag(READ_AT_FLAG, now.toEpochMilliseconds())
    }

    private fun getFlag(name: String) = "recite_switch_$name"

    companion object {
        const val URL = "https://raw.githubusercontent.com/saidmsaid81/Sunnah-Assistant-Resources/main/tilawa/switches.txt"

        private const val RECITE = "recite"
        private const val SIMILAR_LETTERS = "similar_letters"
        private const val HARAKAT = "harakat"
        private const val READ_AT_FLAG = "recite_switches_read_at"
        private const val OFF = 0
        private const val ON = 1
    }
}
