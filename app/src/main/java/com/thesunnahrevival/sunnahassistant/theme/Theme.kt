package com.thesunnahrevival.sunnahassistant.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Typography
import androidx.compose.material.darkColors
import androidx.compose.material.lightColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val BrandColor = Color(0xFFEC685B)

private val SunnahAssistantTypography = Typography(
    defaultFontFamily = FontFamily.SansSerif,
    h5 = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        letterSpacing = 0.sp
    ),
    h6 = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        letterSpacing = 0.sp
    ),
    subtitle1 = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        letterSpacing = 0.sp
    ),
    subtitle2 = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        letterSpacing = 0.sp
    ),
    body1 = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        letterSpacing = 0.sp
    ),
    body2 = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        letterSpacing = 0.sp
    ),
    button = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        letterSpacing = 0.sp
    ),
    caption = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        letterSpacing = 0.sp
    ),
    overline = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 10.sp,
        letterSpacing = 0.sp
    )
)

@Immutable
data class SunnahAssistantExtendedColors(
    val brand: Color,
    val brandTint: Color,
    val brandBorder: Color,
    val screenBackground: Color,
    val cardBackground: Color,
    val cardBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val divider: Color,
    val infoIcon: Color,
    val danger: Color,
    val adhanUpcoming: Color,
    val adhanWarning: Color,
    val chipBackground: Color,
    val chipUncheckedText: Color,
    val bottomNavigation: Color,
    val nextReminderCard: Color,
    val calendarBackground: Color,
    val calendarDayBackground: Color,
    val todayBackground: Color,
    val calendarAccent: Color,
    val onBrandAction: Color,
    val snackbarBackground: Color,
    val snackbarContent: Color,
    val snackbarAction: Color,
    val quranDockBackground: Color,
    val quranCoachBackground: Color,
    val quranCoachBorder: Color,
    val quranCoachBadgeBackground: Color,
    val quranCoachRippleFill: Color,
    val quranCoachRippleStroke: Color,
    val quranAyahHighlight: Color,
    val quranPlayingAyahHighlight: Color,
    val quranWordToCheck: Color
)

private val LightExtendedColors = SunnahAssistantExtendedColors(
    brand = BrandColor,
    brandTint = Color(0x1CEC685B),
    brandBorder = Color(0x38EC685B),
    screenBackground = Color(0xFFFAFAFA),
    cardBackground = Color.White,
    cardBorder = Color(0x141C1F26),
    textPrimary = Color(0xFF212121),
    textSecondary = Color(0xFF757575),
    textTertiary = Color(0xFF8B92A0),
    divider = Color(0x1F000000),
    infoIcon = Color(0xFF757575),
    danger = Color(0xFFCC0000),
    adhanUpcoming = Color(0xFF2E7D32),
    adhanWarning = Color(0xFFB45F00),
    chipBackground = Color(0xFFE5E5E5),
    chipUncheckedText = Color.Black,
    bottomNavigation = Color(0xFFF5F5F5),
    nextReminderCard = BrandColor,
    calendarBackground = Color.White,
    calendarDayBackground = Color(0xFFFBFBFB),
    todayBackground = Color(0xFFBFBDBD),
    calendarAccent = Color(0xFF33B5E5),
    onBrandAction = Color.Black,
    snackbarBackground = Color(0xFF323232),
    snackbarContent = Color.White,
    snackbarAction = Color(0xFFFF8A7E),
    quranDockBackground = Color.White,
    quranCoachBackground = Color.White,
    quranCoachBorder = Color(0x47EC685B),
    quranCoachBadgeBackground = Color(0x1CEC685B),
    quranCoachRippleFill = Color(0x29EC685B),
    quranCoachRippleStroke = Color(0x8CEC685B),
    quranAyahHighlight = Color(0x1EFFFF00),
    quranPlayingAyahHighlight = Color(0x40EC685B),
    quranWordToCheck = Color(0xFFB45F00)
)

private val DarkExtendedColors = SunnahAssistantExtendedColors(
    brand = BrandColor,
    brandTint = Color(0x26EC685B),
    brandBorder = Color(0x47EC685B),
    screenBackground = Color(0xFF303030),
    cardBackground = Color(0xFF424242),
    cardBorder = Color(0x14FFFFFF),
    textPrimary = Color.White,
    textSecondary = Color(0xFFC7C7C7),
    textTertiary = Color(0xFF8E939E),
    divider = Color(0x1FFFFFFF),
    infoIcon = Color(0xFFC7C7C7),
    danger = Color(0xFFEF5350),
    adhanUpcoming = Color(0xFF66BB6A),
    adhanWarning = Color(0xFFFFB74D),
    chipBackground = Color(0xFF424242),
    chipUncheckedText = Color.White,
    bottomNavigation = Color(0xFF212121),
    nextReminderCard = Color(0xFF424242),
    calendarBackground = Color(0xFF424242),
    calendarDayBackground = Color(0xFF383838),
    todayBackground = Color(0xFF858585),
    calendarAccent = Color(0xFF33B5E5),
    onBrandAction = Color.Black,
    snackbarBackground = Color(0xFFF2F2F2),
    snackbarContent = Color(0xFF1F1F1F),
    snackbarAction = Color(0xFFC63D31),
    quranDockBackground = Color(0xFF424242),
    quranCoachBackground = Color(0xFF2F2F2F),
    quranCoachBorder = Color(0x59EC685B),
    quranCoachBadgeBackground = Color(0x26EC685B),
    quranCoachRippleFill = Color(0x33EC685B),
    quranCoachRippleStroke = Color(0x99EC685B),
    quranAyahHighlight = Color(0x1EFFFF00),
    quranPlayingAyahHighlight = Color(0x59EC685B),
    quranWordToCheck = Color(0xFFFFB74D)
)

val LocalSunnahAssistantColors = staticCompositionLocalOf { LightExtendedColors }

val MaterialTheme.extendedColors: SunnahAssistantExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalSunnahAssistantColors.current

@Composable
fun SunnahAssistantTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val lightColors = lightColors()
        .copy(
            primary = BrandColor,
            onPrimary = Color.White,
            secondary = BrandColor,
            onSecondary = Color.White,
            background = Color(0xFFFAFAFA),
            surface = Color(250, 250, 250)
        )
    val darkColors = darkColors()
        .copy(
            primary = BrandColor,
            onPrimary = Color.White,
            secondary = BrandColor,
            onSecondary = Color.White,
            background = Color(48, 48, 48),
            surface = Color(48, 48, 48),
            onBackground = Color.White,
            onSurface = Color.White
        )
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors
    CompositionLocalProvider(LocalSunnahAssistantColors provides extendedColors) {
        MaterialTheme(
            colors = if (darkTheme) darkColors else lightColors,
            typography = SunnahAssistantTypography,
            content = content
        )
    }
}