package com.thesunnahrevival.sunnahassistant.data.repositories

import com.thesunnahrevival.sunnahassistant.data.model.dto.QuranFeature
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val INTRO_KEY = "listen-and-recite-intro"
private const val SEEN = 1
private const val MAX_TIP_VIEWS = 3

/**
 * Remembers which new features the user has been told about. It works in [applicationScope], because
 * a screen often closes at the same moment.
 */
class NewFeatureGuide(
    private val flagRepository: FlagRepository,
    private val applicationScope: CoroutineScope
) {
    /** Known before the flag has been saved. */
    private val isIntroSeen = MutableStateFlow(false)

    private val tipMutex = Mutex()

    /** True for everyone who has not seen the intro, so also before the first setup. */
    val isIntroDue: Flow<Boolean> = combine(
        flagRepository.getIntFlagFlow(INTRO_KEY),
        isIntroSeen
    ) { flag, isSeen -> flag != SEEN && !isSeen }.distinctUntilChanged()

    fun setIntroSeen() {
        isIntroSeen.value = true
        applicationScope.launch { flagRepository.setFlag(INTRO_KEY, SEEN) }
    }

    /** The next feature to point at in the reader. One that is ignored a few times is left out. */
    suspend fun getDueTip(): QuranFeature? =
        QuranFeature.entries.firstOrNull { getTipViews(it) < MAX_TIP_VIEWS }

    fun onTipShown(feature: QuranFeature) {
        updateTipViews(feature) { it + 1 }
    }

    /** The user has closed the tip, or has opened the feature. */
    fun finishTip(feature: QuranFeature) {
        updateTipViews(feature) { MAX_TIP_VIEWS }
    }

    private fun updateTipViews(feature: QuranFeature, getNewViews: (views: Int) -> Int) {
        applicationScope.launch {
            tipMutex.withLock {
                flagRepository.setFlag(feature.tipKey, getNewViews(getTipViews(feature)))
            }
        }
    }

    private suspend fun getTipViews(feature: QuranFeature) =
        flagRepository.getIntFlag(feature.tipKey) ?: 0

    private val QuranFeature.tipKey: String
        get() = when (this) {
            QuranFeature.LISTEN -> "listen-tip-views"
            QuranFeature.RECITE -> "recite-tip-views"
        }
}
