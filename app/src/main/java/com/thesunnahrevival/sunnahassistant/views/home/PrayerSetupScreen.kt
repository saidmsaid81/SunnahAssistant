package com.thesunnahrevival.sunnahassistant.views.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Card
import androidx.compose.material.Divider
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.views.customviews.LinkButton
import com.thesunnahrevival.sunnahassistant.views.customviews.PrimaryButton
import com.thesunnahrevival.sunnahassistant.views.settings.SettingsClickableRow
import com.thesunnahrevival.sunnahassistant.views.settings.SettingsDropdownRow

/** [prayerTimes] start with Fajr, and are empty while they are not known. */
@Immutable
data class PrayerSetupUiState(
    val city: String? = null,
    val prayerTimes: List<String> = emptyList(),
    val calculationMethodIndex: Int = 0,
    val asrMethodIndex: Int = 0
)

@Composable
fun PrayerSetupScreen(
    uiState: PrayerSetupUiState,
    onCityClick: () -> Unit,
    onCalculationMethodSelected: (Int) -> Unit,
    onAsrMethodSelected: (Int) -> Unit,
    onTurnOnClick: () -> Unit,
    onNotNowClick: () -> Unit
) {
    val extendedColors = MaterialTheme.extendedColors
    Surface(modifier = Modifier.fillMaxSize(), color = extendedColors.screenBackground) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ScreenHeading(
                    title = stringResource(R.string.where_do_you_pray),
                    text = stringResource(R.string.where_do_you_pray_description)
                )
                PrayerOptions(
                    uiState, onCityClick, onCalculationMethodSelected, onAsrMethodSelected
                )
                TodaysPrayerTimes(uiState)
            }
            Column(
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PrimaryButton(
                    text = stringResource(R.string.turn_on_prayer_alerts),
                    onClick = onTurnOnClick,
                    enabled = uiState.city != null
                )
                LinkButton(stringResource(R.string.not_now), onNotNowClick)
            }
        }
    }
}

@Composable
internal fun ScreenHeading(title: String, text: String) {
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

@Composable
private fun PrayerOptions(
    uiState: PrayerSetupUiState,
    onCityClick: () -> Unit,
    onCalculationMethodSelected: (Int) -> Unit,
    onAsrMethodSelected: (Int) -> Unit
) {
    val methods = stringArrayResource(R.array.calculation_methods).toList()
    val asrMethods = stringArrayResource(R.array.asr_juristic_method).toList()
    Card(
        shape = RoundedCornerShape(12.dp),
        backgroundColor = MaterialTheme.extendedColors.cardBackground,
        elevation = 4.dp
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            SettingsClickableRow(
                title = stringResource(R.string.city),
                value = uiState.city ?: stringResource(R.string.tap_to_enter_your_city),
                onClick = onCityClick
            )
            Divider(color = MaterialTheme.extendedColors.divider)
            SettingsDropdownRow(
                title = stringResource(R.string.calculation_method),
                selectedValue = methods[uiState.calculationMethodIndex],
                options = methods,
                selectedIndex = uiState.calculationMethodIndex,
                onOptionSelected = onCalculationMethodSelected
            )
            Divider(color = MaterialTheme.extendedColors.divider)
            SettingsDropdownRow(
                title = stringResource(R.string.asr_method),
                selectedValue = asrMethods[uiState.asrMethodIndex],
                options = asrMethods,
                selectedIndex = uiState.asrMethodIndex,
                onOptionSelected = onAsrMethodSelected
            )
        }
    }
}

@Composable
private fun TodaysPrayerTimes(uiState: PrayerSetupUiState) {
    val extendedColors = MaterialTheme.extendedColors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Card(
            shape = RoundedCornerShape(12.dp),
            backgroundColor = extendedColors.cardBackground,
            elevation = 4.dp
        ) {
            Row(modifier = Modifier.padding(horizontal = 4.dp, vertical = 14.dp)) {
                stringArrayResource(R.array.prayer_short_names).forEachIndexed { index, name ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .semantics(mergeDescendants = true) {},
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.caption,
                            color = extendedColors.textSecondary,
                            maxLines = 1
                        )
                        Text(
                            text = uiState.prayerTimes.getOrElse(index) { "–" },
                            style = MaterialTheme.typography.caption,
                            fontWeight = FontWeight.Bold,
                            color = extendedColors.textPrimary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
        Box(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(
                    when {
                        uiState.city == null -> R.string.prayer_times_need_city
                        uiState.prayerTimes.isEmpty() -> R.string.no_prayer_times_today
                        else -> R.string.compare_with_your_mosque
                    }
                ),
                style = MaterialTheme.typography.body2,
                color = extendedColors.textSecondary
            )
        }
    }
}
