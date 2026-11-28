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
    val decorativeNavy: Color,
    val isDark: Boolean
)

val LightBalaghatColors = BalaghatColors(
    background = Color(0xFFF5F7FA),
    card = Color(0xFFFFFFFF),
    primaryText = Color(0xFF08264B),
    secondaryText = Color(0xFF64748B),
    divider = Color(0xFFE2E8F0),
    accent = Color(0xFF123B70),
    onAccent = Color(0xFFFFFFFF),
    tabContainer = Color(0xFFE8EEF5),
    selectedTabSurface = Color(0xFFFFFFFF),
    switchCheckedTrack = Color(0xFF123B70),
    switchCheckedThumb = Color(0xFFFFFFFF),
    switchUncheckedTrack = Color(0xFFCBD5E1),
    switchUncheckedThumb = Color(0xFFFFFFFF),
    selectionCircleFill = Color(0xFF123B70),
    selectionCheckTint = Color(0xFFFFFFFF),
    decorativeNavy = Color(0xFFE8EEF5),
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
    decorativeNavy = Color(0xFF08264B),
    isDark = true
)

/**
 * Calm, distinct multi-color palette designed for clear contrast in both light and dark modes.
 */
val ChartSeriesPalette = listOf(
    Color(0xFF3B82F6), // Calm Blue
    Color(0xFF10B981), // Emerald
    Color(0xFFF59E0B), // Warm Amber
    Color(0xFF8B5CF6), // Soft Violet
    Color(0xFFEC4899), // Muted Rose
    Color(0xFF06B6D4), // Cyan
    Color(0xFF64748B)  // Cool Slate
)

val LocalBalaghatColors = staticCompositionLocalOf { LightBalaghatColors }
