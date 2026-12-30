package com.thesunnahrevival.sunnahassistant.views.customviews

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.theme.extendedColors

/** One of several choices of which only one can be selected. */
@Composable
fun SelectableChip(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    verticalPadding: Dp = 6.dp
) {
    val extendedColors = MaterialTheme.extendedColors
    val shape = RoundedCornerShape(50)
    Surface(
        shape = shape,
        color = if (isSelected) extendedColors.brand else extendedColors.chipBackground,
        modifier = modifier
            .clip(shape)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.body2,
            color = if (isSelected) MaterialTheme.colors.onPrimary else extendedColors.chipUncheckedText,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = verticalPadding)
        )
    }
}
