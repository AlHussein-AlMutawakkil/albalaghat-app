package com.example.balaghat_app.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Source
import androidx.compose.material.icons.filled.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.balaghat_app.R
import com.example.balaghat_app.data.backup.BackupFolderStorage
import com.example.balaghat_app.domain.model.AppLanguage
import com.example.balaghat_app.domain.model.AppLockMode
import com.example.balaghat_app.domain.model.ThemeMode
import com.example.balaghat_app.domain.util.DateTimeUtils
import com.example.balaghat_app.ui.components.OneUiCard
import com.example.balaghat_app.ui.components.OneUiDivider
import com.example.balaghat_app.ui.components.OneUiListRow
import com.example.balaghat_app.ui.components.OneUiTopBar
import com.example.balaghat_app.ui.theme.BalaghatTheme
import java.util.Locale

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenTypes: () -> Unit,
    onOpenSources: () -> Unit,
    onOpenPrimarySources: () -> Unit,
    onOpenClassifications: () -> Unit,
    onOpenWeekStart: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenTheme: () -> Unit,
    onOpenLanguage: () -> Unit,
    onOpenDisplayEditor: () -> Unit,
    onOpenShareTemplate: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenAppLock: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val lockMode by viewModel.lockMode.collectAsStateWithLifecycle()
    val trashedReports by viewModel.trashedReports.collectAsStateWithLifecycle()

    val themeLabel = when (preferences.themeMode) {
        ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
        ThemeMode.LIGHT -> stringResource(R.string.theme_light)
        ThemeMode.DARK -> stringResource(R.string.theme_dark)
    }

    val languageLabel = when (preferences.language) {
        AppLanguage.ARABIC -> stringResource(R.string.language_arabic)
        AppLanguage.ENGLISH -> stringResource(R.string.language_english)
    }

    val lockLabel = when (lockMode) {
        AppLockMode.DISABLED -> stringResource(R.string.lock_disabled)
        AppLockMode.BIOMETRIC_ONLY -> stringResource(R.string.lock_biometric_only)
        AppLockMode.PIN_ONLY -> stringResource(R.string.lock_type_pin)
        AppLockMode.BIOMETRIC_AND_PIN -> stringResource(R.string.lock_summary_biometric_pin)
        AppLockMode.PATTERN_ONLY -> stringResource(R.string.lock_type_pattern)
        AppLockMode.BIOMETRIC_AND_PATTERN -> stringResource(R.string.lock_summary_biometric_pattern)
        AppLockMode.PASSCODE_ONLY -> stringResource(R.string.lock_type_passcode)
        AppLockMode.BOTH -> stringResource(R.string.lock_summary_biometric_passcode)
    }

    val locale = remember(preferences.language) {
        Locale.forLanguageTag(preferences.language.tag)
    }
    val weekStartLabel = remember(preferences.weekStartDay, locale) {
        DateTimeUtils.dayFullName(preferences.weekStartDay, locale)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BalaghatTheme.colors.background)
            .navigationBarsPadding()
    ) {
        OneUiTopBar(
            title = stringResource(R.string.title_settings),
            showBack = true,
            onBackClick = onBack,
            showTitle = true
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Group 1: Lookup tables (Types, Info source, Source, Classification)
            item {
                OneUiCard(contentPaddingVertical = 2.dp) {
                    OneUiListRow(
                        title = stringResource(R.string.settings_types),
                        leadingIcon = Icons.Filled.Category,
                        showChevron = false,
                        onClick = onOpenTypes
                    )
                    OneUiDivider()
                    OneUiListRow(
                        title = stringResource(R.string.settings_sources),
                        leadingIcon = Icons.Filled.Info,
                        showChevron = false,
                        onClick = onOpenSources
                    )
                    OneUiDivider()
                    OneUiListRow(
                        title = stringResource(R.string.settings_primary_sources),
                        leadingIcon = Icons.Filled.Source,
                        showChevron = false,
                        onClick = onOpenPrimarySources
                    )
                    OneUiDivider()
                    OneUiListRow(
                        title = stringResource(R.string.settings_classifications),
                        leadingIcon = Icons.AutoMirrored.Filled.Label,
                        showChevron = false,
                        onClick = onOpenClassifications
                    )
                }
            }

            // Group 2: General behavior (Start of week, Display/Editor, Share/Copy Template)
            item {
                OneUiCard(contentPaddingVertical = 2.dp) {
                    OneUiListRow(
                        title = stringResource(R.string.settings_week_start),
                        trailingText = weekStartLabel,
                        leadingIcon = Icons.Filled.DateRange,
                        showChevron = false,
                        onClick = onOpenWeekStart
                    )
                    OneUiDivider()
                    OneUiListRow(
                        title = stringResource(R.string.settings_display_editor),
                        leadingIcon = Icons.Filled.Tune,
                        showChevron = false,
                        onClick = onOpenDisplayEditor
                    )
                    OneUiDivider()
                    OneUiListRow(
                        title = stringResource(R.string.settings_share_template),
                        leadingIcon = Icons.Filled.Description,
                        showChevron = false,
                        onClick = onOpenShareTemplate
                    )
                }
            }

            // Middle group: Backup & Trash
            item {
                OneUiCard(contentPaddingVertical = 2.dp) {
                    OneUiListRow(
                        title = stringResource(R.string.settings_backup),
                        trailingText = preferences.autoBackupFolderLabel
                            ?: BackupFolderStorage.DEFAULT_READABLE_PATH,
                        leadingIcon = Icons.Filled.Backup,
                        showChevron = false,
                        onClick = onOpenBackup
                    )
                    OneUiDivider()
                    OneUiListRow(
                        title = stringResource(R.string.settings_trash),
                        trailingText = if (trashedReports.isNotEmpty()) trashedReports.size.toString() else null,
                        leadingIcon = Icons.Filled.Delete,
                        showChevron = false,
                        onClick = onOpenTrash
                    )
                }
            }

            // Card 3: Appearance & Language
            item {
                OneUiCard(contentPaddingVertical = 2.dp) {
                    OneUiListRow(
                        title = stringResource(R.string.settings_theme),
                        trailingText = themeLabel,
                        leadingIcon = Icons.Filled.Brightness6,
                        showChevron = false,
                        onClick = onOpenTheme
                    )
                    OneUiDivider()
                    OneUiListRow(
                        title = stringResource(R.string.settings_language),
                        trailingText = languageLabel,
                        leadingIcon = Icons.Filled.Language,
                        showChevron = false,
                        onClick = onOpenLanguage
                    )
                }
            }

            // Card 4: Permissions & App Lock (together in one card)
            item {
                OneUiCard(contentPaddingVertical = 2.dp) {
                    OneUiListRow(
                        title = stringResource(R.string.settings_permissions),
                        leadingIcon = Icons.Filled.Shield,
                        showChevron = false,
                        onClick = onOpenPermissions
                    )
                    OneUiDivider()
                    OneUiListRow(
                        title = stringResource(R.string.settings_app_lock),
                        trailingText = lockLabel,
                        leadingIcon = Icons.Filled.Lock,
                        showChevron = false,
                        onClick = onOpenAppLock
                    )
                }
            }

            // Card 5: About (isolated in its own card)
            item {
                OneUiCard(contentPaddingVertical = 2.dp) {
                    OneUiListRow(
                        title = stringResource(R.string.settings_about),
                        leadingIcon = Icons.Filled.Info,
                        showChevron = false,
                        onClick = onOpenAbout
                    )
                }
            }
        }
    }
}
