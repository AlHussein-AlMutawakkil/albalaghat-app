package com.example.balaghat_app.ui.screens.reports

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import com.example.balaghat_app.R
import com.example.balaghat_app.domain.model.ReportFilter
import com.example.balaghat_app.domain.model.ReportType
import com.example.balaghat_app.domain.util.DateTimeUtils
import com.example.balaghat_app.ui.components.OneUiCapsuleTabs
import com.example.balaghat_app.ui.components.OneUiTopBar
import com.example.balaghat_app.ui.theme.BalaghatTheme
import java.time.LocalDate
import java.util.Locale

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
    val pagedFilteredReports = viewModel.pagedFilteredReports.collectAsLazyPagingItems()
    val mapReports by viewModel.mapReportsWithLocations.collectAsStateWithLifecycle()
    val reportsWithoutLocationCount by viewModel.reportsWithoutLocationCount.collectAsStateWithLifecycle()
    val dayCounts by viewModel.dayCounts.collectAsStateWithLifecycle()
    val types by viewModel.types.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()

    var showSearchFilterSheet by remember { mutableStateOf(false) }

    val locale = remember(preferences.language) {
        Locale.forLanguageTag(preferences.language.tag)
    }

    val tabTitles = listOf(
        stringResource(R.string.tab_lists),
        stringResource(R.string.tab_calendar),
        stringResource(R.string.tab_map)
    )

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        OneUiTopBar(
            title = stringResource(R.string.title_reports),
            showMenu = true,
            onMenuClick = onOpenSettings,
            centerTitle = true,
            actions = {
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

        OneUiCapsuleTabs(
            tabs = tabTitles,
            selectedIndex = selectedTab,
            onSelectTab = viewModel::selectTab
        )

        if (filter.isActive) {
            ActiveFilterBar(
                filter = filter,
                types = types,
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
                        pagedFilteredReports = pagedFilteredReports,
                        filter = filter,
                        dayCounts = dayCounts,
                        weekStartDay = preferences.weekStartDay,
                        locale = locale,
                        onSelectDate = viewModel::selectDate,
                        onOpenReport = onOpenReport
                    )
                }

                1 -> {
                    ReportsCalendarTab(
                        selectedDate = selectedDate,
                        dayReports = dayReports,
                        dayCounts = dayCounts,
                        weekStartDay = preferences.weekStartDay,
                        locale = locale,
                        onSelectDate = viewModel::selectDate,
                        onOpenReport = onOpenReport,
                        onCreateReportForDate = onCreateReportForDate
                    )
                }

                else -> {
                    ReportsMapTab(
                        reportsWithLocations = mapReports,
                        reportsWithoutLocationCount = reportsWithoutLocationCount,
                        hasLocationPermission = viewModel.hasLocationPermission(),
                        onRequestMyLocation = viewModel::fetchCurrentPoint,
                        onOpenReport = onOpenReport,
                        onViewReportsWithoutLocation = {
                            viewModel.applyExternalFilter(ReportFilter(onlyWithoutLocation = true))
                        }
                    )
                }
            }
        }
    }

    if (showSearchFilterSheet) {
        ReportsSearchFilterSheet(
            currentFilter = filter,
            types = types,
            weekStartDay = preferences.weekStartDay,
            locale = locale,
            onApply = viewModel::updateFilter,
            onDismiss = { showSearchFilterSheet = false }
        )
    }
}

@Composable
private fun ActiveFilterBar(
    filter: ReportFilter,
    types: List<ReportType>,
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
        filter.typeId?.let { id ->
            types.firstOrNull { it.id == id }?.let { type ->
                ActiveFilterTag(text = type.name, onClick = onOpenFilter)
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
        if (filter.showAllDates && !filter.onlyWithoutLocation && filter.query.isBlank() && filter.typeId == null && filter.startDateMillis == null) {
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
