package com.thesunnahrevival.sunnahassistant.views.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Card
import androidx.compose.material.Divider
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.utilities.formatNumber
import com.thesunnahrevival.sunnahassistant.views.utilities.FontLoader
import kotlin.math.roundToInt

const val ARABIC_FONT_SIZE_MIN = 10
const val ARABIC_FONT_SIZE_MAX = 40
const val ARABIC_FONT_SIZE_DEFAULT = 18

const val TRANSLATION_FONT_SIZE_MIN = 10
const val TRANSLATION_FONT_SIZE_MAX = 30
const val TRANSLATION_FONT_SIZE_DEFAULT = 16

const val FOOTNOTE_FONT_SIZE_MIN = 8
const val FOOTNOTE_FONT_SIZE_MAX = 24
const val FOOTNOTE_FONT_SIZE_DEFAULT = 12

private const val ARABIC_PREVIEW_SCALE = 1.4f
private const val SAMPLE_ARABIC_TEXT = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"
private const val SAMPLE_TRANSLATION_TEXT =
    "In the name of Allah, the Entirely Merciful, the Especially Merciful."
private const val SAMPLE_FOOTNOTE_TEXT =
    "This is a sample footnote text to demonstrate font size changes."

data class FontSettingsUiState(
    val arabicTextFontSize: Int = ARABIC_FONT_SIZE_DEFAULT,
    val translationTextFontSize: Int = TRANSLATION_FONT_SIZE_DEFAULT,
    val footnoteTextFontSize: Int = FOOTNOTE_FONT_SIZE_DEFAULT
)

@Composable
fun FontSettingsScreen(
    uiState: FontSettingsUiState,
    onArabicFontSizeChange: (Int) -> Unit,
    onTranslationFontSizeChange: (Int) -> Unit,
    onFootnoteFontSizeChange: (Int) -> Unit,
    onResetToDefaults: () -> Unit
) {
    val extendedColors = MaterialTheme.extendedColors
    val uthmaniFont = FontLoader.loadUthmaniFont()

    var arabicSize by remember(uiState.arabicTextFontSize) {
        mutableIntStateOf(
            uiState.arabicTextFontSize.coerceIn(ARABIC_FONT_SIZE_MIN, ARABIC_FONT_SIZE_MAX)
        )
    }
    var translationSize by remember(uiState.translationTextFontSize) {
        mutableIntStateOf(
            uiState.translationTextFontSize.coerceIn(
                TRANSLATION_FONT_SIZE_MIN,
                TRANSLATION_FONT_SIZE_MAX
            )
        )
    }
    var footnoteSize by remember(uiState.footnoteTextFontSize) {
        mutableIntStateOf(
            uiState.footnoteTextFontSize.coerceIn(FOOTNOTE_FONT_SIZE_MIN, FOOTNOTE_FONT_SIZE_MAX)
        )
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = extendedColors.screenBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            Text(
                text = stringResource(R.string.font_settings),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = extendedColors.textPrimary
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(R.string.font_settings_subtitle),
                fontSize = 14.sp,
                color = extendedColors.textSecondary
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.preview),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = extendedColors.textPrimary
            )

            Spacer(modifier = Modifier.height(12.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                backgroundColor = extendedColors.cardBackground,
                border = BorderStroke(1.dp, extendedColors.cardBorder),
                elevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    val scaledArabicSize = arabicSize * ARABIC_PREVIEW_SCALE
                    Text(
                        text = SAMPLE_ARABIC_TEXT,
                        fontFamily = uthmaniFont,
                        fontSize = scaledArabicSize.sp,
                        lineHeight = (scaledArabicSize * 1.6f).sp,
                        textAlign = TextAlign.Right,
                        color = extendedColors.textPrimary,
                        style = MaterialTheme.typography.body1.copy(
                            fontFeatureSettings = "liga",
                            textDirection = TextDirection.Rtl
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Divider(
                        color = extendedColors.divider,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )

                    Text(
                        text = SAMPLE_TRANSLATION_TEXT,
                        fontSize = translationSize.sp,
                        color = extendedColors.textPrimary,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = SAMPLE_FOOTNOTE_TEXT,
                        fontSize = footnoteSize.sp,
                        fontStyle = FontStyle.Italic,
                        color = extendedColors.textSecondary,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            FontSizeSliderCard(
                title = stringResource(R.string.arabic_text_font_size),
                value = arabicSize,
                min = ARABIC_FONT_SIZE_MIN,
                max = ARABIC_FONT_SIZE_MAX,
                onValueChange = { arabicSize = it },
                onValueChangeFinished = {
                    if (arabicSize != uiState.arabicTextFontSize) {
                        onArabicFontSizeChange(arabicSize)
                    }
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            FontSizeSliderCard(
                title = stringResource(R.string.translation_text_font_size),
                value = translationSize,
                min = TRANSLATION_FONT_SIZE_MIN,
                max = TRANSLATION_FONT_SIZE_MAX,
                onValueChange = { translationSize = it },
                onValueChangeFinished = {
                    if (translationSize != uiState.translationTextFontSize) {
                        onTranslationFontSizeChange(translationSize)
                    }
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            FontSizeSliderCard(
                title = stringResource(R.string.footnote_text_font_size),
                value = footnoteSize,
                min = FOOTNOTE_FONT_SIZE_MIN,
                max = FOOTNOTE_FONT_SIZE_MAX,
                onValueChange = { footnoteSize = it },
                onValueChangeFinished = {
                    if (footnoteSize != uiState.footnoteTextFontSize) {
                        onFootnoteFontSizeChange(footnoteSize)
                    }
                }
            )

            Spacer(modifier = Modifier.height(24.dp))

            OutlinedButton(
                onClick = onResetToDefaults,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.5.dp, MaterialTheme.colors.primary),
                colors = ButtonDefaults.outlinedButtonColors(
                    backgroundColor = extendedColors.screenBackground,
                    contentColor = extendedColors.textPrimary
                ),
                contentPadding = PaddingValues(vertical = 14.dp, horizontal = 16.dp)
            ) {
                Text(
                    text = stringResource(R.string.reset_to_defaults),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun FontSizeSliderCard(
    title: String,
    value: Int,
    min: Int,
    max: Int,
    onValueChange: (Int) -> Unit,
    onValueChangeFinished: () -> Unit
) {
    val extendedColors = MaterialTheme.extendedColors
    val pillShape = RoundedCornerShape(8.dp)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        backgroundColor = extendedColors.cardBackground,
        border = BorderStroke(1.dp, extendedColors.cardBorder),
        elevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = extendedColors.textPrimary,
                    modifier = Modifier.weight(1f)
                )

                Box(
                    modifier = Modifier
                        .clip(pillShape)
                        .background(extendedColors.brandTint)
                        .border(1.dp, extendedColors.brandBorder, pillShape)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = formatNumber(value),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colors.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.small),
                    fontSize = 12.sp,
                    color = extendedColors.textSecondary
                )

                Slider(
                    value = value.toFloat(),
                    onValueChange = { onValueChange(it.roundToInt().coerceIn(min, max)) },
                    onValueChangeFinished = onValueChangeFinished,
                    valueRange = min.toFloat()..max.toFloat(),
                    steps = (max - min - 1).coerceAtLeast(0),
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colors.primary,
                        activeTrackColor = MaterialTheme.colors.primary,
                        inactiveTrackColor = extendedColors.divider,
                        activeTickColor = Color.Transparent,
                        inactiveTickColor = Color.Transparent
                    )
                )

                Text(
                    text = stringResource(R.string.large),
                    fontSize = 12.sp,
                    color = extendedColors.textSecondary
                )
            }
        }
    }
}
