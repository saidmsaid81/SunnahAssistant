package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Stop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.recitation.ShortVowel
import com.thesunnahrevival.sunnahassistant.recitation.SoundDifference
import com.thesunnahrevival.sunnahassistant.recitation.WordRecordings
import com.thesunnahrevival.sunnahassistant.recitation.isMissing
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.viewmodels.RecitationStatus
import com.thesunnahrevival.sunnahassistant.viewmodels.RecitationUiState
import com.thesunnahrevival.sunnahassistant.viewmodels.WordToCheck
import com.thesunnahrevival.sunnahassistant.views.customviews.LinkButton
import com.thesunnahrevival.sunnahassistant.views.customviews.PrimaryButton
import com.thesunnahrevival.sunnahassistant.views.customviews.SecondaryButton
import com.thesunnahrevival.sunnahassistant.views.utilities.FontLoader
import com.thesunnahrevival.sunnahassistant.views.utilities.isArabic

@Composable
internal fun WordToCheckSheet(uiState: RecitationUiState, actions: RecitationSheetActions) = ScrollingColumn {
    val word = uiState.openWord ?: return@ScrollingColumn
    val status = uiState.ongoing?.status
    AudioSheetHeader(
        title = stringResource(R.string.recite_check_word),
        subtitle = getWordPlace(word),
        onBackClick = if (uiState.isFinished) actions.onBack else null
    )
    QuranText(word.text, fontSize = 40.sp, textAlign = TextAlign.Center, Modifier.fillMaxWidth().padding(12.dp))
    Text(
        text = getProblemText(word),
        color = MaterialTheme.extendedColors.textPrimary,
        fontSize = 16.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
    )

    HearButton(R.string.recite_hear_word, isPlaying = status == RecitationStatus.PLAYING_WORD, actions, isWholeAyah = false)
    Credit(
        text = stringResource(R.string.recite_word_recordings),
        source = stringResource(R.string.audio_source, WordRecordings.provider.title),
        onClick = { actions.onLinkClick(WordRecordings.provider.link) }
    )
    HearButton(R.string.recite_hear_ayah, isPlaying = status == RecitationStatus.PLAYING_AYAH, actions, isWholeAyah = true)
    Credit(
        text = stringResource(R.string.audio_recited_by, uiState.reciter.getName(isArabic())),
        source = stringResource(R.string.audio_source, uiState.reciter.provider.title),
        onClick = { actions.onLinkClick(uiState.reciter.link) }
    )
    LinkButton(stringResource(R.string.recite_was_correct), actions.onAcceptWord, Modifier.fillMaxWidth())
    if (!uiState.isFinished) {
        PrimaryButton(stringResource(R.string.audio_continue), actions.onClose)
    }
}

@Composable
private fun HearButton(label: Int, isPlaying: Boolean, actions: RecitationSheetActions, isWholeAyah: Boolean) =
    SecondaryButton(
        text = stringResource(if (isPlaying) R.string.recite_stop_audio else label),
        icon = if (isPlaying) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
        onClick = { if (isPlaying) actions.onStopAudio() else actions.onHear(isWholeAyah) }
    )

@Composable
internal fun RecitationResultSheet(uiState: RecitationUiState, actions: RecitationSheetActions) = ScrollingColumn {
    val words = uiState.wordsToCheck
    if (words.isEmpty()) {
        AudioSheetHeader(stringResource(R.string.recite_none_noticed))
        BodyText(stringResource(R.string.recite_none_noticed_details), Modifier.padding(bottom = 4.dp))
        CorrectedWords(uiState.correctedWords)
        PrimaryButton(stringResource(R.string.audio_done), actions.onClose, Modifier.padding(top = 12.dp))
    } else {
        AudioSheetHeader(stringResource(R.string.recite_words_to_check))
        BodyText(stringResource(R.string.recite_words_to_check_details), Modifier.padding(bottom = 8.dp))
        words.forEach { word ->
            WordRow(word, Modifier.clickable(role = Role.Button) { actions.onWordClick(word.word) })
        }
        CorrectedWords(uiState.correctedWords)
        PrimaryButton(
            text = stringResource(R.string.recite_repeat_ayahs),
            onClick = actions.onRepeatAyahs,
            modifier = Modifier.padding(top = 16.dp)
        )
        LinkButton(stringResource(R.string.audio_done), actions.onClose, Modifier.fillMaxWidth())
    }
}

/** Closed at first, because there is nothing left to do about them. */
@Composable
private fun CorrectedWords(words: List<WordToCheck>) {
    if (words.isEmpty()) return
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val secondary = MaterialTheme.extendedColors.textSecondary
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) { isOpen = !isOpen }
            .heightIn(min = 48.dp)
    ) {
        BodyText(pluralStringResource(R.plurals.recite_corrected, words.size, words.size), Modifier.weight(1f))
        Icon(
            imageVector = if (isOpen) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
            contentDescription = null,
            tint = secondary
        )
    }
    if (isOpen) words.forEach { word -> WordRow(word, textColor = secondary) }
}

@Composable
private fun WordRow(
    word: WordToCheck,
    modifier: Modifier = Modifier,
    textColor: Color = MaterialTheme.extendedColors.textPrimary
) = SheetRow(modifier) {
    Column(modifier = Modifier.weight(1f)) {
        Text(text = getWordPlace(word), color = textColor, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        BodyText(getProblemText(word))
    }
    QuranText(word.text, fontSize = 26.sp, textAlign = TextAlign.End, Modifier.padding(start = 12.dp), textColor)
}

@Composable
private fun getWordPlace(word: WordToCheck): String =
    "${getSurahName(word.surah)} · " + stringResource(R.string.ayah_number, word.word.ayahNumber)

@Composable
private fun getProblemText(word: WordToCheck): String = when (val sound = word.sound) {
    null -> stringResource(if (word.kind.isMissing) R.string.recite_maybe_missed else R.string.recite_sounded_different)
    is SoundDifference.Letter ->
        stringResource(R.string.recite_sounded_like, sound.heard.toString(), sound.expected.toString())
    is SoundDifference.Haraka ->
        stringResource(R.string.recite_sounded_like, stringResource(sound.heard.title), stringResource(sound.expected.title))
    is SoundDifference.VowelLength ->
        stringResource(if (sound.isLongExpected) R.string.recite_sounded_short else R.string.recite_sounded_long)
    SoundDifference.MissingShadda -> stringResource(R.string.recite_missing_shadda)
}

private val ShortVowel.title: Int
    get() = when (this) {
        ShortVowel.FATHA -> R.string.recite_fatha
        ShortVowel.KASRA -> R.string.recite_kasra
        ShortVowel.DAMMA -> R.string.recite_damma
    }

@Composable
private fun QuranText(
    text: String,
    fontSize: TextUnit,
    textAlign: TextAlign,
    modifier: Modifier,
    color: Color = MaterialTheme.extendedColors.textPrimary
) = Text(
    text = text,
    color = color,
    fontFamily = FontLoader.loadUthmaniFont(),
    fontSize = fontSize,
    lineHeight = fontSize * 1.7f,
    textAlign = textAlign,
    modifier = modifier
)
