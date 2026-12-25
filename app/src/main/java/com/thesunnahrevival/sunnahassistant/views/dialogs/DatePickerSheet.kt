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
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.utilities.getLocale
import com.thesunnahrevival.sunnahassistant.views.customviews.SunnahCalendar
import java.time.LocalDate
import java.util.Locale

@Composable
fun DatePickerSheet(
    selectedDate: LocalDate,
    today: LocalDate,
    showAllMonths: Boolean,
    showHijriDate: Boolean,
    onDateSelected: (LocalDate) -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    locale: Locale = getLocale()
) {
    val extendedColors = MaterialTheme.extendedColors

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = extendedColors.calendarBackground
    ) {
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
                locale = locale,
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
}
