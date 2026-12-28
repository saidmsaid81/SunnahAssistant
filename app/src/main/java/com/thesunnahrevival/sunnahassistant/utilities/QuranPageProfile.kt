package com.thesunnahrevival.sunnahassistant.utilities

import android.content.Context
import android.os.Build
import android.view.WindowManager
import java.io.File

private const val TALL_ASPECT_RATIO_THRESHOLD = 2.05f

enum class QuranPageProfile(
    val flagValue: Int,
    val folderName: String,
    val linesAssetName: String,
    /** Where each word is on the pages. */
    val wordsAssetName: String
) {
    CLASSIC(
        flagValue = 1,
        folderName = "quran_pages",
        linesAssetName = "Lines.json",
        wordsAssetName = "Words.bin"
    ),
    TALL(
        flagValue = 2,
        folderName = "quran_pages_tall",
        linesAssetName = "Lines_tall.json",
        wordsAssetName = "Words_tall.bin"
    );

    companion object {
        fun fromFlagValue(value: Int?): QuranPageProfile? =
            entries.find { it.flagValue == value }
    }
}

fun resolveQuranPageProfile(context: Context): QuranPageProfile {
    val (width, height) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val windowManager = context.getSystemService(WindowManager::class.java)
        val bounds = windowManager?.maximumWindowMetrics?.bounds
        if (bounds != null && bounds.width() > 0 && bounds.height() > 0) {
            bounds.width() to bounds.height()
        } else {
            val dm = context.resources.displayMetrics
            dm.widthPixels to dm.heightPixels
        }
    } else {
        val dm = context.resources.displayMetrics
        dm.widthPixels to dm.heightPixels
    }

    val minDim = minOf(width, height)
    if (minDim <= 0) return QuranPageProfile.CLASSIC
    val portraitRatio = maxOf(width, height).toFloat() / minDim.toFloat()
    return if (portraitRatio >= TALL_ASPECT_RATIO_THRESHOLD) {
        QuranPageProfile.TALL
    } else {
        QuranPageProfile.CLASSIC
    }
}

fun getQuranPagesDir(context: Context, profile: QuranPageProfile): File =
    File(context.filesDir, profile.folderName)

fun getQuranPageFile(context: Context, pageNumber: Int, profile: QuranPageProfile): File =
    File(getQuranPagesDir(context, profile), "$pageNumber.png")

fun hasDownloadedPages(context: Context, profile: QuranPageProfile): Boolean {
    val dir = getQuranPagesDir(context, profile)
    val files = dir.listFiles() ?: return false
    return files.any { it.isFile && it.name.endsWith(".png") }
}

fun isTallUpgradeAvailable(context: Context, activeProfile: QuranPageProfile): Boolean {
    return resolveQuranPageProfile(context) == QuranPageProfile.TALL &&
        activeProfile == QuranPageProfile.CLASSIC &&
        hasDownloadedPages(context, QuranPageProfile.CLASSIC)
}
