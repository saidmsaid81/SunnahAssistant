package com.thesunnahrevival.sunnahassistant.recitation

import androidx.compose.runtime.Immutable
import com.thesunnahrevival.sunnahassistant.data.repositories.FlagRepository

/** What the user chose for all recitations. */
@Immutable
data class RecitationOptions(
    /** How the user recited, or wanted to, the last time. */
    val mode: RecitationMode = RecitationMode.READ,
    /** In [RecitationMode.READ]. Words are always pointed out in [RecitationMode.HIFDH]. */
    val pointsOutWords: Boolean = true,
    val alert: RecitationAlert = RecitationAlert.VIBRATION,
    val hasSimilarLetters: Boolean = false,
    val hasHarakat: Boolean = false
) {
    val checks: RecitationChecks get() = RecitationChecks(hasSimilarLetters, hasHarakat)

    fun isOn(check: RecitationCheck): Boolean = checks.isOn(check)

    /** [RecitationCheck.WORDS] cannot be turned off. */
    fun with(check: RecitationCheck, isOn: Boolean): RecitationOptions = when (check) {
        RecitationCheck.WORDS -> this
        RecitationCheck.SIMILAR_LETTERS -> copy(hasSimilarLetters = isOn)
        RecitationCheck.HARAKAT -> copy(hasHarakat = isOn)
    }
}

class RecitationOptionsRepository(private val flagRepository: FlagRepository) {

    suspend fun getOptions() = RecitationOptions(
        mode = if (flagRepository.getIntFlag(HIFDH_FLAG) == ON) RecitationMode.HIFDH else RecitationMode.READ,
        pointsOutWords = flagRepository.getIntFlag(POINTS_OUT_FLAG) != OFF,
        alert = RecitationAlert.ofCode(flagRepository.getIntFlag(ALERT_FLAG)),
        hasSimilarLetters = flagRepository.getIntFlag(SIMILAR_LETTERS_FLAG) == ON,
        hasHarakat = flagRepository.getIntFlag(HARAKAT_FLAG) == ON
    )

    suspend fun save(options: RecitationOptions) {
        flagRepository.setFlag(HIFDH_FLAG, (options.mode == RecitationMode.HIFDH).toFlag())
        flagRepository.setFlag(POINTS_OUT_FLAG, options.pointsOutWords.toFlag())
        flagRepository.setFlag(ALERT_FLAG, options.alert.code)
        flagRepository.setFlag(SIMILAR_LETTERS_FLAG, options.hasSimilarLetters.toFlag())
        flagRepository.setFlag(HARAKAT_FLAG, options.hasHarakat.toFlag())
    }

    /** Whether the user knows that the checks can be wrong. */
    suspend fun hasAgreedToChecks(): Boolean = flagRepository.getIntFlag(AGREED_FLAG) == ON

    suspend fun agreeToChecks() = flagRepository.setFlag(AGREED_FLAG, ON)

    private fun Boolean.toFlag() = if (this) ON else OFF

    private companion object {
        const val HIFDH_FLAG = "recite_hifdh_is_chosen"
        const val POINTS_OUT_FLAG = "recite_points_out_words"
        const val ALERT_FLAG = "recite_alert"
        const val SIMILAR_LETTERS_FLAG = "recite_similar_letters"
        const val HARAKAT_FLAG = "recite_harakat"
        const val AGREED_FLAG = "recite_agreed_to_checks"
        const val OFF = 0
        const val ON = 1
    }
}
