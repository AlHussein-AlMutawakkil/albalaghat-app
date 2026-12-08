package com.example.balaghat_app.ui.screens.detail

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.balaghat_app.data.storage.AttachmentStorageManager
import com.example.balaghat_app.domain.model.AppPreferences
import com.example.balaghat_app.domain.model.AutoCoordinateExtractionMode
import com.example.balaghat_app.domain.model.ReportLocation
import com.example.balaghat_app.domain.model.ReportWithDetails
import com.example.balaghat_app.domain.repository.PreferencesRepository
import com.example.balaghat_app.domain.repository.ReportRepository
import com.example.balaghat_app.domain.util.CoordinateFormatKind
import com.example.balaghat_app.domain.util.CoordinatesUtils
import com.example.balaghat_app.ui.navigation.BalaghatRoutes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

sealed interface ReportDetailUiState {
    data object Loading : ReportDetailUiState
    data class Content(
        val initialReportId: Long,
        val reportsById: Map<Long, ReportWithDetails>
    ) : ReportDetailUiState
}

@HiltViewModel
class ReportDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val reportRepository: ReportRepository,
    private val attachmentStorage: AttachmentStorageManager,
    preferencesRepository: PreferencesRepository
) : ViewModel() {

    val initialReportId: Long = savedStateHandle.get<Long>(BalaghatRoutes.ARG_REPORT_ID) ?: -1L

    val preferences: StateFlow<AppPreferences> = preferencesRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = AppPreferences()
        )

    val coordinateExtractionMode: StateFlow<AutoCoordinateExtractionMode> =
        preferencesRepository.preferences
            .map { it.coordinateExtractionMode }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = AutoCoordinateExtractionMode.SUGGEST_CONFIRM
            )

    val uiState: StateFlow<ReportDetailUiState> = reportRepository.observeAllReports()
        .map { reports ->
            ReportDetailUiState.Content(
                initialReportId = initialReportId,
                reportsById = reports.associateBy { it.report.id }
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = ReportDetailUiState.Loading
        )

    fun createContentUri(filePath: String): Uri? {
        val file = File(filePath)
        if (!file.exists()) return null
        return runCatching { attachmentStorage.createFileProviderUri(file) }.getOrNull()
    }

    fun resolveMimeType(filePath: String): String =
        attachmentStorage.resolveMimeType(filePath)

    fun formatAttachmentSize(sizeBytes: Long?): String? =
        attachmentStorage.formatFileSize(sizeBytes)

    fun addExtractedLocations(
        targetReportId: Long,
        newLocations: List<ReportLocation>,
        onResult: (addedCount: Int) -> Unit
    ) {
        if (targetReportId <= 0L || newLocations.isEmpty()) {
            onResult(0)
            return
        }
        viewModelScope.launch {
            val existing = reportRepository.getReportById(targetReportId)
            if (existing == null) {
                onResult(0)
                return@launch
            }
            val merged = existing.locations.toMutableList()
            var addedCount = 0
            for (candidate in newLocations) {
                val duplicate = merged.any {
                    CoordinatesUtils.isNearEqual(it.latitude, it.longitude, candidate.latitude, candidate.longitude)
                }
                if (duplicate) continue
                merged.add(candidate)
                addedCount++
            }
            if (addedCount > 0) {
                reportRepository.saveReport(
                    report = existing.report,
                    locations = merged,
                    attachments = existing.attachments
                )
            }
            onResult(addedCount)
        }
    }

    fun updateLocation(
        targetReportId: Long,
        index: Int,
        latitude: Double,
        longitude: Double,
        name: String?,
        formatKind: CoordinateFormatKind,
        formattedText: String,
        onDone: () -> Unit = {}
    ) {
        if (targetReportId <= 0L || index < 0) return
        viewModelScope.launch {
            val existing = reportRepository.getReportById(targetReportId) ?: return@launch
            if (index !in existing.locations.indices) return@launch
            val resolvedText = formattedText.trim().takeIf { it.isNotEmpty() }
                ?: CoordinatesUtils.formatByKind(latitude, longitude, formatKind)
            val updatedLocations = existing.locations.mapIndexed { i, loc ->
                if (i == index) {
                    loc.copy(
                        latitude = latitude,
                        longitude = longitude,
                        name = name,
                        formatKind = formatKind,
                        formattedText = resolvedText
                    )
                } else {
                    loc
                }
            }
            reportRepository.saveReport(
                report = existing.report,
                locations = updatedLocations,
                attachments = existing.attachments
            )
            onDone()
        }
    }

    fun deleteReport(targetReportId: Long, onDeleted: () -> Unit) {
        if (targetReportId <= 0L) return
        viewModelScope.launch {
            reportRepository.deleteReport(targetReportId)
            onDeleted()
        }
    }
}
