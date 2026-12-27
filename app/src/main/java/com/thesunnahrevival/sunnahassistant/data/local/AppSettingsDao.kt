package com.thesunnahrevival.sunnahassistant.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import kotlinx.coroutines.flow.Flow

@Dao
interface AppSettingsDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSettings(settings: AppSettings)

    @Query("SELECT * FROM app_settings WHERE id = 1")
    fun getSettings(): Flow<AppSettings?>

    @Query("SELECT * FROM app_settings WHERE id = 1")
    fun getSettingsValue(): AppSettings?

    @Update
    suspend fun updateSettings(settings: AppSettings)

    /** Returns what is saved afterwards, or null if there are no settings yet. */
    @Transaction
    suspend fun changeSettings(change: (AppSettings) -> AppSettings): AppSettings? {
        val changedSettings = change(getSettingsValue() ?: return null)
        updateSettings(changedSettings)
        return changedSettings
    }

    @Query("UPDATE app_settings SET hideDownloadFilePrompt = :value WHERE id = 1")
    suspend fun updateHideDownloadFilePrompt(value: Boolean)

    @Query("SELECT hideDownloadFilePrompt FROM app_settings WHERE id = 1 ")
    suspend fun isHideDownloadFilePrompt(): Boolean
}
