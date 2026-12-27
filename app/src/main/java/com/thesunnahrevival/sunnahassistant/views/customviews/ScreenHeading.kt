package com.thesunnahrevival.sunnahassistant.views.customviews

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.theme.extendedColors

@Composable
fun ScreenHeading(title: String, text: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.h6,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.extendedColors.textPrimary
        )
        Text(
            text = text,
            style = MaterialTheme.typography.body2,
            color = MaterialTheme.extendedColors.textSecondary
        )
    }
}
