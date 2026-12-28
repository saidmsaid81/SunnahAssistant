package com.thesunnahrevival.sunnahassistant.views.others

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Card
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.QuranFeature
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.views.customviews.ExperimentalLabel
import com.thesunnahrevival.sunnahassistant.views.customviews.LinkButton
import com.thesunnahrevival.sunnahassistant.views.customviews.PrimaryButton
import com.thesunnahrevival.sunnahassistant.views.utilities.FontLoader
import com.thesunnahrevival.sunnahassistant.views.utilities.getFeatureText
import com.thesunnahrevival.sunnahassistant.views.utilities.getFeatureTitle
import kotlinx.coroutines.launch

private const val PLAYED_AYAH = "بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ"
private const val RECITED_AYAH = "ٱلۡحَمۡدُ لِلَّهِ رَبِّ ٱلۡعَٰلَمِينَ"

private val ContentMaxWidth = 480.dp

/** One page for each feature. */
@Composable
fun NewFeaturesScreen(
    onTryClick: (QuranFeature) -> Unit,
    onSeeEverythingNewClick: () -> Unit,
    onGoToTodayClick: () -> Unit
) {
    val features = QuranFeature.entries
    val pagerState = rememberPagerState { features.size }
    val scope = rememberCoroutineScope()
    // Changes when the scroll has ended, so that a second tap on Next does not close the last page.
    val page = pagerState.settledPage
    val isLastPage = page == features.lastIndex

    Surface(color = MaterialTheme.extendedColors.screenBackground) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
        ) {
            HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { index ->
                FeaturePage(
                    feature = features[index],
                    onSeeEverythingNewClick = onSeeEverythingNewClick.takeIf { index == features.lastIndex }
                )
            }
            Column(
                modifier = Modifier
                    .widthIn(max = ContentMaxWidth)
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                val feature = features[page]
                PrimaryButton(stringResource(feature.tryLabel), onClick = { onTryClick(feature) })
                LinkButton(
                    text = stringResource(if (isLastPage) R.string.go_to_today else R.string.next),
                    onClick = {
                        if (isLastPage) {
                            onGoToTodayClick()
                        } else {
                            scope.launch { pagerState.animateScrollToPage(page + 1) }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun FeaturePage(
    feature: QuranFeature,
    /** Null if this page does not lead to the other changes. */
    onSeeEverythingNewClick: (() -> Unit)?
) {
    BoxWithConstraints(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .widthIn(max = ContentMaxWidth)
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            FeaturePicture(feature)
            Text(
                text = getFeatureTitle(feature),
                style = MaterialTheme.typography.h5,
                color = MaterialTheme.extendedColors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 32.dp)
            )
            if (feature == QuranFeature.RECITE) ExperimentalLabel(Modifier.padding(top = 8.dp))
            Text(
                text = getFeatureText(feature),
                style = MaterialTheme.typography.body1,
                color = MaterialTheme.extendedColors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp)
            )
            if (onSeeEverythingNewClick != null) {
                LinkButton(
                    text = stringResource(R.string.see_everything_new),
                    onClick = onSeeEverythingNewClick,
                    modifier = Modifier.padding(top = 16.dp)
                )
            }
        }
    }
}

/** An ayah as it looks in the reader while the feature is used. */
@Composable
private fun FeaturePicture(feature: QuranFeature) {
    val extendedColors = MaterialTheme.extendedColors
    val textStyle = TextStyle(
        fontFamily = FontLoader.loadUthmaniFont(),
        fontSize = 28.sp,
        color = extendedColors.textPrimary,
        textAlign = TextAlign.Center,
        textDirection = TextDirection.Rtl
    )
    Card(
        shape = RoundedCornerShape(12.dp),
        backgroundColor = extendedColors.cardBackground,
        elevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics {}
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(16.dp, 36.dp)) {
            when (feature) {
                QuranFeature.LISTEN -> Text(
                    text = PLAYED_AYAH,
                    style = textStyle,
                    modifier = Modifier
                        .background(extendedColors.quranPlayingAyahHighlight)
                        .padding(horizontal = 8.dp)
                )
                QuranFeature.RECITE -> Text(
                    text = buildAnnotatedString {
                        val recitedWord = RECITED_AYAH.substringBefore(' ')
                        withStyle(SpanStyle(color = extendedColors.brand)) { append(recitedWord) }
                        append(RECITED_AYAH.removePrefix(recitedWord))
                    },
                    style = textStyle
                )
            }
        }
    }
}

@get:StringRes
private val QuranFeature.tryLabel: Int
    get() = when (this) {
        QuranFeature.LISTEN -> R.string.try_listening
        QuranFeature.RECITE -> R.string.try_reciting
    }
