package com.thesunnahrevival.sunnahassistant.views.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Card
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.AppDestination
import com.thesunnahrevival.sunnahassistant.data.model.dto.Tip
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.utilities.DONATION_APPEALS
import com.thesunnahrevival.sunnahassistant.utilities.isValidUrl

@Composable
fun TipsScreen(
    tips: List<Tip>,
    onSetupClick: (destination: AppDestination, toDoId: Int?) -> Unit,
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
                fontWeight = FontWeight.Medium,
                color = extendedColors.textPrimary,
                modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 12.dp)
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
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
    onSetupClick: (destination: AppDestination, toDoId: Int?) -> Unit,
    onInfoClick: (link: String, toDoId: Int?, tipId: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = MaterialTheme.extendedColors

    Card(
        shape = RoundedCornerShape(4.dp),
        backgroundColor = extendedColors.cardBackground,
        elevation = 4.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (tip.icon != null) {
                Image(
                    painter = painterResource(id = tip.icon),
                    contentDescription = null,
                    modifier = Modifier.size(36.dp)
                )
            } else {
                Spacer(modifier = Modifier.size(36.dp))
            }

            Spacer(modifier = Modifier.width(16.dp))

            Text(
                text = tip.title,
                style = MaterialTheme.typography.subtitle1,
                color = extendedColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(4f)
            )

            Spacer(modifier = Modifier.width(16.dp))

            // Dedicated CTA column (weight 2f) centered, matching original XML layout_weight="2"
            // Uses clickable Box instead of TextButton to match compact 36dp row height (68dp card)
            val ctaLabel: String?
            val ctaOnClick: (() -> Unit)?
            when {
                tip.destination != null -> {
                    ctaLabel = stringResource(R.string.setup).uppercase()
                    ctaOnClick = { onSetupClick(tip.destination, tip.toDoId) }
                }
                tip.id in DONATION_APPEALS -> {
                    ctaLabel = stringResource(R.string.donate).uppercase()
                    ctaOnClick = { onInfoClick(tip.infoLink, tip.toDoId, tip.id) }
                }
                else -> {
                    ctaLabel = null
                    ctaOnClick = null
                }
            }

            Box(
                modifier = Modifier
                    .weight(2f)
                    .fillMaxHeight()
                    .then(
                        if (ctaOnClick != null) {
                            Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable(role = Role.Button, onClick = ctaOnClick)
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (ctaLabel != null) {
                    Text(
                        text = ctaLabel,
                        color = MaterialTheme.colors.primary,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.button,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Dedicated info slot (always 24dp wide, matching original XML INVISIBLE behavior)
            // Ensures CTA stays in the exact same column across all cards regardless of whether info is present
            val hasInfo = tip.id !in DONATION_APPEALS && isValidUrl(tip.infoLink)
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .then(
                        if (hasInfo) {
                            Modifier
                                .clip(CircleShape)
                                .clickable(role = Role.Button) {
                                    onInfoClick(tip.infoLink, tip.toDoId, tip.id)
                                }
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (hasInfo) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_info),
                        contentDescription = stringResource(R.string.info),
                        tint = extendedColors.infoIcon,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}
