package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.adhkaar

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Scaffold
import androidx.compose.material.Snackbar
import androidx.compose.material.SnackbarHost
import androidx.compose.material.SnackbarHostState
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.utilities.getLocale
import com.thesunnahrevival.sunnahassistant.utilities.toAnnotatedString
import com.thesunnahrevival.sunnahassistant.viewmodels.AdhkaarViewModel.AdhkaarDisplayGroup
import com.thesunnahrevival.sunnahassistant.viewmodels.AdhkaarViewModel.AdhkaarDisplayItem
import com.thesunnahrevival.sunnahassistant.viewmodels.AdhkaarViewModel.AdhkaarUiState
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
    onNextActionClick: () -> Unit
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
                onBookmarkClick = { onBookmarkClick(group) }
            )

            if (index == uiState.adhkaarGroups.lastIndex) {
                uiState.nextAction?.let { nextAction ->
                    NextActionButton(stringResource(nextAction.actionResId), onNextActionClick)
                }
            }
        }
    }
}

@Composable
private fun NextActionButton(actionLabel: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentWidth(align = Alignment.End)
            .padding(top = 16.dp),
        elevation = ButtonDefaults.elevation(defaultElevation = 4.dp),
        shape = MaterialTheme.shapes.medium.copy(all = CornerSize(24.dp))
    ) {
        Text(
            text = "${stringResource(R.string.next)}: $actionLabel",
            modifier = Modifier.padding(vertical = 4.dp),
            fontSize = 12.sp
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
    onBookmarkClick: () -> Unit
) {
    val context = LocalContext.current
    // The frequency is taken from the English text, which is not shown in Arabic.
    val isArabic = isArabic()
    val sharedFrequency = remember(group.items, isArabic) {
        if (isArabic) null else getSharedFrequency(group.items)
    }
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
            arabicTextFontSize = settings.arabicTextFontSize,
            translationTextFontSize = settings.translationTextFontSize,
            footnoteTextFontSize = settings.footnoteTextFontSize,
            showTopDivider = groupIndex > 0 && itemIndex == 0,
            showSectionMarker = !isArabic && (sharedFrequency == null || itemIndex == 0),
            showActions = isLastItem
        )
    }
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
