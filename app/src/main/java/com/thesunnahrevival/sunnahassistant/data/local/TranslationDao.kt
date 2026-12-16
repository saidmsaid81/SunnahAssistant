package com.thesunnahrevival.sunnahassistant.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.thesunnahrevival.sunnahassistant.data.model.entity.Translation
import kotlinx.coroutines.flow.Flow

@Dao
interface TranslationDao {
    @Query("SELECT count(*) FROM translations")
    suspend fun countTranslations(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(translation: Translation)

    @Query("SELECT * FROM translations ORDER BY name")
    fun getTranslations(): Flow<List<Translation>>

    @Query("SELECT * FROM translations ORDER BY name")
    suspend fun getTranslationsList(): List<Translation>

    @Update
    suspend fun updateTranslation(translation: Translation)

    @Query("UPDATE translations SET installed_version = :version WHERE id = :translationId")
    suspend fun updateInstalledVersion(translationId: Int, version: Long)

    @Query("UPDATE translations SET source_version = :sourceVersion WHERE id = :translationId")
    suspend fun updateSourceVersion(translationId: Int, sourceVersion: String?)
}
