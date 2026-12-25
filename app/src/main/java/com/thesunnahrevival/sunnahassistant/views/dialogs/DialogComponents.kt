package com.thesunnahrevival.sunnahassistant.views.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors

/**
 * Reusable Material 2 dialog container for SunnahAssistant dialogs.
 * Ensures consistent surface elevation, typography, color scheme, and button alignments.
 */
@Composable
fun SunnahAssistantDialogContent(
    title: String,
    modifier: Modifier = Modifier,
    negativeButtonText: String? = stringResource(R.string.cancel),
    onNegativeClick: (() -> Unit)? = null,
    positiveButtonText: String? = null,
    onPositiveClick: (() -> Unit)? = null,
    positiveButtonEnabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val extendedColors = MaterialTheme.extendedColors

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = extendedColors.cardBackground,
        elevation = 16.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.h6,
                fontWeight = FontWeight.Bold,
                color = extendedColors.textPrimary
            )
            Spacer(modifier = Modifier.height(16.dp))
            content()
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (negativeButtonText != null && onNegativeClick != null) {
                    TextButton(onClick = onNegativeClick) {
                        Text(
                            text = negativeButtonText,
                            color = MaterialTheme.colors.primary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
                if (positiveButtonText != null && onPositiveClick != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = onPositiveClick,
                        enabled = positiveButtonEnabled
                    ) {
                        Text(
                            text = positiveButtonText,
                            color = if (positiveButtonEnabled) MaterialTheme.colors.primary else extendedColors.textTertiary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}
