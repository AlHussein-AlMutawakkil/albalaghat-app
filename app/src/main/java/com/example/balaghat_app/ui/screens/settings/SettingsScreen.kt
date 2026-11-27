package com.example.balaghat_app.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.balaghat_app.R
import com.example.balaghat_app.domain.model.AppLanguage
import com.example.balaghat_app.domain.model.ThemeMode
import com.example.balaghat_app.domain.util.DateTimeUtils
import com.example.balaghat_app.ui.components.OneUiCard
import com.example.balaghat_app.ui.components.OneUiCollapsibleHeader
import com.example.balaghat_app.ui.components.OneUiDivider
import com.example.balaghat_app.ui.components.OneUiListRow
import com.example.balaghat_app.ui.components.OneUiTopBar
import java.util.Locale

@Composable
fun SettingsScreen(
    onOpenTypes: () -> Unit,
    onOpenTheme: () -> Unit,
    onOpenLanguage: () -> Unit,
    onOpenWeekStart: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val showCompactTitle by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 90 }
    }

    val themeLabel = when (preferences.themeMode) {
        ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
        ThemeMode.LIGHT -> stringResource(R.string.theme_light)
        ThemeMode.DARK -> stringResource(R.string.theme_dark)
    }

    val languageLabel = when (preferences.language) {
        AppLanguage.ARABIC -> stringResource(R.string.language_arabic)
        AppLanguage.ENGLISH -> stringResource(R.string.language_english)
    }

    val locale = remember(preferences.language) {
        Locale.forLanguageTag(preferences.language.tag)
    }
    val weekStartLabel = remember(preferences.weekStartDay, locale) {
        DateTimeUtils.dayFullName(preferences.weekStartDay, locale)
    }

    Column(modifier = modifier.fillMaxSize()) {
        OneUiTopBar(
            title = stringResource(R.string.title_settings),
            showTitle = showCompactTitle
        )
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OneUiCollapsibleHeader(
                    title = stringResource(R.string.title_settings),
                    listState = listState
                )
            }
            item {
                OneUiCard {
                    OneUiListRow(
                        title = stringResource(R.string.settings_types),
                        leadingIcon = Icons.Outlined.Category,
                        onClick = onOpenTypes
                    )
                    OneUiDivider()
                    OneUiListRow(
                        title = stringResource(R.string.settings_theme),
                        trailingText = themeLabel,
                        leadingIcon = Icons.Outlined.Palette,
                        onClick = onOpenTheme
                    )
                    OneUiDivider()
                    OneUiListRow(
                        title = stringResource(R.string.settings_language),
                        trailingText = languageLabel,
                        leadingIcon = Icons.Outlined.Language,
                        onClick = onOpenLanguage
                    )
                    OneUiDivider()
                    OneUiListRow(
                        title = stringResource(R.string.settings_week_start),
                        trailingText = weekStartLabel,
                        leadingIcon = Icons.Outlined.DateRange,
                        onClick = onOpenWeekStart
                    )
                }
            }
            item {
                OneUiCard {
                    OneUiListRow(
                        title = stringResource(R.string.settings_backup),
                        leadingIcon = Icons.Outlined.Backup,
                        onClick = onOpenBackup
                    )
                    OneUiDivider()
                    OneUiListRow(
                        title = stringResource(R.string.settings_about),
                        leadingIcon = Icons.Outlined.Info,
                        onClick = onOpenAbout
                    )
                }
            }
        }
    }
}
