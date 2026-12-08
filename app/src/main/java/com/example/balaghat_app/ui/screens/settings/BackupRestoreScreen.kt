package com.example.balaghat_app.ui.screens.settings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.balaghat_app.R
import com.example.balaghat_app.data.backup.AutoBackupRunResult
import com.example.balaghat_app.data.backup.BackupExportOptions
import com.example.balaghat_app.data.backup.BackupFolderStorage
import com.example.balaghat_app.data.backup.BackupPathInfo
import com.example.balaghat_app.data.backup.BackupPreview
import com.example.balaghat_app.data.backup.BackupProgressStep
import com.example.balaghat_app.data.backup.BackupRestoreMode
import com.example.balaghat_app.data.backup.FolderBackupEntry
import com.example.balaghat_app.data.export.ExcelImportPreview
import com.example.balaghat_app.data.export.ExportFormat
import com.example.balaghat_app.domain.model.AutoBackupFrequency
import com.example.balaghat_app.domain.model.AutoBackupStatus
import com.example.balaghat_app.domain.util.DateTimeUtils
import com.example.balaghat_app.ui.components.ExcelImportPreviewDialog
import com.example.balaghat_app.ui.components.OneUiCard
import com.example.balaghat_app.ui.components.OneUiDivider
import com.example.balaghat_app.ui.components.OneUiListRow
import com.example.balaghat_app.ui.components.OneUiSelectionRow
import com.example.balaghat_app.ui.components.OneUiSnackbarHost
import com.example.balaghat_app.ui.components.OneUiSwitch
import com.example.balaghat_app.ui.components.OneUiTopBar
import com.example.balaghat_app.ui.components.performDeleteHaptic
import com.example.balaghat_app.ui.components.performLightConfirmHaptic
import com.example.balaghat_app.ui.screens.lock.LocalAppLockManager
import com.example.balaghat_app.ui.screens.lock.launchExternalSafely
import com.example.balaghat_app.ui.screens.lock.startExternalActivitySafely
import com.example.balaghat_app.ui.theme.BalaghatTheme
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val StaleReminderMillis = 7L * 24L * 60L * 60L * 1000L

private enum class ExportDialogPurpose {
    SAVE_FILE,
    SHARE_SINGLE
}

private enum class FolderPasswordAction {
    INSPECT_RESTORE,
    SHARE
}

@Composable
fun BackupRestoreScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBackupBusy.collectAsStateWithLifecycle()
    val progress by viewModel.backupProgress.collectAsStateWithLifecycle()
    val pathInfo by viewModel.backupPathInfo.collectAsStateWithLifecycle()
    val folderSnapshots by viewModel.folderSnapshots.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val view = LocalView.current
    val appLockManager = LocalAppLockManager.current

    LaunchedEffect(Unit) {
        viewModel.refreshBackupPathDetails()
    }

    var exportDialogPurpose by remember { mutableStateOf<ExportDialogPurpose?>(null) }
    var pendingExportOptions by remember { mutableStateOf(BackupExportOptions()) }

    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var pendingRestoreEntry by remember { mutableStateOf<FolderBackupEntry?>(null) }
    var pendingRestorePassword by remember { mutableStateOf<String?>(null) }
    var pendingPasswordAction by remember { mutableStateOf(FolderPasswordAction.INSPECT_RESTORE) }
    var showPasswordPrompt by remember { mutableStateOf(false) }
    var passwordPromptError by remember { mutableStateOf<String?>(null) }
    var activePreview by remember { mutableStateOf<BackupPreview?>(null) }

    var showPathDetailsDialog by remember { mutableStateOf(false) }
    var showSavedSnapshotsDialog by remember { mutableStateOf(false) }
    var showFrequencyDialog by remember { mutableStateOf(false) }
    var showRetentionDialog by remember { mutableStateOf(false) }
    var showAutoPasswordDialog by remember { mutableStateOf(false) }
    var deletingSnapshot by remember { mutableStateOf<FolderBackupEntry?>(null) }
    var excelImportPreview by remember { mutableStateOf<ExcelImportPreview?>(null) }

    val exportSuccessTemplate = stringResource(R.string.settings_backup_export_success)
    val restoreSuccessTemplate = stringResource(R.string.settings_backup_restore_success)
    val restoreMergedTemplate = stringResource(R.string.backup_restore_merged_success)
    val backupErrorMsg = stringResource(R.string.settings_backup_error)
    val wrongPasswordMsg = stringResource(R.string.backup_wrong_password)
    val autoNowSuccessTemplate = stringResource(R.string.backup_auto_now_success)
    val autoNoPermMsg = stringResource(R.string.backup_path_access_missing)
    val deletedSuccessMsg = stringResource(R.string.backup_deleted_success)
    val shareChooserTitle = stringResource(R.string.backup_share_chooser_title)
    val untitledLabel = stringResource(R.string.untitled_report)
    val importExcelSuccessTemplate = stringResource(R.string.import_excel_success)
    val importExcelSkippedTemplate = stringResource(R.string.import_excel_success_with_skipped)
    val importExcelEmptyMsg = stringResource(R.string.import_excel_empty)
    val importExcelErrorMsg = stringResource(R.string.import_excel_error)

    val launchShareZipUri: (Uri) -> Unit = { shareUri ->
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/zip"
            putExtra(Intent.EXTRA_STREAM, shareUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, shareChooserTitle)
        appLockManager.startExternalActivitySafely(context, chooser)
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        val options = pendingExportOptions
        pendingExportOptions = BackupExportOptions()
        if (uri != null) {
            viewModel.exportBackup(
                destinationUri = uri,
                options = options,
                onSuccess = { res ->
                    view.performLightConfirmHaptic()
                    scope.launch {
                        snackbarHostState.showSnackbar(String.format(exportSuccessTemplate, res.reportCount))
                    }
                },
                onError = {
                    scope.launch { snackbarHostState.showSnackbar(backupErrorMsg) }
                }
            )
        }
    }

    val startInspectUri: (Uri, String?) -> Unit = { uri, pass ->
        viewModel.inspectBackup(
            sourceUri = uri,
            password = pass,
            onResult = { inspection ->
                if (inspection.needsPassword) {
                    passwordPromptError = null
                    showPasswordPrompt = true
                } else {
                    showPasswordPrompt = false
                    pendingRestorePassword = pass
                    activePreview = inspection.preview
                }
            },
            onWrongPassword = {
                passwordPromptError = wrongPasswordMsg
                showPasswordPrompt = true
            },
            onError = {
                pendingRestoreUri = null
                pendingRestorePassword = null
                showPasswordPrompt = false
                scope.launch { snackbarHostState.showSnackbar(backupErrorMsg) }
            }
        )
    }

    val startInspectEntry: (FolderBackupEntry, String?) -> Unit = { entry, pass ->
        pendingPasswordAction = FolderPasswordAction.INSPECT_RESTORE
        viewModel.inspectFolderSnapshot(
            entry = entry,
            password = pass,
            onResult = { inspection ->
                if (inspection.needsPassword) {
                    passwordPromptError = null
                    showPasswordPrompt = true
                } else {
                    showPasswordPrompt = false
                    pendingRestorePassword = pass
                    activePreview = inspection.preview
                }
            },
            onWrongPassword = {
                passwordPromptError = wrongPasswordMsg
                showPasswordPrompt = true
            },
            onError = {
                pendingRestoreEntry = null
                pendingRestorePassword = null
                showPasswordPrompt = false
                scope.launch { snackbarHostState.showSnackbar(backupErrorMsg) }
            }
        )
    }

    val startShareEntry: (FolderBackupEntry, String?) -> Unit = { entry, pass ->
        pendingPasswordAction = FolderPasswordAction.SHARE
        viewModel.shareFolderSnapshot(
            entry = entry,
            password = pass,
            onShareUri = { uri ->
                pendingRestoreEntry = null
                pendingRestorePassword = null
                showPasswordPrompt = false
                view.performLightConfirmHaptic()
                launchShareZipUri(uri)
            },
            onWrongPassword = {
                if (pendingRestoreEntry == null) pendingRestoreEntry = entry
                passwordPromptError = wrongPasswordMsg
                showPasswordPrompt = true
            },
            onError = {
                pendingRestoreEntry = null
                pendingRestorePassword = null
                showPasswordPrompt = false
                scope.launch { snackbarHostState.showSnackbar(backupErrorMsg) }
            }
        )
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingRestoreEntry = null
            pendingRestoreUri = uri
            pendingRestorePassword = null
            startInspectUri(uri, null)
        }
    }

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

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching {
                context.contentResolver.takePersistableUriPermission(treeUri, flags)
            }
            viewModel.setAutoBackupFolder(treeUri, enableAutoBackup = false)
        }
    }

    Scaffold(
        containerColor = BalaghatTheme.colors.background,
        snackbarHost = { OneUiSnackbarHost(hostState = snackbarHostState) }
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

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isBusy) {
                    item {
                        OneUiCard(contentPaddingVertical = 14.dp) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val currentProgress = progress
                                val stepLabel = when (currentProgress?.step) {
                                    BackupProgressStep.PREPARING -> stringResource(R.string.backup_step_preparing)
                                    BackupProgressStep.WRITING_MANIFEST -> stringResource(R.string.backup_step_manifest)
                                    BackupProgressStep.PROCESSING_ATTACHMENTS -> stringResource(
                                        R.string.backup_step_attachments,
                                        currentProgress.completedItems,
                                        currentProgress.totalItems
                                    )
                                    BackupProgressStep.ENCRYPTING -> stringResource(R.string.backup_step_encrypting)
                                    BackupProgressStep.DECRYPTING -> stringResource(R.string.backup_step_decrypting)
                                    BackupProgressStep.VERIFYING -> stringResource(R.string.backup_step_verifying)
                                    BackupProgressStep.RESTORING_DATABASE -> stringResource(R.string.backup_step_restoring_db)
                                    BackupProgressStep.FINALIZING -> stringResource(R.string.backup_step_finalizing)
                                    null -> stringResource(R.string.backup_step_preparing)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stepLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = BalaghatTheme.colors.primaryText
                                    )
                                    if (currentProgress != null) {
                                        Text(
                                            text = "${(currentProgress.fraction * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = BalaghatTheme.colors.accent
                                        )
                                    }
                                }
                                if (currentProgress != null) {
                                    LinearProgressIndicator(
                                        progress = { currentProgress.fraction.coerceIn(0f, 1f) },
                                        color = BalaghatTheme.colors.accent,
                                        trackColor = BalaghatTheme.colors.tabContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                } else {
                                    LinearProgressIndicator(
                                        color = BalaghatTheme.colors.accent,
                                        trackColor = BalaghatTheme.colors.tabContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }

                // Card 1: Last Backup Summary + Auto Status
                item {
                    OneUiCard(contentPaddingVertical = 14.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.History,
                                    contentDescription = null,
                                    tint = BalaghatTheme.colors.primaryText,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.backup_last_summary_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = BalaghatTheme.colors.primaryText
                                )
                            }
                            if (preferences.lastBackupTimestampMillis > 0L) {
                                val dateStr = DateTimeUtils.formatDate(preferences.lastBackupTimestampMillis)
                                val timeStr = DateTimeUtils.formatTime(preferences.lastBackupTimestampMillis)
                                val sizeStr = viewModel.formatFileSize(preferences.lastBackupSizeBytes).orEmpty()
                                Text(
                                    text = stringResource(
                                        R.string.backup_last_summary_value,
                                        dateStr,
                                        timeStr,
                                        preferences.lastBackupReportCount,
                                        sizeStr
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = BalaghatTheme.colors.secondaryText
                                )
                                val elapsed = System.currentTimeMillis() - preferences.lastBackupTimestampMillis
                                if (elapsed > StaleReminderMillis) {
                                    Text(
                                        text = stringResource(R.string.backup_stale_reminder),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = BalaghatTheme.colors.accent
                                    )
                                }
                            } else {
                                Text(
                                    text = stringResource(R.string.backup_last_never),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = BalaghatTheme.colors.secondaryText
                                )
                            }

                            if (preferences.lastAutoBackupTimestampMillis > 0L &&
                                preferences.lastAutoBackupStatus != AutoBackupStatus.NONE
                            ) {
                                val autoStamp = "${DateTimeUtils.formatDate(preferences.lastAutoBackupTimestampMillis)} ${DateTimeUtils.formatTime(preferences.lastAutoBackupTimestampMillis)}"
                                val (statusText, statusColor) = when (preferences.lastAutoBackupStatus) {
                                    AutoBackupStatus.CREATED ->
                                        stringResource(R.string.backup_auto_status_created, autoStamp) to BalaghatTheme.colors.secondaryText
                                    AutoBackupStatus.SKIPPED_NO_CHANGES ->
                                        stringResource(R.string.backup_auto_status_skipped, autoStamp) to BalaghatTheme.colors.secondaryText
                                    AutoBackupStatus.NO_PERMISSION ->
                                        stringResource(R.string.backup_auto_status_no_perm, autoStamp) to Color(0xFFE53935)
                                    AutoBackupStatus.FAILED ->
                                        stringResource(R.string.backup_auto_status_failed, autoStamp) to Color(0xFFE53935)
                                    AutoBackupStatus.NONE -> "" to BalaghatTheme.colors.secondaryText
                                }
                                if (statusText.isNotEmpty()) {
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = statusColor
                                    )
                                }
                            }
                        }
                    }
                }

                // Card 2: Quick Backup, Share, Save & Restore
                item {
                    OneUiCard(contentPaddingVertical = 2.dp) {
                        OneUiListRow(
                            title = stringResource(R.string.backup_take_now),
                            subtitle = stringResource(R.string.backup_take_now_sub),
                            leadingIcon = Icons.Outlined.PlayArrow,
                            showChevron = false,
                            onClick = {
                                if (!isBusy) {
                                    viewModel.runAutoBackupNow { runRes ->
                                        when (runRes) {
                                            is AutoBackupRunResult.Created -> {
                                                view.performLightConfirmHaptic()
                                                scope.launch {
                                                    snackbarHostState.showSnackbar(
                                                        String.format(autoNowSuccessTemplate, runRes.reportCount)
                                                    )
                                                }
                                            }
                                            AutoBackupRunResult.NoFolderPermission -> {
                                                scope.launch { snackbarHostState.showSnackbar(autoNoPermMsg) }
                                            }
                                            AutoBackupRunResult.SkippedNoChanges -> Unit
                                            is AutoBackupRunResult.Failed -> {
                                                scope.launch { snackbarHostState.showSnackbar(backupErrorMsg) }
                                            }
                                        }
                                    }
                                }
                            }
                        )
                        OneUiDivider()
                        OneUiListRow(
                            title = stringResource(R.string.backup_share_single),
                            subtitle = stringResource(R.string.backup_share_single_sub),
                            leadingIcon = Icons.Outlined.Share,
                            showChevron = false,
                            onClick = {
                                if (!isBusy) exportDialogPurpose = ExportDialogPurpose.SHARE_SINGLE
                            }
                        )
                        OneUiDivider()
                        OneUiListRow(
                            title = stringResource(R.string.backup_export_file),
                            leadingIcon = Icons.Outlined.Backup,
                            onClick = {
                                if (!isBusy) exportDialogPurpose = ExportDialogPurpose.SAVE_FILE
                            }
                        )
                        OneUiDivider()
                        OneUiListRow(
                            title = stringResource(R.string.backup_restore_file),
                            subtitle = stringResource(R.string.backup_restore_inspect_sub),
                            leadingIcon = Icons.Outlined.Restore,
                            onClick = {
                                if (!isBusy) {
                                    appLockManager.launchExternalSafely(
                                        restoreLauncher,
                                        arrayOf("application/zip", "application/octet-stream", "*/*")
                                    )
                                }
                            }
                        )
                        OneUiDivider()
                        OneUiListRow(
                            title = stringResource(R.string.action_import_excel),
                            leadingIcon = Icons.Outlined.UploadFile,
                            onClick = {
                                if (!isBusy) {
                                    appLockManager.launchExternalSafely(
                                        excelImportLauncher,
                                        arrayOf(
                                            ExportFormat.EXCEL.mimeType,
                                            "application/octet-stream",
                                            "*/*"
                                        )
                                    )
                                }
                            }
                        )
                    }
                }

                // Card 3: Backup Path Details & Scheduled Auto-Backup
                item {
                    val info = pathInfo
                    val sizeText = viewModel.formatFileSize(info?.totalBytes ?: 0L) ?: "0 B"
                    val pathSummary = if (info?.isCustomFolder == true) {
                        stringResource(
                            R.string.backup_path_summary_custom,
                            info.displayName,
                            info.snapshotsCount,
                            sizeText
                        )
                    } else {
                        stringResource(
                            R.string.backup_path_summary_default,
                            info?.displayName ?: BackupFolderStorage.DEFAULT_DISPLAY_NAME,
                            info?.snapshotsCount ?: 0,
                            sizeText
                        )
                    }

                    val frequencyLabel = when (preferences.autoBackupFrequency) {
                        AutoBackupFrequency.DAILY -> stringResource(R.string.backup_freq_daily)
                        AutoBackupFrequency.WEEKLY -> stringResource(R.string.backup_freq_weekly)
                    }
                    val retentionLabel = stringResource(
                        R.string.backup_retention_value,
                        preferences.autoBackupRetentionCount
                    )
                    val hasAutoPassword = !preferences.autoBackupEncryptedPassword.isNullOrBlank()

                    OneUiCard(contentPaddingVertical = 2.dp) {
                        Text(
                            text = stringResource(R.string.backup_auto_section_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = BalaghatTheme.colors.primaryText,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                        )
                        OneUiDivider()
                        OneUiListRow(
                            title = stringResource(R.string.backup_auto_enable),
                            leadingIcon = Icons.Outlined.Schedule,
                            showChevron = false,
                            onClick = {
                                viewModel.setAutoBackupEnabled(!preferences.autoBackupEnabled)
                            },
                            trailingContent = {
                                OneUiSwitch(
                                    checked = preferences.autoBackupEnabled,
                                    onCheckedChange = viewModel::setAutoBackupEnabled
                                )
                            }
                        )
                        OneUiDivider()
                        OneUiListRow(
                            title = stringResource(R.string.backup_path_setting),
                            subtitle = pathSummary,
                            leadingIcon = Icons.Outlined.FolderOpen,
                            onClick = {
                                viewModel.refreshBackupPathDetails()
                                showPathDetailsDialog = true
                            }
                        )
                        OneUiDivider()
                        OneUiListRow(
                            title = stringResource(R.string.backup_saved_snapshots_title),
                            subtitle = if (folderSnapshots.isNotEmpty()) {
                                stringResource(
                                    R.string.backup_path_snapshots_value,
                                    folderSnapshots.size,
                                    viewModel.formatFileSize(pathInfo?.snapshotsBytes ?: 0L) ?: "0 B"
                                )
                            } else {
                                stringResource(R.string.backup_path_none_yet)
                            },
                            trailingText = if (folderSnapshots.isNotEmpty()) folderSnapshots.size.toString() else null,
                            leadingIcon = Icons.Outlined.Inventory2,
                            showChevron = false,
                            onClick = {
                                viewModel.refreshBackupPathDetails()
                                showSavedSnapshotsDialog = true
                            }
                        )
                        OneUiDivider()
                        OneUiListRow(
                            title = stringResource(R.string.backup_auto_frequency),
                            trailingText = frequencyLabel,
                            leadingIcon = Icons.Outlined.Schedule,
                            showChevron = false,
                            onClick = { showFrequencyDialog = true }
                        )
                        OneUiDivider()
                        OneUiListRow(
                            title = stringResource(R.string.backup_auto_retention),
                            trailingText = retentionLabel,
                            leadingIcon = Icons.Outlined.Inventory2,
                            showChevron = false,
                            onClick = { showRetentionDialog = true }
                        )
                        OneUiDivider()
                        OneUiListRow(
                            title = stringResource(R.string.backup_include_attachments),
                            leadingIcon = Icons.Outlined.CloudUpload,
                            showChevron = false,
                            onClick = {
                                viewModel.setAutoBackupIncludeAttachments(!preferences.autoBackupIncludeAttachments)
                            },
                            trailingContent = {
                                OneUiSwitch(
                                    checked = preferences.autoBackupIncludeAttachments,
                                    onCheckedChange = viewModel::setAutoBackupIncludeAttachments
                                )
                            }
                        )
                        OneUiDivider()
                        OneUiListRow(
                            title = stringResource(R.string.backup_auto_encrypt_toggle),
                            leadingIcon = Icons.Outlined.Lock,
                            showChevron = false,
                            onClick = {
                                if (hasAutoPassword) {
                                    viewModel.setAutoBackupPassword(null)
                                } else {
                                    showAutoPasswordDialog = true
                                }
                            },
                            trailingContent = {
                                OneUiSwitch(
                                    checked = hasAutoPassword,
                                    onCheckedChange = { enable ->
                                        if (enable) {
                                            showAutoPasswordDialog = true
                                        } else {
                                            viewModel.setAutoBackupPassword(null)
                                        }
                                    }
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    val purpose = exportDialogPurpose
    if (purpose != null) {
        BackupExportOptionsDialog(
            confirmLabel = if (purpose == ExportDialogPurpose.SHARE_SINGLE) {
                stringResource(R.string.backup_action_share)
            } else {
                stringResource(R.string.action_export)
            },
            onConfirm = { options ->
                exportDialogPurpose = null
                if (purpose == ExportDialogPurpose.SHARE_SINGLE) {
                    viewModel.exportAndShareBackup(
                        options = options,
                        onShareUri = { uri ->
                            view.performLightConfirmHaptic()
                            launchShareZipUri(uri)
                        },
                        onError = {
                            scope.launch { snackbarHostState.showSnackbar(backupErrorMsg) }
                        }
                    )
                } else {
                    pendingExportOptions = options
                    val stamp = LocalDateTime.now().format(
                        DateTimeFormatter.ofPattern("yyyyMMdd_HHmm", Locale.US)
                    )
                    appLockManager.launchExternalSafely(
                        exportLauncher,
                        "balaghat_backup_$stamp.zip"
                    )
                }
            },
            onDismiss = { exportDialogPurpose = null }
        )
    }

    if (showPathDetailsDialog) {
        BackupPathDetailsDialog(
            info = pathInfo,
            formattedSnapshotsSize = viewModel.formatFileSize(pathInfo?.snapshotsBytes ?: 0L) ?: "0 B",
            formattedVaultSize = viewModel.formatFileSize(pathInfo?.vaultBytes ?: 0L) ?: "0 B",
            formattedTotalSize = viewModel.formatFileSize(pathInfo?.totalBytes ?: 0L) ?: "0 B",
            onChangeFolder = {
                showPathDetailsDialog = false
                appLockManager.launchExternalSafely(folderPickerLauncher, null)
            },
            onUseDefault = {
                viewModel.resetToDefaultBackupFolder()
                showPathDetailsDialog = false
            },
            onDismiss = { showPathDetailsDialog = false }
        )
    }

    if (showSavedSnapshotsDialog) {
        SavedSnapshotsDialog(
            snapshots = folderSnapshots,
            isBusy = isBusy,
            formatFileSize = viewModel::formatFileSize,
            onRestore = { entry ->
                showSavedSnapshotsDialog = false
                pendingRestoreUri = null
                pendingRestoreEntry = entry
                pendingRestorePassword = null
                startInspectEntry(entry, null)
            },
            onShare = { entry ->
                pendingRestoreUri = null
                pendingRestoreEntry = entry
                pendingRestorePassword = null
                startShareEntry(entry, null)
            },
            onDelete = { entry ->
                deletingSnapshot = entry
            },
            onDismiss = { showSavedSnapshotsDialog = false }
        )
    }

    if (showAutoPasswordDialog) {
        AutoBackupPasswordSetupDialog(
            onConfirm = { newPass ->
                showAutoPasswordDialog = false
                viewModel.setAutoBackupPassword(newPass)
                view.performLightConfirmHaptic()
            },
            onDismiss = { showAutoPasswordDialog = false }
        )
    }

    val snapshotToDelete = deletingSnapshot
    if (snapshotToDelete != null) {
        AlertDialog(
            onDismissRequest = { deletingSnapshot = null },
            containerColor = BalaghatTheme.colors.card,
            title = {
                Text(
                    text = stringResource(R.string.backup_delete_snapshot_title),
                    color = BalaghatTheme.colors.primaryText
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.backup_delete_snapshot_message),
                    color = BalaghatTheme.colors.secondaryText
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        deletingSnapshot = null
                        viewModel.deleteFolderSnapshot(snapshotToDelete) { ok ->
                            if (ok) {
                                view.performDeleteHaptic()
                                scope.launch { snackbarHostState.showSnackbar(deletedSuccessMsg) }
                            } else {
                                scope.launch { snackbarHostState.showSnackbar(backupErrorMsg) }
                            }
                        }
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = Color(0xFFE53935)
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingSnapshot = null }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = BalaghatTheme.colors.secondaryText
                    )
                }
            }
        )
    }

    if (showPasswordPrompt) {
        BackupPasswordDialog(
            errorMessage = passwordPromptError,
            onConfirm = { enteredPassword ->
                val uri = pendingRestoreUri
                val entry = pendingRestoreEntry
                when {
                    entry != null && pendingPasswordAction == FolderPasswordAction.SHARE ->
                        startShareEntry(entry, enteredPassword)
                    entry != null ->
                        startInspectEntry(entry, enteredPassword)
                    uri != null ->
                        startInspectUri(uri, enteredPassword)
                }
            },
            onDismiss = {
                showPasswordPrompt = false
                passwordPromptError = null
                pendingRestoreUri = null
                pendingRestoreEntry = null
                pendingRestorePassword = null
            }
        )
    }

    val preview = activePreview
    val restoreUri = pendingRestoreUri
    val restoreEntry = pendingRestoreEntry
    if (preview != null && (restoreUri != null || restoreEntry != null)) {
        BackupPreviewRestoreDialog(
            preview = preview,
            formattedAttachmentsSize = viewModel.formatFileSize(preview.totalAttachmentsBytes),
            formattedArchiveSize = viewModel.formatFileSize(preview.archiveSizeBytes),
            onConfirm = { mode, restorePrefs ->
                val pass = pendingRestorePassword
                activePreview = null
                pendingRestoreUri = null
                pendingRestoreEntry = null
                pendingRestorePassword = null

                val onSuccess: (com.example.balaghat_app.data.backup.BackupRestoreResult) -> Unit = { res ->
                    view.performLightConfirmHaptic()
                    val msg = if (mode == BackupRestoreMode.MERGE) {
                        String.format(restoreMergedTemplate, res.restoredReportsCount, res.skippedDuplicatesCount)
                    } else {
                        String.format(restoreSuccessTemplate, res.restoredReportsCount)
                    }
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                }
                val onWrongPass = {
                    scope.launch { snackbarHostState.showSnackbar(wrongPasswordMsg) }
                    Unit
                }
                val onErr = {
                    scope.launch { snackbarHostState.showSnackbar(backupErrorMsg) }
                    Unit
                }

                if (restoreEntry != null) {
                    viewModel.restoreFolderSnapshot(
                        entry = restoreEntry,
                        mode = mode,
                        password = pass,
                        restorePreferences = restorePrefs,
                        onSuccess = onSuccess,
                        onWrongPassword = onWrongPass,
                        onError = onErr
                    )
                } else if (restoreUri != null) {
                    viewModel.restoreBackup(
                        sourceUri = restoreUri,
                        mode = mode,
                        password = pass,
                        restorePreferences = restorePrefs,
                        onSuccess = onSuccess,
                        onWrongPassword = onWrongPass,
                        onError = onErr
                    )
                }
            },
            onDismiss = {
                activePreview = null
                pendingRestoreUri = null
                pendingRestoreEntry = null
                pendingRestorePassword = null
            }
        )
    }

    val pendingExcelPreview = excelImportPreview
    if (pendingExcelPreview != null) {
        ExcelImportPreviewDialog(
            preview = pendingExcelPreview,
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

    if (showFrequencyDialog) {
        AlertDialog(
            onDismissRequest = { showFrequencyDialog = false },
            containerColor = BalaghatTheme.colors.card,
            title = {
                Text(
                    text = stringResource(R.string.backup_auto_frequency),
                    color = BalaghatTheme.colors.primaryText
                )
            },
            text = {
                Column {
                    listOf(
                        AutoBackupFrequency.DAILY to stringResource(R.string.backup_freq_daily),
                        AutoBackupFrequency.WEEKLY to stringResource(R.string.backup_freq_weekly)
                    ).forEach { (freq, label) ->
                        OneUiSelectionRow(
                            title = label,
                            selected = preferences.autoBackupFrequency == freq,
                            onClick = {
                                viewModel.setAutoBackupFrequency(freq)
                                showFrequencyDialog = false
                            }
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showFrequencyDialog = false }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = BalaghatTheme.colors.secondaryText
                    )
                }
            }
        )
    }

    if (showRetentionDialog) {
        AlertDialog(
            onDismissRequest = { showRetentionDialog = false },
            containerColor = BalaghatTheme.colors.card,
            title = {
                Text(
                    text = stringResource(R.string.backup_auto_retention),
                    color = BalaghatTheme.colors.primaryText
                )
            },
            text = {
                Column {
                    listOf(3, 5, 10).forEach { count ->
                        OneUiSelectionRow(
                            title = stringResource(R.string.backup_retention_value, count),
                            selected = preferences.autoBackupRetentionCount == count,
                            onClick = {
                                viewModel.setAutoBackupRetentionCount(count)
                                showRetentionDialog = false
                            }
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showRetentionDialog = false }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = BalaghatTheme.colors.secondaryText
                    )
                }
            }
        )
    }
}

@Composable
private fun SavedSnapshotsDialog(
    snapshots: List<FolderBackupEntry>,
    isBusy: Boolean,
    formatFileSize: (Long) -> String?,
    onRestore: (FolderBackupEntry) -> Unit,
    onShare: (FolderBackupEntry) -> Unit,
    onDelete: (FolderBackupEntry) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BalaghatTheme.colors.card,
        title = {
            Text(
                text = stringResource(R.string.backup_folder_list_title, snapshots.size),
                color = BalaghatTheme.colors.primaryText
            )
        },
        text = {
            if (snapshots.isEmpty()) {
                Text(
                    text = stringResource(R.string.backup_folder_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = BalaghatTheme.colors.secondaryText
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    snapshots.forEachIndexed { index, entry ->
                        if (index > 0) OneUiDivider()
                        FolderSnapshotRow(
                            entry = entry,
                            formattedSize = formatFileSize(entry.sizeBytes) ?: "0 B",
                            enabled = !isBusy,
                            onRestore = { onRestore(entry) },
                            onShare = { onShare(entry) },
                            onDelete = { onDelete(entry) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.action_close),
                    color = BalaghatTheme.colors.accent
                )
            }
        }
    )
}

@Composable
private fun FolderSnapshotRow(
    entry: FolderBackupEntry,
    formattedSize: String,
    enabled: Boolean,
    onRestore: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val stampText = if (entry.lastModifiedMillis > 0L) {
        "${DateTimeUtils.formatDate(entry.lastModifiedMillis)} · ${DateTimeUtils.formatTime(entry.lastModifiedMillis)}"
    } else {
        entry.fileName
    }
    val badgeText = if (entry.isLegacyZip) {
        stringResource(R.string.backup_snapshot_zip_badge)
    } else {
        stringResource(R.string.backup_snapshot_incremental_badge)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onRestore)
            .padding(start = 20.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = stampText,
                style = MaterialTheme.typography.bodyLarge,
                color = BalaghatTheme.colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$badgeText · $formattedSize",
                style = MaterialTheme.typography.labelMedium,
                color = BalaghatTheme.colors.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(enabled = enabled, onClick = onShare) {
            Icon(
                imageVector = Icons.Outlined.Share,
                contentDescription = stringResource(R.string.backup_action_share),
                tint = BalaghatTheme.colors.secondaryText,
                modifier = Modifier.size(20.dp)
            )
        }
        IconButton(enabled = enabled, onClick = onRestore) {
            Icon(
                imageVector = Icons.Outlined.Restore,
                contentDescription = stringResource(R.string.backup_action_restore),
                tint = BalaghatTheme.colors.accent,
                modifier = Modifier.size(20.dp)
            )
        }
        IconButton(enabled = enabled, onClick = onDelete) {
            Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = stringResource(R.string.backup_action_delete),
                tint = Color(0xFFE53935),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun BackupPathDetailsDialog(
    info: BackupPathInfo?,
    formattedSnapshotsSize: String,
    formattedVaultSize: String,
    formattedTotalSize: String,
    onChangeFolder: () -> Unit,
    onUseDefault: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BalaghatTheme.colors.card,
        title = {
            Text(
                text = stringResource(R.string.backup_path_details_title),
                color = BalaghatTheme.colors.primaryText
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = BalaghatTheme.colors.tabContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PathDetailItem(
                            label = stringResource(R.string.backup_path_type_label),
                            value = if (info?.isCustomFolder == true) {
                                stringResource(R.string.backup_path_type_custom)
                            } else {
                                stringResource(R.string.backup_path_type_default)
                            }
                        )
                        PathDetailItem(
                            label = stringResource(R.string.backup_path_location_label),
                            value = info?.readablePath ?: BackupFolderStorage.DEFAULT_READABLE_PATH
                        )
                        PathDetailItem(
                            label = stringResource(R.string.backup_path_access_label),
                            value = if (info?.isWritable != false) {
                                stringResource(R.string.backup_path_access_ok)
                            } else {
                                stringResource(R.string.backup_path_access_missing)
                            },
                            valueColor = if (info?.isWritable != false) Color(0xFF28965A) else Color(0xFFE53935)
                        )
                        PathDetailItem(
                            label = stringResource(R.string.backup_path_snapshots_count),
                            value = stringResource(
                                R.string.backup_path_snapshots_value,
                                info?.snapshotsCount ?: 0,
                                formattedSnapshotsSize
                            )
                        )
                        PathDetailItem(
                            label = stringResource(R.string.backup_path_vault_count),
                            value = stringResource(
                                R.string.backup_path_vault_value,
                                info?.vaultFilesCount ?: 0,
                                formattedVaultSize
                            )
                        )
                        PathDetailItem(
                            label = stringResource(R.string.backup_path_total_size),
                            value = formattedTotalSize
                        )
                        val latestTs = info?.latestSnapshotTimestampMillis
                        PathDetailItem(
                            label = stringResource(R.string.backup_path_last_in_folder),
                            value = if (latestTs != null && latestTs > 0L) {
                                "${DateTimeUtils.formatDate(latestTs)} · ${DateTimeUtils.formatTime(latestTs)}"
                            } else {
                                stringResource(R.string.backup_path_none_yet)
                            }
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.backup_path_vault_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = BalaghatTheme.colors.secondaryText
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onChangeFolder) {
                Text(
                    text = stringResource(R.string.backup_path_change_folder),
                    color = BalaghatTheme.colors.accent
                )
            }
        },
        dismissButton = {
            Row {
                if (info?.isCustomFolder == true) {
                    TextButton(onClick = onUseDefault) {
                        Text(
                            text = stringResource(R.string.backup_path_use_default),
                            color = BalaghatTheme.colors.accent
                        )
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(
                        text = stringResource(R.string.action_close),
                        color = BalaghatTheme.colors.secondaryText
                    )
                }
            }
        }
    )
}

@Composable
private fun PathDetailItem(
    label: String,
    value: String,
    valueColor: Color = BalaghatTheme.colors.primaryText
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = BalaghatTheme.colors.secondaryText
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = valueColor
        )
    }
}

@Composable
private fun AutoBackupPasswordSetupDialog(
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var pass1 by remember { mutableStateOf("") }
    var pass2 by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val shortPassMsg = stringResource(R.string.lock_password_short)
    val mismatchMsg = stringResource(R.string.lock_password_mismatch)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BalaghatTheme.colors.card,
        title = {
            Text(
                text = stringResource(R.string.backup_auto_encrypt_set_title),
                color = BalaghatTheme.colors.primaryText
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = pass1,
                    onValueChange = {
                        pass1 = it
                        errorMsg = null
                    },
                    singleLine = true,
                    label = { Text(text = stringResource(R.string.lock_enter_new_hint)) },
                    visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showPass = !showPass }) {
                            Icon(
                                imageVector = if (showPass) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = null
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pass2,
                    onValueChange = {
                        pass2 = it
                        errorMsg = null
                    },
                    singleLine = true,
                    label = { Text(text = stringResource(R.string.lock_confirm_new_hint)) },
                    visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFE53935)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    when {
                        pass1.length < 4 -> errorMsg = shortPassMsg
                        pass1 != pass2 -> errorMsg = mismatchMsg
                        else -> onConfirm(pass1)
                    }
                }
            ) {
                Text(
                    text = stringResource(R.string.action_confirm),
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
private fun BackupExportOptionsDialog(
    confirmLabel: String,
    onConfirm: (BackupExportOptions) -> Unit,
    onDismiss: () -> Unit
) {
    var includeAttachments by remember { mutableStateOf(true) }
    var includeTrash by remember { mutableStateOf(true) }
    var includePreferences by remember { mutableStateOf(true) }
    var encryptWithPassword by remember { mutableStateOf(false) }
    var pass1 by remember { mutableStateOf("") }
    var pass2 by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val shortPassMsg = stringResource(R.string.lock_password_short)
    val mismatchMsg = stringResource(R.string.lock_password_mismatch)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BalaghatTheme.colors.card,
        title = {
            Text(
                text = stringResource(R.string.backup_export_options_title),
                color = BalaghatTheme.colors.primaryText
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                OptionCheckboxRow(
                    label = stringResource(R.string.backup_include_attachments),
                    checked = includeAttachments,
                    onCheckedChange = { includeAttachments = it }
                )
                OptionCheckboxRow(
                    label = stringResource(R.string.backup_include_trash),
                    checked = includeTrash,
                    onCheckedChange = { includeTrash = it }
                )
                OptionCheckboxRow(
                    label = stringResource(R.string.backup_include_preferences),
                    checked = includePreferences,
                    onCheckedChange = { includePreferences = it }
                )
                OptionCheckboxRow(
                    label = stringResource(R.string.backup_encrypt_password),
                    checked = encryptWithPassword,
                    onCheckedChange = {
                        encryptWithPassword = it
                        errorMsg = null
                    }
                )
                if (encryptWithPassword) {
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = pass1,
                        onValueChange = {
                            pass1 = it
                            errorMsg = null
                        },
                        singleLine = true,
                        label = { Text(text = stringResource(R.string.lock_enter_new_hint)) },
                        visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { showPass = !showPass }) {
                                Icon(
                                    imageVector = if (showPass) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = null
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = pass2,
                        onValueChange = {
                            pass2 = it
                            errorMsg = null
                        },
                        singleLine = true,
                        label = { Text(text = stringResource(R.string.lock_confirm_new_hint)) },
                        visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (!errorMsg.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFE53935)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (encryptWithPassword) {
                        when {
                            pass1.length < 4 -> {
                                errorMsg = shortPassMsg
                                return@TextButton
                            }
                            pass1 != pass2 -> {
                                errorMsg = mismatchMsg
                                return@TextButton
                            }
                        }
                    }
                    onConfirm(
                        BackupExportOptions(
                            includeAttachments = includeAttachments,
                            includeTrash = includeTrash,
                            includePreferences = includePreferences,
                            encryptionPassword = if (encryptWithPassword) pass1 else null
                        )
                    )
                }
            ) {
                Text(
                    text = confirmLabel,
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
private fun BackupPasswordDialog(
    errorMessage: String?,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BalaghatTheme.colors.card,
        title = {
            Text(
                text = stringResource(R.string.backup_encrypted_prompt_title),
                color = BalaghatTheme.colors.primaryText
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    singleLine = true,
                    label = { Text(text = stringResource(R.string.lock_enter_password_hint)) },
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { visible = !visible }) {
                            Icon(
                                imageVector = if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = null
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFE53935)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = password.isNotEmpty(),
                onClick = { onConfirm(password) }
            ) {
                Text(
                    text = stringResource(R.string.action_confirm),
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
private fun BackupPreviewRestoreDialog(
    preview: BackupPreview,
    formattedAttachmentsSize: String?,
    formattedArchiveSize: String?,
    onConfirm: (BackupRestoreMode, restorePreferences: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedMode by remember { mutableStateOf(BackupRestoreMode.REPLACE) }
    var restorePrefs by remember(preview) { mutableStateOf(preview.includesPreferences) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BalaghatTheme.colors.card,
        title = {
            Text(
                text = stringResource(R.string.backup_preview_title),
                color = BalaghatTheme.colors.primaryText
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = BalaghatTheme.colors.tabContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (preview.createdAt != null) {
                            Text(
                                text = stringResource(
                                    R.string.backup_preview_created_at,
                                    DateTimeUtils.formatDate(preview.createdAt),
                                    DateTimeUtils.formatTime(preview.createdAt)
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = BalaghatTheme.colors.primaryText
                            )
                        }
                        Text(
                            text = stringResource(
                                R.string.backup_preview_reports_counts,
                                preview.activeReportsCount,
                                preview.trashedReportsCount
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = BalaghatTheme.colors.primaryText
                        )
                        Text(
                            text = stringResource(
                                R.string.backup_preview_meta_counts,
                                preview.typesCount,
                                preview.sourcesCount,
                                preview.primarySourcesCount,
                                preview.classificationsCount,
                                preview.locationsCount
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = BalaghatTheme.colors.secondaryText
                        )
                        Text(
                            text = stringResource(
                                R.string.backup_preview_attachments,
                                preview.attachmentsCount,
                                formattedAttachmentsSize ?: formattedArchiveSize ?: "0 B"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = BalaghatTheme.colors.secondaryText
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (preview.isIntegrityValid) {
                                    Icons.Outlined.CheckCircle
                                } else {
                                    Icons.Outlined.WarningAmber
                                },
                                contentDescription = null,
                                tint = if (preview.isIntegrityValid) Color(0xFF28965A) else Color(0xFFE53935),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (preview.isIntegrityValid) {
                                    stringResource(R.string.backup_integrity_ok)
                                } else {
                                    stringResource(
                                        R.string.backup_integrity_missing,
                                        preview.missingOrCorruptedFilesCount
                                    )
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = if (preview.isIntegrityValid) Color(0xFF28965A) else Color(0xFFE53935)
                            )
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.backup_restore_mode_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = BalaghatTheme.colors.primaryText
                )

                OneUiSelectionRow(
                    title = stringResource(R.string.backup_mode_replace),
                    subtitle = stringResource(R.string.backup_mode_replace_sub),
                    selected = selectedMode == BackupRestoreMode.REPLACE,
                    onClick = { selectedMode = BackupRestoreMode.REPLACE }
                )
                OneUiSelectionRow(
                    title = stringResource(R.string.backup_mode_merge),
                    subtitle = stringResource(R.string.backup_mode_merge_sub),
                    selected = selectedMode == BackupRestoreMode.MERGE,
                    onClick = { selectedMode = BackupRestoreMode.MERGE }
                )

                if (preview.includesPreferences) {
                    OptionCheckboxRow(
                        label = stringResource(R.string.backup_restore_preferences),
                        checked = restorePrefs,
                        onCheckedChange = { restorePrefs = it }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(selectedMode, restorePrefs) }) {
                Text(
                    text = stringResource(R.string.action_confirm),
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
private fun OptionCheckboxRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = BalaghatTheme.colors.accent,
                checkmarkColor = BalaghatTheme.colors.onAccent
            )
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = BalaghatTheme.colors.primaryText
        )
    }
}
