package com.thesunnahrevival.sunnahassistant.viewmodels

import com.thesunnahrevival.sunnahassistant.audio.ListeningPlan
import com.thesunnahrevival.sunnahassistant.audio.ListeningSelection
import com.thesunnahrevival.sunnahassistant.audio.QuranIndex
import com.thesunnahrevival.sunnahassistant.audio.Reciter
import com.thesunnahrevival.sunnahassistant.recitation.QuranPageWords
import com.thesunnahrevival.sunnahassistant.recitation.Recitation
import com.thesunnahrevival.sunnahassistant.recitation.RecitationChecks
import com.thesunnahrevival.sunnahassistant.recitation.RecitationMode
import com.thesunnahrevival.sunnahassistant.recitation.RecitationOptions
import com.thesunnahrevival.sunnahassistant.recitation.RecitationProgress
import com.thesunnahrevival.sunnahassistant.recitation.RecitationResult
import com.thesunnahrevival.sunnahassistant.recitation.WordMark
import com.thesunnahrevival.sunnahassistant.recitation.getShown

/** What is played instead of listening. */
internal data class RecitationClip(val mark: WordMark, val isWholeAyah: Boolean)

/** What [RecitationViewModel] knows. The user sees it as a [RecitationUiState]. */
internal data class RecitationState(
    val sheet: RecitationSheet? = null,
    /** Where the arrow in [sheet] goes to. */
    val previousSheet: RecitationSheet? = null,
    val isMicrophoneBlocked: Boolean = false,
    val options: RecitationOptions = RecitationOptions(),
    val hasAgreedToChecks: Boolean = false,
    /** Chosen when the user agrees. */
    val optionsToAgreeTo: RecitationOptions? = null,
    val availableChecks: RecitationChecks = RecitationChecks(),
    /** What was on when the sheet was opened, and is no longer available. */
    val removedChecks: RecitationChecks = RecitationChecks(),
    val index: QuranIndex? = null,
    val selection: ListeningSelection? = null,
    val plan: ListeningPlan? = null,
    val isRepeating: Boolean = false,
    val reciter: Reciter = Reciter.DEFAULT,
    val recitation: Recitation? = null,
    val words: QuranPageWords? = null,
    /** False when the app is in the background. */
    val isVisible: Boolean = true,
    val isPaused: Boolean = false,
    val isMicrophoneBusy: Boolean = false,
    val isWaiting: Boolean = false,
    val isFinished: Boolean = false,
    /** While the ayahs to check are recited again, it is the one from before. */
    val result: RecitationResult? = null,
    /** What was on when the user finished. */
    val finishedChecks: RecitationChecks = RecitationChecks(),
    val clip: RecitationClip? = null,
    val lastClip: RecitationClip? = null,
    val openMark: WordMark? = null,
    /** Where a replay starts, until the first word is heard. */
    val replayPage: Int? = null,
    /** The words of each ayah with a word to check, by the id of the ayah. */
    val wordTexts: Map<Int, List<String>> = emptyMap()
) {
    val isReciting: Boolean get() = recitation != null && !isFinished

    val isListening: Boolean get() = isReciting && isVisible && !isPaused && sheet == null && clip == null

    val pointsOutWords: Boolean
        get() = options.pointsOutWords || recitation?.setup?.mode == RecitationMode.HIFDH

    /** The words that the user can open now. */
    fun getMarks(progress: RecitationProgress?): List<WordMark> = when {
        !pointsOutWords -> emptyList()
        isFinished -> result?.marks.orEmpty().getShown(checks)
        else -> progress?.marks.orEmpty().getShown(checks)
    }

    val checks: RecitationChecks
        get() = options.checks
}
