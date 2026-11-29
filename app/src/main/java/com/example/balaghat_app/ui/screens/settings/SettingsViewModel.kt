package com.example.balaghat_app.ui.screens.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.balaghat_app.data.backup.BackupManager
import com.example.balaghat_app.data.security.AppLockManager
import com.example.balaghat_app.data.security.LockVerifyResult
import com.example.balaghat_app.domain.model.AppLanguage
import com.example.balaghat_app.domain.model.AppLockMode
import com.example.balaghat_app.domain.model.AppPreferences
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
    private val appLockManager: AppLockManager
) : ViewModel() {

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
        onSuccess: (Int) -> Unit,
        onError: () -> Unit
    ) {
        if (_isBackupBusy.value) return
        viewModelScope.launch {
            _isBackupBusy.value = true
            val result = runCatching { backupManager.exportBackup(destinationUri) }
            _isBackupBusy.value = false
            result.onSuccess(onSuccess).onFailure { onError() }
        }
    }

    fun restoreBackup(
        sourceUri: Uri,
        onSuccess: (Int) -> Unit,
        onError: () -> Unit
    ) {
        if (_isBackupBusy.value) return
        viewModelScope.launch {
            _isBackupBusy.value = true
            val result = runCatching { backupManager.restoreBackup(sourceUri) }
            _isBackupBusy.value = false
            result.onSuccess(onSuccess).onFailure { onError() }
        }
    }
}
