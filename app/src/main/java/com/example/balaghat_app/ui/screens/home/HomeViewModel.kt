package com.example.balaghat_app.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.balaghat_app.domain.model.AppPreferences
import com.example.balaghat_app.domain.model.ReportClassification
import com.example.balaghat_app.domain.model.ReportPrimarySource
import com.example.balaghat_app.domain.model.ReportSource
import com.example.balaghat_app.domain.model.StatisticsData
import com.example.balaghat_app.domain.model.StatsPeriod
import com.example.balaghat_app.domain.repository.ClassificationRepository
import com.example.balaghat_app.domain.repository.PreferencesRepository
import com.example.balaghat_app.domain.repository.PrimarySourceRepository
import com.example.balaghat_app.domain.repository.ReportRepository
import com.example.balaghat_app.domain.repository.SourceRepository
import com.example.balaghat_app.domain.repository.TypeRepository
import com.example.balaghat_app.domain.util.StatisticsCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale
import javax.inject.Inject

data class HomeUiState(
    val selectedPeriod: StatsPeriod = StatsPeriod.MONTH,
    val customStartDate: LocalDate? = null,
    val customEndDate: LocalDate? = null,
    val periodRangeMillis: Pair<Long, Long> = 0L to 0L,
    val statistics: StatisticsData = StatisticsData(
        totalReports = 0,
        monthReports = 0,
        reportsWithoutLocation = 0,
        typeBreakdown = emptyList(),
        trendPoints = emptyList(),
        recentReports = emptyList()
    ),
    val preferences: AppPreferences = AppPreferences()
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    reportRepository: ReportRepository,
    typeRepository: TypeRepository,
    sourceRepository: SourceRepository,
    primarySourceRepository: PrimarySourceRepository,
    classificationRepository: ClassificationRepository,
    preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val _selectedPeriod = MutableStateFlow(StatsPeriod.MONTH)
    private val _customRange = MutableStateFlow<Pair<LocalDate?, LocalDate?>>(null to null)
    private val _refreshTick = MutableStateFlow(0L)
    private val _isRefreshing = MutableStateFlow(false)

    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    val uiState: StateFlow<HomeUiState> = combine(
        reportRepository.observeAllReports(),
        typeRepository.observeTypes(),
        sourceRepository.observeSources(),
        primarySourceRepository.observePrimarySources(),
        classificationRepository.observeClassifications(),
        preferencesRepository.preferences,
        _selectedPeriod,
        _customRange,
        _refreshTick
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val reports = values[0] as List<com.example.balaghat_app.domain.model.ReportWithDetails>
        @Suppress("UNCHECKED_CAST")
        val types = values[1] as List<com.example.balaghat_app.domain.model.ReportType>
        @Suppress("UNCHECKED_CAST")
        val sources = values[2] as List<ReportSource>
        @Suppress("UNCHECKED_CAST")
        val primarySources = values[3] as List<ReportPrimarySource>
        @Suppress("UNCHECKED_CAST")
        val classifications = values[4] as List<ReportClassification>
        val prefs = values[5] as AppPreferences
        val period = values[6] as StatsPeriod
        @Suppress("UNCHECKED_CAST")
        val customRange = values[7] as Pair<LocalDate?, LocalDate?>

        val today = LocalDate.now()
        val locale = Locale.forLanguageTag(prefs.language.tag)
        val periodRange = StatisticsCalculator.resolvePeriodRange(
            period = period,
            customStart = customRange.first,
            customEnd = customRange.second,
            today = today,
            weekStartDay = prefs.weekStartDay
        )
        val stats = StatisticsCalculator.calculate(
            allReports = reports,
            types = types,
            sources = sources,
            primarySources = primarySources,
            classifications = classifications,
            period = period,
            customStart = customRange.first,
            customEnd = customRange.second,
            today = today,
            weekStartDay = prefs.weekStartDay,
            locale = locale
        )
        HomeUiState(
            selectedPeriod = period,
            customStartDate = customRange.first,
            customEndDate = customRange.second,
            periodRangeMillis = periodRange,
            statistics = stats,
            preferences = prefs
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HomeUiState()
    )

    fun selectPeriod(period: StatsPeriod) {
        _selectedPeriod.value = period
    }

    fun setCustomRange(start: LocalDate, end: LocalDate) {
        _customRange.value = minOf(start, end) to maxOf(start, end)
        _selectedPeriod.value = StatsPeriod.CUSTOM
    }

    fun refresh() {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            _refreshTick.value = System.currentTimeMillis()
            delay(320L)
            _isRefreshing.value = false
        }
    }
}
