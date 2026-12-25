package com.thesunnahrevival.sunnahassistant.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.MaterialTheme
import androidx.compose.material.darkColors
import androidx.compose.material.lightColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val BrandColor = Color(0xFFEC685B)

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
    val todayBackground: Color
)

private val LightExtendedColors = SunnahAssistantExtendedColors(
    brand = BrandColor,
    brandTint = Color(0x1CEC685B),
    brandBorder = Color(0x38EC685B),
    screenBackground = Color(0xFFFAFAFA),
    cardBackground = Color.White,
    cardBorder = Color(0x141C1F26),
    textPrimary = Color(0xFF1B1F27),
    textSecondary = Color(0xFF5C6472),
    textTertiary = Color(0xFF8B92A0),
    divider = Color(0x1F000000),
    infoIcon = Color(0xFF5C6472),
    danger = Color(0xFFCC0000),
    adhanUpcoming = Color(0xFF2E7D32),
    adhanWarning = Color(0xFFB45F00),
    chipBackground = Color(0xFFE5E5E5),
    chipUncheckedText = Color.Black,
    bottomNavigation = Color(0xFFF5F5F5),
    nextReminderCard = BrandColor,
    calendarBackground = Color.White,
    calendarDayBackground = Color(0xFFFBFBFB),
    todayBackground = Color(0xFFBFBDBD)
)

private val DarkExtendedColors = SunnahAssistantExtendedColors(
    brand = BrandColor,
    brandTint = Color(0x26EC685B),
    brandBorder = Color(0x47EC685B),
    screenBackground = Color(0xFF303030),
    cardBackground = Color(0xFF424242),
    cardBorder = Color(0x14FFFFFF),
    textPrimary = Color(0xFFF3F4F6),
    textSecondary = Color(0xFFB2B7C2),
    textTertiary = Color(0xFF848A96),
    divider = Color(0x1FFFFFFF),
    infoIcon = Color(0xFFB2B7C2),
    danger = Color(0xFFEF5350),
    adhanUpcoming = Color(0xFF66BB6A),
    adhanWarning = Color(0xFFFFB74D),
    chipBackground = Color(0xFF424242),
    chipUncheckedText = Color.White,
    bottomNavigation = Color(0xFF212121),
    nextReminderCard = Color(0xFF424242),
    calendarBackground = Color(0xFF424242),
    calendarDayBackground = Color(0xFF383838),
    todayBackground = Color(0xFF858585)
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
        MaterialTheme(colors = if (darkTheme) darkColors else lightColors, content = content)
    }
}