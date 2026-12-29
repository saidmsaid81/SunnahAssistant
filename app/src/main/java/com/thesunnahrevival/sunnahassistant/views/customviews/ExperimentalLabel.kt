package com.thesunnahrevival.sunnahassistant.views.customviews

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors

@Composable
fun ExperimentalLabel(modifier: Modifier = Modifier) = Text(
    text = stringResource(R.string.recite_experimental),
    color = MaterialTheme.extendedColors.brand,
    fontSize = 12.sp,
    fontWeight = FontWeight.Medium,
    modifier = modifier
        .background(MaterialTheme.extendedColors.brandTint, RoundedCornerShape(10.dp))
        .padding(horizontal = 8.dp, vertical = 2.dp)
)
