package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Checkbox
import androidx.compose.material.CheckboxDefaults
import androidx.compose.material.MaterialTheme
import androidx.compose.material.RadioButton
import androidx.compose.material.RadioButtonDefaults
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.audio.ListeningSelection
import com.thesunnahrevival.sunnahassistant.data.model.entity.Surah
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.views.customviews.LinkButton
import com.thesunnahrevival.sunnahassistant.views.customviews.PrimaryButton

private enum class SelectionMode(@StringRes val label: Int) {
    SURAHS(R.string.audio_mode_surahs),
    PAGES(R.string.audio_mode_pages),
    AYAHS(R.string.audio_mode_ayahs)
}

/** Whole surahs, a range of pages, or a range of ayahs. Nothing changes until the user taps Done. */
@Composable
internal fun QuranAudioSelectionSheet(
    selection: ListeningSelection,
    surahs: List<Surah>,
    currentPage: Int,
    onBackClick: () -> Unit,
    onDone: (ListeningSelection) -> Unit,
    modifier: Modifier = Modifier
) {
    var mode by rememberSaveable { mutableStateOf(getMode(selection)) }
    var isPickingSurah by rememberSaveable { mutableStateOf(false) }
    val firstSurah = surahs[getFirstSurahId(selection, surahs) - 1]
    // Keeps what was chosen in one mode while the user looks at another.
    val stateHolder = rememberSaveableStateHolder()

    Column(modifier = modifier) {
        if (!isPickingSurah) {
            AudioSheetHeader(stringResource(R.string.audio_what_to_play), onBackClick = onBackClick)
            ModeSwitch(mode, onModeChange = { mode = it })
        }
        stateHolder.SaveableStateProvider(mode) {
            when (mode) {
                SelectionMode.SURAHS -> SurahsSelection(
                    surahs = surahs,
                    selection = selection as? ListeningSelection.Surahs
                        ?: ListeningSelection.Surahs(setOf(firstSurah.id)),
                    onDone = onDone
                )
                SelectionMode.PAGES -> PagesSelection(
                    surahs = surahs,
                    selection = selection as? ListeningSelection.Pages
                        ?: ListeningSelection.Pages(currentPage, currentPage),
                    onDone = onDone
                )
                SelectionMode.AYAHS -> AyahsSelection(
                    surahs = surahs,
                    selection = selection as? ListeningSelection.Ayahs
                        ?: ListeningSelection.Ayahs(firstSurah.id, 1, firstSurah.verseCount),
                    isPickingSurah = isPickingSurah,
                    onPickingSurahChange = { isPickingSurah = it },
                    onDone = onDone
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.SurahsSelection(
    surahs: List<Surah>,
    selection: ListeningSelection.Surahs,
    onDone: (ListeningSelection) -> Unit
) {
    var surahIds by rememberSaveable { mutableStateOf(selection.surahIds.toList()) }
    SurahsContent(surahs, surahIds, onSurahIdsChange = { surahIds = it })
    DoneButton(enabled = surahIds.isNotEmpty()) { onDone(ListeningSelection.Surahs(surahIds.toSet())) }
}

/** The range may be the wrong way round until the user taps Done. */
@Composable
private fun ColumnScope.PagesSelection(
    surahs: List<Surah>,
    selection: ListeningSelection.Pages,
    onDone: (ListeningSelection) -> Unit
) {
    var first by rememberSaveable { mutableStateOf(selection.first) }
    var last by rememberSaveable { mutableStateOf(selection.last) }
    val range = 1..TOTAL_QURAN_PAGES
    RangeContent {
        NumberRow(R.string.audio_from_page, first, range, getSurahName(findSurahOnPage(first, surahs))) { first = it }
        NumberRow(R.string.audio_to_page, last, range, getSurahName(findSurahOnPage(last, surahs))) { last = it }
    }
    DoneButton(enabled = first in range && last in range) {
        onDone(ListeningSelection.Pages(minOf(first, last), maxOf(first, last)))
    }
}

/** Like in [PagesSelection], the range may be the wrong way round. */
@Composable
private fun ColumnScope.AyahsSelection(
    surahs: List<Surah>,
    selection: ListeningSelection.Ayahs,
    isPickingSurah: Boolean,
    onPickingSurahChange: (Boolean) -> Unit,
    onDone: (ListeningSelection) -> Unit
) {
    var surahId by rememberSaveable { mutableStateOf(selection.surahId) }
    var first by rememberSaveable { mutableStateOf(selection.first) }
    var last by rememberSaveable { mutableStateOf(selection.last) }
    val surah = surahs[surahId - 1]
    val range = 1..surah.verseCount

    if (isPickingSurah) {
        SurahPicker(
            surahs = surahs,
            selectedSurahId = surahId,
            onSurahClick = {
                surahId = it.id
                first = 1
                last = it.verseCount
                onPickingSurahChange(false)
            },
            onBackClick = { onPickingSurahChange(false) }
        )
        return
    }
    RangeContent {
        NavigationRow(
            title = stringResource(R.string.audio_surah),
            value = getSurahName(surah),
            onClick = { onPickingSurahChange(true) }
        )
        NumberRow(R.string.audio_from_ayah, first, range) { first = it }
        NumberRow(R.string.audio_to_ayah, last, range) { last = it }
    }
    DoneButton(enabled = first in range && last in range) {
        onDone(ListeningSelection.Ayahs(surahId, minOf(first, last), maxOf(first, last)))
    }
}

@Composable
private fun DoneButton(enabled: Boolean, onClick: () -> Unit) = PrimaryButton(
    text = stringResource(R.string.audio_done),
    enabled = enabled,
    onClick = onClick,
    modifier = Modifier.padding(vertical = 8.dp)
)

private fun getMode(selection: ListeningSelection) = when (selection) {
    is ListeningSelection.Surahs -> SelectionMode.SURAHS
    is ListeningSelection.Pages -> SelectionMode.PAGES
    is ListeningSelection.Ayahs -> SelectionMode.AYAHS
}

private fun getFirstSurahId(selection: ListeningSelection, surahs: List<Surah>): Int = when (selection) {
    is ListeningSelection.Surahs -> selection.surahIds.min()
    is ListeningSelection.Pages -> findSurahOnPage(selection.first, surahs).id
    is ListeningSelection.Ayahs -> selection.surahId
}

/** The first that starts on the page, or else the one that carries on from the page before. */
private fun findSurahOnPage(page: Int, surahs: List<Surah>): Surah =
    surahs.find { it.startPage == page } ?: surahs.findLast { it.startPage < page } ?: surahs.first()

@Composable
private fun ModeSwitch(mode: SelectionMode, onModeChange: (SelectionMode) -> Unit) {
    val extendedColors = MaterialTheme.extendedColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(extendedColors.divider)
            .padding(4.dp)
    ) {
        SelectionMode.entries.forEach { entry ->
            val isSelected = entry == mode
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .then(if (isSelected) Modifier.background(extendedColors.cardBackground) else Modifier)
                    .selectable(selected = isSelected, role = Role.Tab) { onModeChange(entry) }
            ) {
                Text(
                    text = stringResource(entry.label),
                    color = if (isSelected) extendedColors.textPrimary else extendedColors.textSecondary,
                    fontSize = 14.sp,
                    fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.SurahsContent(
    surahs: List<Surah>,
    selectedIds: List<Int>,
    onSurahIdsChange: (List<Int>) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = getSurahCount(selectedIds.size),
            color = MaterialTheme.extendedColors.textSecondary,
            fontSize = 14.sp,
            modifier = Modifier.weight(1f)
        )
        LinkButton(stringResource(R.string.audio_whole_quran), { onSurahIdsChange(surahs.map { it.id }) })
        LinkButton(stringResource(R.string.audio_clear), { onSurahIdsChange(emptyList()) })
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (selectedIds.minOrNull() ?: 1) - 1)
    LazyColumn(state = listState, modifier = Modifier.weight(1f)) {
        items(surahs, key = { it.id }) { surah ->
            val isSelected = surah.id in selectedIds
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(isSelected, role = Role.Checkbox) {
                        onSurahIdsChange(if (isSelected) selectedIds - surah.id else selectedIds + surah.id)
                    }
                    .padding(vertical = 8.dp)
            ) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = null,
                    colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colors.primary)
                )
                SurahNameAndSize(surah)
            }
        }
    }
}

@Composable
private fun SurahPicker(
    surahs: List<Surah>,
    selectedSurahId: Int,
    onSurahClick: (Surah) -> Unit,
    onBackClick: () -> Unit
) = Column {
    BackHandler(onBack = onBackClick)
    AudioSheetHeader(stringResource(R.string.audio_surah), onBackClick = onBackClick)
    LazyColumn(state = rememberLazyListState(initialFirstVisibleItemIndex = selectedSurahId - 1)) {
        items(surahs, key = { it.id }) { surah ->
            val isSelected = surah.id == selectedSurahId
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(isSelected, role = Role.RadioButton) { onSurahClick(surah) }
                    .padding(vertical = 8.dp)
            ) {
                RadioButton(
                    selected = isSelected,
                    onClick = null,
                    colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colors.primary)
                )
                SurahNameAndSize(surah)
            }
        }
    }
}

@Composable
private fun SurahNameAndSize(surah: Surah) = Column(modifier = Modifier.padding(start = 12.dp)) {
    Text(
        text = "${formatNumber(surah.id)}. ${getSurahName(surah)}",
        color = MaterialTheme.extendedColors.textPrimary,
        fontSize = 15.sp
    )
    Text(
        text = getAyahCount(surah.verseCount),
        color = MaterialTheme.extendedColors.textSecondary,
        fontSize = 13.sp
    )
}

@Composable
private fun ColumnScope.RangeContent(content: @Composable ColumnScope.() -> Unit) = Column(
    modifier = Modifier
        .weight(1f)
        .verticalScroll(rememberScrollState()),
    content = content
)

/**
 * The number can be typed, because there are too many pages to step through. While typing it may be
 * out of the [range], or 0 when the field is empty.
 */
@Composable
private fun NumberRow(
    @StringRes title: Int,
    number: Int,
    range: IntRange,
    description: String? = null,
    onNumberChange: (Int) -> Unit
) = SheetRow {
    val label = stringResource(title)
    Column(modifier = Modifier.weight(1f)) {
        Text(text = label, color = MaterialTheme.extendedColors.textPrimary, fontSize = 16.sp)
        if (description != null && number in range) {
            Text(text = description, color = MaterialTheme.extendedColors.textSecondary, fontSize = 13.sp)
        }
    }
    StepButton(Icons.Filled.Remove, R.string.audio_decrease, number > range.first) {
        onNumberChange((number - 1).coerceIn(range))
    }
    NumberField(number, range, label, onNumberChange)
    StepButton(Icons.Filled.Add, R.string.audio_increase, number < range.last) {
        onNumberChange((number + 1).coerceIn(range))
    }
}

@Composable
private fun NumberField(number: Int, range: IntRange, label: String, onNumberChange: (Int) -> Unit) {
    val extendedColors = MaterialTheme.extendedColors
    BasicTextField(
        value = if (number == 0) "" else number.toString(),
        onValueChange = { text ->
            val digits = text.filter { it.isDigit() }.take(range.last.toString().length)
            onNumberChange(digits.toIntOrNull() ?: 0)
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        textStyle = TextStyle(
            color = extendedColors.textPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        ),
        cursorBrush = SolidColor(MaterialTheme.colors.primary),
        modifier = Modifier
            .width(60.dp)
            .border(
                1.dp,
                if (number in range) extendedColors.textTertiary else MaterialTheme.colors.error,
                RoundedCornerShape(8.dp)
            )
            .padding(vertical = 8.dp)
            .semantics { contentDescription = label }
    )
}
