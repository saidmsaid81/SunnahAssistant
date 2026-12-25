package com.thesunnahrevival.sunnahassistant.data.model.dto

data class Tip(
    val id: Int,
    val title: String,
    val icon: Int?,
    val infoLink: String = "",
    val launchFragment: Int? = null,
    val toDoId: Int? = null
)