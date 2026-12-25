package com.thesunnahrevival.sunnahassistant.views.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.theme.extendedColors

@Immutable
data class AppBannerState(
    val message: String,
    @DrawableRes val iconRes: Int,
    val positiveLabel: String,
    val negativeLabel: String,
    val onPositiveClick: () -> Unit,
    val onNegativeClick: () -> Unit
)

@Composable
fun AppBanner(
    state: AppBannerState,
    modifier: Modifier = Modifier
) {
    val extendedColors = MaterialTheme.extendedColors

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = extendedColors.brand,
        elevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = state.iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = state.message,
                    style = MaterialTheme.typography.body2,
                    color = MaterialTheme.colors.onPrimary,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BannerActionLabel(
                    label = state.negativeLabel,
                    onClick = state.onNegativeClick
                )
                Spacer(modifier = Modifier.width(8.dp))
                BannerActionLabel(
                    label = state.positiveLabel,
                    onClick = state.onPositiveClick
                )
            }
        }
    }
}

@Composable
private fun BannerActionLabel(
    label: String,
    onClick: () -> Unit
) {
    Text(
        text = label.uppercase(),
        style = MaterialTheme.typography.button,
        fontWeight = FontWeight.Bold,
        color = Color.Black,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    )
}
