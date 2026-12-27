package com.thesunnahrevival.sunnahassistant.views.resourcesScreens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.Card
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.repositories.AdhkaarResourcesNextActionRepository.CompletedHabit
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository.ActionType
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository.NextAction
import com.thesunnahrevival.sunnahassistant.theme.extendedColors

/** The suggested actions below each other, after [completedHabit] if that is already done. */
@Composable
fun NextActionsCard(
    actions: List<NextAction>,
    onActionClick: (NextAction) -> Unit,
    modifier: Modifier = Modifier,
    completedHabit: CompletedHabit? = null,
    onUndoClick: (CompletedHabit) -> Unit = {}
) {
    Card(
        elevation = 4.dp,
        backgroundColor = MaterialTheme.extendedColors.cardBackground,
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            completedHabit?.let { CompletedHabitRow(it, onUndoClick = { onUndoClick(it) }) }
            actions.forEachIndexed { index, action ->
                if (index > 0 || completedHabit != null) Divider(color = MaterialTheme.extendedColors.divider)
                NextActionRow(action, onClick = { onActionClick(action) })
            }
        }
    }
}

@Composable
private fun NextActionRow(action: NextAction, onClick: () -> Unit) {
    val colors = MaterialTheme.extendedColors
    NextActionRowLayout(modifier = Modifier.clickable(role = Role.Button, onClick = onClick)) {
        Icon(
            imageVector = action.actionType.icon,
            contentDescription = null,
            tint = colors.brand,
            modifier = Modifier.size(24.dp)
        )
        NextActionTexts(
            title = stringResource(action.titleResId),
            subtitle = stringResource(action.subtitleResId)
        )
        if (action.actionType.opensScreen) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.textSecondary
            )
        }
    }
}

@Composable
private fun CompletedHabitRow(habit: CompletedHabit, onUndoClick: () -> Unit) {
    val colors = MaterialTheme.extendedColors
    NextActionRowLayout {
        Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = null,
            tint = colors.brand,
            modifier = Modifier
                .background(colors.brandTint, CircleShape)
                .size(24.dp)
                .padding(4.dp)
        )
        NextActionTexts(
            title = stringResource(habit.nameResId),
            subtitle = stringResource(habit.statusResId)
        )
        TextButton(onClick = onUndoClick) { Text(text = stringResource(R.string.undo_delete)) }
    }
}

@Composable
private fun NextActionRowLayout(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        content = content
    )
}

@Composable
private fun RowScope.NextActionTexts(title: String, subtitle: String) {
    Column(
        modifier = Modifier
            .weight(1f)
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.subtitle1,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = subtitle,
            fontSize = 13.sp,
            color = MaterialTheme.extendedColors.textSecondary
        )
    }
}

private val ActionType.icon: ImageVector
    get() = when (this) {
        ActionType.NavigateToTodo -> Icons.Outlined.Notifications
        ActionType.ShareText -> Icons.Filled.Share
        ActionType.NavigateToSurah, ActionType.NavigateToAdhkaar -> Icons.AutoMirrored.Outlined.MenuBook
        is ActionType.MarkAsComplete -> Icons.Outlined.CheckBoxOutlineBlank
    }

private val ActionType.opensScreen: Boolean
    get() = when (this) {
        ActionType.NavigateToTodo, ActionType.NavigateToSurah, ActionType.NavigateToAdhkaar -> true
        ActionType.ShareText, is ActionType.MarkAsComplete -> false
    }
