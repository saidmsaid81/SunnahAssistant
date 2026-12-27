package com.thesunnahrevival.sunnahassistant.data.repositories

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

interface FlagRepository {

    suspend fun setFlag(key: String, value: Long)

    suspend fun setFlag(key: String, value: Int)

    suspend fun getLongFlag(key: String): Long?

    suspend fun getIntFlag(key: String): Int?

    fun getLongFlagFlow(key: String): Flow<Long?>

    fun getIntFlagFlow(key: String): Flow<Int?>

    suspend fun clearLongFlag(key: String)

    suspend fun clearIntFlag(key: String)

    suspend fun clearFlagsMatching(regex: Regex)

    companion object {
        @Volatile
        private var instance: FlagRepository? = null

        fun getInstance(context: Context): FlagRepository =
            instance ?: synchronized(this) {
                instance ?: DefaultFlagRepository(context.applicationContext).also { instance = it }
            }
    }
}

private class DefaultFlagRepository(
    private val applicationContext: Context
) : FlagRepository {

    private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "flags")

    override suspend fun setFlag(key: String, value: Long) {
        val flagKey = longPreferencesKey(key)
        applicationContext.dataStore.edit { flags ->
            flags[flagKey] = value
        }
    }

    override suspend fun getLongFlag(key: String): Long? {
        val flagKey = longPreferencesKey(key)
        return applicationContext.dataStore.data
            .map { flag -> flag[flagKey] }
            .first()
    }

    override suspend fun clearLongFlag(key: String) {
        val flagKey = longPreferencesKey(key)
        applicationContext.dataStore.edit { flags ->
            flags.remove(flagKey)
        }
    }

    override fun getLongFlagFlow(key: String): Flow<Long?> {
        val flagKey = longPreferencesKey(key)
        return applicationContext.dataStore.data
            .map { flag -> flag[flagKey] }
    }

    override suspend fun setFlag(key: String, value: Int) {
        val flagKey = intPreferencesKey(key)
        applicationContext.dataStore.edit { flags ->
            flags[flagKey] = value
        }
    }

    override suspend fun getIntFlag(key: String): Int? {
        val flagKey = intPreferencesKey(key)
        return applicationContext.dataStore.data
            .map { flag -> flag[flagKey] }
            .first()
    }

    override fun getIntFlagFlow(key: String): Flow<Int?> {
        val flagKey = intPreferencesKey(key)
        return applicationContext.dataStore.data
            .map { flag -> flag[flagKey] }
    }


    override suspend fun clearIntFlag(key: String) {
        val flagKey = intPreferencesKey(key)
        applicationContext.dataStore.edit { flags ->
            flags.remove(flagKey)
        }
    }

    override suspend fun clearFlagsMatching(regex: Regex) {
        applicationContext.dataStore.edit { flags ->
            val keysToRemove = flags.asMap().keys.filter { regex.matches(it.name) }
            keysToRemove.forEach { key ->
                flags.remove(key)
            }
        }
    }
}
