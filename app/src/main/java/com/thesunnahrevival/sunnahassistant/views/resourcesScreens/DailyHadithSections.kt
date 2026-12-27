package com.thesunnahrevival.sunnahassistant.views.resourcesScreens

import androidx.compose.runtime.Immutable

/** The blog posts are made by saidmsaid81/sunnah-revival-automation, which sets these classes. */
private const val PROMO_CLASS = "tsr-promo"
private const val REMINDER_CLASS = "tsr-reminder"

/** Links that only a promo has, for the posts from before [PROMO_CLASS]. */
private val PromoLinks = listOf(
    "play.google.com/store/apps/details?id=com.thesunnahrevival.sunnahassistant",
    "whatsapp.com/channel/"
)

private val LastBlockEnd = Regex("""</(p|div)\s*>\s*$""", RegexOption.IGNORE_CASE)

/** A part of a post, in HTML. */
@Immutable
data class DailyHadithSection(val html: String, val isReminder: Boolean)

/** Splits a post without its promo at its reminders, in the order of the post. */
fun dailyHadithSections(content: String): List<DailyHadithSection> {
    val sections = mutableListOf<DailyHadithSection>()
    var rest = removePromo(content)
    while (true) {
        val reminder = findElementWithClass(rest, REMINDER_CLASS) ?: break
        sections += DailyHadithSection(rest.substring(0, reminder.first), isReminder = false)
        sections += DailyHadithSection(rest.substring(reminder), isReminder = true)
        rest = rest.substring(reminder.last + 1)
    }
    sections += DailyHadithSection(rest, isReminder = false)
    return sections.filter { it.html.isNotBlank() }
}

/** Readers already have the app, and the promo is styled for the website only. */
fun removePromo(content: String): String {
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
