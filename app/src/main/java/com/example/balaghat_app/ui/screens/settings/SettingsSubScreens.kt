package com.example.balaghat_app.ui.screens.settings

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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.balaghat_app.R
import com.example.balaghat_app.domain.model.AppLanguage
import com.example.balaghat_app.domain.model.AutoCoordinateExtractionMode
import com.example.balaghat_app.domain.model.InsertDateFormat
import com.example.balaghat_app.domain.model.InsertTimeFormat
import com.example.balaghat_app.domain.model.ReportClassification
import com.example.balaghat_app.domain.model.ReportPrimarySource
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
import java.time.LocalTime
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

private data class LookupUsageItem(
    val id: Long,
    val name: String,
    val color: Long?,
    val reportCount: Int
)

private data class LookupManagementLabels(
    val screenTitle: String,
    val addTitle: String,
    val editTitle: String,
    val nameHint: String,
    val emptyMessage: String,
    val deleteTitle: String,
    val deleteEmptyMessageRes: Int,
    val reassignMessageRes: Int,
    val noValueOption: String
)

@Composable
fun TypesManagementScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val entries by viewModel.typesWithUsage.collectAsStateWithLifecycle()
    val items = remember(entries) {
        entries.map { LookupUsageItem(it.type.id, it.type.name, it.type.color, it.reportCount) }
    }
    val typeMap = remember(entries) { entries.associate { it.type.id to it.type } }

    LookupManagementScreen(
        items = items,
        labels = LookupManagementLabels(
            screenTitle = stringResource(R.string.settings_types),
            addTitle = stringResource(R.string.settings_types_add),
            editTitle = stringResource(R.string.settings_types_edit),
            nameHint = stringResource(R.string.hint_new_type_name),
            emptyMessage = stringResource(R.string.settings_types_empty),
            deleteTitle = stringResource(R.string.settings_types_delete_title),
            deleteEmptyMessageRes = R.string.settings_types_delete_empty,
            reassignMessageRes = R.string.settings_types_reassign_message,
            noValueOption = stringResource(R.string.label_no_type)
        ),
        onBack = onBack,
        onCreate = viewModel::createType,
        onUpdate = { id, name, color, onDone ->
            val current = typeMap[id] ?: return@LookupManagementScreen
            viewModel.updateType(current.copy(name = name, color = color), onDone)
        },
        onAttemptDelete = { id, onDeleted, onInUse ->
            val current = typeMap[id] ?: return@LookupManagementScreen
            viewModel.attemptDeleteType(current, onDeleted, onInUse)
        },
        onReassignAndDelete = viewModel::reassignAndDeleteType
    )
}

@Composable
fun SourcesManagementScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val entries by viewModel.sourcesWithUsage.collectAsStateWithLifecycle()
    val items = remember(entries) {
        entries.map {
            LookupUsageItem(it.source.id, it.source.name, it.source.color, it.reportCount)
        }
    }
    val sourceMap = remember(entries) { entries.associate { it.source.id to it.source } }

    LookupManagementScreen(
        items = items,
        labels = LookupManagementLabels(
            screenTitle = stringResource(R.string.settings_sources),
            addTitle = stringResource(R.string.settings_sources_add),
            editTitle = stringResource(R.string.settings_sources_edit),
            nameHint = stringResource(R.string.hint_new_source_name),
            emptyMessage = stringResource(R.string.settings_sources_empty),
            deleteTitle = stringResource(R.string.settings_sources_delete_title),
            deleteEmptyMessageRes = R.string.settings_sources_delete_empty,
            reassignMessageRes = R.string.settings_sources_reassign_message,
            noValueOption = stringResource(R.string.label_no_source)
        ),
        onBack = onBack,
        onCreate = viewModel::createSource,
        onUpdate = { id, name, color, onDone ->
            val current = sourceMap[id] ?: return@LookupManagementScreen
            viewModel.updateSource(current.copy(name = name, color = color), onDone)
        },
        onAttemptDelete = { id, onDeleted, onInUse ->
            val current = sourceMap[id] ?: return@LookupManagementScreen
            viewModel.attemptDeleteSource(current, onDeleted, onInUse)
        },
        onReassignAndDelete = viewModel::reassignAndDeleteSource
    )
}

@Composable
fun PrimarySourcesManagementScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val entries by viewModel.primarySourcesWithUsage.collectAsStateWithLifecycle()
    val items = remember(entries) {
        entries.map {
            LookupUsageItem(
                it.primarySource.id,
                it.primarySource.name,
                it.primarySource.color,
                it.reportCount
            )
        }
    }
    val itemMap = remember(entries) {
        entries.associate { it.primarySource.id to it.primarySource }
    }

    LookupManagementScreen(
        items = items,
        labels = LookupManagementLabels(
            screenTitle = stringResource(R.string.settings_primary_sources),
            addTitle = stringResource(R.string.settings_primary_sources_add),
            editTitle = stringResource(R.string.settings_primary_sources_edit),
            nameHint = stringResource(R.string.hint_new_primary_source_name),
            emptyMessage = stringResource(R.string.settings_primary_sources_empty),
            deleteTitle = stringResource(R.string.settings_primary_sources_delete_title),
            deleteEmptyMessageRes = R.string.settings_primary_sources_delete_empty,
            reassignMessageRes = R.string.settings_primary_sources_reassign_message,
            noValueOption = stringResource(R.string.label_no_primary_source)
        ),
        onBack = onBack,
        onCreate = viewModel::createPrimarySource,
        onUpdate = { id, name, color, onDone ->
            val current = itemMap[id] ?: return@LookupManagementScreen
            viewModel.updatePrimarySource(current.copy(name = name, color = color), onDone)
        },
        onAttemptDelete = { id, onDeleted, onInUse ->
            val current = itemMap[id] ?: return@LookupManagementScreen
            viewModel.attemptDeletePrimarySource(current, onDeleted, onInUse)
        },
        onReassignAndDelete = viewModel::reassignAndDeletePrimarySource
    )
}

@Composable
fun ClassificationsManagementScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val entries by viewModel.classificationsWithUsage.collectAsStateWithLifecycle()
    val items = remember(entries) {
        entries.map {
            LookupUsageItem(
                it.classification.id,
                it.classification.name,
                it.classification.color,
                it.reportCount
            )
        }
    }
    val itemMap = remember(entries) {
        entries.associate { it.classification.id to it.classification }
    }

    LookupManagementScreen(
        items = items,
        labels = LookupManagementLabels(
            screenTitle = stringResource(R.string.settings_classifications),
            addTitle = stringResource(R.string.settings_classifications_add),
            editTitle = stringResource(R.string.settings_classifications_edit),
            nameHint = stringResource(R.string.hint_new_classification_name),
            emptyMessage = stringResource(R.string.settings_classifications_empty),
            deleteTitle = stringResource(R.string.settings_classifications_delete_title),
            deleteEmptyMessageRes = R.string.settings_classifications_delete_empty,
            reassignMessageRes = R.string.settings_classifications_reassign_message,
            noValueOption = stringResource(R.string.label_no_classification)
        ),
        onBack = onBack,
        onCreate = viewModel::createClassification,
        onUpdate = { id, name, color, onDone ->
            val current = itemMap[id] ?: return@LookupManagementScreen
            viewModel.updateClassification(current.copy(name = name, color = color), onDone)
        },
        onAttemptDelete = { id, onDeleted, onInUse ->
            val current = itemMap[id] ?: return@LookupManagementScreen
            viewModel.attemptDeleteClassification(current, onDeleted, onInUse)
        },
        onReassignAndDelete = viewModel::reassignAndDeleteClassification
    )
}

@Composable
private fun LookupManagementScreen(
    items: List<LookupUsageItem>,
    labels: LookupManagementLabels,
    onBack: () -> Unit,
    onCreate: (String, Long?, () -> Unit) -> Unit,
    onUpdate: (Long, String, Long?, () -> Unit) -> Unit,
    onAttemptDelete: (Long, () -> Unit, (Int) -> Unit) -> Unit,
    onReassignAndDelete: (Long, Long?, () -> Unit) -> Unit
) {
    val view = LocalView.current

    var editingItem by remember { mutableStateOf<LookupUsageItem?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var deletingItem by remember { mutableStateOf<LookupUsageItem?>(null) }
    var reassignTarget by remember { mutableStateOf<LookupUsageItem?>(null) }

    Scaffold(
        containerColor = BalaghatTheme.colors.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            OneUiTopBar(
                title = labels.screenTitle,
                showBack = true,
                onBackClick = onBack,
                actions = {
                    IconButton(onClick = { showAddDialog = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = labels.addTitle,
                            tint = BalaghatTheme.colors.primaryText
                        )
                    }
                }
            )

            if (items.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = labels.emptyMessage,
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
                            items.forEachIndexed { index, entry ->
                                OneUiListRow(
                                    title = entry.name,
                                    subtitle = stringResource(
                                        R.string.settings_types_reports_count,
                                        entry.reportCount
                                    ),
                                    showChevron = false,
                                    onClick = { editingItem = entry },
                                    trailingContent = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (entry.color != null) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(12.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(entry.color.toInt()))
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
                                                            editingItem = entry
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
                                                            deletingItem = entry
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                )
                                if (index < items.lastIndex) {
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
            title = labels.addTitle,
            placeholder = labels.nameHint,
            initialName = "",
            initialColor = null,
            onConfirm = { name, color ->
                showAddDialog = false
                onCreate(name, color) {
                    view.performLightConfirmHaptic()
                }
            },
            onDismiss = { showAddDialog = false }
        )
    }

    editingItem?.let { item ->
        TypeEditorDialog(
            title = labels.editTitle,
            placeholder = labels.nameHint,
            initialName = item.name,
            initialColor = item.color,
            onConfirm = { name, color ->
                editingItem = null
                onUpdate(item.id, name, color) {
                    view.performLightConfirmHaptic()
                }
            },
            onDismiss = { editingItem = null }
        )
    }

    deletingItem?.let { target ->
        val otherItems = items.filter { it.id != target.id }
        if (target.reportCount == 0) {
            AlertDialog(
                onDismissRequest = { deletingItem = null },
                containerColor = BalaghatTheme.colors.card,
                title = {
                    Text(
                        text = labels.deleteTitle,
                        color = BalaghatTheme.colors.primaryText
                    )
                },
                text = {
                    Text(
                        text = stringResource(labels.deleteEmptyMessageRes, target.name),
                        color = BalaghatTheme.colors.secondaryText
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            deletingItem = null
                            onAttemptDelete(
                                target.id,
                                { view.performDeleteHaptic() },
                                { count -> reassignTarget = target.copy(reportCount = count) }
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
                    TextButton(onClick = { deletingItem = null }) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            color = BalaghatTheme.colors.secondaryText
                        )
                    }
                }
            )
        } else {
            var chosenReplacementId by remember(target, otherItems) {
                mutableStateOf<Long?>(otherItems.firstOrNull()?.id)
            }
            AlertDialog(
                onDismissRequest = { deletingItem = null },
                containerColor = BalaghatTheme.colors.card,
                title = {
                    Text(
                        text = labels.deleteTitle,
                        color = BalaghatTheme.colors.primaryText
                    )
                },
                text = {
                    Column {
                        Text(
                            text = stringResource(labels.reassignMessageRes, target.reportCount),
                            style = MaterialTheme.typography.bodyMedium,
                            color = BalaghatTheme.colors.secondaryText
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        otherItems.forEach { option ->
                            OneUiSelectionRow(
                                title = option.name,
                                selected = chosenReplacementId == option.id,
                                onClick = { chosenReplacementId = option.id }
                            )
                        }
                        OneUiSelectionRow(
                            title = labels.noValueOption,
                            selected = chosenReplacementId == null,
                            onClick = { chosenReplacementId = null }
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            deletingItem = null
                            onReassignAndDelete(target.id, chosenReplacementId) {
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
                    TextButton(onClick = { deletingItem = null }) {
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
        deletingItem = target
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
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BalaghatTheme.colors.accent,
                        unfocusedBorderColor = BalaghatTheme.colors.divider,
                        focusedContainerColor = BalaghatTheme.colors.tabContainer,
                        unfocusedContainerColor = BalaghatTheme.colors.tabContainer,
                        cursorColor = BalaghatTheme.colors.accent,
                        focusedTextColor = BalaghatTheme.colors.primaryText,
                        unfocusedTextColor = BalaghatTheme.colors.primaryText
                    ),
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
