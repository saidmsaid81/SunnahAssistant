package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.adhkaar

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Scaffold
import androidx.compose.material.Snackbar
import androidx.compose.material.SnackbarHost
import androidx.compose.material.SnackbarHostState
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.ReportedPassage
import com.thesunnahrevival.sunnahassistant.data.model.dto.ReportedTranslation
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.repositories.AdhkaarResourcesNextActionRepository.AdhkaarNextActions
import com.thesunnahrevival.sunnahassistant.data.repositories.AdhkaarResourcesNextActionRepository.CompletedHabit
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository.NextAction
import com.thesunnahrevival.sunnahassistant.utilities.getLocale
import com.thesunnahrevival.sunnahassistant.utilities.toAnnotatedString
import com.thesunnahrevival.sunnahassistant.viewmodels.AdhkaarViewModel.AdhkaarDisplayGroup
import com.thesunnahrevival.sunnahassistant.viewmodels.AdhkaarViewModel.AdhkaarDisplayItem
import com.thesunnahrevival.sunnahassistant.viewmodels.AdhkaarViewModel.AdhkaarUiState
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.NextActionsCard
import com.thesunnahrevival.sunnahassistant.views.utilities.ArabicTextWithTranslation
import com.thesunnahrevival.sunnahassistant.views.utilities.ArabicTextWithTranslationShimmer
import com.thesunnahrevival.sunnahassistant.views.utilities.TranslationText
import com.thesunnahrevival.sunnahassistant.views.utilities.isArabic

@Composable
fun AdhkaarReaderScreen(
    pagerState: PagerState,
    snackbarHostState: SnackbarHostState,
    page: @Composable (chapterId: Int) -> Unit
) {
    Scaffold(
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) {
                Snackbar(
                    snackbarData = it,
                    backgroundColor = MaterialTheme.colors.primary,
                    contentColor = MaterialTheme.colors.onPrimary,
                    actionColor = Color.Black
                )
            }
        },
        backgroundColor = MaterialTheme.colors.surface
    ) { paddingValues ->
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxHeight()
                .fillMaxWidth()
        ) { pageIndex ->
            page(pageIndex + 1)
        }
    }
}

@Composable
fun AdhkaarReaderPage(
    chapterName: String,
    uiState: AdhkaarUiState,
    settings: AppSettings?,
    listState: LazyListState,
    onBookmarkClick: (AdhkaarDisplayGroup) -> Unit,
    onReportClick: (ReportedPassage) -> Unit,
    onNextActionClick: (NextAction) -> Unit,
    onUndoClick: (CompletedHabit) -> Unit
) {
    LazyColumn(
        modifier = Modifier.padding(16.dp),
        state = listState
    ) {
        if (uiState.isLoading || settings == null) {
            items(6) { index -> ArabicTextWithTranslationShimmer(index) }
            return@LazyColumn
        }

        items(uiState.adhkaarGroups.size) { index ->
            if (index == 0) {
                Text(
                    text = chapterName,
                    style = MaterialTheme.typography.h6,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
            }

            val group = uiState.adhkaarGroups[index]
            AdhkaarGroup(
                group = group,
                groupIndex = index,
                chapterName = chapterName,
                settings = settings,
                onBookmarkClick = { onBookmarkClick(group) },
                onReportClick = onReportClick
            )
        }

        val nextActions = uiState.nextActions
        if (nextActions.actions.isNotEmpty() || nextActions.completedHabit != null) {
            item { WhatsNext(nextActions, onNextActionClick, onUndoClick) }
        }
    }
}

@Composable
private fun WhatsNext(
    nextActions: AdhkaarNextActions,
    onActionClick: (NextAction) -> Unit,
    onUndoClick: (CompletedHabit) -> Unit
) {
    // The list cuts off what is outside it, so the shadow of the card needs room.
    Column(modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 8.dp)) {
        Text(
            text = stringResource(R.string.whats_next),
            style = MaterialTheme.typography.h6,
            modifier = Modifier.padding(top = 24.dp, bottom = 8.dp)
        )
        NextActionsCard(
            actions = nextActions.actions,
            onActionClick = onActionClick,
            completedHabit = nextActions.completedHabit,
            onUndoClick = onUndoClick
        )
    }
}

/** Adhkaar with the same reference, which are shared and bookmarked together. */
@Composable
private fun AdhkaarGroup(
    group: AdhkaarDisplayGroup,
    groupIndex: Int,
    chapterName: String,
    settings: AppSettings,
    onBookmarkClick: () -> Unit,
    onReportClick: (ReportedPassage) -> Unit
) {
    val context = LocalContext.current
    // The frequency is taken from the English text, which is not shown in Arabic.
    val isArabic = isArabic()
    val sharedFrequency = remember(group.items, isArabic) {
        if (isArabic) null else getSharedFrequency(group.items)
    }
    val translationName = context.getLocale().displayLanguage
    val textToShare = getGroupShareText(
        chapterName = chapterName,
        times = sharedFrequency.orEmpty(),
        group = group,
        referenceLabel = stringResource(R.string.reference)
    )

    group.items.forEachIndexed { itemIndex, item ->
        val isLastItem = itemIndex == group.items.lastIndex
        ArabicTextWithTranslation(
            context = context,
            index = groupIndex,
            sectionMarker = when {
                isArabic -> ""
                else -> sharedFrequency ?: extractTimesFromText(item.englishText)
            },
            arabicText = item.arabicText ?: "",
            translationTexts = listOfNotNull(
                getTranslationText(item, reference = group.reference.takeIf { isLastItem })
            ),
            textToShare = textToShare,
            bookmarked = group.bookmarked,
            onBookmarkClick = onBookmarkClick,
            onReportClick = {
                onReportClick(createReportedPassage(chapterName, group, translationName))
            },
            arabicTextFontSize = settings.arabicTextFontSize,
            translationTextFontSize = settings.translationTextFontSize,
            footnoteTextFontSize = settings.footnoteTextFontSize,
            showTopDivider = groupIndex > 0 && itemIndex == 0,
            showSectionMarker = !isArabic && (sharedFrequency == null || itemIndex == 0),
            showActions = isLastItem
        )
    }
}

private fun createReportedPassage(
    chapterName: String,
    group: AdhkaarDisplayGroup,
    translationName: String
): ReportedPassage {
    val englishTexts = group.items.mapNotNull { it.englishText }
    return ReportedPassage(
        title = chapterName,
        reference = "Adhkaar ${group.itemIds.joinToString()}: $chapterName",
        arabicText = group.items.mapNotNull { it.arabicText }.joinToString("\n\n"),
        translations = if (englishTexts.isEmpty()) {
            emptyList()
        } else {
            listOf(
                ReportedTranslation(
                    name = translationName,
                    text = (englishTexts + listOfNotNull(group.reference)).joinToString("\n")
                )
            )
        }
    )
}

@Composable
private fun getTranslationText(item: AdhkaarDisplayItem, reference: String?): TranslationText? {
    if (item.englishText == null) return null
    return TranslationText(
        title = LocalContext.current.getLocale().displayLanguage,
        text = item.englishText.toAnnotatedString(),
        footnoteLabel = stringResource(R.string.reference),
        footnotes = listOfNotNull(reference?.toAnnotatedString())
    )
}
