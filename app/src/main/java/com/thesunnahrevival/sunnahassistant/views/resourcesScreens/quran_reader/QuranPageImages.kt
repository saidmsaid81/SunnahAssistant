package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.asImageBitmap
import com.thesunnahrevival.sunnahassistant.utilities.QuranPageProfile
import com.thesunnahrevival.sunnahassistant.utilities.getQuranPageFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

private const val MAX_CACHED_PAGES = 5

/** Reads the downloaded pages of a [profile], and keeps the last few in memory. */
class QuranPageImages(private val appContext: Context, profile: QuranPageProfile) {

    private val cache = LruCache<String, QuranPageImage>(MAX_CACHED_PAGES)

    var profile = profile
        private set

    fun switchTo(newProfile: QuranPageProfile) {
        profile = newProfile
        cache.evictAll()
    }

    suspend fun load(pageNumber: Int): QuranPageLoadResult {
        val pageProfile = profile
        val cacheKey = "${pageProfile.name}_$pageNumber"
        cache.get(cacheKey)?.let { return QuranPageLoadResult.Loaded(it) }

        return withContext(Dispatchers.IO) {
            val image = decode(pageNumber, pageProfile)
                ?: return@withContext QuranPageLoadResult.NotFound
            ensureActive()
            cache.put(cacheKey, image)
            QuranPageLoadResult.Loaded(image)
        }
    }

    private fun decode(pageNumber: Int, pageProfile: QuranPageProfile): QuranPageImage? {
        val file = getQuranPageFile(appContext, pageNumber, pageProfile)
        if (!file.exists()) return null
        val options = BitmapFactory.Options().apply { inScaled = false }
        val bitmap = BitmapFactory.decodeFile(file.absolutePath, options) ?: return null
        return QuranPageImage(
            bitmap = bitmap.asImageBitmap(),
            originalWidth = bitmap.width,
            originalHeight = bitmap.height
        )
    }
}
