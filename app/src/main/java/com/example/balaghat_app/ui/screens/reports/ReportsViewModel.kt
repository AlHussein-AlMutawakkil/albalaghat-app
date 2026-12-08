package com.example.balaghat_app.ui.screens.reports

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.insertSeparators
import androidx.paging.map
import com.example.balaghat_app.data.export.ExcelImportManager
import com.example.balaghat_app.data.export.ExcelImportPreview
import com.example.balaghat_app.data.export.ExcelImportResult
import com.example.balaghat_app.data.export.ExportFormat
import com.example.balaghat_app.data.export.ReportExportManager
import com.example.balaghat_app.domain.model.AppPreferences
import com.example.balaghat_app.domain.model.ReportClassification
import com.example.balaghat_app.domain.model.ReportFilter
import com.example.balaghat_app.domain.model.ReportPrimarySource
import com.example.balaghat_app.domain.model.ReportSource
import com.example.balaghat_app.domain.model.ReportType
import com.example.balaghat_app.domain.model.ReportWithDetails
import com.example.balaghat_app.domain.repository.ClassificationRepository
import com.example.balaghat_app.domain.repository.PreferencesRepository
import com.example.balaghat_app.domain.repository.PrimarySourceRepository
import com.example.balaghat_app.domain.repository.ReportRepository
import com.example.balaghat_app.domain.repository.SourceRepository
import com.example.balaghat_app.domain.repository.TypeRepository
import com.example.balaghat_app.domain.util.DateTimeUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

sealed interface ReportListEntry {
    data class DateHeader(val date: LocalDate) : ReportListEntry
    data class ReportItem(val details: ReportWithDetails) : ReportListEntry
    data class Divider(val key: String) : ReportListEntry
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ReportsViewModel @Inject constructor(
    private val reportRepository: ReportRepository,
    typeRepository: TypeRepository,
    sourceRepository: SourceRepository,
    primarySourceRepository: PrimarySourceRepository,
    classificationRepository: ClassificationRepository,
    preferencesRepository: PreferencesRepository,
    private val exportManager: ReportExportManager,
    private val excelImportManager: ExcelImportManager
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _filter = MutableStateFlow(ReportFilter())
    val filter: StateFlow<ReportFilter> = _filter.asStateFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    private val _selectedReportIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedReportIds: StateFlow<Set<Long>> = _selectedReportIds.asStateFlow()

    val isSelectionMode: StateFlow<Boolean> = _selectedReportIds
        .map { it.isNotEmpty() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = false
        )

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

    val dayReports: StateFlow<List<ReportWithDetails>> = combine(
        _selectedDate,
        _filter
    ) { date, activeFilter ->
        date to activeFilter
    }.flatMapLatest { (date, activeFilter) ->
        reportRepository.observeReportsForDay(
            dayStartMillis = DateTimeUtils.startOfDayMillis(date),
            dayEndMillis = DateTimeUtils.endOfDayMillis(date),
            filter = activeFilter
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyList()
    )

    val filteredReportIds: StateFlow<List<Long>> = _filter
        .flatMapLatest { activeFilter ->
            if (!activeFilter.isActive) {
                flowOf(emptyList())
            } else {
                reportRepository.observeFilteredReports(activeFilter)
                    .map { list -> list.map { it.report.id } }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    fun getScopedReportIds(clickedReportId: Long): List<Long> {
        val candidateIds = if (_filter.value.isActive) {
            filteredReportIds.value
        } else {
            dayReports.value.map { it.report.id }
        }
        return if (clickedReportId in candidateIds) {
            candidateIds
        } else {
            listOf(clickedReportId)
        }
    }

    val pagedGroupedReports: Flow<PagingData<ReportListEntry>> = _filter
        .flatMapLatest { activeFilter ->
            reportRepository.observePagedFilteredReports(activeFilter)
        }
        .map { pagingData ->
            val mapped: PagingData<ReportListEntry> = pagingData.map { ReportListEntry.ReportItem(it) }
            mapped.insertSeparators { before, after ->
                val beforeItem = before as? ReportListEntry.ReportItem
                val afterItem = after as? ReportListEntry.ReportItem
                when {
                    afterItem == null -> beforeItem?.let {
                        ReportListEntry.Divider(
                            key = "div_${it.details.report.id}_end"
                        )
                    }
                    beforeItem == null -> ReportListEntry.DateHeader(
                        DateTimeUtils.toLocalDate(afterItem.details.report.reportDate)
                    )
                    else -> {
                        val beforeDate = DateTimeUtils.toLocalDate(beforeItem.details.report.reportDate)
                        val afterDate = DateTimeUtils.toLocalDate(afterItem.details.report.reportDate)
                        if (beforeDate != afterDate) {
                            ReportListEntry.DateHeader(afterDate)
                        } else {
                            ReportListEntry.Divider(
                                key = "div_${beforeItem.details.report.id}_${afterItem.details.report.id}"
                            )
                        }
                    }
                }
            }
        }
        .cachedIn(viewModelScope)

    private val calendarRangeStart = DateTimeUtils.startOfMonthMillis(YearMonth.now().minusMonths(24))
    private val calendarRangeEnd = DateTimeUtils.endOfMonthMillis(YearMonth.now().plusMonths(12))

    val dayCounts: StateFlow<Map<LocalDate, Int>> = _filter
        .flatMapLatest { activeFilter ->
            val effectiveStart = maxOf(
                calendarRangeStart,
                activeFilter.startDateMillis ?: calendarRangeStart
            )
            val effectiveEnd = minOf(
                calendarRangeEnd,
                activeFilter.endDateMillis ?: calendarRangeEnd
            )
            reportRepository.observeReportCountsByDay(
                rangeStartMillis = effectiveStart,
                rangeEndMillis = effectiveEnd,
                filter = activeFilter
            )
        }
        .map { millisMap ->
            millisMap.mapKeys { (dayStartMillis, _) ->
                DateTimeUtils.toLocalDate(dayStartMillis)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyMap()
        )

    fun selectTab(index: Int) {
        _selectedTab.value = index.coerceIn(0, 1)
        if (_selectedReportIds.value.isNotEmpty()) {
            _selectedReportIds.value = emptySet()
        }
    }

    fun startSelection(reportId: Long) {
        _selectedReportIds.value = _selectedReportIds.value + reportId
    }

    fun toggleReportSelection(reportId: Long) {
        val current = _selectedReportIds.value
        _selectedReportIds.value = if (reportId in current) current - reportId else current + reportId
    }

    fun selectAll(reportIds: Collection<Long>) {
        if (reportIds.isEmpty()) return
        _selectedReportIds.value = reportIds.toSet()
    }

    fun clearSelection() {
        _selectedReportIds.value = emptySet()
    }

    fun deleteSelectedReports(onDone: (Int) -> Unit = {}) {
        val ids = _selectedReportIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            reportRepository.deleteReports(ids)
            _selectedReportIds.value = emptySet()
            onDone(ids.size)
        }
    }

    fun changeTypeForSelected(typeId: Long?, onDone: (Int) -> Unit = {}) {
        applyBulkUpdate(onDone) { ids -> reportRepository.updateReportsType(ids, typeId) }
    }

    fun changeSourceForSelected(sourceId: Long?, onDone: (Int) -> Unit = {}) {
        applyBulkUpdate(onDone) { ids -> reportRepository.updateReportsSource(ids, sourceId) }
    }

    fun changePrimarySourceForSelected(primarySourceId: Long?, onDone: (Int) -> Unit = {}) {
        applyBulkUpdate(onDone) { ids ->
            reportRepository.updateReportsPrimarySource(ids, primarySourceId)
        }
    }

    fun changeClassificationForSelected(classificationId: Long?, onDone: (Int) -> Unit = {}) {
        applyBulkUpdate(onDone) { ids ->
            reportRepository.updateReportsClassification(ids, classificationId)
        }
    }

    private fun applyBulkUpdate(
        onDone: (Int) -> Unit,
        block: suspend (List<Long>) -> Unit
    ) {
        val ids = _selectedReportIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            block(ids)
            _selectedReportIds.value = emptySet()
            onDone(ids.size)
        }
    }

    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
    }

    fun updateFilter(newFilter: ReportFilter) {
        _filter.value = newFilter
    }

    fun updateSearchQuery(query: String) {
        _filter.value = _filter.value.copy(query = query)
    }

    fun clearFilter() {
        _filter.value = ReportFilter()
    }

    fun applyExternalFilter(newFilter: ReportFilter) {
        _filter.value = newFilter
        _selectedTab.value = 0
    }

    fun checkCanExport(
        onReady: () -> Unit,
        onEmpty: () -> Unit
    ) {
        if (_isExporting.value) return
        if (_selectedReportIds.value.isNotEmpty()) {
            onReady()
            return
        }
        viewModelScope.launch {
            val reports = reportRepository.observeFilteredReports(_filter.value).first()
            if (reports.isEmpty()) {
                onEmpty()
            } else {
                onReady()
            }
        }
    }

    fun exportFilteredReports(
        format: ExportFormat,
        destinationUri: Uri,
        untitledLabel: String,
        filterSummary: String?,
        onSuccess: (Int) -> Unit,
        onEmpty: () -> Unit,
        onError: () -> Unit
    ) {
        if (_isExporting.value) return
        viewModelScope.launch {
            val selectedIds = _selectedReportIds.value.toList()
            val reports = if (selectedIds.isNotEmpty()) {
                reportRepository.getReportsByIds(selectedIds)
            } else {
                reportRepository.observeFilteredReports(_filter.value).first()
            }
            if (reports.isEmpty()) {
                onEmpty()
                return@launch
            }
            _isExporting.value = true
            val result = runCatching {
                exportManager.export(
                    format = format,
                    reports = reports,
                    language = preferences.value.language,
                    untitledLabel = untitledLabel,
                    filterSummary = filterSummary,
                    destinationUri = destinationUri
                )
            }
            _isExporting.value = false
            result.onSuccess { count ->
                if (selectedIds.isNotEmpty()) {
                    _selectedReportIds.value = emptySet()
                }
                onSuccess(count)
            }.onFailure { onError() }
        }
    }

    fun inspectExcelImport(
        sourceUri: Uri,
        untitledLabel: String,
        onPreview: (ExcelImportPreview) -> Unit,
        onEmpty: () -> Unit,
        onError: () -> Unit
    ) {
        if (_isExporting.value) return
        viewModelScope.launch {
            _isExporting.value = true
            val result = runCatching {
                excelImportManager.inspectExcel(sourceUri, untitledLabel)
            }
            _isExporting.value = false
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
        if (_isExporting.value) return
        viewModelScope.launch {
            _isExporting.value = true
            val result = runCatching {
                excelImportManager.importParsedExcel(preview, skipDuplicates)
            }
            _isExporting.value = false
            result.onSuccess(onSuccess).onFailure { onError() }
        }
    }
}
