package com.thesunnahrevival.sunnahassistant.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.thesunnahrevival.sunnahassistant.data.model.entity.Language

@Dao
interface LanguageDao {
    @Query("SELECT count(*) FROM languages")
    suspend fun countLanguages(): Int

    /** Adds all of them or none, and keeps those that are already saved. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissing(languages: List<Language>)
}
