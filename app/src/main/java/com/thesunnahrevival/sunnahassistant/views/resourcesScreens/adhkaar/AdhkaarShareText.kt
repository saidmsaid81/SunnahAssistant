package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.adhkaar

import android.content.Context
import android.content.Intent
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.utilities.formatNumber
import com.thesunnahrevival.sunnahassistant.utilities.getLocale
import com.thesunnahrevival.sunnahassistant.utilities.getSunnahAssistantAppLink
import com.thesunnahrevival.sunnahassistant.viewmodels.AdhkaarViewModel.AdhkaarDisplayGroup
import com.thesunnahrevival.sunnahassistant.viewmodels.AdhkaarViewModel.AdhkaarDisplayItem

/** The number of times that all [items] are said, or null when they differ. */
internal fun getSharedFrequency(items: List<AdhkaarDisplayItem>): String? =
    items.map { item -> extractTimesFromText(item.englishText) }.distinct().singleOrNull()

/** [times] is left out when it is empty. */
internal fun getGroupShareText(
    chapterName: String,
    times: String,
    group: AdhkaarDisplayGroup,
    referenceLabel: String
): String {
    val content = group.items.joinToString("\n\n\n") { item ->
        listOfNotNull(item.arabicText, item.englishText)
            .filter { text -> text.isNotBlank() }
            .joinToString("\n\n")
    }.trim()
    val title = if (times.isBlank()) chapterName else "$chapterName ($times)"

    return "$title\n\n$content\n\n$referenceLabel: ${group.reference.orEmpty()}"
}

internal fun shareChapter(context: Context, chapterName: String, groups: List<AdhkaarDisplayGroup>) {
    val shareIntent = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, getChapterShareText(context, chapterName, groups))
        .putExtra(Intent.EXTRA_SUBJECT, chapterName)
    context.startActivity(
        Intent.createChooser(shareIntent, context.getString(R.string.share_via))
    )
}

private fun getChapterShareText(
    context: Context,
    chapterName: String,
    groups: List<AdhkaarDisplayGroup>
): String = buildString {
    val isArabic = context.getLocale().language == "ar"

    appendLine(chapterName)
    appendLine("=".repeat(chapterName.length))
    appendLine()

    groups.forEachIndexed { index, group ->
        val number = if (groups.size > 1) "${formatNumber(index + 1)}." else ""
        val heading = if (isArabic) {
            number
        } else {
            "$number (${getSharedFrequency(group.items).orEmpty()})"
        }
        if (heading.isNotEmpty()) appendParagraph(heading)
        group.items.forEach { item ->
            item.arabicText?.let { appendParagraph(it) }
            item.englishText?.let { appendParagraph(it) }
        }
        group.reference?.let { appendParagraph("${context.getString(R.string.reference)}: $it") }
        appendParagraph("---")
    }

    appendLine()
    val appLink = getSunnahAssistantAppLink(
        utmSource = "app",
        utmMedium = "share",
        utmCampaign = "adhkaar_share"
    )
    appendLine(context.getString(R.string.app_promotional_message, appLink))
}

private fun StringBuilder.appendParagraph(text: String) {
    appendLine(text)
    appendLine()
}
