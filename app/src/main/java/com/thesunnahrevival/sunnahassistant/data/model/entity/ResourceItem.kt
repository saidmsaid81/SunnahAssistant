package com.thesunnahrevival.sunnahassistant.data.model.entity

import android.os.Parcelable
import com.thesunnahrevival.sunnahassistant.data.model.dto.AppDestination
import kotlinx.parcelize.Parcelize

@Parcelize
data class ResourceItem(
    val id: Int,
    val titleResourceKey: Int,
    val descriptionResourceKey: Int,
    val destination: AppDestination
) : Parcelable