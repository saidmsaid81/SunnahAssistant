package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Stop
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.recitation.DoubtKind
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
        subtitle = "${getKindText(word.kind)} · ${getSurahName(word.surah)} · " +
            stringResource(R.string.ayah_number, word.word.ayahNumber),
        onBackClick = if (uiState.isFinished) actions.onBack else null
    )
    QuranText(word.text, fontSize = 40.sp, textAlign = TextAlign.Center, Modifier.fillMaxWidth().padding(12.dp))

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
        BodyText(stringResource(R.string.recite_none_noticed_details), Modifier.padding(bottom = 16.dp))
        PrimaryButton(stringResource(R.string.audio_done), actions.onClose)
    } else {
        AudioSheetHeader(stringResource(R.string.recite_words_to_check))
        BodyText(stringResource(R.string.recite_words_to_check_details), Modifier.padding(bottom = 8.dp))
        words.forEach { word -> WordRow(word) { actions.onWordClick(word.word) } }
        PrimaryButton(
            text = stringResource(R.string.recite_repeat_ayahs),
            onClick = actions.onRepeatAyahs,
            modifier = Modifier.padding(top = 16.dp)
        )
        LinkButton(stringResource(R.string.audio_done), actions.onClose, Modifier.fillMaxWidth())
    }
}

@Composable
private fun WordRow(word: WordToCheck, onClick: () -> Unit) =
    SheetRow(Modifier.clickable(role = Role.Button, onClick = onClick)) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${getSurahName(word.surah)} · " + stringResource(R.string.ayah_number, word.word.ayahNumber),
                color = MaterialTheme.extendedColors.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            BodyText(getKindText(word.kind))
        }
        QuranText(word.text, fontSize = 26.sp, textAlign = TextAlign.End, Modifier.padding(start = 12.dp))
    }

@Composable
private fun getKindText(kind: DoubtKind): String =
    stringResource(if (kind.isMissing) R.string.recite_maybe_missed else R.string.recite_sounded_different)

@Composable
private fun QuranText(text: String, fontSize: TextUnit, textAlign: TextAlign, modifier: Modifier) = Text(
    text = text,
    color = MaterialTheme.extendedColors.textPrimary,
    fontFamily = FontLoader.loadUthmaniFont(),
    fontSize = fontSize,
    lineHeight = fontSize * 1.7f,
    textAlign = textAlign,
    modifier = modifier
)
