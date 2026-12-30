package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.adhkaar

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.embedded.BookmarkedAdhkaarDataEmbedded
import com.thesunnahrevival.sunnahassistant.utilities.formatNumber
import com.thesunnahrevival.sunnahassistant.views.home.resourcesSection.ResourceCard

@Composable
fun AdhkaarBookmarksScreen(
    items: List<BookmarkedAdhkaarDataEmbedded>,
    onClick: (BookmarkedAdhkaarDataEmbedded) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .padding(start = 16.dp, end = 16.dp)
    ) {
        if (items.isEmpty()) {
            Text(
                text = stringResource(R.string.no_bookmarked_adhkaar),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.body2
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 16.dp)
            ) {
                items(
                    count = items.size,
                    key = { index ->
                        val item = items[index]
                        "adhkaar_${item.chapterId}_${item.itemId}_$index"
                    }
                ) { index ->
                    val item = items[index]
                    ResourceCard(
                        title = item.chapterName,
                        subtitle = item.itemTranslation,
                        resourceNumber = formatNumber(item.itemId)
                    ) {
                        onClick(item)
                    }
                }
            }
        }
    }
}
