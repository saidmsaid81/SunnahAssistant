package com.thesunnahrevival.sunnahassistant.data.repositories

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
private const val READER_TOUR_KEY = "quran-reader-tour-views"
private const val MAX_TOUR_VIEWS = 3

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

    private val tourMutex = Mutex()

    /** True for everyone who has not seen the intro, so also before the first setup. */
    val isIntroDue: Flow<Boolean> = combine(
        flagRepository.getIntFlagFlow(INTRO_KEY),
        isIntroSeen
    ) { flag, isSeen -> flag != SEEN && !isSeen }.distinctUntilChanged()

    fun setIntroSeen() {
        isIntroSeen.value = true
        applicationScope.launch { flagRepository.setFlag(INTRO_KEY, SEEN) }
    }

    /** A tour that is ignored a few times is not offered again. */
    suspend fun isReaderTourDue(): Boolean = getReaderTourViews() < MAX_TOUR_VIEWS

    fun onReaderTourShown() = updateReaderTourViews { it + 1 }

    /** The user has seen all of the tour, or has closed it. */
    fun finishReaderTour() = updateReaderTourViews { MAX_TOUR_VIEWS }

    private fun updateReaderTourViews(getNewViews: (views: Int) -> Int) {
        applicationScope.launch {
            tourMutex.withLock {
                flagRepository.setFlag(READER_TOUR_KEY, getNewViews(getReaderTourViews()))
            }
        }
    }

    private suspend fun getReaderTourViews() = flagRepository.getIntFlag(READER_TOUR_KEY) ?: 0
}
