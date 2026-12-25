package com.thesunnahrevival.sunnahassistant.views.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Card
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.Tip
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.utilities.DONATION_APPEALS
import com.thesunnahrevival.sunnahassistant.utilities.isValidUrl

@Composable
fun TipsScreen(
    tips: List<Tip>,
    onSetupClick: (launchFragment: Int, toDoId: Int?) -> Unit,
    onInfoClick: (link: String, toDoId: Int?, tipId: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = MaterialTheme.extendedColors

    Surface(
        modifier = modifier.fillMaxSize(),
        color = extendedColors.screenBackground
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = stringResource(R.string.to_do_templates),
                style = MaterialTheme.typography.h6,
                fontWeight = FontWeight.Bold,
                color = extendedColors.textPrimary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(tips, key = { it.id }) { tip ->
                    TipCard(
                        tip = tip,
                        onSetupClick = onSetupClick,
                        onInfoClick = onInfoClick
                    )
                }
            }
        }
    }
}

@Composable
fun TipCard(
    tip: Tip,
    onSetupClick: (launchFragment: Int, toDoId: Int?) -> Unit,
    onInfoClick: (link: String, toDoId: Int?, tipId: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = MaterialTheme.extendedColors

    Card(
        shape = RoundedCornerShape(8.dp),
        backgroundColor = extendedColors.cardBackground,
        elevation = 2.dp,
        border = BorderStroke(1.dp, extendedColors.cardBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (tip.icon != null) {
                Image(
                    painter = painterResource(id = tip.icon),
                    contentDescription = null,
                    modifier = Modifier.size(36.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
            }

            Text(
                text = tip.title,
                style = MaterialTheme.typography.subtitle1,
                fontWeight = FontWeight.Medium,
                color = extendedColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            if (tip.launchFragment != null) {
                TextButton(
                    onClick = { onSetupClick(tip.launchFragment, tip.toDoId) }
                ) {
                    Text(
                        text = stringResource(R.string.setup).uppercase(),
                        color = MaterialTheme.colors.primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            } else if (tip.id in DONATION_APPEALS) {
                TextButton(
                    onClick = { onInfoClick(tip.infoLink, tip.toDoId, tip.id) }
                ) {
                    Text(
                        text = stringResource(R.string.donate).uppercase(),
                        color = MaterialTheme.colors.primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }

            if (tip.id !in DONATION_APPEALS && isValidUrl(tip.infoLink)) {
                IconButton(
                    onClick = { onInfoClick(tip.infoLink, tip.toDoId, tip.id) }
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_info),
                        contentDescription = stringResource(R.string.info),
                        tint = extendedColors.infoIcon,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}
