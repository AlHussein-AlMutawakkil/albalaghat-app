package com.example.balaghat_app.ui.screens.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import com.example.balaghat_app.ui.screens.lock.LocalAppLockManager
import com.example.balaghat_app.ui.screens.lock.launchExternalSafely
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.balaghat_app.R
import com.example.balaghat_app.domain.model.AppLanguage
import com.example.balaghat_app.domain.model.AutoCoordinateExtractionMode
import com.example.balaghat_app.domain.model.InsertDateFormat
import com.example.balaghat_app.domain.model.InsertTimeFormat
import com.example.balaghat_app.domain.model.ReportSource
import com.example.balaghat_app.domain.model.ReportType
import com.example.balaghat_app.domain.model.ThemeMode
import com.example.balaghat_app.domain.model.UntitledDisplayMode
import com.example.balaghat_app.domain.util.DateTimeUtils
import com.example.balaghat_app.ui.components.OneUiCard
import com.example.balaghat_app.ui.components.OneUiDivider
import com.example.balaghat_app.ui.components.OneUiListRow
import com.example.balaghat_app.ui.components.OneUiSelectionRow
import com.example.balaghat_app.ui.components.OneUiTopBar
import com.example.balaghat_app.ui.components.performDeleteHaptic
import com.example.balaghat_app.ui.components.performLightConfirmHaptic
import com.example.balaghat_app.ui.theme.BalaghatTheme
import com.example.balaghat_app.ui.theme.ChartSeriesPalette
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ThemeSelectionScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BalaghatTheme.colors.background)
            .navigationBarsPadding()
    ) {
        OneUiTopBar(
            title = stringResource(R.string.settings_theme),
            showBack = true,
            onBackClick = onBack
        )
        Spacer(modifier = Modifier.height(8.dp))
        OneUiCard {
            val options = listOf(
                ThemeMode.SYSTEM to stringResource(R.string.theme_system),
                ThemeMode.LIGHT to stringResource(R.string.theme_light),
                ThemeMode.DARK to stringResource(R.string.theme_dark)
            )
            options.forEachIndexed { index, (mode, label) ->
                OneUiSelectionRow(
                    title = label,
                    selected = preferences.themeMode == mode,
                    onClick = { viewModel.setThemeMode(mode) }
                )
                if (index < options.lastIndex) {
                    OneUiDivider()
                }
            }
        }
    }
}

@Composable
fun LanguageSelectionScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BalaghatTheme.colors.background)
            .navigationBarsPadding()
    ) {
        OneUiTopBar(
            title = stringResource(R.string.settings_language),
            showBack = true,
            onBackClick = onBack
        )
        Spacer(modifier = Modifier.height(8.dp))
        OneUiCard {
            val options = listOf(
                AppLanguage.ARABIC to stringResource(R.string.language_arabic),
                AppLanguage.ENGLISH to stringResource(R.string.language_english)
            )
            options.forEachIndexed { index, (lang, label) ->
                OneUiSelectionRow(
                    title = label,
                    selected = preferences.language == lang,
                    onClick = { viewModel.setLanguage(lang) }
                )
                if (index < options.lastIndex) {
                    OneUiDivider()
                }
            }
        }
    }
}

@Composable
fun WeekStartSelectionScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val locale = remember(preferences.language) { Locale.forLanguageTag(preferences.language.tag) }
    val orderedDays = remember { DateTimeUtils.orderedDaysOfWeek(DayOfWeek.SATURDAY) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BalaghatTheme.colors.background)
            .navigationBarsPadding()
    ) {
        OneUiTopBar(
            title = stringResource(R.string.settings_week_start),
            showBack = true,
            onBackClick = onBack
        )
        Spacer(modifier = Modifier.height(8.dp))
        OneUiCard {
            orderedDays.forEachIndexed { index, day ->
                OneUiSelectionRow(
                    title = DateTimeUtils.dayFullName(day, locale),
                    selected = preferences.weekStartDay == day,
                    onClick = { viewModel.setWeekStartDay(day) }
                )
                if (index < orderedDays.lastIndex) {
                    OneUiDivider()
                }
            }
        }
    }
}

@Composable
fun DisplayAndEditorSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val locale = remember(preferences.language) { Locale.forLanguageTag(preferences.language.tag) }
    val sampleTime = remember { LocalTime.of(14, 30) }
    val sampleDate = remember { LocalDate.of(2026, 11, 28) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BalaghatTheme.colors.background)
            .navigationBarsPadding()
    ) {
        OneUiTopBar(
            title = stringResource(R.string.settings_display_editor),
            showBack = true,
            onBackClick = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OneUiCard(contentPaddingVertical = 8.dp) {
                    Text(
                        text = stringResource(R.string.settings_untitled_behavior_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = BalaghatTheme.colors.primaryText,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )
                    val untitledOptions = listOf(
                        Triple(
                            UntitledDisplayMode.HIDE_TITLE,
                            stringResource(R.string.settings_untitled_hide),
                            stringResource(R.string.settings_untitled_hide_sub)
                        ),
                        Triple(
                            UntitledDisplayMode.SHOW_FALLBACK_LABEL,
                            stringResource(R.string.settings_untitled_label),
                            stringResource(R.string.settings_untitled_label_sub)
                        ),
                        Triple(
                            UntitledDisplayMode.FIRST_LINE_PREVIEW,
                            stringResource(R.string.settings_untitled_first_line),
                            stringResource(R.string.settings_untitled_first_line_sub)
                        )
                    )
                    untitledOptions.forEachIndexed { index, (mode, title, subtitle) ->
                        OneUiSelectionRow(
                            title = title,
                            subtitle = subtitle,
                            selected = preferences.untitledDisplayMode == mode,
                            onClick = { viewModel.setUntitledDisplayMode(mode) }
                        )
                        if (index < untitledOptions.lastIndex) {
                            OneUiDivider()
                        }
                    }
                }
            }

            item {
                OneUiCard(contentPaddingVertical = 8.dp) {
                    Text(
                        text = stringResource(R.string.settings_insert_time_format_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = BalaghatTheme.colors.primaryText,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )
                    val timeOptions = listOf(
                        InsertTimeFormat.NUMERIC_24H to stringResource(R.string.format_time_numeric_24),
                        InsertTimeFormat.NUMERIC_12H to stringResource(R.string.format_time_numeric_12),
                        InsertTimeFormat.TEXTUAL to stringResource(R.string.format_time_textual)
                    )
                    timeOptions.forEachIndexed { index, (format, title) ->
                        OneUiSelectionRow(
                            title = title,
                            subtitle = DateTimeUtils.formatTimeForInsert(sampleTime, format, locale),
                            selected = preferences.insertTimeFormat == format,
                            onClick = { viewModel.setInsertTimeFormat(format) }
                        )
                        if (index < timeOptions.lastIndex) {
                            OneUiDivider()
                        }
                    }
                }
            }

            item {
                OneUiCard(contentPaddingVertical = 8.dp) {
                    Text(
                        text = stringResource(R.string.settings_insert_date_format_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = BalaghatTheme.colors.primaryText,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )
                    val dateOptions = listOf(
                        InsertDateFormat.NUMERIC to stringResource(R.string.format_date_numeric),
                        InsertDateFormat.TEXTUAL_SHORT to stringResource(R.string.format_date_textual_short),
                        InsertDateFormat.TEXTUAL_FULL to stringResource(R.string.format_date_textual_full)
                    )
                    dateOptions.forEachIndexed { index, (format, title) ->
                        OneUiSelectionRow(
                            title = title,
                            subtitle = DateTimeUtils.formatDateForInsert(sampleDate, format, locale),
                            selected = preferences.insertDateFormat == format,
                            onClick = { viewModel.setInsertDateFormat(format) }
                        )
                        if (index < dateOptions.lastIndex) {
                            OneUiDivider()
                        }
                    }
                }
            }

            item {
                OneUiCard(contentPaddingVertical = 8.dp) {
                    Text(
                        text = stringResource(R.string.settings_coord_extraction_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = BalaghatTheme.colors.primaryText,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )
                    val extractOptions = listOf(
                        Triple(
                            AutoCoordinateExtractionMode.MANUAL_ONLY,
                            stringResource(R.string.coord_extract_manual),
                            stringResource(R.string.coord_extract_manual_sub)
                        ),
                        Triple(
                            AutoCoordinateExtractionMode.SUGGEST_CONFIRM,
                            stringResource(R.string.coord_extract_suggest),
                            stringResource(R.string.coord_extract_suggest_sub)
                        ),
                        Triple(
                            AutoCoordinateExtractionMode.AUTO_ADD,
                            stringResource(R.string.coord_extract_auto),
                            stringResource(R.string.coord_extract_auto_sub)
                        )
                    )
                    extractOptions.forEachIndexed { index, (mode, title, subtitle) ->
                        OneUiSelectionRow(
                            title = title,
                            subtitle = subtitle,
                            selected = preferences.coordinateExtractionMode == mode,
                            onClick = { viewModel.setCoordinateExtractionMode(mode) }
                        )
                        if (index < extractOptions.lastIndex) {
                            OneUiDivider()
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TypesManagementScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val typesWithUsage by viewModel.typesWithUsage.collectAsStateWithLifecycle()
    val view = LocalView.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var editingType by remember { mutableStateOf<ReportType?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var deletingType by remember { mutableStateOf<TypeWithUsage?>(null) }
    var reassignTarget by remember { mutableStateOf<TypeWithUsage?>(null) }

    val lastTypeError = stringResource(R.string.settings_types_last_error)

    Scaffold(
        containerColor = BalaghatTheme.colors.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            OneUiTopBar(
                title = stringResource(R.string.settings_types),
                showBack = true,
                onBackClick = onBack,
                actions = {
                    IconButton(onClick = { showAddDialog = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = stringResource(R.string.settings_types_add),
                            tint = BalaghatTheme.colors.primaryText
                        )
                    }
                }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    OneUiCard {
                        typesWithUsage.forEachIndexed { index, entry ->
                            OneUiListRow(
                                title = entry.type.name,
                                subtitle = stringResource(
                                    R.string.settings_types_reports_count,
                                    entry.reportCount
                                ),
                                showChevron = false,
                                onClick = { editingType = entry.type },
                                trailingContent = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (entry.type.color != null) {
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(entry.type.color.toInt()))
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                        }
                                        var menuExpanded by remember { mutableStateOf(false) }
                                        Box {
                                            IconButton(onClick = { menuExpanded = true }) {
                                                Icon(
                                                    imageVector = Icons.Outlined.MoreVert,
                                                    contentDescription = stringResource(R.string.action_more),
                                                    tint = BalaghatTheme.colors.secondaryText,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            DropdownMenu(
                                                expanded = menuExpanded,
                                                onDismissRequest = { menuExpanded = false },
                                                containerColor = BalaghatTheme.colors.card,
                                                shape = RoundedCornerShape(16.dp)
                                            ) {
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            text = stringResource(R.string.action_edit),
                                                            color = BalaghatTheme.colors.primaryText
                                                        )
                                                    },
                                                    leadingIcon = {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Edit,
                                                            contentDescription = null,
                                                            tint = BalaghatTheme.colors.primaryText,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    },
                                                    onClick = {
                                                        menuExpanded = false
                                                        editingType = entry.type
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            text = stringResource(R.string.action_delete),
                                                            color = BalaghatTheme.colors.primaryText
                                                        )
                                                    },
                                                    leadingIcon = {
                                                        Icon(
                                                            imageVector = Icons.Outlined.DeleteOutline,
                                                            contentDescription = null,
                                                            tint = BalaghatTheme.colors.secondaryText,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    },
                                                    onClick = {
                                                        menuExpanded = false
                                                        if (typesWithUsage.size <= 1) {
                                                            scope.launch {
                                                                snackbarHostState.showSnackbar(lastTypeError)
                                                            }
                                                        } else {
                                                            deletingType = entry
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            )
                            if (index < typesWithUsage.lastIndex) {
                                OneUiDivider()
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        TypeEditorDialog(
            title = stringResource(R.string.settings_types_add),
            placeholder = stringResource(R.string.hint_new_type_name),
            initialName = "",
            initialColor = null,
            onConfirm = { name, color ->
                showAddDialog = false
                viewModel.createType(name, color) {
                    view.performLightConfirmHaptic()
                }
            },
            onDismiss = { showAddDialog = false }
        )
    }

    editingType?.let { type ->
        TypeEditorDialog(
            title = stringResource(R.string.settings_types_edit),
            placeholder = stringResource(R.string.hint_new_type_name),
            initialName = type.name,
            initialColor = type.color,
            onConfirm = { name, color ->
                editingType = null
                viewModel.updateType(type.copy(name = name, color = color)) {
                    view.performLightConfirmHaptic()
                }
            },
            onDismiss = { editingType = null }
        )
    }

    deletingType?.let { target ->
        val otherTypes = typesWithUsage.filter { it.type.id != target.type.id }
        if (target.reportCount == 0) {
            AlertDialog(
                onDismissRequest = { deletingType = null },
                containerColor = BalaghatTheme.colors.card,
                title = { Text(text = stringResource(R.string.settings_types_delete_title)) },
                text = {
                    Text(
                        text = stringResource(R.string.settings_types_delete_empty, target.type.name)
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            deletingType = null
                            viewModel.attemptDeleteType(
                                type = target.type,
                                onDeleted = { view.performDeleteHaptic() },
                                onInUse = { count -> reassignTarget = target.copy(reportCount = count) }
                            )
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.action_delete),
                            color = BalaghatTheme.colors.accent
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { deletingType = null }) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            color = BalaghatTheme.colors.secondaryText
                        )
                    }
                }
            )
        } else {
            var chosenReplacementId by remember(target, otherTypes) {
                mutableStateOf(otherTypes.firstOrNull()?.type?.id)
            }
            AlertDialog(
                onDismissRequest = { deletingType = null },
                containerColor = BalaghatTheme.colors.card,
                title = { Text(text = stringResource(R.string.settings_types_delete_title)) },
                text = {
                    Column {
                        Text(
                            text = stringResource(
                                R.string.settings_types_reassign_message,
                                target.reportCount
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = BalaghatTheme.colors.secondaryText
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        otherTypes.forEach { option ->
                            OneUiSelectionRow(
                                title = option.type.name,
                                selected = chosenReplacementId == option.type.id,
                                onClick = { chosenReplacementId = option.type.id }
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = chosenReplacementId != null,
                        onClick = {
                            val replacement = chosenReplacementId ?: return@TextButton
                            deletingType = null
                            viewModel.reassignAndDeleteType(target.type.id, replacement) {
                                view.performDeleteHaptic()
                            }
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.settings_types_reassign_and_delete),
                            color = BalaghatTheme.colors.accent
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { deletingType = null }) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            color = BalaghatTheme.colors.secondaryText
                        )
                    }
                }
            )
        }
    }

    reassignTarget?.let { target ->
        deletingType = target
        reassignTarget = null
    }
}

@Composable
fun SourcesManagementScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val sourcesWithUsage by viewModel.sourcesWithUsage.collectAsStateWithLifecycle()
    val view = LocalView.current

    var editingSource by remember { mutableStateOf<ReportSource?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var deletingSource by remember { mutableStateOf<SourceWithUsage?>(null) }
    var reassignTarget by remember { mutableStateOf<SourceWithUsage?>(null) }

    Scaffold(
        containerColor = BalaghatTheme.colors.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            OneUiTopBar(
                title = stringResource(R.string.settings_sources),
                showBack = true,
                onBackClick = onBack,
                actions = {
                    IconButton(onClick = { showAddDialog = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = stringResource(R.string.settings_sources_add),
                            tint = BalaghatTheme.colors.primaryText
                        )
                    }
                }
            )

            if (sourcesWithUsage.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.settings_sources_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = BalaghatTheme.colors.secondaryText
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        OneUiCard {
                            sourcesWithUsage.forEachIndexed { index, entry ->
                                OneUiListRow(
                                    title = entry.source.name,
                                    subtitle = stringResource(
                                        R.string.settings_types_reports_count,
                                        entry.reportCount
                                    ),
                                    showChevron = false,
                                    onClick = { editingSource = entry.source },
                                    trailingContent = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (entry.source.color != null) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(12.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(entry.source.color.toInt()))
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                            }
                                            var menuExpanded by remember { mutableStateOf(false) }
                                            Box {
                                                IconButton(onClick = { menuExpanded = true }) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.MoreVert,
                                                        contentDescription = stringResource(R.string.action_more),
                                                        tint = BalaghatTheme.colors.secondaryText,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                                DropdownMenu(
                                                    expanded = menuExpanded,
                                                    onDismissRequest = { menuExpanded = false },
                                                    containerColor = BalaghatTheme.colors.card,
                                                    shape = RoundedCornerShape(16.dp)
                                                ) {
                                                    DropdownMenuItem(
                                                        text = {
                                                            Text(
                                                                text = stringResource(R.string.action_edit),
                                                                color = BalaghatTheme.colors.primaryText
                                                            )
                                                        },
                                                        leadingIcon = {
                                                            Icon(
                                                                imageVector = Icons.Outlined.Edit,
                                                                contentDescription = null,
                                                                tint = BalaghatTheme.colors.primaryText,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        },
                                                        onClick = {
                                                            menuExpanded = false
                                                            editingSource = entry.source
                                                        }
                                                    )
                                                    DropdownMenuItem(
                                                        text = {
                                                            Text(
                                                                text = stringResource(R.string.action_delete),
                                                                color = BalaghatTheme.colors.primaryText
                                                            )
                                                        },
                                                        leadingIcon = {
                                                            Icon(
                                                                imageVector = Icons.Outlined.DeleteOutline,
                                                                contentDescription = null,
                                                                tint = BalaghatTheme.colors.secondaryText,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        },
                                                        onClick = {
                                                            menuExpanded = false
                                                            deletingSource = entry
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                )
                                if (index < sourcesWithUsage.lastIndex) {
                                    OneUiDivider()
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        TypeEditorDialog(
            title = stringResource(R.string.settings_sources_add),
            placeholder = stringResource(R.string.hint_new_source_name),
            initialName = "",
            initialColor = null,
            onConfirm = { name, color ->
                showAddDialog = false
                viewModel.createSource(name, color) {
                    view.performLightConfirmHaptic()
                }
            },
            onDismiss = { showAddDialog = false }
        )
    }

    editingSource?.let { source ->
        TypeEditorDialog(
            title = stringResource(R.string.settings_sources_edit),
            placeholder = stringResource(R.string.hint_new_source_name),
            initialName = source.name,
            initialColor = source.color,
            onConfirm = { name, color ->
                editingSource = null
                viewModel.updateSource(source.copy(name = name, color = color)) {
                    view.performLightConfirmHaptic()
                }
            },
            onDismiss = { editingSource = null }
        )
    }

    deletingSource?.let { target ->
        val otherSources = sourcesWithUsage.filter { it.source.id != target.source.id }
        if (target.reportCount == 0) {
            AlertDialog(
                onDismissRequest = { deletingSource = null },
                containerColor = BalaghatTheme.colors.card,
                title = { Text(text = stringResource(R.string.settings_sources_delete_title)) },
                text = {
                    Text(
                        text = stringResource(R.string.settings_sources_delete_empty, target.source.name)
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            deletingSource = null
                            viewModel.attemptDeleteSource(
                                source = target.source,
                                onDeleted = { view.performDeleteHaptic() },
                                onInUse = { count -> reassignTarget = target.copy(reportCount = count) }
                            )
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.action_delete),
                            color = BalaghatTheme.colors.accent
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { deletingSource = null }) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            color = BalaghatTheme.colors.secondaryText
                        )
                    }
                }
            )
        } else {
            var chosenReplacementId by remember(target, otherSources) {
                mutableStateOf<Long?>(otherSources.firstOrNull()?.source?.id)
            }
            AlertDialog(
                onDismissRequest = { deletingSource = null },
                containerColor = BalaghatTheme.colors.card,
                title = { Text(text = stringResource(R.string.settings_sources_delete_title)) },
                text = {
                    Column {
                        Text(
                            text = stringResource(
                                R.string.settings_sources_reassign_message,
                                target.reportCount
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = BalaghatTheme.colors.secondaryText
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        otherSources.forEach { option ->
                            OneUiSelectionRow(
                                title = option.source.name,
                                selected = chosenReplacementId == option.source.id,
                                onClick = { chosenReplacementId = option.source.id }
                            )
                        }
                        OneUiSelectionRow(
                            title = stringResource(R.string.label_no_source),
                            selected = chosenReplacementId == null,
                            onClick = { chosenReplacementId = null }
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            deletingSource = null
                            viewModel.reassignAndDeleteSource(target.source.id, chosenReplacementId) {
                                view.performDeleteHaptic()
                            }
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.settings_types_reassign_and_delete),
                            color = BalaghatTheme.colors.accent
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { deletingSource = null }) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            color = BalaghatTheme.colors.secondaryText
                        )
                    }
                }
            )
        }
    }

    reassignTarget?.let { target ->
        deletingSource = target
        reassignTarget = null
    }
}

@Composable
private fun TypeEditorDialog(
    title: String,
    placeholder: String,
    initialName: String,
    initialColor: Long?,
    onConfirm: (String, Long?) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var selectedColor by remember { mutableStateOf(initialColor) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BalaghatTheme.colors.card,
        title = { Text(text = title, color = BalaghatTheme.colors.primaryText) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = placeholder,
                            color = BalaghatTheme.colors.secondaryText
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.settings_types_color_optional),
                    style = MaterialTheme.typography.labelLarge,
                    color = BalaghatTheme.colors.secondaryText
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChartSeriesPalette.take(6).forEach { color ->
                        val colorLong = color.toArgb().toLong() and 0xFFFFFFFFL
                        val isSelected = selectedColor == colorLong
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(color)
                                .then(
                                    if (isSelected) {
                                        Modifier.border(
                                            width = 2.dp,
                                            color = BalaghatTheme.colors.primaryText,
                                            shape = CircleShape
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable {
                                    selectedColor = if (isSelected) null else colorLong
                                }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = { onConfirm(name, selectedColor) }
            ) {
                Text(
                    text = stringResource(R.string.action_save),
                    color = BalaghatTheme.colors.accent
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    color = BalaghatTheme.colors.secondaryText
                )
            }
        }
    )
}

@Composable
fun BackupRestoreScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val isBusy by viewModel.isBackupBusy.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val appLockManager = LocalAppLockManager.current
    var showRestoreWarning by remember { mutableStateOf(false) }

    val exportSuccessTemplate = stringResource(R.string.settings_backup_export_success)
    val restoreSuccessTemplate = stringResource(R.string.settings_backup_restore_success)
    val backupErrorMsg = stringResource(R.string.settings_backup_error)

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackup(
                destinationUri = uri,
                onSuccess = { count ->
                    view.performLightConfirmHaptic()
                    scope.launch {
                        snackbarHostState.showSnackbar(String.format(exportSuccessTemplate, count))
                    }
                },
                onError = {
                    scope.launch { snackbarHostState.showSnackbar(backupErrorMsg) }
                }
            )
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.restoreBackup(
                sourceUri = uri,
                onSuccess = { count ->
                    view.performLightConfirmHaptic()
                    scope.launch {
                        snackbarHostState.showSnackbar(String.format(restoreSuccessTemplate, count))
                    }
                },
                onError = {
                    scope.launch { snackbarHostState.showSnackbar(backupErrorMsg) }
                }
            )
        }
    }

    Scaffold(
        containerColor = BalaghatTheme.colors.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            OneUiTopBar(
                title = stringResource(R.string.settings_backup),
                showBack = true,
                onBackClick = onBack
            )
            if (isBusy) {
                LinearProgressIndicator(
                    color = BalaghatTheme.colors.accent,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OneUiCard {
                OneUiListRow(
                    title = stringResource(R.string.settings_backup_export),
                    subtitle = stringResource(R.string.settings_backup_export_sub),
                    leadingIcon = Icons.Outlined.Backup,
                    onClick = {
                        if (!isBusy) {
                            val stamp = LocalDateTime.now().format(
                                DateTimeFormatter.ofPattern("yyyyMMdd_HHmm", Locale.US)
                            )
                            appLockManager.launchExternalSafely(
                                exportLauncher,
                                "balaghat_backup_$stamp.zip"
                            )
                        }
                    }
                )
                OneUiDivider()
                OneUiListRow(
                    title = stringResource(R.string.settings_backup_restore),
                    subtitle = stringResource(R.string.settings_backup_restore_sub),
                    leadingIcon = Icons.Outlined.Restore,
                    onClick = {
                        if (!isBusy) showRestoreWarning = true
                    }
                )
            }
        }
    }

    if (showRestoreWarning) {
        AlertDialog(
            onDismissRequest = { showRestoreWarning = false },
            containerColor = BalaghatTheme.colors.card,
            title = {
                Text(
                    text = stringResource(R.string.settings_backup_warning_title),
                    color = BalaghatTheme.colors.primaryText
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.settings_backup_warning_message),
                    color = BalaghatTheme.colors.secondaryText
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRestoreWarning = false
                        appLockManager.launchExternalSafely(
                            restoreLauncher,
                            arrayOf("application/zip", "application/octet-stream", "*/*")
                        )
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_confirm),
                        color = BalaghatTheme.colors.accent
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreWarning = false }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = BalaghatTheme.colors.secondaryText
                    )
                }
            }
        )
    }
}
