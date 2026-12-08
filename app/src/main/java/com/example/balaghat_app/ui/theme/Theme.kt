package com.example.balaghat_app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.balaghat_app.domain.model.AppLanguage
import com.example.balaghat_app.domain.model.ThemeMode

object BalaghatTheme {
    val colors: BalaghatColors
        @Composable
        @ReadOnlyComposable
        get() = LocalBalaghatColors.current
}

@Composable
fun BalaghatTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    language: AppLanguage = AppLanguage.ARABIC,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val palette = if (useDark) DarkBalaghatColors else LightBalaghatColors
    val layoutDirection = if (language == AppLanguage.ARABIC) {
        LayoutDirection.Rtl
    } else {
        LayoutDirection.Ltr
    }

    val materialScheme = if (useDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.tabContainer,
            onPrimaryContainer = palette.primaryText,
            secondary = palette.accent,
            onSecondary = palette.onAccent,
            secondaryContainer = palette.selectedTabSurface,
            onSecondaryContainer = palette.primaryText,
            tertiary = palette.secondaryText,
            onTertiary = palette.onAccent,
            background = palette.background,
            onBackground = palette.primaryText,
            surface = palette.card,
            onSurface = palette.primaryText,
            surfaceVariant = palette.tabContainer,
            onSurfaceVariant = palette.secondaryText,
            surfaceContainerLowest = palette.background,
            surfaceContainerLow = palette.card,
            surfaceContainer = palette.card,
            surfaceContainerHigh = palette.tabContainer,
            surfaceContainerHighest = palette.selectedTabSurface,
            outline = palette.divider,
            outlineVariant = palette.divider,
            scrim = Color.Black
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.tabContainer,
            onPrimaryContainer = palette.primaryText,
            secondary = palette.accent,
            onSecondary = palette.onAccent,
            secondaryContainer = palette.tabContainer,
            onSecondaryContainer = palette.primaryText,
            tertiary = palette.secondaryText,
            onTertiary = palette.onAccent,
            background = palette.background,
            onBackground = palette.primaryText,
            surface = palette.card,
            onSurface = palette.primaryText,
            surfaceVariant = palette.tabContainer,
            onSurfaceVariant = palette.secondaryText,
            surfaceContainerLowest = palette.background,
            surfaceContainerLow = palette.card,
            surfaceContainer = palette.card,
            surfaceContainerHigh = palette.tabContainer,
            surfaceContainerHighest = palette.selectedTabSurface,
            outline = palette.divider,
            outlineVariant = palette.divider,
            scrim = Color.Black
        )
    }

    CompositionLocalProvider(
        LocalBalaghatColors provides palette,
        LocalLayoutDirection provides layoutDirection
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = BalaghatTypography,
            shapes = BalaghatShapes,
            content = content
        )
    }
}
