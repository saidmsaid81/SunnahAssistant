package com.thesunnahrevival.sunnahassistant.views.resourcesScreens

import android.text.method.LinkMovementMethod
import android.util.TypedValue
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Card
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Scaffold
import androidx.compose.material.SnackbarDuration
import androidx.compose.material.SnackbarHost
import androidx.compose.material.SnackbarHostState
import androidx.compose.material.SnackbarResult
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.text.HtmlCompat
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.DailyHadith
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.utilities.generateDateText
import com.thesunnahrevival.sunnahassistant.views.utilities.SunnahAssistantSnackbar
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** Stays on screen until its action is tapped or the problem is solved. */
enum class DailyHadithNotice(@StringRes val message: Int, @StringRes val actionLabel: Int) {
    OFFLINE(R.string.showing_cached_data_because_device_is_offline, R.string.ok),
    FETCH_FAILED(R.string.an_error_occurred_while_fetching_hadith, R.string.try_again)
}

@Composable
fun DailyHadithScreen(
    hadithItems: LazyPagingItems<DailyHadith>,
    pagerState: PagerState,
    showHijriDate: Boolean,
    isLoading: Boolean,
    notice: DailyHadithNotice?,
    onNoticeAction: (DailyHadithNotice) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        backgroundColor = MaterialTheme.extendedColors.screenBackground,
        snackbarHost = { DailyHadithNoticeHost(notice, onNoticeAction) }
    ) { padding ->
        DailyHadithContent(
            hadithItems = hadithItems,
            pagerState = pagerState,
            showHijriDate = showHijriDate,
            isLoading = isLoading,
            modifier = Modifier.padding(padding)
        )
    }
}

@Composable
private fun DailyHadithNoticeHost(
    notice: DailyHadithNotice?,
    onAction: (DailyHadithNotice) -> Unit
) {
    if (notice == null) return
    val hostState = remember { SnackbarHostState() }
    val message = stringResource(notice.message)
    val actionLabel = stringResource(notice.actionLabel)
    val currentOnAction by rememberUpdatedState(onAction)

    LaunchedEffect(notice) {
        val result = hostState.showSnackbar(message, actionLabel, SnackbarDuration.Indefinite)
        if (result == SnackbarResult.ActionPerformed) currentOnAction(notice)
    }
    SnackbarHost(hostState) { data -> SunnahAssistantSnackbar(data) }
}

@Composable
private fun DailyHadithContent(
    hadithItems: LazyPagingItems<DailyHadith>,
    pagerState: PagerState,
    showHijriDate: Boolean,
    isLoading: Boolean,
    modifier: Modifier = Modifier
) {
    val extendedColors = MaterialTheme.extendedColors

    Box(modifier = modifier.fillMaxSize()) {
        val isPagingLoading = hadithItems.loadState.refresh is LoadState.Loading
        val isInitialLoading = (isLoading || isPagingLoading) && hadithItems.itemCount == 0

        if (isInitialLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colors.primary)
            }
        } else if (hadithItems.itemCount == 0 && hadithItems.loadState.append.endOfPaginationReached) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.no_data_found),
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(id = R.string.no_hadith_found),
                        style = MaterialTheme.typography.h6,
                        fontWeight = FontWeight.Bold,
                        color = extendedColors.textPrimary
                    )
                }
            }
        } else {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val hadith = hadithItems[page]
                if (hadith != null) {
                    DailyHadithPage(
                        hadith = hadith,
                        showHijriDate = showHijriDate
                    )
                }
            }
        }
    }
}

@Composable
fun DailyHadithPage(
    hadith: DailyHadith,
    showHijriDate: Boolean,
    modifier: Modifier = Modifier
) {
    val extendedColors = MaterialTheme.extendedColors

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        SelectionContainer {
            Text(
                text = hadith.title,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.h5,
                color = extendedColors.textPrimary
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        val dateText = remember(hadith.pubDateMilliseconds, showHijriDate) {
            generateDateText(
                Instant.fromEpochMilliseconds(hadith.pubDateMilliseconds)
                    .toLocalDateTime(TimeZone.currentSystemDefault()).date,
                includeHijriDate = showHijriDate
            )
        }

        Text(
            text = dateText,
            fontSize = 13.sp,
            style = MaterialTheme.typography.caption,
            color = extendedColors.textSecondary,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        val sections = remember(hadith.content) { dailyHadithSections(hadith.content) }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            sections.forEach { section ->
                if (section.isReminder) ReminderCard(section.html) else HtmlText(section.html)
            }
        }
    }
}

@Composable
private fun ReminderCard(html: String) {
    Card(
        shape = RoundedCornerShape(8.dp),
        backgroundColor = MaterialTheme.extendedColors.cardBackground,
        elevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Notifications,
                contentDescription = null,
                tint = MaterialTheme.extendedColors.brand,
                modifier = Modifier.size(24.dp)
            )
            HtmlText(html)
        }
    }
}

@Composable
private fun HtmlText(html: String, modifier: Modifier = Modifier) {
    val textColor = MaterialTheme.extendedColors.textPrimary.toArgb()
    val text = remember(html) {
        HtmlCompat.fromHtml(html, HtmlCompat.FROM_HTML_MODE_LEGACY).trim()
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
        modifier = modifier.fillMaxWidth()
    )
}
