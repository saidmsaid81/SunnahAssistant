package com.thesunnahrevival.sunnahassistant.data.model.dto

import com.thesunnahrevival.sunnahassistant.BuildConfig

data class ResourceLinks(
    val translationLink: String,
    val adhkaarLink: String,
    val quranZipFileLink: String,
    val quranPagesLink: String,
    val quranTallZipFileLink: String? = null,
    val quranTallPagesLink: String? = null
) {
    fun forCurrentBuild(): ResourceLinks {
        if (!BuildConfig.DEBUG) return this
        fun String.toDevelop() = replace("/refs/heads/main/", "/refs/heads/develop/")
        return copy(
            translationLink = translationLink.toDevelop(),
            adhkaarLink = adhkaarLink.toDevelop(),
            quranZipFileLink = quranZipFileLink.toDevelop(),
            quranPagesLink = quranPagesLink.toDevelop(),
            quranTallZipFileLink = quranTallZipFileLink?.toDevelop(),
            quranTallPagesLink = quranTallPagesLink?.toDevelop()
        )
    }
}