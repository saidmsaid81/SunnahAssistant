package com.thesunnahrevival.sunnahassistant.views.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Card
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.Icons
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.views.customviews.LinkButton
import com.thesunnahrevival.sunnahassistant.views.customviews.PrimaryButton
import com.thesunnahrevival.sunnahassistant.views.customviews.ScreenHeading
import com.thesunnahrevival.sunnahassistant.views.settings.SettingsClickableRow
import com.thesunnahrevival.sunnahassistant.views.settings.SettingsDropdownRow

/** [calculatedTime] is null on a day when it cannot be calculated. */
@Immutable
data class PrayerSetupTime(val calculatedTime: String?, val fixedTime: String?)

/** [prayers] start with Fajr, and are empty while there is no city. */
@Immutable
data class PrayerSetupUiState(
    val city: String? = null,
    val isCityFieldShown: Boolean = false,
    val isSearchingCity: Boolean = false,
    val cityError: String? = null,
    val prayers: List<PrayerSetupTime> = emptyList(),
    val calculationMethodIndex: Int = 0,
    val asrMethodIndex: Int = 0,
    val alertSound: String = ""
)

@Composable
fun PrayerSetupScreen(
    uiState: PrayerSetupUiState,
    onCityClick: () -> Unit,
    onCityInputChange: () -> Unit,
    onCitySearch: (String) -> Unit,
    onCalculationMethodSelected: (Int) -> Unit,
    onAsrMethodSelected: (Int) -> Unit,
    onAlertSoundClick: () -> Unit,
    onPrayerClick: (Int) -> Unit,
    onTurnOnClick: () -> Unit,
    onNotNowClick: () -> Unit
) {
    var cityInput by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue())
    }
    // Opens the keyboard once for each time the city is asked for, and not again after a rotation.
    var isKeyboardDue by rememberSaveable { mutableStateOf(true) }
    val cityFocusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    fun openKeyboard() {
        cityFocusRequester.requestFocus()
        keyboard?.show()
    }

    fun searchCity() {
        if (uiState.isSearchingCity) return
        val city = cityInput.text.trim()
        if (city.isEmpty()) openKeyboard() else keyboard?.hide()
        onCitySearch(city)
    }

    LaunchedEffect(uiState.isCityFieldShown) {
        if (uiState.isCityFieldShown && isKeyboardDue) {
            isKeyboardDue = false
            openKeyboard()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.extendedColors.screenBackground
    ) {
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
                    uiState = uiState,
                    onCalculationMethodSelected = onCalculationMethodSelected,
                    onAsrMethodSelected = onAsrMethodSelected,
                    onAlertSoundClick = onAlertSoundClick
                ) {
                    if (uiState.isCityFieldShown) {
                        CityField(
                            input = cityInput,
                            errorMessage = uiState.cityError,
                            onInputChange = {
                                // Moving the cursor also comes here, and must not clear the error
                                val isTextChanged = it.text != cityInput.text
                                cityInput = it
                                if (isTextChanged) onCityInputChange()
                            },
                            onSearch = ::searchCity,
                            modifier = Modifier.focusRequester(cityFocusRequester)
                        )
                    } else {
                        val city = uiState.city.orEmpty()
                        SettingsClickableRow(
                            title = stringResource(R.string.city),
                            value = city,
                            onClick = {
                                cityInput = TextFieldValue(city, TextRange(city.length))
                                isKeyboardDue = true
                                onCityClick()
                            }
                        )
                    }
                }
                TodaysPrayerTimes(uiState, onPrayerClick)
            }
            Column(
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (uiState.isCityFieldShown) {
                    PrimaryButton(
                        text = stringResource(R.string.show_prayer_times),
                        onClick = ::searchCity,
                        isLoading = uiState.isSearchingCity
                    )
                } else {
                    PrimaryButton(
                        text = stringResource(R.string.turn_on_prayer_alerts),
                        onClick = onTurnOnClick,
                        enabled = uiState.city != null
                    )
                }
                LinkButton(stringResource(R.string.not_now), onNotNowClick)
            }
        }
    }
}

@Composable
private fun PrayerOptions(
    uiState: PrayerSetupUiState,
    onCalculationMethodSelected: (Int) -> Unit,
    onAsrMethodSelected: (Int) -> Unit,
    onAlertSoundClick: () -> Unit,
    cityRow: @Composable () -> Unit
) {
    val methods = stringArrayResource(R.array.calculation_methods).toList()
    val asrMethods = stringArrayResource(R.array.asr_juristic_method).toList()
    Card(
        shape = RoundedCornerShape(12.dp),
        backgroundColor = MaterialTheme.extendedColors.cardBackground,
        elevation = 4.dp
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            cityRow()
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
            Divider(color = MaterialTheme.extendedColors.divider)
            SettingsClickableRow(
                title = stringResource(R.string.alert_sound),
                value = uiState.alertSound,
                onClick = onAlertSoundClick
            )
        }
    }
}

@Composable
private fun TodaysPrayerTimes(uiState: PrayerSetupUiState, onPrayerClick: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Card(
            shape = RoundedCornerShape(12.dp),
            backgroundColor = MaterialTheme.extendedColors.cardBackground,
            elevation = 4.dp
        ) {
            Column {
                PrayerTimesHeading(uiState)
                Row(modifier = Modifier.padding(horizontal = 4.dp)) {
                    stringArrayResource(R.array.prayer_short_names).forEachIndexed { index, name ->
                        PrayerTimeColumn(
                            name = name,
                            prayer = uiState.prayers.getOrNull(index),
                            onClick = { onPrayerClick(index) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
        if (uiState.city != null) Note(stringResource(R.string.more_in_prayer_time_settings))
    }
}

/** Above the times, so that they are read as an answer to check and not only as information. */
@Composable
private fun PrayerTimesHeading(uiState: PrayerSetupUiState) {
    Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp)) {
        when {
            uiState.city == null -> Note(stringResource(R.string.prayer_times_need_city))
            uiState.prayers.any { it.calculatedTime == null } ->
                Note(stringResource(R.string.no_prayer_times_today))
            else -> {
                Text(
                    text = stringResource(R.string.do_these_match_your_mosque),
                    style = MaterialTheme.typography.body1,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.extendedColors.textPrimary
                )
                Note(stringResource(R.string.tap_a_time_to_change_it))
            }
        }
    }
}

/** [prayer] is null while there is no city, and then it cannot be changed. */
@Composable
private fun PrayerTimeColumn(
    name: String,
    prayer: PrayerSetupTime?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = MaterialTheme.extendedColors
    Column(
        modifier = modifier
            .clickable(enabled = prayer != null, role = Role.Button, onClick = onClick)
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.caption,
            color = extendedColors.textSecondary,
            maxLines = 1
        )
        Text(
            text = prayer?.fixedTime ?: prayer?.calculatedTime ?: "–",
            style = MaterialTheme.typography.caption,
            fontWeight = FontWeight.Bold,
            color = if (prayer == null) extendedColors.textPrimary else extendedColors.brand,
            textAlign = TextAlign.Center
        )
        if (prayer != null) EditHint(isFixed = prayer.fixedTime != null)
    }
}

@Composable
private fun EditHint(isFixed: Boolean) {
    val extendedColors = MaterialTheme.extendedColors
    Row(
        modifier = Modifier.padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        if (isFixed) {
            Text(
                text = stringResource(R.string.fixed),
                style = MaterialTheme.typography.caption,
                color = extendedColors.textSecondary,
                maxLines = 1
            )
        }
        Icon(
            imageVector = Icons.Default.Edit,
            contentDescription = null,
            tint = extendedColors.brand,
            modifier = Modifier.size(14.dp)
        )
    }
}

@Composable
private fun Note(text: String) = Text(
    text = text,
    style = MaterialTheme.typography.body2,
    color = MaterialTheme.extendedColors.textSecondary
)
