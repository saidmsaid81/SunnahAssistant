package com.thesunnahrevival.sunnahassistant.data.repositories

import com.thesunnahrevival.sunnahassistant.data.model.dto.GeocodingData
import com.thesunnahrevival.sunnahassistant.data.remote.GeocodingInterface
import com.thesunnahrevival.sunnahassistant.data.repositories.LocationSearchResult.Failure
import com.thesunnahrevival.sunnahassistant.data.repositories.LocationSearchResult.Found
import com.thesunnahrevival.sunnahassistant.utilities.NetworkManager
import com.thesunnahrevival.sunnahassistant.utilities.RETRY_AFTER_KEY
import retrofit2.Response
import java.io.IOException
import kotlin.math.roundToLong

// At the time of writing only 15 requests were allowed per hour. Check the backend code here:
// https://github.com/saidmsaid81/Sunnah-Assistant-Api-Backend
private const val ONE_HOUR_MILLIS = 60 * 60 * 1000L

interface LocationRepository {

    /** Finds the coordinates of [address], with its name in [language]. */
    suspend fun findLocation(address: String, language: String): LocationSearchResult
}

sealed interface LocationSearchResult {

    data class Found(
        val formattedAddress: String,
        val latitude: Float,
        val longitude: Float
    ) : LocationSearchResult

    sealed interface Failure : LocationSearchResult {
        data object EmptyAddress : Failure
        data object NoConnection : Failure
        data object NotFound : Failure

        /** The server answered, but its own search failed. */
        data object SearchFailed : Failure
        data object RequestRefused : Failure
        data object AppOutdated : Failure
        data class TooManyRequests(val retryTimeMillis: Long) : Failure
    }
}

class DefaultLocationRepository(
    private val geocodingApi: GeocodingInterface,
    private val flagRepository: FlagRepository,
    private val networkManager: NetworkManager
) : LocationRepository {

    override suspend fun findLocation(address: String, language: String): LocationSearchResult {
        if (address.isBlank()) return Failure.EmptyAddress
        if (networkManager.isOffline) return Failure.NoConnection

        val retryTimeMillis = flagRepository.getLongFlag(RETRY_AFTER_KEY) ?: 0
        if (System.currentTimeMillis() < retryTimeMillis) {
            return Failure.TooManyRequests(retryTimeMillis)
        }
        return try {
            toResult(geocodingApi.getGeocodingData(address, language))
        } catch (_: IOException) {
            Failure.NoConnection
        }
    }

    private suspend fun toResult(response: Response<GeocodingData?>): LocationSearchResult {
        val data = response.body()
        val location = data?.results?.firstOrNull()
        return when {
            response.code() in listOf(401, 404, 500) -> Failure.RequestRefused
            response.code() == 429 -> Failure.TooManyRequests(getRetryTime(response))
            response.code() == 426 -> Failure.AppOutdated
            location != null -> Found(
                formattedAddress = location.formattedAddress,
                latitude = location.geometry.location.lat,
                longitude = location.geometry.location.lng
            )
            data == null -> Failure.NoConnection
            data.status == "ZERO_RESULTS" -> Failure.NotFound
            else -> Failure.SearchFailed
        }
    }

    /** Remembers the time if the server gave one, so that it is not asked again before then. */
    private suspend fun getRetryTime(response: Response<*>): Long {
        val retryAfterSeconds = response.headers()["Retry-After"]
            ?: return System.currentTimeMillis() + ONE_HOUR_MILLIS
        val delayMillis = retryAfterSeconds.toFloatOrNull()?.times(1000)?.roundToLong() ?: ONE_HOUR_MILLIS
        val retryTimeMillis = System.currentTimeMillis() + delayMillis
        flagRepository.setFlag(RETRY_AFTER_KEY, retryTimeMillis)
        return retryTimeMillis
    }
}
