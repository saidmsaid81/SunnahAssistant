package com.thesunnahrevival.sunnahassistant.views.resourcesScreens

import androidx.compose.runtime.Immutable
import com.thesunnahrevival.sunnahassistant.data.model.dto.HadithReminder
import com.thesunnahrevival.sunnahassistant.utilities.FASTING_MONDAYS_THURSDAYS_ID
import com.thesunnahrevival.sunnahassistant.utilities.PRAYING_DHUHA_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_EVENING_ADHKAAR_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_MORNING_ADHKAAR_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_QURAN_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_SLEEPING_ADHKAAR_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_SURATUL_KAHF_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_SURATUL_MULK_ID
import com.thesunnahrevival.sunnahassistant.utilities.TAHAJJUD_ID
import kotlinx.datetime.LocalDate

/** The blog posts are made by saidmsaid81/sunnah-revival-automation, which sets these classes. */
private const val PROMO_CLASS = "tsr-promo"
private const val REMINDER_CLASS = "tsr-reminder"

/** On a link in a reminder: a button opens it instead. */
private const val ARTICLE_CLASS = "tsr-more"

/** `tsr-habit-kahf`, for example. These names are used in posts, so they must never change. */
private val HabitClass = Regex("""\btsr-habit-([\w-]+)""")
private val HabitIds = mapOf(
    "dhuha" to PRAYING_DHUHA_ID,
    "morning-adhkaar" to READING_MORNING_ADHKAAR_ID,
    "evening-adhkaar" to READING_EVENING_ADHKAAR_ID,
    "sleeping-adhkaar" to READING_SLEEPING_ADHKAAR_ID,
    "tahajjud" to TAHAJJUD_ID,
    "quran" to READING_QURAN_ID,
    "kahf" to READING_SURATUL_KAHF_ID,
    "mulk" to READING_SURATUL_MULK_ID,
    "fasting" to FASTING_MONDAYS_THURSDAYS_ID
)

/** `tsr-date-20270121`, for something that is not a habit. */
private val DateClass = Regex("""\btsr-date-(\d{8})\b""")

private val BoldText = Regex("""<strong\b[^>]*>(.*?)</strong>""", RegexOption.DOT_MATCHES_ALL)
private val WebAddress = Regex("""\shref\s*=\s*["'](https?://[^"']+)["']""")

/** Links that only a promo has, for the posts from before [PROMO_CLASS]. */
private val PromoLinks = listOf(
    "play.google.com/store/apps/details?id=com.thesunnahrevival.sunnahassistant",
    "whatsapp.com/channel/"
)

private val LastBlockEnd = Regex("""</(p|div)\s*>\s*$""", RegexOption.IGNORE_CASE)

/** A part of a post, in HTML. */
@Immutable
data class DailyHadithSection(val html: String, val reminder: HadithReminder? = null)

/** Splits a post without its promo at its reminders, in the order of the post. */
fun dailyHadithSections(
    content: String,
    toPlainText: (html: String) -> String
): List<DailyHadithSection> {
    val sections = mutableListOf<DailyHadithSection>()
    var rest = removePromo(content)
    while (true) {
        val reminder = findElementWithClass(rest, REMINDER_CLASS) ?: break
        sections += DailyHadithSection(rest.substring(0, reminder.first))
        sections += reminderSection(rest.substring(reminder), toPlainText)
        rest = rest.substring(reminder.last + 1)
    }
    sections += DailyHadithSection(rest)
    return sections.filter { it.html.isNotBlank() }
}

private fun reminderSection(html: String, toPlainText: (html: String) -> String): DailyHadithSection {
    val openingTag = html.substringBefore('>')
    val articleRange = findElementWithClass(html, ARTICLE_CLASS)
    val link = articleRange?.let { WebAddress.find(html.substring(it)) }?.groupValues?.get(1)
    val title = BoldText.find(html)?.groupValues?.get(1).orEmpty()
    return DailyHadithSection(
        html = if (link == null) html else html.removeRange(articleRange),
        reminder = HadithReminder(
            title = toPlainText(title).removeSuffix(":"),
            habitId = HabitClass.find(openingTag)?.let { HabitIds[it.groupValues[1]] },
            date = DateClass.find(openingTag)
                ?.let { LocalDate.Formats.ISO_BASIC.parseOrNull(it.groupValues[1]) },
            link = link?.let(toPlainText)
        )
    )
}

/** Readers already have the app, and the promo is styled for the website only. */
private fun removePromo(content: String): String {
    val promo = findElementWithClass(content, PROMO_CLASS) ?: findUnmarkedPromo(content)
    return if (promo == null) content else content.removeRange(promo)
}

/** The last block, if it has a promo link and is neither a reminder nor the whole post. */
private fun findUnmarkedPromo(content: String): IntRange? {
    val end = LastBlockEnd.find(content) ?: return null
    val start = findElementStart(content, end.groupValues[1], end.range.first) ?: return null
    val block = content.substring(start)
    val isPromo = PromoLinks.any { it in block } && findElementWithClass(block, REMINDER_CLASS) == null
    return if (isPromo && content.substring(0, start).isNotBlank()) start..content.lastIndex else null
}

private fun findElementWithClass(html: String, className: String): IntRange? {
    val openingTag = Regex("""<(\w+)\b[^>]*\sclass\s*=\s*["'](?:[^"'>]*\s)?$className(?:\s[^"'>]*)?["'][^>]*>""")
    val opening = openingTag.find(html) ?: return null
    var depth = 0
    val end = tagsNamed(opening.groupValues[1]).findAll(html, opening.range.first).firstOrNull { tag ->
        depth += if (tag.isClosing) -1 else 1
        depth == 0
    } ?: return null
    return opening.range.first..end.range.last
}

/** Where the element closed at [closingTagStart] opens. */
private fun findElementStart(html: String, tagName: String, closingTagStart: Int): Int? {
    var depth = 1
    return tagsNamed(tagName).findAll(html.substring(0, closingTagStart)).toList().asReversed()
        .firstOrNull { tag ->
            depth += if (tag.isClosing) 1 else -1
            depth == 0
        }?.range?.first
}

private fun tagsNamed(name: String) = Regex("""</?$name\b[^>]*>""", RegexOption.IGNORE_CASE)

private val MatchResult.isClosing get() = value.startsWith("</")
