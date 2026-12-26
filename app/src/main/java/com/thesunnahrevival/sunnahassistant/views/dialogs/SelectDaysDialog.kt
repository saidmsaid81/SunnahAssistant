package com.thesunnahrevival.sunnahassistant.views.dialogs

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.Checkbox
import androidx.compose.material.CheckboxDefaults
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.utilities.getLocale
import java.text.DateFormatSymbols

/** Days are numbered as in [java.util.Calendar]: 1 is Sunday. [onConfirm] may get no days at all. */
@Composable
fun SelectDaysDialog(
    initialDays: Set<Int>,
    onConfirm: (Set<Int>) -> Unit,
    onDismiss: () -> Unit
) {
    // Saved as a list: the days may come in as a set that cannot be saved.
    var checkedDays by rememberSaveable { mutableStateOf(initialDays.toList()) }
    val locale = getLocale()
    val weekdays = remember(locale) { DateFormatSymbols.getInstance(locale).weekdays }

    SunnahAssistantDialog(onDismissRequest = onDismiss) {
        SunnahAssistantDialogContent(
            title = stringResource(R.string.select_atleast_one_day),
            positiveButtonText = stringResource(R.string.ok),
            onPositiveClick = { onConfirm(checkedDays.toSet()) },
            onNegativeClick = onDismiss
        ) {
            for (day in 1..7) {
                DayRow(
                    name = weekdays[day],
                    isChecked = day in checkedDays,
                    onCheckedChange = { isChecked ->
                        checkedDays = if (isChecked) checkedDays + day else checkedDays - day
                    }
                )
            }
        }
    }
}

@Composable
private fun DayRow(name: String, isChecked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val extendedColors = MaterialTheme.extendedColors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = isChecked, role = Role.Checkbox, onValueChange = onCheckedChange)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = isChecked,
            onCheckedChange = null,
            colors = CheckboxDefaults.colors(
                checkedColor = MaterialTheme.colors.primary,
                uncheckedColor = extendedColors.textSecondary,
                checkmarkColor = Color.White
            )
        )
        Text(
            text = name,
            style = MaterialTheme.typography.body1,
            color = extendedColors.textPrimary,
            modifier = Modifier.padding(start = 16.dp)
        )
    }
}
