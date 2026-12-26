package com.thesunnahrevival.sunnahassistant.data.model.dto

data class Tip(
    val id: Int,
    val title: String,
    val icon: Int?,
    val infoLink: String = "",
    /** Where the setup button goes. */
    val destination: AppDestination? = null,
    val toDoId: Int? = null
)
