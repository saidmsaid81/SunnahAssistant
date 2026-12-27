package com.thesunnahrevival.sunnahassistant.views.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.utilities.today
import com.thesunnahrevival.sunnahassistant.views.customviews.SunnahCalendar
import kotlinx.datetime.LocalDate

/** With [showAllMonths] false, only the day of the picked date has a meaning. */
@Composable
fun DatePickerSheet(
    initialDate: LocalDate,
    showAllMonths: Boolean,
    showHijriDate: Boolean,
    onConfirm: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedDate by rememberSaveable { mutableStateOf(initialDate) }
    val today = remember { today() }

    SunnahAssistantBottomSheet(
        onDismissRequest = onDismiss,
        backgroundColor = MaterialTheme.extendedColors.calendarBackground
    ) {
        DatePickerContent(
            selectedDate = selectedDate,
            today = today,
            showAllMonths = showAllMonths,
            showHijriDate = showHijriDate,
            onDateSelected = { selectedDate = it },
            onConfirm = { onConfirm(selectedDate) },
            onCancel = onDismiss
        )
    }
}

@Composable
private fun DatePickerContent(
    selectedDate: LocalDate,
    today: LocalDate,
    showAllMonths: Boolean,
    showHijriDate: Boolean,
    onDateSelected: (LocalDate) -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    val extendedColors = MaterialTheme.extendedColors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.pick_date),
            style = MaterialTheme.typography.h6,
            color = extendedColors.textPrimary,
            modifier = Modifier.padding(top = 16.dp)
        )

        SunnahCalendar(
            selectedDate = selectedDate,
            today = today,
            showHijriDate = showHijriDate,
            isOneMonth = !showAllMonths,
            onDateSelected = onDateSelected,
            modifier = Modifier.padding(16.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.cancel),
                style = MaterialTheme.typography.subtitle1,
                fontWeight = FontWeight.Bold,
                color = extendedColors.brand,
                modifier = Modifier
                    .clickable(role = Role.Button, onClick = onCancel)
                    .padding(16.dp)
            )

            Text(
                text = stringResource(R.string.ok),
                style = MaterialTheme.typography.subtitle1,
                fontWeight = FontWeight.Bold,
                color = extendedColors.brand,
                modifier = Modifier
                    .clickable(role = Role.Button, onClick = onConfirm)
                    .padding(16.dp)
            )
        }
    }
}
