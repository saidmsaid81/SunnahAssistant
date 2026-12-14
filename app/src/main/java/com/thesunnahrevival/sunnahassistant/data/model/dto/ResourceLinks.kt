package com.thesunnahrevival.sunnahassistant.data.model.dto

data class ResourceLinks(
    val translationLink: String,
    val adhkaarLink: String,
    val quranZipFileLink: String,
    val quranPagesLink: String,
    val quranTallZipFileLink: String? = null,
    val quranTallPagesLink: String? = null
)