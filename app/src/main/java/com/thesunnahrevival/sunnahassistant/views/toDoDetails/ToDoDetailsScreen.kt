package com.thesunnahrevival.sunnahassistant.views.toDoDetails

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.AlertDialog
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Scaffold
import androidx.compose.material.Snackbar
import androidx.compose.material.SnackbarHost
import androidx.compose.material.SnackbarHostState
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.Frequency
import com.thesunnahrevival.sunnahassistant.theme.extendedColors

@Immutable
data class SnackbarMessage(
    val id: Int,
    val message: String
)

@Immutable
data class ToDoDetailsUiState(
    val name: String,
    val additionalInfo: String,
    val frequency: Frequency,
    val frequencyOptions: List<String>,
    val category: String,
    val categoryOptions: List<String>,
    val dateLabel: String,
    val selectedDaysLabel: String,
    val timeLabel: String,
    val isTimeSet: Boolean,
    val notifyLabel: String,
    val notifyOptions: List<String>,
    val selectedNotifyOptionIndex: Int,
    val isComplete: Boolean,
    val markAsCompleteOptions: List<String>,
    val isAutomaticPrayerTime: Boolean,
    val tipText: String,
    val isTipClickable: Boolean,
    val showDeleteOneTimeDialog: Boolean,
    val snackbarMessage: SnackbarMessage?
)

@Composable
fun ToDoDetailsScreen(
    uiState: ToDoDetailsUiState,
    onNameChange: (String) -> Unit,
    onFrequencySelected: (Int) -> Unit,
    onDisabledFrequencyClick: () -> Unit,
    onCategorySelected: (Int) -> Unit,
    onDisabledCategoryClick: () -> Unit,
    onDateClick: () -> Unit,
    onSelectDaysClick: () -> Unit,
    onTimeClick: () -> Unit,
    onNotifyOptionSelected: (Int) -> Unit,
    onMarkAsCompleteSelected: (Int) -> Unit,
    onAdditionalInfoChange: (String) -> Unit,
    onTipClick: () -> Unit,
    onConfirmDeleteOneTime: () -> Unit,
    onDismissDeleteOneTime: () -> Unit,
    onSnackbarShown: (Int) -> Unit
) {
    val extendedColors = MaterialTheme.extendedColors
    val snackbarHostState = remember { SnackbarHostState() }
    val nameFocusRequester = remember { FocusRequester() }
    val detailsFocusRequester = remember { FocusRequester() }

    LaunchedEffect(uiState.snackbarMessage?.id) {
        val currentMessage = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(currentMessage.message)
        onSnackbarShown(currentMessage.id)
    }

    val frequencyLabel = uiState.frequencyOptions.getOrElse(uiState.frequency.ordinal) { "" }
    val selectedCategoryIndex = uiState.categoryOptions.indexOf(uiState.category)
    val selectedCompleteIndex = if (uiState.isComplete) 1 else 0
    val markAsCompleteLabel = uiState.markAsCompleteOptions.getOrElse(selectedCompleteIndex) { "" }

    Scaffold(
        backgroundColor = extendedColors.screenBackground,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    backgroundColor = extendedColors.snackbarBackground,
                    contentColor = extendedColors.snackbarContent,
                    actionColor = extendedColors.snackbarAction
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ToDoEditableFieldRow(
                iconRes = R.drawable.ic_name,
                iconContentDescription = stringResource(R.string.to_do_name_label),
                label = stringResource(R.string.to_do_name_label),
                value = uiState.name,
                placeholder = stringResource(R.string.to_do_name_hint),
                enabled = !uiState.isAutomaticPrayerTime,
                singleLine = true,
                focusRequester = nameFocusRequester,
                onValueChange = onNameChange
            )

            ToDoDropdownRow(
                iconRes = R.drawable.ic_repeat,
                iconContentDescription = stringResource(R.string.frequency),
                label = stringResource(R.string.frequency),
                value = frequencyLabel,
                options = uiState.frequencyOptions,
                selectedIndex = uiState.frequency.ordinal,
                isLocked = uiState.isAutomaticPrayerTime,
                onLockedClick = onDisabledFrequencyClick,
                onOptionSelected = onFrequencySelected
            )

            ToDoDropdownRow(
                iconRes = R.drawable.ic_category,
                iconContentDescription = stringResource(R.string.to_do_category),
                label = stringResource(R.string.to_do_category),
                value = uiState.category,
                options = uiState.categoryOptions,
                selectedIndex = selectedCategoryIndex,
                isLocked = uiState.isAutomaticPrayerTime,
                onLockedClick = onDisabledCategoryClick,
                onOptionSelected = onCategorySelected
            )

            if (uiState.frequency == Frequency.OneTime || uiState.frequency == Frequency.Monthly) {
                ToDoActionRow(
                    iconRes = R.drawable.ic_select_day,
                    iconContentDescription = stringResource(R.string.date),
                    label = stringResource(R.string.date),
                    value = uiState.dateLabel,
                    onClick = onDateClick
                )
            }

            if (uiState.frequency == Frequency.Weekly) {
                ToDoActionRow(
                    iconRes = R.drawable.ic_select_day,
                    iconContentDescription = stringResource(R.string.select_days),
                    label = stringResource(R.string.select_days),
                    value = uiState.selectedDaysLabel,
                    onClick = onSelectDaysClick
                )
            }

            ToDoActionRow(
                iconRes = R.drawable.ic_clock,
                iconContentDescription = stringResource(R.string.time_label),
                label = stringResource(R.string.time_label),
                value = uiState.timeLabel,
                isValueMuted = uiState.isAutomaticPrayerTime,
                onClick = onTimeClick
            )

            ToDoDropdownRow(
                iconRes = R.drawable.ic_notifications_on,
                iconContentDescription = stringResource(R.string.notify),
                label = stringResource(R.string.notify),
                value = uiState.notifyLabel,
                options = uiState.notifyOptions,
                selectedIndex = uiState.selectedNotifyOptionIndex,
                enabled = uiState.isTimeSet,
                onOptionSelected = onNotifyOptionSelected
            )

            ToDoDropdownRow(
                iconRes = R.drawable.ic_check,
                iconContentDescription = stringResource(R.string.mark_as_complete),
                label = stringResource(R.string.mark_as_complete),
                value = markAsCompleteLabel,
                options = uiState.markAsCompleteOptions,
                selectedIndex = selectedCompleteIndex,
                onOptionSelected = onMarkAsCompleteSelected
            )

            ToDoEditableFieldRow(
                iconRes = R.drawable.ic_additional_details,
                iconContentDescription = stringResource(R.string.more_details),
                label = stringResource(R.string.more_details),
                value = uiState.additionalInfo,
                placeholder = stringResource(R.string.enter_additional_details),
                enabled = true,
                singleLine = false,
                focusRequester = detailsFocusRequester,
                onValueChange = onAdditionalInfoChange
            )

            if (uiState.tipText.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                ToDoTipRow(
                    text = uiState.tipText,
                    clickable = uiState.isTipClickable,
                    onClick = onTipClick
                )
            }
        }
    }

    if (uiState.showDeleteOneTimeDialog) {
        AlertDialog(
            onDismissRequest = onDismissDeleteOneTime,
            backgroundColor = extendedColors.cardBackground,
            contentColor = extendedColors.textPrimary,
            title = {
                Text(
                    text = stringResource(R.string.delete_to_do_title),
                    color = extendedColors.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.delete_to_do_confirmation),
                    color = extendedColors.textSecondary,
                    fontSize = 15.sp
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmDeleteOneTime) {
                    Text(
                        text = stringResource(R.string.yes).uppercase(),
                        color = MaterialTheme.colors.primary
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDeleteOneTime) {
                    Text(
                        text = stringResource(R.string.no).uppercase(),
                        color = MaterialTheme.colors.primary
                    )
                }
            }
        )
    }
}

@Composable
private fun ToDoEditableFieldRow(
    @DrawableRes iconRes: Int,
    iconContentDescription: String,
    label: String,
    value: String,
    placeholder: String,
    enabled: Boolean,
    singleLine: Boolean,
    focusRequester: FocusRequester,
    onValueChange: (String) -> Unit
) {
    val extendedColors = MaterialTheme.extendedColors
    val rowModifier = if (enabled) {
        Modifier
            .fillMaxWidth()
            .clickable { focusRequester.requestFocus() }
            .padding(vertical = 2.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    }

    Row(
        modifier = rowModifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ToDoRowIcon(iconRes = iconRes, contentDescription = iconContentDescription)

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                color = extendedColors.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                singleLine = singleLine,
                textStyle = TextStyle(
                    color = if (enabled) extendedColors.textPrimary else extendedColors.textTertiary,
                    fontSize = 15.sp,
                    fontFamily = MaterialTheme.typography.body1.fontFamily
                ),
                cursorBrush = SolidColor(MaterialTheme.colors.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                decorationBox = { innerTextField ->
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                color = if (enabled) extendedColors.textSecondary else extendedColors.textTertiary,
                                fontSize = 15.sp
                            )
                        }
                        innerTextField()
                    }
                }
            )
        }
    }
}

@Composable
private fun ToDoActionRow(
    @DrawableRes iconRes: Int,
    iconContentDescription: String,
    label: String,
    value: String,
    isValueMuted: Boolean = false,
    onClick: () -> Unit
) {
    val extendedColors = MaterialTheme.extendedColors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ToDoRowIcon(iconRes = iconRes, contentDescription = iconContentDescription)

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                color = extendedColors.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = value,
                color = if (isValueMuted) extendedColors.textTertiary else extendedColors.textPrimary,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
private fun ToDoDropdownRow(
    @DrawableRes iconRes: Int,
    iconContentDescription: String,
    label: String,
    value: String,
    options: List<String>,
    selectedIndex: Int,
    enabled: Boolean = true,
    isLocked: Boolean = false,
    onLockedClick: (() -> Unit)? = null,
    onOptionSelected: (Int) -> Unit
) {
    val extendedColors = MaterialTheme.extendedColors
    var expanded by remember { mutableStateOf(false) }

    val labelColor = if (enabled) extendedColors.textPrimary else extendedColors.textTertiary
    val valueColor = when {
        !enabled || isLocked -> extendedColors.textTertiary
        else -> extendedColors.textPrimary
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled) {
                    if (isLocked) {
                        onLockedClick?.invoke()
                    } else if (options.isNotEmpty()) {
                        expanded = true
                    }
                }
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ToDoRowIcon(
                iconRes = iconRes,
                contentDescription = iconContentDescription,
                dimmed = !enabled
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = label,
                    color = labelColor,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = value,
                    color = valueColor,
                    fontSize = 14.sp
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEachIndexed { index, option ->
                DropdownMenuItem(
                    onClick = {
                        expanded = false
                        onOptionSelected(index)
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = option,
                            color = extendedColors.textPrimary,
                            fontWeight = if (index == selectedIndex) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (index == selectedIndex) {
                            Spacer(modifier = Modifier.width(12.dp))
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colors.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToDoTipRow(
    text: String,
    clickable: Boolean,
    onClick: () -> Unit
) {
    val extendedColors = MaterialTheme.extendedColors
    val rowModifier = if (clickable) {
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    }

    Row(
        modifier = rowModifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ToDoRowIcon(
            iconRes = R.drawable.ic_info,
            contentDescription = stringResource(R.string.info)
        )

        Text(
            text = text,
            color = extendedColors.textSecondary,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ToDoRowIcon(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    dimmed: Boolean = false
) {
    val extendedColors = MaterialTheme.extendedColors
    val tint = if (dimmed) {
        extendedColors.textTertiary.copy(alpha = 0.7f)
    } else {
        extendedColors.infoIcon
    }
    Icon(
        painter = painterResource(id = iconRes),
        contentDescription = contentDescription,
        tint = tint,
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .size(24.dp)
    )
}
