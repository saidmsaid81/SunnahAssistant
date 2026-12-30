package com.thesunnahrevival.sunnahassistant.views.dialogs

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Text
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.utilities.formatNumber
import kotlin.math.abs

/** [initialOffset] and the saved offset are in minutes, negative when the reminder comes before the time. */
@Composable
fun EnterOffsetDialog(initialOffset: Int, onSave: (Int) -> Unit, onDismiss: () -> Unit) {
    var hours by rememberSaveable { mutableStateOf(formatNumber(abs(initialOffset) / 60)) }
    var minutes by rememberSaveable { mutableStateOf(formatNumber(abs(initialOffset) % 60)) }
    var isBefore by rememberSaveable { mutableStateOf(initialOffset < 1) }

    SunnahAssistantDialog(onDismissRequest = onDismiss) {
        EnterOffsetDialogContent(
            hours = hours,
            minutes = minutes,
            isBefore = isBefore,
            options = stringArrayResource(R.array.offset_options).toList(),
            onHoursChange = { hours = it },
            onMinutesChange = { minutes = it },
            onOffsetTypeChange = { isBefore = it },
            onSave = {
                val offset = (hours.toIntOrNull() ?: 0) * 60 + (minutes.toIntOrNull() ?: 0)
                onSave(if (isBefore) -offset else offset)
            },
            onCancel = onDismiss
        )
    }
}

@Composable
private fun EnterOffsetDialogContent(
    hours: String,
    minutes: String,
    isBefore: Boolean,
    options: List<String>,
    onHoursChange: (String) -> Unit,
    onMinutesChange: (String) -> Unit,
    onOffsetTypeChange: (Boolean) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit
) {
    val extendedColors = MaterialTheme.extendedColors
    var dropdownExpanded by remember { mutableStateOf(false) }

    SunnahAssistantDialogContent(
        title = stringResource(R.string.custom_reminder_offset),
        positiveButtonText = stringResource(R.string.save),
        onPositiveClick = onSave,
        negativeButtonText = stringResource(R.string.cancel),
        onNegativeClick = onCancel
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            OutlinedTextField(
                value = hours,
                onValueChange = { input ->
                    if (input.length <= 2 && input.all { it.isDigit() }) {
                        onHoursChange(input)
                    }
                },
                placeholder = { Text(formatNumber(0).repeat(2), textAlign = TextAlign.Center) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                textStyle = MaterialTheme.typography.body1.copy(textAlign = TextAlign.Center),
                colors = TextFieldDefaults.outlinedTextFieldColors(
                    textColor = extendedColors.textPrimary,
                    cursorColor = MaterialTheme.colors.primary,
                    focusedBorderColor = MaterialTheme.colors.primary,
                    unfocusedBorderColor = extendedColors.cardBorder,
                    placeholderColor = extendedColors.textTertiary
                ),
                modifier = Modifier.width(62.dp)
            )

            Spacer(modifier = Modifier.width(6.dp))

            Text(
                text = stringResource(R.string.hours),
                style = MaterialTheme.typography.body2,
                color = extendedColors.textSecondary,
                fontSize = 13.sp
            )

            Spacer(modifier = Modifier.width(10.dp))

            OutlinedTextField(
                value = minutes,
                onValueChange = { input ->
                    if (input.length <= 2 && input.all { it.isDigit() }) {
                        onMinutesChange(input)
                    }
                },
                placeholder = { Text(formatNumber(0).repeat(2), textAlign = TextAlign.Center) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                textStyle = MaterialTheme.typography.body1.copy(textAlign = TextAlign.Center),
                colors = TextFieldDefaults.outlinedTextFieldColors(
                    textColor = extendedColors.textPrimary,
                    cursorColor = MaterialTheme.colors.primary,
                    focusedBorderColor = MaterialTheme.colors.primary,
                    unfocusedBorderColor = extendedColors.cardBorder,
                    placeholderColor = extendedColors.textTertiary
                ),
                modifier = Modifier.width(62.dp)
            )

            Spacer(modifier = Modifier.width(6.dp))

            Text(
                text = stringResource(R.string.minutes_label),
                style = MaterialTheme.typography.body2,
                color = extendedColors.textSecondary,
                fontSize = 13.sp
            )

            Spacer(modifier = Modifier.width(10.dp))

            // DropdownMenu replacing legacy Spinner
            Box {
                Row(
                    modifier = Modifier
                        .border(
                            width = 1.dp,
                            color = extendedColors.cardBorder,
                            shape = RoundedCornerShape(4.dp)
                        )
                        .clickable { dropdownExpanded = true }
                        .padding(horizontal = 8.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = options.getOrElse(if (isBefore) 0 else 1) { "" },
                        color = extendedColors.textPrimary,
                        style = MaterialTheme.typography.body2,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Filled.ArrowDropDown,
                        contentDescription = null,
                        tint = extendedColors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                DropdownMenu(
                    expanded = dropdownExpanded,
                    onDismissRequest = { dropdownExpanded = false }
                ) {
                    options.forEachIndexed { index, option ->
                        val isOptionBefore = (index == 0)
                        DropdownMenuItem(
                            onClick = {
                                dropdownExpanded = false
                                onOffsetTypeChange(isOptionBefore)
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
                                    fontWeight = if (isBefore == isOptionBefore) FontWeight.Bold else FontWeight.Normal
                                )
                                if (isBefore == isOptionBefore) {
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
    }
}
