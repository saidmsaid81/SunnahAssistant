package com.thesunnahrevival.sunnahassistant.data.repositories

import android.content.Context
import androidx.paging.PagingSource
import com.prof18.rssparser.RssParser
import com.thesunnahrevival.sunnahassistant.data.local.DailyHadithDao
import com.thesunnahrevival.sunnahassistant.data.local.SunnahAssistantDatabase
import com.thesunnahrevival.sunnahassistant.data.model.entity.DailyHadith
import com.thesunnahrevival.sunnahassistant.utilities.THE_SUNNAH_REVIVAL_RSS_FEED
import com.thesunnahrevival.sunnahassistant.utilities.today
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format.DateTimeComponents
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime

class DailyHadithRepository private constructor(private val applicationContext: Context) {

    private val mDailyHadithDao: DailyHadithDao
        get() = SunnahAssistantDatabase.getInstance(applicationContext).dailyHadithDao()

    fun getDailyHadithFromTheSunnahRevivalBlog(): PagingSource<Int, DailyHadith> {
        return mDailyHadithDao.getDailyHadithList()
    }

    suspend fun fetchDailyHadith(): DailyHadithFetchingStatus {
        try {
            if (!mDailyHadithDao.isTodaysHadithLoaded(today().toHadithId())) {
                val rssParser = RssParser()
                val items =
                    rssParser.getRssChannel(THE_SUNNAH_REVIVAL_RSS_FEED).items
                val dailyHadithList =
                    items.filter { it.title != null && it.content != null && it.pubDate != null }
                        .map {
                            val publishDate = DateTimeComponents.Formats.RFC_1123.parse(it.pubDate!!)
                                .toInstantUsingOffset()
                            DailyHadith(
                                id = publishDate.toLocalDateTime(TimeZone.currentSystemDefault()).date.toHadithId(),
                                title = it.title!!,
                                pubDateMilliseconds = publishDate.toEpochMilliseconds(),
                                content = it.content!!
                            )
                        }
                mDailyHadithDao.insertDailyHadithList(dailyHadithList)
            }

            return DailyHadithFetchingStatus.SUCCESSFUL
        } catch (exception: Exception) {
            exception.printStackTrace()
            return DailyHadithFetchingStatus.FAILED
        }
    }

    /** 20261227 for 27 December 2026. */
    private fun LocalDate.toHadithId(): Long = year * 10_000L + month.number * 100 + day

    companion object {
        @Volatile
        private var INSTANCE: DailyHadithRepository? = null

        @JvmStatic
        fun getInstance(context: Context): DailyHadithRepository =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildRepository(context).also { INSTANCE = it }
            }

        private fun buildRepository(context: Context) =
            DailyHadithRepository(context.applicationContext)
    }

    enum class DailyHadithFetchingStatus {
        SUCCESSFUL, FAILED
    }
}