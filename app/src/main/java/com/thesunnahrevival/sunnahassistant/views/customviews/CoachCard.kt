package com.thesunnahrevival.sunnahassistant.views.customviews

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.theme.extendedColors

/** Teaches a gesture, which [icon] shows. */
@Composable
fun CoachCard(
    icon: Painter,
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    iconModifier: Modifier = Modifier
) {
    val extendedColors = MaterialTheme.extendedColors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = extendedColors.coachBackground,
        border = BorderStroke(1.dp, extendedColors.coachBorder),
        elevation = 4.dp,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 12.dp, top = 10.dp, end = 14.dp, bottom = 10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(extendedColors.coachBadgeBackground)
            ) {
                Icon(
                    painter = icon,
                    contentDescription = null,
                    tint = extendedColors.brand,
                    modifier = iconModifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = title,
                    color = extendedColors.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = text,
                    color = extendedColors.textSecondary,
                    fontSize = 11.5.sp
                )
            }
        }
    }
}
