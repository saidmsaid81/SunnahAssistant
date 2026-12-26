package com.thesunnahrevival.sunnahassistant.data.model.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.PrimaryKey
import java.io.Serializable
import java.util.Locale

@Entity(tableName = "surahs")
data class Surah(
    @PrimaryKey val id: Int,

    @ColumnInfo(name = "arabic_name")
    val arabicName: String,

    @ColumnInfo(name = "transliterated_name")
    val transliteratedName: String,

    @ColumnInfo(name = "is_makki")
    val isMakki: Boolean,

    @ColumnInfo(name = "verse_count")
    val verseCount: Int,

    @ColumnInfo(name = "start_page")
    val startPage: Int,

    @Ignore
    var pinOrder: Int? = null
) : Serializable {
    constructor(
            id: Int,
            arabicName: String,
            transliteratedName: String,
            isMakki: Boolean,
            verseCount: Int,
            startPage: Int
    ) : this(id, arabicName, transliteratedName, isMakki, verseCount, startPage, null)

    fun getLocalizedName(locale: Locale): String =
        if (locale.language.equals("ar", ignoreCase = true)) arabicName else transliteratedName
}
