package com.thesunnahrevival.sunnahassistant.views.resourcesScreens

import android.text.method.LinkMovementMethod
import android.util.TypedValue
import android.widget.TextView
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.thesunnahrevival.sunnahassistant.utilities.getLocale
import java.util.Date
import java.util.GregorianCalendar

@Composable
fun DailyHadithScreen(
    hadithItems: LazyPagingItems<DailyHadith>,
    pagerState: PagerState,
    showHijriDate: Boolean,
    isLoading: Boolean,
    modifier: Modifier = Modifier
) {
    val extendedColors = MaterialTheme.extendedColors

    Surface(
        modifier = modifier.fillMaxSize(),
        color = extendedColors.screenBackground
    ) {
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
    val contentTextColor = extendedColors.textPrimary.toArgb()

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
                GregorianCalendar(getLocale()).apply {
                    time = Date(hadith.pubDateMilliseconds)
                },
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

        val spannedContent = remember(hadith.content) {
            HtmlCompat.fromHtml(
                hadith.content,
                HtmlCompat.FROM_HTML_MODE_LEGACY
            )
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
                textView.setTextColor(contentTextColor)
                textView.text = spannedContent
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
