package com.thesunnahrevival.sunnahassistant.views.toDoDetails

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Card
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Info
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.views.utilities.FontLoader

@Composable
fun SunnahSummaryCard(
    summary: SunnahSummary,
    onFullArticleClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = MaterialTheme.extendedColors
    var isExpanded by rememberSaveable { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(8.dp),
        backgroundColor = extendedColors.cardBackground,
        elevation = 4.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 4.dp)) {
            SummaryTitle()
            SummaryText(summary)
            Text(
                text = stringResource(summary.source),
                color = extendedColors.textSecondary,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
            if (isExpanded) SummaryFacts(summary.facts)
            SummaryActions(
                canExpand = summary.facts.isNotEmpty(),
                isExpanded = isExpanded,
                onExpandedChange = { isExpanded = it },
                onFullArticleClick = onFullArticleClick
            )
        }
    }
}

@Composable
private fun SummaryTitle() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = null,
            tint = MaterialTheme.extendedColors.brand,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = stringResource(R.string.about_this_sunnah),
            color = MaterialTheme.extendedColors.textPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() }
        )
    }
}

/** A verse in Arabic has the font of the Quran, which needs a larger size. */
@Composable
private fun SummaryText(summary: SunnahSummary) {
    val isArabicVerse = summary.isVerse && LocalLayoutDirection.current == LayoutDirection.Rtl
    Text(
        text = stringResource(summary.text),
        color = MaterialTheme.extendedColors.textPrimary,
        fontFamily = if (isArabicVerse) FontLoader.loadUthmaniFont() else null,
        fontSize = if (isArabicVerse) 20.sp else 15.sp,
        lineHeight = if (isArabicVerse) 34.sp else 22.sp,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
private fun SummaryFacts(facts: List<SunnahFact>) {
    val extendedColors = MaterialTheme.extendedColors
    Column(modifier = Modifier.padding(top = 14.dp)) {
        facts.forEach { fact ->
            Divider(color = extendedColors.divider)
            Column(
                modifier = Modifier
                    .semantics(mergeDescendants = true) {}
                    .padding(vertical = 10.dp)
            ) {
                Text(
                    text = stringResource(fact.label),
                    color = extendedColors.textSecondary,
                    fontSize = 13.sp
                )
                Text(
                    text = stringResource(fact.text),
                    color = extendedColors.textPrimary,
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                )
            }
        }
        Divider(color = extendedColors.divider)
    }
}

/** The article comes after the facts, or at once if there are none. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SummaryActions(
    canExpand: Boolean,
    isExpanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onFullArticleClick: () -> Unit
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (isExpanded || !canExpand) {
            SummaryAction(
                label = R.string.full_article,
                icon = Icons.AutoMirrored.Outlined.OpenInNew,
                onClick = onFullArticleClick
            )
        }
        if (canExpand) {
            SummaryAction(
                label = if (isExpanded) R.string.show_less else R.string.read_more,
                icon = if (isExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                onClick = { onExpandedChange(!isExpanded) }
            )
        }
    }
}

@Composable
private fun SummaryAction(@StringRes label: Int, icon: ImageVector, onClick: () -> Unit) {
    val brand = MaterialTheme.extendedColors.brand
    Row(
        modifier = Modifier
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = stringResource(label),
            style = MaterialTheme.typography.button,
            color = brand,
            fontWeight = FontWeight.Bold
        )
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = brand,
            modifier = Modifier.size(18.dp)
        )
    }
}
