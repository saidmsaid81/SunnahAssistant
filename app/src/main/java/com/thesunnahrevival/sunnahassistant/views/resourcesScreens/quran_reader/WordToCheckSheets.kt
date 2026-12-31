package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.LocalTextStyle
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Stop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.audio.Reciter
import com.thesunnahrevival.sunnahassistant.recitation.Departure
import com.thesunnahrevival.sunnahassistant.recitation.QuranWord
import com.thesunnahrevival.sunnahassistant.recitation.ShortVowel
import com.thesunnahrevival.sunnahassistant.recitation.SoundDifference
import com.thesunnahrevival.sunnahassistant.recitation.WordRecordings
import com.thesunnahrevival.sunnahassistant.recitation.isMissing
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.utilities.withAyahMarker
import com.thesunnahrevival.sunnahassistant.viewmodels.AyahToCheck
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader.debug.HearYourselfButton
import com.thesunnahrevival.sunnahassistant.viewmodels.AyahWord
import com.thesunnahrevival.sunnahassistant.viewmodels.DepartureToCheck
import com.thesunnahrevival.sunnahassistant.viewmodels.RecitationStatus
import com.thesunnahrevival.sunnahassistant.viewmodels.RecitationUiState
import com.thesunnahrevival.sunnahassistant.viewmodels.SkippedPart
import com.thesunnahrevival.sunnahassistant.viewmodels.WordToCheck
import com.thesunnahrevival.sunnahassistant.views.customviews.LinkButton
import com.thesunnahrevival.sunnahassistant.views.customviews.PrimaryButton
import com.thesunnahrevival.sunnahassistant.views.customviews.SecondaryButton
import com.thesunnahrevival.sunnahassistant.views.utilities.FontLoader
import com.thesunnahrevival.sunnahassistant.views.utilities.isArabic
import kotlin.math.abs

/** In a long ayah, the words that are further away from a word to check are left out. */
private const val SHOWN_WORDS_AROUND = 6

@Composable
internal fun WordToCheckSheet(uiState: RecitationUiState, actions: RecitationSheetActions) = ScrollingColumn {
    val word = uiState.openWord ?: return@ScrollingColumn
    val status = uiState.ongoing?.status
    val skippedAyahs = (word.skipped as? SkippedPart.Ayahs)?.numbers
    val isManyAyahs = skippedAyahs != null && skippedAyahs.first != skippedAyahs.last
    AudioSheetHeader(
        title = stringResource(
            when {
                isManyAyahs -> R.string.recite_check_ayahs
                skippedAyahs != null -> R.string.recite_check_ayah
                else -> R.string.recite_check_word
            }
        ),
        subtitle = getWordPlace(word),
        onBackClick = if (uiState.isFinished) actions.onBack else null
    )
    QuranText(
        text = word.text,
        fontSize = if (word.skipped == null) 40.sp else 26.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(12.dp)
    )
    Text(
        text = getProblemText(word),
        color = MaterialTheme.extendedColors.textPrimary,
        fontSize = 16.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
    )

    if (skippedAyahs == null) {
        HearButton(
            label = if (word.skipped == null) R.string.recite_hear_word else R.string.recite_hear_words,
            isPlaying = status == RecitationStatus.PLAYING_WORD,
            onHear = { actions.onHear(word.word, false) },
            onStop = actions.onStopAudio
        )
        WordCredit(actions.setup.onLinkClick)
    }
    HearButton(
        label = if (isManyAyahs) R.string.recite_hear_ayahs else R.string.recite_hear_ayah,
        isPlaying = status == RecitationStatus.PLAYING_AYAH,
        onHear = { actions.onHear(word.word, true) },
        onStop = actions.onStopAudio
    )
    AyahCredit(uiState.reciter, actions.setup.onLinkClick)
    uiState.debug?.let { HearYourselfButton(it, actions.debug) }
    LinkButton(
        text = stringResource(if (word.skipped == null) R.string.recite_was_correct else R.string.recite_was_recited),
        onClick = actions.onAcceptWord,
        modifier = Modifier.fillMaxWidth()
    )
    CheckOfWord(word.check, uiState.options, actions.onOptionsChange)
    if (!uiState.isFinished) {
        PrimaryButton(stringResource(R.string.audio_continue), actions.onClose)
    }
}

@Composable
internal fun HearButton(@StringRes label: Int, isPlaying: Boolean, onHear: () -> Unit, onStop: () -> Unit) = SecondaryButton(
    text = stringResource(if (isPlaying) R.string.recite_stop_audio else label),
    icon = if (isPlaying) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
    onClick = if (isPlaying) onStop else onHear
)

@Composable
internal fun RecitationResultSheet(uiState: RecitationUiState, actions: RecitationSheetActions) = ScrollingColumn {
    val ayahs = uiState.ayahsToCheck
    val hasWords = ayahs.isNotEmpty()
    val roundCount = uiState.roundCount
    when {
        hasWords -> {
            AudioSheetHeader(stringResource(R.string.recite_words_to_check))
            BodyText(stringResource(R.string.recite_words_to_check_details), Modifier.padding(bottom = 8.dp))
        }
        uiState.departures.isNotEmpty() -> AudioSheetHeader(stringResource(R.string.recite_to_check))
        // Not all of them are shown, so it cannot say that there are none.
        uiState.checkSummaries.any { !it.isOn && it.toCheckCount > 0 } ->
            AudioSheetHeader(stringResource(R.string.recite_words_to_check))
        else -> {
            AudioSheetHeader(stringResource(R.string.recite_none_noticed))
            BodyText(stringResource(R.string.recite_none_noticed_details), Modifier.padding(bottom = 4.dp))
        }
    }
    if (roundCount > 0) {
        val rounds = pluralStringResource(R.plurals.recite_rounds, roundCount, roundCount)
        BodyText(
            text = if (hasWords) "$rounds ${stringResource(R.string.recite_round_dots)}" else rounds,
            modifier = Modifier.padding(bottom = 8.dp)
        )
    }
    ChecksCard(uiState.checkSummaries, uiState.options, actions.onOptionsChange)
    ayahs.forEach { AyahToCheck(it, uiState.playedWord, uiState.checkSummaries.isNotEmpty(), actions) }
    uiState.departures.forEach { DepartureRow(it, actions.onAcceptDeparture) }
    CorrectedWords(uiState.correctedWords)
    if (hasWords) {
        ListCredits(uiState, actions.setup.onLinkClick)
        PrimaryButton(
            text = stringResource(R.string.recite_repeat_all),
            onClick = { actions.onRepeatAyahs(null) },
            modifier = Modifier.padding(top = 12.dp)
        )
        LinkButton(stringResource(R.string.audio_done), actions.onClose, Modifier.fillMaxWidth())
    } else {
        PrimaryButton(stringResource(R.string.audio_done), actions.onClose, Modifier.padding(top = 12.dp))
    }
}

@Composable
private fun DepartureRow(departure: DepartureToCheck, onAccept: (Departure) -> Unit) = SheetRow {
    val place = departure.place
    Text(
        text = if (departure.isBack) {
            stringResource(R.string.recite_departure_back, departure.lastAyah, place.ayahNumber)
        } else {
            stringResource(R.string.recite_departure, departure.lastAyah, getSurahName(place.surah), place.ayahNumber)
        },
        color = MaterialTheme.extendedColors.textPrimary,
        fontSize = 15.sp,
        modifier = Modifier.weight(1f)
    )
    if (departure.isBack) LinkButton(stringResource(R.string.recite_meant_to), { onAccept(departure.departure) })
}

/** Only those that the speaker buttons in the list play. */
@Composable
private fun ListCredits(uiState: RecitationUiState, onLinkClick: (String) -> Unit) {
    val words = uiState.ayahsToCheck.flatMap { it.words }
    if (words.any { it.skipped !is SkippedPart.Ayahs }) WordCredit(onLinkClick)
    if (words.any { it.skipped is SkippedPart.Ayahs }) AyahCredit(uiState.reciter, onLinkClick)
}

@Composable
private fun WordCredit(onLinkClick: (String) -> Unit) = Credit(
    text = stringResource(R.string.recite_word_recordings),
    source = stringResource(R.string.audio_source, WordRecordings.provider.title),
    onClick = { onLinkClick(WordRecordings.provider.link) }
)

@Composable
internal fun AyahCredit(reciter: Reciter, onLinkClick: (String) -> Unit) = Credit(
    text = stringResource(R.string.audio_recited_by, reciter.getName(isArabic())),
    source = stringResource(R.string.audio_source, reciter.provider.title),
    onClick = { onLinkClick(reciter.link) }
)

@Composable
private fun AyahToCheck(ayah: AyahToCheck, playedWord: QuranWord?, showsChecks: Boolean, actions: RecitationSheetActions) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "${getSurahName(ayah.surah)} · ${getAyahNumbers(ayah.numbers)}",
            color = MaterialTheme.extendedColors.textPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        RepeatButton { actions.onRepeatAyahs(ayah.words.first().word) }
    }
    if (ayah.text.any { it.text.isNotEmpty() }) AyahWithMarks(ayah.text, ayah.numbers.last)
    ayah.words.forEach { word ->
        val isPlaying = word.word == playedWord
        WordRow(
            word = word,
            isPlaying = isPlaying,
            showsCheck = showsChecks,
            onHear = {
                if (isPlaying) actions.onStopAudio() else actions.onHear(word.word, word.skipped is SkippedPart.Ayahs)
            },
            modifier = Modifier.clickable(role = Role.Button) { actions.onWordClick(word.word) }
        )
    }
    Divider(color = MaterialTheme.extendedColors.divider, modifier = Modifier.padding(top = 4.dp))
}

@Composable
private fun RepeatButton(onClick: () -> Unit) = HeaderButton(R.string.recite_repeat, Icons.Filled.Replay, onClick)

/** Next to the title of what it is for. */
@Composable
internal fun HeaderButton(@StringRes label: Int, icon: ImageVector, onClick: () -> Unit) = TextButton(
    onClick = onClick,
    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.extendedColors.brand),
    modifier = Modifier.heightIn(min = 48.dp)
) {
    Icon(icon, contentDescription = null, modifier = Modifier.padding(end = 6.dp).size(18.dp))
    Text(stringResource(label), fontWeight = FontWeight.Medium)
}

/** The words to check have the same dots below them as on the page. */
@Composable
private fun AyahWithMarks(words: List<AyahWord>, ayahNumber: Int) {
    val (text, marks) = remember(words, ayahNumber) { joinWords(words, ayahNumber) }
    val markColor = MaterialTheme.extendedColors.quranWordToCheck
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    QuranText(
        text = text,
        fontSize = 22.sp,
        textAlign = TextAlign.Right,
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val result = layout ?: return@drawBehind
                marks.filter { it.last < result.layoutInput.text.length }.forEach { drawDotsBelow(it, result, markColor) }
            },
        onTextLayout = { layout = it }
    )
}

/** The text, and where the marked words are in it. */
private fun joinWords(words: List<AyahWord>, ayahNumber: Int): Pair<String, List<IntRange>> {
    val markedIndices = words.indices.filter { words[it].isMarked }
    val marks = mutableListOf<IntRange>()
    val text = StringBuilder()
    var isLeftOut = false
    words.forEachIndexed { index, word ->
        val isShown = markedIndices.any { abs(it - index) <= SHOWN_WORDS_AROUND }
        if (isShown || !isLeftOut) {
            if (text.isNotEmpty()) text.append(' ')
            val start = text.length
            text.append(if (isShown) word.text else "…")
            if (word.isMarked) marks += start until text.length
        }
        isLeftOut = !isShown
    }
    // Not when the end of the ayah is left out.
    return (if (isLeftOut) text.toString() else text.toString().withAyahMarker(ayahNumber)) to marks
}

private fun DrawScope.drawDotsBelow(mark: IntRange, layout: TextLayoutResult, color: Color) {
    val boxes = mark.map(layout::getBoundingBox).filter { it.width > 0 }
    if (boxes.isEmpty()) return
    val width = 2.5.dp.toPx()
    val y = layout.getLineBottom(layout.getLineForOffset(mark.first)) - width
    drawLine(
        color = color,
        start = Offset(boxes.minOf { it.left } + width, y),
        end = Offset(boxes.maxOf { it.right } - width, y),
        strokeWidth = width,
        cap = StrokeCap.Round,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.1f, width * 1.9f))
    )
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
    if (isOpen) words.forEach { word -> CorrectedWord(word) }
}

@Composable
private fun CorrectedWord(word: WordToCheck) = SheetRow {
    Column(modifier = Modifier.weight(1f)) {
        BodyText(getWordPlace(word))
        BodyText(getProblemText(word))
    }
    MarkedText(word, MaterialTheme.extendedColors.textSecondary)
}

@Composable
private fun WordRow(word: WordToCheck, isPlaying: Boolean, showsCheck: Boolean, onHear: () -> Unit, modifier: Modifier) = Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = modifier
        .fillMaxWidth()
        .heightIn(min = 56.dp)
) {
    val extendedColors = MaterialTheme.extendedColors
    IconButton(onClick = onHear) {
        Icon(
            imageVector = if (isPlaying) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
            contentDescription = stringResource(
                when {
                    isPlaying -> R.string.recite_stop_audio
                    word.skipped is SkippedPart.Ayahs -> R.string.recite_hear_ayah
                    word.skipped is SkippedPart.Words -> R.string.recite_hear_words
                    else -> R.string.recite_hear_word
                }
            ),
            tint = if (isPlaying) Color.White else extendedColors.brand,
            modifier = Modifier
                .background(if (isPlaying) extendedColors.brand else extendedColors.brandTint, CircleShape)
                .padding(9.dp)
                .size(22.dp)
        )
    }
    Column(modifier = Modifier.weight(1f).padding(start = 8.dp)) {
        BodyText(getProblemText(word))
        if (showsCheck) CheckTag(word.check)
        if (word.rounds.isNotEmpty()) RoundDots(word.rounds)
    }
    MarkedText(word, extendedColors.textPrimary)
}

/** One for each round, filled in the color of the mark when it was a word to check. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoundDots(rounds: List<Boolean>) {
    val extendedColors = MaterialTheme.extendedColors
    val description = stringResource(R.string.recite_in_rounds, rounds.count { it }, rounds.size)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .padding(top = 5.dp, bottom = 3.dp)
            .clearAndSetSemantics { contentDescription = description }
    ) {
        rounds.forEach { isMarked ->
            Spacer(
                Modifier
                    .size(9.dp)
                    .then(
                        if (isMarked) {
                            Modifier.background(extendedColors.quranWordToCheck, CircleShape)
                        } else {
                            Modifier.border(1.5.dp, extendedColors.textSecondary, CircleShape)
                        }
                    )
            )
        }
    }
}

/** A skipped ayah can be long, and then only its start is shown. */
@Composable
private fun RowScope.MarkedText(word: WordToCheck, color: Color) = QuranText(
    text = word.text,
    fontSize = if (word.skipped == null) 26.sp else 22.sp,
    // At the end of the row, which the direction of the text itself does not know.
    textAlign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) TextAlign.Left else TextAlign.Right,
    modifier = Modifier.padding(start = 12.dp).then(if (word.skipped == null) Modifier else Modifier.weight(1f)),
    color = color,
    maxLines = 3
)

@Composable
private fun getWordPlace(word: WordToCheck): String {
    val skipped = word.skipped
    val numbers = if (skipped is SkippedPart.Ayahs) skipped.numbers else word.word.ayahNumber..word.word.ayahNumber
    return "${getSurahName(word.surah)} · ${getAyahNumbers(numbers)}"
}

@Composable
internal fun getAyahNumbers(numbers: IntRange): String =
    if (numbers.first == numbers.last) {
        stringResource(R.string.ayah_number, numbers.first)
    } else {
        stringResource(R.string.recite_ayah_numbers, numbers.first, numbers.last)
    }

@Composable
private fun getProblemText(word: WordToCheck): AnnotatedString =
    if (word.heardText.isEmpty()) AnnotatedString(getPlainProblemText(word)) else getHeardWordText(word.heardText)

/** The word has the same letters as on the page. */
@Composable
private fun getHeardWordText(heardText: String): AnnotatedString {
    val text = stringResource(R.string.recite_sounded_like_word, heardText)
    val start = text.indexOf(heardText)
    val style = SpanStyle(fontFamily = FontLoader.loadUthmaniFont(), fontSize = 1.3.em)
    return AnnotatedString(text, listOf(AnnotatedString.Range(style, start, start + heardText.length)))
}

@Composable
private fun getPlainProblemText(word: WordToCheck): String = when (val skipped = word.skipped) {
    null -> getSoundText(word)
    is SkippedPart.Words -> pluralStringResource(R.plurals.recite_skipped_words, skipped.count, skipped.count)
    is SkippedPart.Ayahs ->
        if (skipped.numbers.first == skipped.numbers.last) {
            stringResource(R.string.recite_skipped_ayah)
        } else {
            stringResource(R.string.recite_skipped_ayahs, skipped.numbers.first, skipped.numbers.last)
        }
}

@Composable
private fun getSoundText(word: WordToCheck): String = when (val sound = word.sound) {
    null, is SoundDifference.Word ->
        stringResource(if (word.kind.isMissing) R.string.recite_maybe_missed else R.string.recite_sounded_different)
    is SoundDifference.Letter ->
        stringResource(R.string.recite_sounded_like, sound.heard.toString(), sound.expected.toString())
    is SoundDifference.UnclearLetter -> stringResource(R.string.recite_unclear_letter, sound.expected.toString())
    is SoundDifference.Haraka ->
        stringResource(R.string.recite_sounded_like, stringResource(sound.heard.title), stringResource(sound.expected.title))
    is SoundDifference.VowelLength ->
        stringResource(if (sound.isLongExpected) R.string.recite_sounded_short else R.string.recite_sounded_long)
}

private val ShortVowel.title: Int
    get() = when (this) {
        ShortVowel.FATHA -> R.string.recite_fatha
        ShortVowel.KASRA -> R.string.recite_kasra
        ShortVowel.DAMMA -> R.string.recite_damma
    }

@Composable
internal fun QuranText(
    text: String,
    fontSize: TextUnit,
    textAlign: TextAlign,
    modifier: Modifier,
    color: Color = MaterialTheme.extendedColors.textPrimary,
    maxLines: Int = Int.MAX_VALUE,
    onTextLayout: (TextLayoutResult) -> Unit = {}
) = Text(
    text = text,
    color = color,
    fontFamily = FontLoader.loadUthmaniFont(),
    fontSize = fontSize,
    lineHeight = fontSize * 1.7f,
    textAlign = textAlign,
    maxLines = maxLines,
    overflow = TextOverflow.Ellipsis,
    onTextLayout = onTextLayout,
    // Also when the app is in English.
    style = LocalTextStyle.current.copy(textDirection = TextDirection.Rtl),
    modifier = modifier
)
