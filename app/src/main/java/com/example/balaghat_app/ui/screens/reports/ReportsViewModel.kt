package com.example.balaghat_app.ui.screens.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.example.balaghat_app.data.location.LocationHelper
import com.example.balaghat_app.domain.model.AppPreferences
import com.example.balaghat_app.domain.model.ReportFilter
import com.example.balaghat_app.domain.model.ReportType
import com.example.balaghat_app.domain.model.ReportWithDetails
import com.example.balaghat_app.domain.repository.PreferencesRepository
import com.example.balaghat_app.domain.repository.ReportRepository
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
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.osmdroid.util.GeoPoint
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ReportsViewModel @Inject constructor(
    private val reportRepository: ReportRepository,
    typeRepository: TypeRepository,
    preferencesRepository: PreferencesRepository,
    private val locationHelper: LocationHelper
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _filter = MutableStateFlow(ReportFilter())
    val filter: StateFlow<ReportFilter> = _filter.asStateFlow()

    val types: StateFlow<List<ReportType>> = typeRepository.observeTypes()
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

    val pagedFilteredReports: Flow<PagingData<ReportWithDetails>> = _filter
        .flatMapLatest { activeFilter ->
            reportRepository.observePagedFilteredReports(activeFilter)
        }
        .cachedIn(viewModelScope)

    val mapReportsWithLocations: StateFlow<List<ReportWithDetails>> = _filter
        .flatMapLatest { activeFilter ->
            reportRepository.observeFilteredReports(
                activeFilter.copy(onlyWithoutLocation = false)
            )
        }
        .map { list -> list.filter { it.locations.isNotEmpty() } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    val reportsWithoutLocationCount: StateFlow<Int> = reportRepository
        .observeReportsWithoutLocationCount()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = 0
        )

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
        _selectedTab.value = index.coerceIn(0, 2)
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

    fun hasLocationPermission(): Boolean = locationHelper.hasLocationPermission()

    fun fetchCurrentPoint(onResult: (GeoPoint?) -> Unit) {
        viewModelScope.launch {
            val coords = locationHelper.getCurrentCoordinates()
            onResult(coords?.let { GeoPoint(it.latitude, it.longitude) })
        }
    }
}
