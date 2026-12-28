package com.thesunnahrevival.sunnahassistant.views.resourcesScreens

import android.text.Spanned
import android.text.method.LinkMovementMethod
import android.text.style.QuoteSpan
import android.util.TypedValue
import android.widget.TextView
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.text.HtmlCompat
import androidx.core.text.getSpans
import androidx.core.text.toSpannable
import com.thesunnahrevival.sunnahassistant.theme.extendedColors

@Composable
fun HtmlText(html: String) {
    val textColor = MaterialTheme.extendedColors.textPrimary.toArgb()
    val quoteColor = MaterialTheme.extendedColors.brand.toArgb()
    val density = LocalDensity.current
    val text = remember(html, quoteColor, density) {
        val lineWidth = with(density) { 3.dp.roundToPx() }
        val gap = with(density) { 12.dp.roundToPx() }
        parseHtml(html).withQuoteLines { QuoteLineSpan(quoteColor, lineWidth, gap) }.trim()
    }

    AndroidView(
        factory = { context ->
            TextView(context).apply {
                movementMethod = LinkMovementMethod.getInstance()
                setTextIsSelectable(true)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            }
        },
        update = { textView ->
            textView.setTextColor(textColor)
            textView.text = text
        },
        modifier = Modifier.fillMaxWidth()
    )
}

fun htmlToPlainText(html: String): String = parseHtml(html).toString().trim()

private fun Spanned.withQuoteLines(createLine: () -> QuoteLineSpan): Spanned {
    val text = toSpannable()
    text.getSpans<QuoteSpan>().forEach { quote ->
        text.setSpan(
            createLine(), text.getSpanStart(quote), text.getSpanEnd(quote), text.getSpanFlags(quote)
        )
        text.removeSpan(quote)
    }
    return text
}

private fun parseHtml(html: String): Spanned =
    HtmlCompat.fromHtml(html, HtmlCompat.FROM_HTML_MODE_LEGACY)
