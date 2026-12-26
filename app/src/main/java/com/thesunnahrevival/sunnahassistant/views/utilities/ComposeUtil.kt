package com.thesunnahrevival.sunnahassistant.views.utilities

import android.os.Build
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.text.style.SuperscriptSpan
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Checkbox
import androidx.compose.material.CheckboxDefaults
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Snackbar
import androidx.compose.material.SnackbarData
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.thesunnahrevival.sunnahassistant.theme.extendedColors

@Composable
fun SunnahAssistantCheckbox(
    text: String,
    modifier: Modifier = Modifier,
    checked: Boolean = false,
    maxLines: Int = 1,
    enabled: Boolean = true,
    onSelection: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        Checkbox(
            enabled = enabled,
            checked = checked,
            colors = CheckboxDefaults.colors(
                checkedColor = MaterialTheme.colors.primary,
                checkmarkColor = Color.White
            ),
            onCheckedChange = {
                onSelection()
            },
        )
        Text(
            text = text,
            maxLines = maxLines,
            modifier = Modifier
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }) { onSelection() })
    }
}

@Composable
fun SunnahAssistantSnackbar(data: SnackbarData) {
    val extendedColors = MaterialTheme.extendedColors
    Snackbar(
        snackbarData = data,
        backgroundColor = extendedColors.snackbarBackground,
        contentColor = extendedColors.snackbarContent,
        actionColor = extendedColors.snackbarAction
    )
}

@Composable
fun isArabic(): Boolean {
    val configuration = LocalConfiguration.current
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        configuration.locales[0].language == "ar"
    } else {
        configuration.locale.language == "ar"
    }
}

@Composable
fun GrayLine(modifier: Modifier) {
    Box(
        modifier = modifier
            .width(40.dp)
            .height(4.dp)
            .background(
                color = MaterialTheme.colors.onSurface.copy(alpha = 0.2f),
                shape = RoundedCornerShape(2.dp)
            )
            .padding(bottom = 16.dp)
    )
}

/** Like `stringResource`, but keeps `<sup>` and `<small>`, e.g. in the "BETA" labels. */
@Composable
fun annotatedStringResource(@StringRes id: Int): AnnotatedString {
    LocalConfiguration.current // Read so that a language change recomposes the text.
    val text = LocalContext.current.resources.getText(id)
    return remember(text) { text.toAnnotatedString() }
}

private fun CharSequence.toAnnotatedString(): AnnotatedString = buildAnnotatedString {
    val source = this@toAnnotatedString
    append(source.toString())
    if (source !is Spanned) return@buildAnnotatedString
    source.getSpans(0, source.length, Any::class.java).forEach { span ->
        val style = when (span) {
            is SuperscriptSpan -> SpanStyle(baselineShift = BaselineShift.Superscript)
            is RelativeSizeSpan -> SpanStyle(fontSize = span.sizeChange.em)
            else -> return@forEach
        }
        addStyle(style, source.getSpanStart(span), source.getSpanEnd(span))
    }
}
