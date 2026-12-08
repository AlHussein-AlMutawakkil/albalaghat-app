package com.example.balaghat_app.ui.screens.reports

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Source
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import com.example.balaghat_app.R
import com.example.balaghat_app.data.export.ExcelImportPreview
import com.example.balaghat_app.data.export.ExportFormat
import com.example.balaghat_app.domain.model.ReportClassification
import com.example.balaghat_app.domain.model.ReportFilter
import com.example.balaghat_app.domain.model.ReportPrimarySource
import com.example.balaghat_app.domain.model.ReportSource
import com.example.balaghat_app.domain.model.ReportType
import com.example.balaghat_app.domain.util.DateTimeUtils
import com.example.balaghat_app.ui.components.ExcelImportPreviewDialog
import com.example.balaghat_app.ui.components.OneUiCapsuleTabs
import com.example.balaghat_app.ui.components.OneUiDivider
import com.example.balaghat_app.ui.components.OneUiListRow
import com.example.balaghat_app.ui.components.OneUiSnackbarHost
import com.example.balaghat_app.ui.components.OneUiTopBar
import com.example.balaghat_app.ui.components.performDeleteHaptic
import com.example.balaghat_app.ui.components.performLightConfirmHaptic
import com.example.balaghat_app.ui.screens.lock.LocalAppLockManager
import com.example.balaghat_app.ui.screens.lock.launchExternalSafely
import com.example.balaghat_app.ui.theme.BalaghatDimens
import com.example.balaghat_app.ui.theme.BalaghatTheme
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    viewModel: ReportsViewModel,
    onOpenSettings: () -> Unit,
    onOpenReport: (Long) -> Unit,
    onCreateReportForDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val dayReports by viewModel.dayReports.collectAsStateWithLifecycle()
    @Suppress("UNUSED_VARIABLE")
    val filteredReportIds by viewModel.filteredReportIds.collectAsStateWithLifecycle()
    val pagedGroupedReports = viewModel.pagedGroupedReports.collectAsLazyPagingItems()
    val dayCounts by viewModel.dayCounts.collectAsStateWithLifecycle()
    val types by viewModel.types.collectAsStateWithLifecycle()
    val sources by viewModel.sources.collectAsStateWithLifecycle()
    val primarySources by viewModel.primarySources.collectAsStateWithLifecycle()
    val classifications by viewModel.classifications.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val isExporting by viewModel.isExporting.collectAsStateWithLifecycle()
    val selectedReportIds by viewModel.selectedReportIds.collectAsStateWithLifecycle()
    val isSelectionMode by viewModel.isSelectionMode.collectAsStateWithLifecycle()

    var showSearchFilterSheet by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }
    var excelImportPreview by remember { mutableStateOf<ExcelImportPreview?>(null) }
    var showBulkDeleteDialog by remember { mutableStateOf(false) }
    var showBulkTypeSheet by remember { mutableStateOf(false) }
    var showBulkSourceSheet by remember { mutableStateOf(false) }
    var showBulkPrimarySourceSheet by remember { mutableStateOf(false) }
    var showBulkClassificationSheet by remember { mutableStateOf(false) }

    BackHandler(enabled = isSelectionMode) {
        viewModel.clearSelection()
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val appLockManager = LocalAppLockManager.current

    val locale = remember(preferences.language) {
        Locale.forLanguageTag(preferences.language.tag)
    }

    val untitledLabel = stringResource(R.string.untitled_report)
    val exportSuccessTemplate = stringResource(R.string.export_success)
    val exportErrorMsg = stringResource(R.string.export_error)
    val exportEmptyMsg = stringResource(R.string.export_empty)
    val withoutLocationLabel = stringResource(R.string.label_without_location_only)
    val bulkDeletedTemplate = stringResource(R.string.bulk_deleted_success)
    val bulkUpdatedTemplate = stringResource(R.string.bulk_updated_success)
    val importExcelSuccessTemplate = stringResource(R.string.import_excel_success)
    val importExcelSkippedTemplate = stringResource(R.string.import_excel_success_with_skipped)
    val importExcelEmptyMsg = stringResource(R.string.import_excel_empty)
    val importExcelErrorMsg = stringResource(R.string.import_excel_error)

    val filterSummary = remember(filter, types, sources, primarySources, classifications, withoutLocationLabel) {
        buildFilterSummary(
            filter = filter,
            types = types,
            sources = sources,
            primarySources = primarySources,
            classifications = classifications,
            withoutLocationLabel = withoutLocationLabel
        )
    }

    val handleExportDestination: (ExportFormat, Uri?) -> Unit = { format, uri ->
        if (uri != null) {
            viewModel.exportFilteredReports(
                format = format,
                destinationUri = uri,
                untitledLabel = untitledLabel,
                filterSummary = filterSummary,
                onSuccess = { count ->
                    view.performLightConfirmHaptic()
                    scope.launch {
                        snackbarHostState.showSnackbar(String.format(exportSuccessTemplate, count))
                    }
                },
                onEmpty = {
                    scope.launch { snackbarHostState.showSnackbar(exportEmptyMsg) }
                },
                onError = {
                    scope.launch { snackbarHostState.showSnackbar(exportErrorMsg) }
                }
            )
        }
    }

    val zipExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ExportFormat.ZIP.mimeType)
    ) { uri -> handleExportDestination(ExportFormat.ZIP, uri) }

    val excelExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ExportFormat.EXCEL.mimeType)
    ) { uri -> handleExportDestination(ExportFormat.EXCEL, uri) }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ExportFormat.PDF.mimeType)
    ) { uri -> handleExportDestination(ExportFormat.PDF, uri) }

    val excelImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.inspectExcelImport(
                sourceUri = uri,
                untitledLabel = untitledLabel,
                onPreview = { preview -> excelImportPreview = preview },
                onEmpty = { scope.launch { snackbarHostState.showSnackbar(importExcelEmptyMsg) } },
                onError = { scope.launch { snackbarHostState.showSnackbar(importExcelErrorMsg) } }
            )
        }
    }

    val tabTitles = listOf(
        stringResource(R.string.tab_lists),
        stringResource(R.string.tab_calendar)
    )

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (isSelectionMode) {
                val visibleReportIds = remember(filter.isActive, dayReports, pagedGroupedReports.itemSnapshotList) {
                    if (filter.isActive) {
                        pagedGroupedReports.itemSnapshotList.items
                            .filterIsInstance<ReportListEntry.ReportItem>()
                            .map { it.details.report.id }
                    } else {
                        dayReports.map { it.report.id }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(56.dp)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = viewModel::clearSelection) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = BalaghatTheme.colors.primaryText
                        )
                    }
                    Text(
                        text = stringResource(R.string.bulk_selected_count, selectedReportIds.size),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = BalaghatTheme.colors.primaryText,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (visibleReportIds.isNotEmpty() &&
                                visibleReportIds.all { it in selectedReportIds }
                            ) {
                                viewModel.clearSelection()
                            } else {
                                viewModel.selectAll(visibleReportIds)
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SelectAll,
                            contentDescription = stringResource(R.string.action_select_all),
                            tint = BalaghatTheme.colors.primaryText
                        )
                    }
                }
            } else {
                OneUiTopBar(
                    title = stringResource(R.string.title_reports),
                    showMenu = true,
                    onMenuClick = onOpenSettings,
                    centerTitle = true,
                    actions = {
                        IconButton(
                            enabled = !isExporting,
                            onClick = { showExportSheet = true }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FileDownload,
                                contentDescription = stringResource(R.string.action_export),
                                tint = BalaghatTheme.colors.primaryText,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        IconButton(onClick = { showSearchFilterSheet = true }) {
                            Box {
                                Icon(
                                    imageVector = Icons.Outlined.FilterAlt,
                                    contentDescription = stringResource(R.string.action_filter),
                                    tint = BalaghatTheme.colors.primaryText,
                                    modifier = Modifier.size(22.dp)
                                )
                                if (filter.isActive) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(BalaghatTheme.colors.accent)
                                    )
                                }
                            }
                        }
                    }
                )
            }

            if (isExporting) {
                LinearProgressIndicator(
                    color = BalaghatTheme.colors.accent,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (!isSelectionMode) {
                OneUiCapsuleTabs(
                    tabs = tabTitles,
                    selectedIndex = selectedTab,
                    onSelectTab = viewModel::selectTab
                )
            }

            if (filter.isActive && !isSelectionMode) {
                ActiveFilterBar(
                    filter = filter,
                    types = types,
                    sources = sources,
                    primarySources = primarySources,
                    classifications = classifications,
                    onClearFilter = viewModel::clearFilter,
                    onOpenFilter = { showSearchFilterSheet = true }
                )
            } else {
                Spacer(modifier = Modifier.height(10.dp))
            }

            Box(modifier = Modifier.weight(1f)) {
                when (selectedTab) {
                    0 -> {
                        ReportsListsTab(
                            selectedDate = selectedDate,
                            dayReports = dayReports,
                            pagedGroupedReports = pagedGroupedReports,
                            filter = filter,
                            dayCounts = dayCounts,
                            weekStartDay = preferences.weekStartDay,
                            untitledDisplayMode = preferences.untitledDisplayMode,
                            locale = locale,
                            onSelectDate = viewModel::selectDate,
                            onOpenReport = onOpenReport,
                            selectedReportIds = selectedReportIds,
                            isSelectionMode = isSelectionMode,
                            onLongPressReport = { reportId ->
                                view.performLightConfirmHaptic()
                                viewModel.startSelection(reportId)
                            },
                            onToggleReportSelection = viewModel::toggleReportSelection
                        )
                    }

                    else -> {
                        ReportsCalendarTab(
                            selectedDate = selectedDate,
                            dayReports = dayReports,
                            dayCounts = dayCounts,
                            weekStartDay = preferences.weekStartDay,
                            untitledDisplayMode = preferences.untitledDisplayMode,
                            locale = locale,
                            onSelectDate = viewModel::selectDate,
                            onOpenReport = onOpenReport,
                            onCreateReportForDate = onCreateReportForDate
                        )
                    }
                }
            }

            if (isSelectionMode) {
                BulkSelectionBottomBar(
                    onChangeType = { showBulkTypeSheet = true },
                    onChangeSource = { showBulkSourceSheet = true },
                    onChangePrimarySource = { showBulkPrimarySourceSheet = true },
                    onChangeClassification = { showBulkClassificationSheet = true },
                    onExport = {
                        viewModel.checkCanExport(
                            onReady = { showExportSheet = true },
                            onEmpty = { scope.launch { snackbarHostState.showSnackbar(exportEmptyMsg) } }
                        )
                    },
                    onDelete = { showBulkDeleteDialog = true }
                )
            }
        }

        OneUiSnackbarHost(
            hostState = snackbarHostState,
            bottomPadding = if (isSelectionMode) 80.dp else 28.dp,
            applyNavigationBarsPadding = false,
            applyImePadding = false,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    if (showSearchFilterSheet) {
        ReportsSearchFilterSheet(
            currentFilter = filter,
            types = types,
            sources = sources,
            primarySources = primarySources,
            classifications = classifications,
            weekStartDay = preferences.weekStartDay,
            locale = locale,
            onApply = viewModel::updateFilter,
            onDismiss = { showSearchFilterSheet = false }
        )
    }

    if (showExportSheet) {
        ExportFormatSheet(
            onSelectFormat = { format ->
                showExportSheet = false
                viewModel.checkCanExport(
                    onReady = {
                        val stamp = LocalDateTime.now().format(
                            DateTimeFormatter.ofPattern("yyyyMMdd_HHmm", Locale.US)
                        )
                        val fileName = "balaghat_export_$stamp.${format.extension}"
                        when (format) {
                            ExportFormat.ZIP -> appLockManager.launchExternalSafely(zipExportLauncher, fileName)
                            ExportFormat.EXCEL -> appLockManager.launchExternalSafely(excelExportLauncher, fileName)
                            ExportFormat.PDF -> appLockManager.launchExternalSafely(pdfExportLauncher, fileName)
                        }
                    },
                    onEmpty = {
                        scope.launch { snackbarHostState.showSnackbar(exportEmptyMsg) }
                    }
                )
            },
            onImportExcel = if (!isSelectionMode) {
                {
                    showExportSheet = false
                    appLockManager.launchExternalSafely(
                        excelImportLauncher,
                        arrayOf(
                            ExportFormat.EXCEL.mimeType,
                            "application/octet-stream",
                            "*/*"
                        )
                    )
                }
            } else {
                null
            },
            onDismiss = { showExportSheet = false }
        )
    }

    val pendingImport = excelImportPreview
    if (pendingImport != null) {
        ExcelImportPreviewDialog(
            preview = pendingImport,
            onConfirm = { configuredPreview, skipDuplicates ->
                excelImportPreview = null
                viewModel.executeExcelImport(
                    preview = configuredPreview,
                    skipDuplicates = skipDuplicates,
                    onSuccess = { res ->
                        view.performLightConfirmHaptic()
                        val msg = if (res.skippedDuplicatesCount > 0) {
                            String.format(
                                importExcelSkippedTemplate,
                                res.importedCount,
                                res.skippedDuplicatesCount
                            )
                        } else {
                            String.format(importExcelSuccessTemplate, res.importedCount)
                        }
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    },
                    onError = {
                        scope.launch { snackbarHostState.showSnackbar(importExcelErrorMsg) }
                    }
                )
            },
            onDismiss = { excelImportPreview = null }
        )
    }

    if (showBulkDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showBulkDeleteDialog = false },
            containerColor = BalaghatTheme.colors.card,
            title = {
                Text(
                    text = stringResource(R.string.bulk_delete_title),
                    color = BalaghatTheme.colors.primaryText
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.bulk_delete_message, selectedReportIds.size),
                    color = BalaghatTheme.colors.secondaryText
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBulkDeleteDialog = false
                        view.performDeleteHaptic()
                        viewModel.deleteSelectedReports { count ->
                            scope.launch {
                                snackbarHostState.showSnackbar(String.format(bulkDeletedTemplate, count))
                            }
                        }
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = BalaghatTheme.colors.accent
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showBulkDeleteDialog = false }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = BalaghatTheme.colors.secondaryText
                    )
                }
            }
        )
    }

    if (showBulkTypeSheet) {
        BulkCategoryPickerSheet(
            title = stringResource(R.string.bulk_change_type),
            noItemLabel = stringResource(R.string.label_no_type),
            items = types.map { it.id to it.name },
            onSelect = { typeId ->
                showBulkTypeSheet = false
                view.performLightConfirmHaptic()
                viewModel.changeTypeForSelected(typeId) { count ->
                    scope.launch {
                        snackbarHostState.showSnackbar(String.format(bulkUpdatedTemplate, count))
                    }
                }
            },
            onDismiss = { showBulkTypeSheet = false }
        )
    }

    if (showBulkSourceSheet) {
        BulkCategoryPickerSheet(
            title = stringResource(R.string.bulk_change_source),
            noItemLabel = stringResource(R.string.label_no_source),
            items = sources.map { it.id to it.name },
            onSelect = { sourceId ->
                showBulkSourceSheet = false
                view.performLightConfirmHaptic()
                viewModel.changeSourceForSelected(sourceId) { count ->
                    scope.launch {
                        snackbarHostState.showSnackbar(String.format(bulkUpdatedTemplate, count))
                    }
                }
            },
            onDismiss = { showBulkSourceSheet = false }
        )
    }

    if (showBulkPrimarySourceSheet) {
        BulkCategoryPickerSheet(
            title = stringResource(R.string.bulk_change_primary_source),
            noItemLabel = stringResource(R.string.label_no_primary_source),
            items = primarySources.map { it.id to it.name },
            onSelect = { id ->
                showBulkPrimarySourceSheet = false
                view.performLightConfirmHaptic()
                viewModel.changePrimarySourceForSelected(id) { count ->
                    scope.launch {
                        snackbarHostState.showSnackbar(String.format(bulkUpdatedTemplate, count))
                    }
                }
            },
            onDismiss = { showBulkPrimarySourceSheet = false }
        )
    }

    if (showBulkClassificationSheet) {
        BulkCategoryPickerSheet(
            title = stringResource(R.string.bulk_change_classification),
            noItemLabel = stringResource(R.string.label_no_classification),
            items = classifications.map { it.id to it.name },
            onSelect = { id ->
                showBulkClassificationSheet = false
                view.performLightConfirmHaptic()
                viewModel.changeClassificationForSelected(id) { count ->
                    scope.launch {
                        snackbarHostState.showSnackbar(String.format(bulkUpdatedTemplate, count))
                    }
                }
            },
            onDismiss = { showBulkClassificationSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BulkCategoryPickerSheet(
    title: String,
    noItemLabel: String,
    items: List<Pair<Long, String>>,
    onSelect: (Long?) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(
            topStart = BalaghatDimens.BottomSheetCornerRadius,
            topEnd = BalaghatDimens.BottomSheetCornerRadius
        ),
        containerColor = BalaghatTheme.colors.card,
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = if (BalaghatTheme.colors.isDark) 0.72f else 0.36f),
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = BalaghatTheme.colors.divider)
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = BalaghatTheme.colors.primaryText,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                OneUiListRow(
                    title = noItemLabel,
                    showChevron = false,
                    onClick = { onSelect(null) }
                )
                items.forEach { (id, name) ->
                    OneUiDivider()
                    OneUiListRow(
                        title = name,
                        showChevron = false,
                        onClick = { onSelect(id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun BulkSelectionBottomBar(
    onChangeType: () -> Unit,
    onChangeSource: () -> Unit,
    onChangePrimarySource: () -> Unit,
    onChangeClassification: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = BalaghatTheme.colors.card,
        shadowElevation = 0.dp
    ) {
        Column {
            HorizontalDivider(thickness = 0.8.dp, color = BalaghatTheme.colors.divider)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .height(64.dp)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BulkActionItem(
                    icon = Icons.Outlined.Category,
                    label = stringResource(R.string.label_filter_by_type),
                    onClick = onChangeType,
                    modifier = Modifier.widthIn(min = 72.dp).padding(horizontal = 4.dp)
                )
                BulkActionItem(
                    icon = Icons.Outlined.Info,
                    label = stringResource(R.string.label_filter_by_source),
                    onClick = onChangeSource,
                    modifier = Modifier.widthIn(min = 72.dp).padding(horizontal = 4.dp)
                )
                BulkActionItem(
                    icon = Icons.Outlined.Source,
                    label = stringResource(R.string.label_filter_by_primary_source),
                    onClick = onChangePrimarySource,
                    modifier = Modifier.widthIn(min = 72.dp).padding(horizontal = 4.dp)
                )
                BulkActionItem(
                    icon = Icons.AutoMirrored.Outlined.Label,
                    label = stringResource(R.string.label_filter_by_classification),
                    onClick = onChangeClassification,
                    modifier = Modifier.widthIn(min = 72.dp).padding(horizontal = 4.dp)
                )
                BulkActionItem(
                    icon = Icons.Outlined.FileDownload,
                    label = stringResource(R.string.action_export),
                    onClick = onExport,
                    modifier = Modifier.widthIn(min = 68.dp).padding(horizontal = 4.dp)
                )
                BulkActionItem(
                    icon = Icons.Outlined.DeleteOutline,
                    label = stringResource(R.string.action_delete),
                    onClick = onDelete,
                    modifier = Modifier.widthIn(min = 68.dp).padding(horizontal = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun BulkActionItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = BalaghatTheme.colors.primaryText,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = BalaghatTheme.colors.primaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExportFormatSheet(
    onSelectFormat: (ExportFormat) -> Unit,
    onImportExcel: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(
            topStart = BalaghatDimens.BottomSheetCornerRadius,
            topEnd = BalaghatDimens.BottomSheetCornerRadius
        ),
        containerColor = BalaghatTheme.colors.card,
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = if (BalaghatTheme.colors.isDark) 0.72f else 0.36f),
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = BalaghatTheme.colors.divider)
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = stringResource(R.string.label_export_format_title),
                style = MaterialTheme.typography.titleMedium,
                color = BalaghatTheme.colors.primaryText,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )
            OneUiDivider()
            OneUiListRow(
                title = stringResource(R.string.label_export_zip),
                leadingIcon = Icons.Outlined.Archive,
                showChevron = false,
                onClick = { onSelectFormat(ExportFormat.ZIP) }
            )
            OneUiDivider()
            OneUiListRow(
                title = stringResource(R.string.label_export_excel),
                leadingIcon = Icons.Outlined.TableChart,
                showChevron = false,
                onClick = { onSelectFormat(ExportFormat.EXCEL) }
            )
            OneUiDivider()
            OneUiListRow(
                title = stringResource(R.string.label_export_pdf),
                leadingIcon = Icons.Outlined.PictureAsPdf,
                showChevron = false,
                onClick = { onSelectFormat(ExportFormat.PDF) }
            )
            if (onImportExcel != null) {
                OneUiDivider()
                OneUiListRow(
                    title = stringResource(R.string.action_import_excel),
                    leadingIcon = Icons.Outlined.UploadFile,
                    showChevron = false,
                    onClick = onImportExcel
                )
            }
        }
    }
}

private fun buildFilterSummary(
    filter: ReportFilter,
    types: List<ReportType>,
    sources: List<ReportSource>,
    primarySources: List<ReportPrimarySource>,
    classifications: List<ReportClassification>,
    withoutLocationLabel: String
): String? {
    if (!filter.isActive) return null
    val parts = buildList {
        if (filter.query.isNotBlank()) add("\"${filter.query.trim()}\"")
        filter.typeIds.forEach { id ->
            types.firstOrNull { it.id == id }?.let { add(it.name) }
        }
        filter.sourceIds.forEach { id ->
            sources.firstOrNull { it.id == id }?.let { add(it.name) }
        }
        filter.primarySourceIds.forEach { id ->
            primarySources.firstOrNull { it.id == id }?.let { add(it.name) }
        }
        filter.classificationIds.forEach { id ->
            classifications.firstOrNull { it.id == id }?.let { add(it.name) }
        }
        if (filter.startDateMillis != null || filter.endDateMillis != null) {
            val from = filter.startDateMillis?.let { DateTimeUtils.formatDate(it) } ?: "..."
            val to = filter.endDateMillis?.let { DateTimeUtils.formatDate(it) } ?: "..."
            add("$from - $to")
        }
        if (filter.onlyWithoutLocation) add(withoutLocationLabel)
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}

@Composable
private fun ActiveFilterBar(
    filter: ReportFilter,
    types: List<ReportType>,
    sources: List<ReportSource>,
    primarySources: List<ReportPrimarySource>,
    classifications: List<ReportClassification>,
    onClearFilter: () -> Unit,
    onOpenFilter: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = BalaghatTheme.colors.accent,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onClearFilter)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = null,
                    tint = BalaghatTheme.colors.onAccent,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.action_clear_filter),
                    style = MaterialTheme.typography.labelMedium,
                    color = BalaghatTheme.colors.onAccent
                )
            }
        }

        if (filter.query.isNotBlank()) {
            ActiveFilterTag(text = "\"${filter.query}\"", onClick = onOpenFilter)
        }
        filter.typeIds.forEach { id ->
            types.firstOrNull { it.id == id }?.let { type ->
                ActiveFilterTag(text = type.name, onClick = onOpenFilter)
            }
        }
        filter.sourceIds.forEach { id ->
            sources.firstOrNull { it.id == id }?.let { source ->
                ActiveFilterTag(text = source.name, onClick = onOpenFilter)
            }
        }
        filter.primarySourceIds.forEach { id ->
            primarySources.firstOrNull { it.id == id }?.let { primarySource ->
                ActiveFilterTag(text = primarySource.name, onClick = onOpenFilter)
            }
        }
        filter.classificationIds.forEach { id ->
            classifications.firstOrNull { it.id == id }?.let { classification ->
                ActiveFilterTag(text = classification.name, onClick = onOpenFilter)
            }
        }
        if (filter.startDateMillis != null || filter.endDateMillis != null) {
            val from = filter.startDateMillis?.let { DateTimeUtils.formatDate(it) } ?: "..."
            val to = filter.endDateMillis?.let { DateTimeUtils.formatDate(it) } ?: "..."
            ActiveFilterTag(text = "$from - $to", onClick = onOpenFilter)
        }
        if (filter.onlyWithoutLocation) {
            ActiveFilterTag(
                text = stringResource(R.string.label_without_location_only),
                onClick = onOpenFilter
            )
        }
        if (filter.showAllDates &&
            !filter.onlyWithoutLocation &&
            filter.query.isBlank() &&
            filter.typeIds.isEmpty() &&
            filter.sourceIds.isEmpty() &&
            filter.primarySourceIds.isEmpty() &&
            filter.classificationIds.isEmpty() &&
            filter.startDateMillis == null
        ) {
            ActiveFilterTag(
                text = stringResource(R.string.label_all_reports),
                onClick = onOpenFilter
            )
        }
    }
}

@Composable
private fun ActiveFilterTag(
    text: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = BalaghatTheme.colors.card,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = BalaghatTheme.colors.primaryText,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}
