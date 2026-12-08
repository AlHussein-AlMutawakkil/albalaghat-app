package com.example.balaghat_app.ui.screens.editor

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.balaghat_app.data.location.Coordinates
import com.example.balaghat_app.data.location.LocationHelper
import com.example.balaghat_app.data.storage.AttachmentStorageManager
import com.example.balaghat_app.domain.model.AppPreferences
import com.example.balaghat_app.domain.model.AttachmentKind
import com.example.balaghat_app.domain.model.AutoCoordinateExtractionMode
import com.example.balaghat_app.domain.model.InsertDateFormat
import com.example.balaghat_app.domain.model.InsertTimeFormat
import com.example.balaghat_app.domain.model.Report
import com.example.balaghat_app.domain.model.ReportAttachment
import com.example.balaghat_app.domain.model.ReportLimits
import com.example.balaghat_app.domain.model.ReportClassification
import com.example.balaghat_app.domain.model.ReportLocation
import com.example.balaghat_app.domain.model.ReportPrimarySource
import com.example.balaghat_app.domain.model.ReportSource
import com.example.balaghat_app.domain.model.ReportType
import com.example.balaghat_app.domain.repository.ClassificationRepository
import com.example.balaghat_app.domain.repository.PreferencesRepository
import com.example.balaghat_app.domain.repository.PrimarySourceRepository
import com.example.balaghat_app.domain.repository.ReportRepository
import com.example.balaghat_app.domain.repository.SourceRepository
import com.example.balaghat_app.domain.repository.TypeRepository
import com.example.balaghat_app.domain.util.CoordinateFormatKind
import com.example.balaghat_app.domain.util.CoordinatesUtils
import com.example.balaghat_app.domain.util.DateTimeUtils
import com.example.balaghat_app.ui.navigation.BalaghatRoutes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

data class ReportEditorUiState(
    val isLoading: Boolean = true,
    val isEditMode: Boolean = false,
    val reportId: Long = 0L,
    val title: String = "",
    val description: String = "",
    val selectedTypeId: Long? = null,
    val selectedSourceId: Long? = null,
    val selectedPrimarySourceId: Long? = null,
    val selectedClassificationId: Long? = null,
    val selectedDate: LocalDate = LocalDate.now(),
    val selectedTime: LocalTime = LocalTime.now().withSecond(0).withNano(0),
    val locations: List<ReportLocation> = emptyList(),
    val attachments: List<ReportAttachment> = emptyList(),
    val hasUnsavedChanges: Boolean = false,
    val isSaving: Boolean = false,
    val isResolvingLocation: Boolean = false
)

@HiltViewModel
class ReportEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val reportRepository: ReportRepository,
    private val typeRepository: TypeRepository,
    private val sourceRepository: SourceRepository,
    private val primarySourceRepository: PrimarySourceRepository,
    private val classificationRepository: ClassificationRepository,
    private val attachmentStorage: AttachmentStorageManager,
    private val locationHelper: LocationHelper,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val argReportId: Long = savedStateHandle.get<Long>(BalaghatRoutes.ARG_REPORT_ID) ?: -1L
    private val argInitialDateMillis: Long = savedStateHandle.get<Long>(BalaghatRoutes.ARG_INITIAL_DATE) ?: -1L

    private val _uiState = MutableStateFlow(ReportEditorUiState())
    val uiState: StateFlow<ReportEditorUiState> = _uiState.asStateFlow()

    val types: StateFlow<List<ReportType>> = typeRepository.observeTypes()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    val sources: StateFlow<List<ReportSource>> = sourceRepository.observeSources()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    val primarySources: StateFlow<List<ReportPrimarySource>> =
        primarySourceRepository.observePrimarySources()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = emptyList()
            )

    val classifications: StateFlow<List<ReportClassification>> =
        classificationRepository.observeClassifications()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = emptyList()
            )

    val preferences: StateFlow<AppPreferences> = preferencesRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = AppPreferences()
        )

    private var initialSnapshot: Snapshot? = null
    private val newlyAddedPaths = mutableSetOf<String>()

    private data class Snapshot(
        val title: String,
        val description: String,
        val typeId: Long?,
        val sourceId: Long?,
        val primarySourceId: Long?,
        val classificationId: Long?,
        val date: LocalDate,
        val time: LocalTime,
        val locations: List<ReportLocation>,
        val attachments: List<ReportAttachment>
    )

    init {
        loadInitialState()
    }

    private fun loadInitialState() {
        viewModelScope.launch {
            if (argReportId > 0L) {
                val existing = reportRepository.getReportById(argReportId)
                if (existing != null) {
                    val dt = DateTimeUtils.toLocalDateTime(existing.report.reportDate)
                    val date = dt.toLocalDate()
                    val time = dt.toLocalTime().withSecond(0).withNano(0)
                    initialSnapshot = Snapshot(
                        title = existing.report.title,
                        description = existing.report.description,
                        typeId = existing.report.typeId,
                        sourceId = existing.report.sourceId,
                        primarySourceId = existing.report.primarySourceId,
                        classificationId = existing.report.classificationId,
                        date = date,
                        time = time,
                        locations = existing.locations,
                        attachments = existing.attachments
                    )
                    _uiState.value = ReportEditorUiState(
                        isLoading = false,
                        isEditMode = true,
                        reportId = existing.report.id,
                        title = existing.report.title,
                        description = existing.report.description,
                        selectedTypeId = existing.report.typeId,
                        selectedSourceId = existing.report.sourceId,
                        selectedPrimarySourceId = existing.report.primarySourceId,
                        selectedClassificationId = existing.report.classificationId,
                        selectedDate = date,
                        selectedTime = time,
                        locations = existing.locations,
                        attachments = existing.attachments,
                        hasUnsavedChanges = false
                    )
                    return@launch
                }
            }

            val initialDate = if (argInitialDateMillis > 0L) {
                DateTimeUtils.toLocalDate(argInitialDateMillis)
            } else {
                LocalDate.now()
            }
            val initialTime = LocalTime.now().withSecond(0).withNano(0)
            initialSnapshot = Snapshot(
                title = "",
                description = "",
                typeId = null,
                sourceId = null,
                primarySourceId = null,
                classificationId = null,
                date = initialDate,
                time = initialTime,
                locations = emptyList(),
                attachments = emptyList()
            )
            _uiState.value = ReportEditorUiState(
                isLoading = false,
                isEditMode = false,
                reportId = 0L,
                selectedTypeId = null,
                selectedSourceId = null,
                selectedPrimarySourceId = null,
                selectedClassificationId = null,
                selectedDate = initialDate,
                selectedTime = initialTime,
                hasUnsavedChanges = false
            )
        }
    }

    fun updateTitle(value: String) {
        updateStateAndDirty { it.copy(title = value) }
    }

    fun updateDescription(value: String) {
        updateStateAndDirty { it.copy(description = value) }
    }

    fun selectType(typeId: Long?) {
        updateStateAndDirty { it.copy(selectedTypeId = typeId) }
    }

    fun selectSource(sourceId: Long?) {
        updateStateAndDirty { it.copy(selectedSourceId = sourceId) }
    }

    fun selectPrimarySource(primarySourceId: Long?) {
        updateStateAndDirty { it.copy(selectedPrimarySourceId = primarySourceId) }
    }

    fun selectClassification(classificationId: Long?) {
        updateStateAndDirty { it.copy(selectedClassificationId = classificationId) }
    }

    fun updateDate(date: LocalDate) {
        updateStateAndDirty { it.copy(selectedDate = date) }
    }

    fun updateTime(time: LocalTime) {
        updateStateAndDirty { it.copy(selectedTime = time.withSecond(0).withNano(0)) }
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

    fun createNewTypeAndSelect(name: String, onError: () -> Unit) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) {
            onError()
            return
        }
        viewModelScope.launch {
            val newId = typeRepository.createType(name = trimmed, color = null)
            selectType(newId)
        }
    }

    fun createNewSourceAndSelect(name: String, onError: () -> Unit) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) {
            onError()
            return
        }
        viewModelScope.launch {
            val newId = sourceRepository.createSource(name = trimmed, color = null)
            selectSource(newId)
        }
    }

    fun createNewPrimarySourceAndSelect(name: String, onError: () -> Unit) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) {
            onError()
            return
        }
        viewModelScope.launch {
            val newId = primarySourceRepository.createPrimarySource(name = trimmed, color = null)
            selectPrimarySource(newId)
        }
    }

    fun createNewClassificationAndSelect(name: String, onError: () -> Unit) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) {
            onError()
            return
        }
        viewModelScope.launch {
            val newId = classificationRepository.createClassification(name = trimmed, color = null)
            selectClassification(newId)
        }
    }

    fun createCameraCaptureTarget(): Pair<File, Uri> {
        val file = attachmentStorage.createTempCameraFile()
        val uri = attachmentStorage.createFileProviderUri(file)
        return file to uri
    }

    fun addCapturedPhoto(
        tempFile: File,
        onLimitReached: () -> Unit,
        onError: () -> Unit
    ) {
        if (_uiState.value.attachments.size >= ReportLimits.MAX_ATTACHMENTS_PER_REPORT) {
            runCatching { tempFile.delete() }
            onLimitReached()
            return
        }
        viewModelScope.launch {
            val savedInfo = withContext(Dispatchers.IO) {
                runCatching {
                    val info = attachmentStorage.copyFileToInternalStorageDetailed(tempFile)
                    tempFile.delete()
                    info
                }.getOrNull()
            }
            if (savedInfo == null) {
                onError()
                return@launch
            }
            newlyAddedPaths.add(savedInfo.filePath)
            updateStateAndDirty { state ->
                if (state.attachments.size >= ReportLimits.MAX_ATTACHMENTS_PER_REPORT) {
                    attachmentStorage.deleteFiles(listOf(savedInfo.filePath))
                    newlyAddedPaths.remove(savedInfo.filePath)
                    onLimitReached()
                    state
                } else {
                    state.copy(
                        attachments = state.attachments + ReportAttachment(
                            filePath = savedInfo.filePath,
                            kind = AttachmentKind.IMAGE,
                            displayName = savedInfo.displayName,
                            sizeBytes = savedInfo.sizeBytes
                        )
                    )
                }
            }
        }
    }

    fun addAttachmentsFromUris(
        uris: List<Uri>,
        kind: AttachmentKind,
        onLimitReached: () -> Unit,
        onError: () -> Unit
    ) {
        if (uris.isEmpty()) return
        val remaining = ReportLimits.MAX_ATTACHMENTS_PER_REPORT - _uiState.value.attachments.size
        if (remaining <= 0) {
            onLimitReached()
            return
        }
        val toProcess = uris.take(remaining)
        val hitLimit = uris.size > remaining

        viewModelScope.launch {
            val fallbackExt = if (kind == AttachmentKind.IMAGE) "jpg" else "bin"
            val copied = withContext(Dispatchers.IO) {
                toProcess.mapNotNull { uri ->
                    runCatching {
                        attachmentStorage.copyUriToInternalStorageDetailed(uri, fallbackExt)
                    }.getOrNull()
                }
            }
            if (copied.isEmpty()) {
                onError()
                return@launch
            }
            newlyAddedPaths.addAll(copied.map { it.filePath })
            updateStateAndDirty { state ->
                val allowed = ReportLimits.MAX_ATTACHMENTS_PER_REPORT - state.attachments.size
                val added = copied.take(allowed).map { info ->
                    ReportAttachment(
                        filePath = info.filePath,
                        kind = kind,
                        displayName = info.displayName,
                        sizeBytes = info.sizeBytes
                    )
                }
                state.copy(attachments = state.attachments + added)
            }
            if (hitLimit) {
                onLimitReached()
            }
        }
    }

    fun createAttachmentContentUri(filePath: String): Uri? {
        val file = File(filePath)
        if (!file.exists()) return null
        return runCatching { attachmentStorage.createFileProviderUri(file) }.getOrNull()
    }

    fun resolveAttachmentMimeType(filePath: String): String =
        attachmentStorage.resolveMimeType(filePath)

    fun formatAttachmentSize(sizeBytes: Long?): String? =
        attachmentStorage.formatFileSize(sizeBytes)

    fun removeAttachment(index: Int) {
        val current = _uiState.value.attachments.getOrNull(index) ?: return
        if (newlyAddedPaths.remove(current.filePath)) {
            attachmentStorage.deleteFiles(listOf(current.filePath))
        }
        updateStateAndDirty { state ->
            state.copy(attachments = state.attachments.filterIndexed { i, _ -> i != index })
        }
    }

    fun hasLocationPermission(): Boolean = locationHelper.hasLocationPermission()

    private fun fetchCurrentCoordinates(
        onResult: (Coordinates?) -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isResolvingLocation = true) }
            val coords = locationHelper.getCurrentCoordinates()
            _uiState.update { it.copy(isResolvingLocation = false) }
            onResult(coords)
        }
    }

    fun addCurrentLocation(
        onUnavailable: () -> Unit
    ) {
        fetchCurrentCoordinates { coords ->
            if (coords == null) {
                onUnavailable()
            } else {
                addLocation(
                    latitude = coords.latitude,
                    longitude = coords.longitude,
                    name = null,
                    formatKind = CoordinateFormatKind.DD,
                    formattedText = CoordinatesUtils.formatDd(coords.latitude, coords.longitude)
                )
            }
        }
    }

    fun addLocation(
        latitude: Double,
        longitude: Double,
        name: String?,
        formatKind: CoordinateFormatKind = CoordinateFormatKind.DD,
        formattedText: String? = null
    ) {
        val resolvedText = formattedText?.trim()?.takeIf { it.isNotEmpty() }
            ?: CoordinatesUtils.formatByKind(latitude, longitude, formatKind)
        updateStateAndDirty { state ->
            state.copy(
                locations = state.locations + ReportLocation(
                    latitude = latitude,
                    longitude = longitude,
                    name = name,
                    formatKind = formatKind,
                    formattedText = resolvedText
                )
            )
        }
    }

    fun updateLocation(
        index: Int,
        latitude: Double,
        longitude: Double,
        name: String?,
        formatKind: CoordinateFormatKind = CoordinateFormatKind.DD,
        formattedText: String? = null
    ) {
        if (index !in _uiState.value.locations.indices) return
        val resolvedText = formattedText?.trim()?.takeIf { it.isNotEmpty() }
            ?: CoordinatesUtils.formatByKind(latitude, longitude, formatKind)
        updateStateAndDirty { state ->
            val updated = state.locations.mapIndexed { i, existing ->
                if (i == index) {
                    existing.copy(
                        latitude = latitude,
                        longitude = longitude,
                        name = name,
                        formatKind = formatKind,
                        formattedText = resolvedText
                    )
                } else {
                    existing
                }
            }
            state.copy(locations = updated)
        }
    }

    fun addExtractedLocations(
        items: List<ReportLocation>
    ): Int {
        if (items.isEmpty()) return 0
        val currentLocations = _uiState.value.locations.toMutableList()
        var addedCount = 0
        for (candidate in items) {
            val duplicate = currentLocations.any {
                CoordinatesUtils.isNearEqual(it.latitude, it.longitude, candidate.latitude, candidate.longitude)
            }
            if (duplicate) continue
            currentLocations.add(candidate)
            addedCount++
        }
        if (addedCount > 0) {
            updateStateAndDirty { state ->
                val merged = state.locations.toMutableList()
                for (candidate in items) {
                    val duplicate = merged.any {
                        CoordinatesUtils.isNearEqual(it.latitude, it.longitude, candidate.latitude, candidate.longitude)
                    }
                    if (!duplicate) merged.add(candidate)
                }
                state.copy(locations = merged)
            }
        }
        return addedCount
    }

    fun removeLocation(index: Int) {
        updateStateAndDirty { state ->
            state.copy(locations = state.locations.filterIndexed { i, _ -> i != index })
        }
    }

    fun discardUnsavedFiles() {
        if (newlyAddedPaths.isNotEmpty()) {
            attachmentStorage.deleteFiles(newlyAddedPaths.toList())
            newlyAddedPaths.clear()
        }
    }

    fun createContentUri(filePath: String): Uri? {
        val file = File(filePath)
        if (!file.exists()) return null
        return runCatching { attachmentStorage.createFileProviderUri(file) }.getOrNull()
    }

    fun saveReport(
        onSaved: (Long, com.example.balaghat_app.domain.model.ReportWithDetails?) -> Unit
    ) {
        val current = _uiState.value
        val trimmedTitle = current.title.trim()
        if (current.isSaving) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val timestamp = DateTimeUtils.toEpochMillis(current.selectedDate, current.selectedTime)
            val trimmedDescription = current.description.trimEnd()
            val finalLocations = mergeExtractedLocationsIfAutoAdd(
                description = trimmedDescription,
                existing = current.locations
            )
            val savedId = reportRepository.saveReport(
                report = Report(
                    id = current.reportId,
                    typeId = current.selectedTypeId,
                    sourceId = current.selectedSourceId,
                    primarySourceId = current.selectedPrimarySourceId,
                    classificationId = current.selectedClassificationId,
                    title = trimmedTitle,
                    description = trimmedDescription,
                    reportDate = timestamp
                ),
                locations = finalLocations,
                attachments = current.attachments
            )
            newlyAddedPaths.clear()
            initialSnapshot = Snapshot(
                title = trimmedTitle,
                description = trimmedDescription,
                typeId = current.selectedTypeId,
                sourceId = current.selectedSourceId,
                primarySourceId = current.selectedPrimarySourceId,
                classificationId = current.selectedClassificationId,
                date = current.selectedDate,
                time = current.selectedTime,
                locations = finalLocations,
                attachments = current.attachments
            )
            val previewDetails = if (preferences.value.showPostSavePreview) {
                reportRepository.getReportById(savedId)
            } else {
                null
            }
            _uiState.update {
                it.copy(
                    reportId = savedId,
                    isEditMode = true,
                    locations = finalLocations,
                    isSaving = false,
                    hasUnsavedChanges = false
                )
            }
            onSaved(savedId, previewDetails)
        }
    }

    fun deleteReport(onDeleted: () -> Unit) {
        val current = _uiState.value
        if (!current.isEditMode || current.reportId <= 0L) return
        viewModelScope.launch {
            discardUnsavedFiles()
            reportRepository.deleteReport(current.reportId)
            onDeleted()
        }
    }

    private fun mergeExtractedLocationsIfAutoAdd(
        description: String,
        existing: List<ReportLocation>
    ): List<ReportLocation> {
        if (preferences.value.coordinateExtractionMode != AutoCoordinateExtractionMode.AUTO_ADD) {
            return existing
        }
        val extracted = CoordinatesUtils.extractFromText(description)
        if (extracted.isEmpty()) return existing
        val merged = existing.toMutableList()
        for (candidate in extracted) {
            val duplicate = merged.any {
                CoordinatesUtils.isNearEqual(it.latitude, it.longitude, candidate.latitude, candidate.longitude)
            }
            if (!duplicate) {
                val formatted = if (candidate.formatKind == CoordinateFormatKind.LINK) {
                    CoordinatesUtils.format(candidate.latitude, candidate.longitude)
                } else {
                    candidate.rawText.ifBlank {
                        CoordinatesUtils.formatByKind(candidate.latitude, candidate.longitude, candidate.formatKind)
                    }
                }
                merged.add(
                    ReportLocation(
                        latitude = candidate.latitude,
                        longitude = candidate.longitude,
                        name = null,
                        formatKind = candidate.formatKind,
                        formattedText = formatted
                    )
                )
            }
        }
        return merged
    }

    private inline fun updateStateAndDirty(transform: (ReportEditorUiState) -> ReportEditorUiState) {
        _uiState.update { prev ->
            val next = transform(prev)
            val snap = initialSnapshot
            val dirty = if (snap == null) {
                false
            } else {
                next.title != snap.title ||
                    next.description != snap.description ||
                    next.selectedTypeId != snap.typeId ||
                    next.selectedSourceId != snap.sourceId ||
                    next.selectedPrimarySourceId != snap.primarySourceId ||
                    next.selectedClassificationId != snap.classificationId ||
                    next.selectedDate != snap.date ||
                    next.selectedTime != snap.time ||
                    next.locations != snap.locations ||
                    next.attachments != snap.attachments
            }
            next.copy(hasUnsavedChanges = dirty)
        }
    }
}
