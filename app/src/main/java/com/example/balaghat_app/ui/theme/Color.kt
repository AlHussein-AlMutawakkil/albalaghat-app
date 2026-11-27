package com.example.balaghat_app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class BalaghatColors(
    val background: Color,
    val card: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val divider: Color,
    val accent: Color,
    val onAccent: Color,
    val tabContainer: Color,
    val selectedTabSurface: Color,
    val switchCheckedTrack: Color,
    val switchCheckedThumb: Color,
    val switchUncheckedTrack: Color,
    val switchUncheckedThumb: Color,
    val selectionCircleFill: Color,
    val selectionCheckTint: Color,
    val isDark: Boolean
)

val LightBalaghatColors = BalaghatColors(
    background = Color(0xFFF7F7F7),
    card = Color(0xFFFFFFFF),
    primaryText = Color(0xFF1A1A1A),
    secondaryText = Color(0xFF8A8A8A),
    divider = Color(0xFFE8E8E8),
    accent = Color(0xFF1A1A1A),
    onAccent = Color(0xFFFFFFFF),
    tabContainer = Color(0xFFEDEDED),
    selectedTabSurface = Color(0xFFFFFFFF),
    switchCheckedTrack = Color(0xFF1A1A1A),
    switchCheckedThumb = Color(0xFFFFFFFF),
    switchUncheckedTrack = Color(0xFFD5D5D5),
    switchUncheckedThumb = Color(0xFFFFFFFF),
    selectionCircleFill = Color(0xFF1A1A1A),
    selectionCheckTint = Color(0xFFFFFFFF),
    isDark = false
)

val DarkBalaghatColors = BalaghatColors(
    background = Color(0xFF000000),
    card = Color(0xFF1E1E1E),
    primaryText = Color(0xFFFFFFFF),
    secondaryText = Color(0xFF8A8A8A),
    divider = Color(0xFF2C2C2C),
    accent = Color(0xFFFFFFFF),
    onAccent = Color(0xFF1A1A1A),
    tabContainer = Color(0xFF1E1E1E),
    selectedTabSurface = Color(0xFF323232),
    switchCheckedTrack = Color(0xFFFFFFFF),
    switchCheckedThumb = Color(0xFF1A1A1A),
    switchUncheckedTrack = Color(0xFF3C3C3C),
    switchUncheckedThumb = Color(0xFFFFFFFF),
    selectionCircleFill = Color(0xFFFFFFFF),
    selectionCheckTint = Color(0xFF1A1A1A),
    isDark = true
)

/**
 * Pure monochromatic gray-and-black scale used for charts and statistical categories.
 */
val ChartSeriesPalette = listOf(
    Color(0xFF1A1A1A),
    Color(0xFF3E3E3E),
    Color(0xFF626262),
    Color(0xFF868686),
    Color(0xFFAAAAAA),
    Color(0xFFCCCCCC),
    Color(0xFFE5E5E5)
)

val LocalBalaghatColors = staticCompositionLocalOf { LightBalaghatColors }
