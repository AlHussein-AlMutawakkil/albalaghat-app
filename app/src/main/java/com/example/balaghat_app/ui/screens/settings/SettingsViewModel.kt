package com.example.balaghat_app.ui.screens.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.balaghat_app.data.backup.AutoBackupKeyStore
import com.example.balaghat_app.data.backup.AutoBackupRunResult
import com.example.balaghat_app.data.backup.AutoBackupRunner
import com.example.balaghat_app.data.backup.AutoBackupScheduler
import com.example.balaghat_app.data.backup.BackupExportOptions
import com.example.balaghat_app.data.backup.BackupExportResult
import com.example.balaghat_app.data.backup.BackupFolderStorage
import com.example.balaghat_app.data.backup.BackupInspectionResult
import com.example.balaghat_app.data.backup.BackupInvalidPasswordException
import com.example.balaghat_app.data.backup.BackupManager
import com.example.balaghat_app.data.backup.BackupPathInfo
import com.example.balaghat_app.data.backup.BackupProgress
import com.example.balaghat_app.data.backup.BackupRestoreMode
import com.example.balaghat_app.data.backup.BackupRestoreResult
import com.example.balaghat_app.data.backup.FolderBackupEntry
import com.example.balaghat_app.data.export.ExcelImportManager
import com.example.balaghat_app.data.export.ExcelImportPreview
import com.example.balaghat_app.data.export.ExcelImportResult
import com.example.balaghat_app.data.security.AppLockManager
import com.example.balaghat_app.data.security.LockVerifyResult
import com.example.balaghat_app.data.storage.AttachmentStorageManager
import com.example.balaghat_app.domain.model.AppLanguage
import com.example.balaghat_app.domain.model.AppLockMode
import com.example.balaghat_app.domain.model.AppPreferences
import com.example.balaghat_app.domain.model.AutoBackupFrequency
import com.example.balaghat_app.domain.model.AutoCoordinateExtractionMode
import com.example.balaghat_app.domain.model.AutoLockTimeout
import com.example.balaghat_app.domain.model.InsertDateFormat
import com.example.balaghat_app.domain.model.InsertTimeFormat
import com.example.balaghat_app.domain.model.LockCredentialType
import com.example.balaghat_app.domain.model.ReportSource
import com.example.balaghat_app.domain.model.ReportType
import com.example.balaghat_app.domain.model.ReportWithDetails
import com.example.balaghat_app.domain.model.ThemeMode
import com.example.balaghat_app.domain.model.UntitledDisplayMode
import com.example.balaghat_app.domain.repository.DeleteSourceResult
import com.example.balaghat_app.domain.repository.DeleteTypeResult
import com.example.balaghat_app.domain.repository.PreferencesRepository
import com.example.balaghat_app.domain.repository.ReportRepository
import com.example.balaghat_app.domain.repository.SourceRepository
import com.example.balaghat_app.domain.repository.TypeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import javax.inject.Inject

data class TypeWithUsage(
    val type: ReportType,
    val reportCount: Int
)

data class SourceWithUsage(
    val source: ReportSource,
    val reportCount: Int
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
    private val typeRepository: TypeRepository,
    private val sourceRepository: SourceRepository,
    private val reportRepository: ReportRepository,
    private val backupManager: BackupManager,
    private val backupFolderStorage: BackupFolderStorage,
    private val autoBackupKeyStore: AutoBackupKeyStore,
    private val autoBackupRunner: AutoBackupRunner,
    private val autoBackupScheduler: AutoBackupScheduler,
    private val attachmentStorage: AttachmentStorageManager,
    private val appLockManager: AppLockManager,
    private val excelImportManager: ExcelImportManager
) : ViewModel() {

    private val _backupPathInfo = MutableStateFlow<BackupPathInfo?>(null)
    val backupPathInfo: StateFlow<BackupPathInfo?> = _backupPathInfo.asStateFlow()

    private val _folderSnapshots = MutableStateFlow<List<FolderBackupEntry>>(emptyList())
    val folderSnapshots: StateFlow<List<FolderBackupEntry>> = _folderSnapshots.asStateFlow()

    init {
        refreshBackupPathDetails()
    }

    val lockMode: StateFlow<AppLockMode> = appLockManager.lockMode
    val autoLockTimeout: StateFlow<AutoLockTimeout> = appLockManager.autoLockTimeout
    val lockoutUntilMillis: StateFlow<Long> = appLockManager.lockoutUntilMillis

    val preferences: StateFlow<AppPreferences> = preferencesRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = AppPreferences()
        )

    val typesWithUsage: StateFlow<List<TypeWithUsage>> = combine(
        typeRepository.observeTypes(),
        reportRepository.observeAllReports()
    ) { types, reports ->
        val countsByType = reports.groupingBy { it.report.typeId }.eachCount()
        types.map { type ->
            TypeWithUsage(
                type = type,
                reportCount = countsByType[type.id] ?: 0
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyList()
    )

    val sourcesWithUsage: StateFlow<List<SourceWithUsage>> = combine(
        sourceRepository.observeSources(),
        reportRepository.observeAllReports()
    ) { sources, reports ->
        val countsBySource = reports.mapNotNull { it.report.sourceId }.groupingBy { it }.eachCount()
        sources.map { source ->
            SourceWithUsage(
                source = source,
                reportCount = countsBySource[source.id] ?: 0
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyList()
    )

    val trashedReports: StateFlow<List<ReportWithDetails>> = reportRepository.observeTrashedReports()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    private val _isBackupBusy = MutableStateFlow(false)
    val isBackupBusy: StateFlow<Boolean> = _isBackupBusy.asStateFlow()

    private val _backupProgress = MutableStateFlow<BackupProgress?>(null)
    val backupProgress: StateFlow<BackupProgress?> = _backupProgress.asStateFlow()

    fun formatFileSize(bytes: Long?): String? =
        attachmentStorage.formatFileSize(bytes)

    fun resolveFolderLabel(treeUri: Uri): String =
        autoBackupRunner.resolveFolderDisplayName(treeUri)

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            preferencesRepository.setLanguage(language)
        }
    }

    fun setWeekStartDay(day: DayOfWeek) {
        viewModelScope.launch {
            preferencesRepository.setWeekStartDay(day)
        }
    }

    fun setAppLockMode(mode: AppLockMode) {
        appLockManager.setLockMode(mode)
    }

    fun disableAppLock() {
        appLockManager.disableLock()
    }

    fun setAutoLockTimeout(timeout: AutoLockTimeout) {
        appLockManager.setAutoLockTimeout(timeout)
    }

    fun setUntitledDisplayMode(mode: UntitledDisplayMode) {
        viewModelScope.launch {
            preferencesRepository.setUntitledDisplayMode(mode)
        }
    }

    fun setInsertTimeFormat(format: InsertTimeFormat) {
        viewModelScope.launch {
            preferencesRepository.setInsertTimeFormat(format)
        }
    }

    fun setInsertDateFormat(format: InsertDateFormat) {
        viewModelScope.launch {
            preferencesRepository.setInsertDateFormat(format)
        }
    }

    fun setCoordinateExtractionMode(mode: AutoCoordinateExtractionMode) {
        viewModelScope.launch {
            preferencesRepository.setCoordinateExtractionMode(mode)
        }
    }

    fun saveCredentialAndMode(
        type: LockCredentialType,
        secret: String,
        targetMode: AppLockMode,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            appLockManager.saveCredentialAndMode(type, secret, targetMode)
            onDone()
        }
    }

    fun verifyCredential(
        type: LockCredentialType,
        secret: String,
        onResult: (LockVerifyResult) -> Unit
    ) {
        viewModelScope.launch {
            onResult(appLockManager.verifyCredential(type, secret))
        }
    }

    fun createType(name: String, color: Long?, onDone: () -> Unit) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            typeRepository.createType(trimmed, color)
            onDone()
        }
    }

    fun updateType(type: ReportType, onDone: () -> Unit) {
        val trimmed = type.name.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            typeRepository.updateType(type.copy(name = trimmed))
            onDone()
        }
    }

    fun attemptDeleteType(
        type: ReportType,
        onDeleted: () -> Unit,
        onInUse: (Int) -> Unit
    ) {
        viewModelScope.launch {
            when (val result = typeRepository.deleteType(type.id)) {
                DeleteTypeResult.Deleted -> onDeleted()
                is DeleteTypeResult.InUse -> onInUse(result.reportCount)
            }
        }
    }

    fun reassignAndDeleteType(oldTypeId: Long, targetTypeId: Long, onDone: () -> Unit) {
        viewModelScope.launch {
            typeRepository.reassignAndDeleteType(oldTypeId, targetTypeId)
            onDone()
        }
    }

    fun createSource(name: String, color: Long?, onDone: () -> Unit) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            sourceRepository.createSource(trimmed, color)
            onDone()
        }
    }

    fun updateSource(source: ReportSource, onDone: () -> Unit) {
        val trimmed = source.name.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            sourceRepository.updateSource(source.copy(name = trimmed))
            onDone()
        }
    }

    fun attemptDeleteSource(
        source: ReportSource,
        onDeleted: () -> Unit,
        onInUse: (Int) -> Unit
    ) {
        viewModelScope.launch {
            when (val result = sourceRepository.deleteSource(source.id)) {
                DeleteSourceResult.Deleted -> onDeleted()
                is DeleteSourceResult.InUse -> onInUse(result.reportCount)
            }
        }
    }

    fun reassignAndDeleteSource(oldSourceId: Long, targetSourceId: Long?, onDone: () -> Unit) {
        viewModelScope.launch {
            sourceRepository.reassignAndDeleteSource(oldSourceId, targetSourceId)
            onDone()
        }
    }

    fun restoreFromTrash(reportId: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            reportRepository.restoreReport(reportId)
            onDone()
        }
    }

    fun permanentlyDeleteFromTrash(reportId: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            reportRepository.permanentlyDeleteReport(reportId)
            onDone()
        }
    }

    fun emptyTrash(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            reportRepository.emptyTrash()
            onDone()
        }
    }

    fun exportBackup(
        destinationUri: Uri,
        options: BackupExportOptions = BackupExportOptions(),
        onSuccess: (BackupExportResult) -> Unit,
        onError: () -> Unit
    ) {
        if (_isBackupBusy.value) return
        viewModelScope.launch {
            _isBackupBusy.value = true
            _backupProgress.value = null
            val result = runCatching {
                backupManager.exportBackup(
                    destinationUri = destinationUri,
                    options = options,
                    onProgress = { progress -> _backupProgress.value = progress }
                )
            }
            _backupProgress.value = null
            _isBackupBusy.value = false
            result.onSuccess(onSuccess).onFailure { onError() }
        }
    }

    fun exportAndShareBackup(
        options: BackupExportOptions = BackupExportOptions(),
        onShareUri: (Uri) -> Unit,
        onError: () -> Unit
    ) {
        if (_isBackupBusy.value) return
        viewModelScope.launch {
            _isBackupBusy.value = true
            _backupProgress.value = null
            val result = runCatching {
                val file = backupManager.exportToShareableZipFile(
                    options = options,
                    onProgress = { progress -> _backupProgress.value = progress }
                )
                attachmentStorage.createFileProviderUri(file)
            }
            _backupProgress.value = null
            _isBackupBusy.value = false
            result.onSuccess(onShareUri).onFailure { onError() }
        }
    }

    fun refreshBackupPathDetails() {
        viewModelScope.launch {
            val info = runCatching { backupFolderStorage.inspectPathDetails() }.getOrNull()
            val list = runCatching { backupFolderStorage.listBackupEntries() }.getOrDefault(emptyList())
            _backupPathInfo.value = info
            _folderSnapshots.value = list
        }
    }

    fun inspectFolderSnapshot(
        entry: FolderBackupEntry,
        password: String? = null,
        onResult: (BackupInspectionResult) -> Unit,
        onWrongPassword: () -> Unit,
        onError: () -> Unit
    ) {
        if (_isBackupBusy.value) return
        viewModelScope.launch {
            _isBackupBusy.value = true
            _backupProgress.value = null
            val effectivePass = password
                ?: autoBackupKeyStore.unprotectPassword(preferences.value.autoBackupEncryptedPassword)
            val result = runCatching {
                backupManager.inspectFolderEntry(
                    entry = entry,
                    password = effectivePass,
                    onProgress = { progress -> _backupProgress.value = progress }
                )
            }
            _backupProgress.value = null
            _isBackupBusy.value = false
            result
                .onSuccess(onResult)
                .onFailure { err ->
                    if (err is BackupInvalidPasswordException) {
                        onWrongPassword()
                    } else {
                        onError()
                    }
                }
        }
    }

    fun restoreFolderSnapshot(
        entry: FolderBackupEntry,
        mode: BackupRestoreMode = BackupRestoreMode.REPLACE,
        password: String? = null,
        restorePreferences: Boolean = false,
        onSuccess: (BackupRestoreResult) -> Unit,
        onWrongPassword: () -> Unit,
        onError: () -> Unit
    ) {
        if (_isBackupBusy.value) return
        viewModelScope.launch {
            _isBackupBusy.value = true
            _backupProgress.value = null
            val effectivePass = password
                ?: autoBackupKeyStore.unprotectPassword(preferences.value.autoBackupEncryptedPassword)
            val result = runCatching {
                backupManager.restoreFolderEntry(
                    entry = entry,
                    mode = mode,
                    password = effectivePass,
                    restorePreferences = restorePreferences,
                    onProgress = { progress -> _backupProgress.value = progress }
                )
            }
            _backupProgress.value = null
            _isBackupBusy.value = false
            result
                .onSuccess { res ->
                    refreshBackupPathDetails()
                    onSuccess(res)
                }
                .onFailure { err ->
                    if (err is BackupInvalidPasswordException) {
                        onWrongPassword()
                    } else {
                        onError()
                    }
                }
        }
    }

    fun shareFolderSnapshot(
        entry: FolderBackupEntry,
        password: String? = null,
        onShareUri: (Uri) -> Unit,
        onWrongPassword: () -> Unit,
        onError: () -> Unit
    ) {
        if (_isBackupBusy.value) return
        viewModelScope.launch {
            _isBackupBusy.value = true
            _backupProgress.value = null
            val effectivePass = password
                ?: autoBackupKeyStore.unprotectPassword(preferences.value.autoBackupEncryptedPassword)
            val result = runCatching {
                val file = backupManager.materializeFolderEntryToShareZip(
                    entry = entry,
                    password = effectivePass,
                    onProgress = { progress -> _backupProgress.value = progress }
                )
                attachmentStorage.createFileProviderUri(file)
            }
            _backupProgress.value = null
            _isBackupBusy.value = false
            result
                .onSuccess(onShareUri)
                .onFailure { err ->
                    if (err is BackupInvalidPasswordException) {
                        onWrongPassword()
                    } else {
                        onError()
                    }
                }
        }
    }

    fun deleteFolderSnapshot(
        entry: FolderBackupEntry,
        onDone: (Boolean) -> Unit
    ) {
        if (_isBackupBusy.value) return
        viewModelScope.launch {
            _isBackupBusy.value = true
            val pass = autoBackupKeyStore.unprotectPassword(preferences.value.autoBackupEncryptedPassword)
            val deleted = runCatching {
                backupManager.deleteFolderEntry(entry, pass)
            }.getOrDefault(false)
            _isBackupBusy.value = false
            refreshBackupPathDetails()
            onDone(deleted)
        }
    }

    fun inspectBackup(
        sourceUri: Uri,
        password: String? = null,
        onResult: (BackupInspectionResult) -> Unit,
        onWrongPassword: () -> Unit,
        onError: () -> Unit
    ) {
        if (_isBackupBusy.value) return
        viewModelScope.launch {
            _isBackupBusy.value = true
            _backupProgress.value = null
            val result = runCatching {
                backupManager.inspectBackup(
                    sourceUri = sourceUri,
                    password = password,
                    onProgress = { progress -> _backupProgress.value = progress }
                )
            }
            _backupProgress.value = null
            _isBackupBusy.value = false
            result
                .onSuccess(onResult)
                .onFailure { err ->
                    if (err is BackupInvalidPasswordException) {
                        onWrongPassword()
                    } else {
                        onError()
                    }
                }
        }
    }

    fun restoreBackup(
        sourceUri: Uri,
        mode: BackupRestoreMode = BackupRestoreMode.REPLACE,
        password: String? = null,
        restorePreferences: Boolean = false,
        onSuccess: (BackupRestoreResult) -> Unit,
        onWrongPassword: () -> Unit,
        onError: () -> Unit
    ) {
        if (_isBackupBusy.value) return
        viewModelScope.launch {
            _isBackupBusy.value = true
            _backupProgress.value = null
            val result = runCatching {
                backupManager.restoreBackup(
                    sourceUri = sourceUri,
                    mode = mode,
                    password = password,
                    restorePreferences = restorePreferences,
                    onProgress = { progress -> _backupProgress.value = progress }
                )
            }
            _backupProgress.value = null
            _isBackupBusy.value = false
            result
                .onSuccess(onSuccess)
                .onFailure { err ->
                    if (err is BackupInvalidPasswordException) {
                        onWrongPassword()
                    } else {
                        onError()
                    }
                }
        }
    }

    fun setAutoBackupEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoBackupEnabled(enabled)
            val current = preferences.value
            autoBackupScheduler.syncSchedule(
                enabled = enabled,
                frequency = current.autoBackupFrequency,
                hasFolder = true
            )
        }
    }

    fun setAutoBackupFrequency(frequency: AutoBackupFrequency) {
        viewModelScope.launch {
            preferencesRepository.setAutoBackupFrequency(frequency)
            val current = preferences.value
            autoBackupScheduler.syncSchedule(
                enabled = current.autoBackupEnabled,
                frequency = frequency,
                hasFolder = true
            )
        }
    }

    fun setAutoBackupRetentionCount(count: Int) {
        viewModelScope.launch {
            preferencesRepository.setAutoBackupRetentionCount(count)
        }
    }

    fun setAutoBackupFolder(treeUri: Uri, enableAutoBackup: Boolean) {
        viewModelScope.launch {
            val label = autoBackupRunner.resolveFolderDisplayName(treeUri)
            preferencesRepository.setAutoBackupFolder(treeUri.toString(), label)
            val shouldEnable = enableAutoBackup || preferences.value.autoBackupEnabled
            if (enableAutoBackup) {
                preferencesRepository.setAutoBackupEnabled(true)
            }
            autoBackupScheduler.syncSchedule(
                enabled = shouldEnable,
                frequency = preferences.value.autoBackupFrequency,
                hasFolder = true
            )
            refreshBackupPathDetails()
        }
    }

    fun resetToDefaultBackupFolder() {
        viewModelScope.launch {
            preferencesRepository.setAutoBackupFolder(null, null)
            autoBackupScheduler.syncSchedule(
                enabled = preferences.value.autoBackupEnabled,
                frequency = preferences.value.autoBackupFrequency,
                hasFolder = true
            )
            refreshBackupPathDetails()
        }
    }

    fun setAutoBackupIncludeAttachments(include: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoBackupIncludeAttachments(include)
        }
    }

    fun setAutoBackupPassword(plainPassword: String?) {
        viewModelScope.launch {
            val encoded = plainPassword?.takeIf { it.isNotBlank() }?.let {
                autoBackupKeyStore.protectPassword(it)
            }
            preferencesRepository.setAutoBackupEncryptedPassword(encoded)
        }
    }

    fun runAutoBackupNow(onResult: (AutoBackupRunResult) -> Unit) {
        if (_isBackupBusy.value) return
        viewModelScope.launch {
            _isBackupBusy.value = true
            val result = autoBackupRunner.runAutoBackup(force = true)
            _isBackupBusy.value = false
            refreshBackupPathDetails()
            onResult(result)
        }
    }

    fun inspectExcelImport(
        sourceUri: Uri,
        untitledLabel: String,
        onPreview: (ExcelImportPreview) -> Unit,
        onEmpty: () -> Unit,
        onError: () -> Unit
    ) {
        if (_isBackupBusy.value) return
        viewModelScope.launch {
            _isBackupBusy.value = true
            _backupProgress.value = null
            val result = runCatching {
                excelImportManager.inspectExcel(sourceUri, untitledLabel)
            }
            _isBackupBusy.value = false
            result.onSuccess { preview ->
                if (!preview.hasAnyWorkbookData) onEmpty() else onPreview(preview)
            }.onFailure { onError() }
        }
    }

    fun executeExcelImport(
        preview: ExcelImportPreview,
        skipDuplicates: Boolean,
        onSuccess: (ExcelImportResult) -> Unit,
        onError: () -> Unit
    ) {
        if (_isBackupBusy.value) return
        viewModelScope.launch {
            _isBackupBusy.value = true
            _backupProgress.value = null
            val result = runCatching {
                excelImportManager.importParsedExcel(preview, skipDuplicates)
            }
            _isBackupBusy.value = false
            result.onSuccess(onSuccess).onFailure { onError() }
        }
    }
}
