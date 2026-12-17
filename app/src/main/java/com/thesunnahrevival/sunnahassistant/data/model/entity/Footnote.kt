package com.thesunnahrevival.sunnahassistant.data.model.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "footnotes",
    indices = [Index(value = ["ayah_translation_id"])],
    foreignKeys = [ForeignKey(
        entity = AyahTranslation::class,
        parentColumns = arrayOf("id"),
        childColumns = arrayOf("ayah_translation_id")
    )]
)
data class Footnote(
    @PrimaryKey val id: Int = 0,
    @ColumnInfo(name = "ayah_translation_id") val ayahTranslationId: Int,
    val number: Int,
    val text: String
)