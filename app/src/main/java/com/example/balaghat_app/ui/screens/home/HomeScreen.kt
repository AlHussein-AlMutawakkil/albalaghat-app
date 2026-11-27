package com.example.balaghat_app.ui.screens.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.balaghat_app.R
import com.example.balaghat_app.domain.model.ReportFilter
import com.example.balaghat_app.domain.model.StatsPeriod
import com.example.balaghat_app.domain.util.DateTimeUtils
import com.example.balaghat_app.ui.components.OneUiCard
import com.example.balaghat_app.ui.components.OneUiCollapsibleHeader
import com.example.balaghat_app.ui.components.OneUiDatePickerSheet
import com.example.balaghat_app.ui.components.OneUiDivider
import com.example.balaghat_app.ui.components.OneUiEmptyState
import com.example.balaghat_app.ui.components.OneUiListRow
import com.example.balaghat_app.ui.components.OneUiTopBar
import com.example.balaghat_app.ui.theme.BalaghatDimens
import com.example.balaghat_app.ui.theme.BalaghatTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenReportsWithFilter: (ReportFilter) -> Unit,
    onOpenReportDetail: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()

    val listState = rememberLazyListState()
    val showCompactTitle by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 90 }
    }

    var showPeriodMenu by remember { mutableStateOf(false) }
    var showCustomRangeDialog by remember { mutableStateOf(false) }

    val locale = remember(uiState.preferences.language) {
        Locale.forLanguageTag(uiState.preferences.language.tag)
    }

    val periodLabel = when (uiState.selectedPeriod) {
        StatsPeriod.TODAY -> stringResource(R.string.period_today)
        StatsPeriod.WEEK -> stringResource(R.string.period_week)
        StatsPeriod.MONTH -> stringResource(R.string.period_month)
        StatsPeriod.YEAR -> stringResource(R.string.period_year)
        StatsPeriod.CUSTOM -> stringResource(R.string.period_custom)
    }

    Column(modifier = modifier.fillMaxSize()) {
        OneUiTopBar(
            title = stringResource(R.string.title_statistics),
            showTitle = showCompactTitle,
            actions = {
                if (showCompactTitle) {
                    PeriodFilterPill(
                        label = periodLabel,
                        expanded = showPeriodMenu,
                        onOpen = { showPeriodMenu = true },
                        onDismiss = { showPeriodMenu = false },
                        onSelectPeriod = { period ->
                            showPeriodMenu = false
                            if (period == StatsPeriod.CUSTOM) {
                                showCustomRangeDialog = true
                            } else {
                                viewModel.selectPeriod(period)
                            }
                        }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
            }
        )

        val pullToRefreshState = rememberPullToRefreshState()
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = viewModel::refresh,
            state = pullToRefreshState,
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = pullToRefreshState,
                    isRefreshing = isRefreshing,
                    containerColor = BalaghatTheme.colors.card,
                    color = BalaghatTheme.colors.accent,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            },
            modifier = Modifier.weight(1f)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    OneUiCollapsibleHeader(
                        title = stringResource(R.string.title_statistics),
                        listState = listState,
                        trailingContent = {
                            PeriodFilterPill(
                                label = periodLabel,
                                expanded = showPeriodMenu && !showCompactTitle,
                                onOpen = { showPeriodMenu = true },
                                onDismiss = { showPeriodMenu = false },
                                onSelectPeriod = { period ->
                                    showPeriodMenu = false
                                    if (period == StatsPeriod.CUSTOM) {
                                        showCustomRangeDialog = true
                                    } else {
                                        viewModel.selectPeriod(period)
                                    }
                                }
                            )
                        }
                    )
                }

                // 3 KPI summary cards: Total · This month · Without location
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max)
                            .padding(horizontal = BalaghatDimens.CardHorizontalMargin),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatNumberCard(
                            count = uiState.statistics.totalReports,
                            label = stringResource(R.string.stat_total_reports),
                            onClick = { onOpenReportsWithFilter(ReportFilter(showAllDates = true)) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        StatNumberCard(
                            count = uiState.statistics.monthReports,
                            label = stringResource(R.string.stat_month_reports),
                            onClick = {
                                val ym = YearMonth.now()
                                onOpenReportsWithFilter(
                                    ReportFilter(
                                        startDateMillis = DateTimeUtils.startOfMonthMillis(ym),
                                        endDateMillis = DateTimeUtils.endOfMonthMillis(ym)
                                    )
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        StatNumberCard(
                            count = uiState.statistics.reportsWithoutLocation,
                            label = stringResource(R.string.stat_without_location),
                            onClick = {
                                onOpenReportsWithFilter(ReportFilter(onlyWithoutLocation = true))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }

                // Pie chart by type
                item {
                    TypePieChartCard(
                        breakdown = uiState.statistics.typeBreakdown,
                        onTypeClick = { typeId ->
                            val (start, end) = uiState.periodRangeMillis
                            onOpenReportsWithFilter(
                                ReportFilter(
                                    typeId = typeId,
                                    startDateMillis = start,
                                    endDateMillis = end
                                )
                            )
                        }
                    )
                }

                // Bar chart by day/week/month
                item {
                    TrendBarChartCard(
                        points = uiState.statistics.trendPoints,
                        onBarClick = { point ->
                            onOpenReportsWithFilter(
                                ReportFilter(
                                    startDateMillis = point.startMillis,
                                    endDateMillis = point.endMillis
                                )
                            )
                        }
                    )
                }

                // Recent reports list
                item {
                    OneUiCard(contentPaddingVertical = 10.dp) {
                        Text(
                            text = stringResource(R.string.stat_recent_reports),
                            style = MaterialTheme.typography.titleMedium,
                            color = BalaghatTheme.colors.primaryText,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                        )
                        val recents = uiState.statistics.recentReports
                        if (recents.isEmpty()) {
                            OneUiEmptyState(
                                icon = Icons.Outlined.Description,
                                message = stringResource(R.string.empty_reports_all)
                            )
                        } else {
                            recents.forEachIndexed { index, item ->
                                OneUiListRow(
                                    title = item.report.title,
                                    subtitle = item.report.description.ifBlank { null },
                                    trailingText = "${item.type.name} · ${DateTimeUtils.formatDate(item.report.reportDate)}",
                                    leadingIcon = Icons.Outlined.Description,
                                    onClick = { onOpenReportDetail(item.report.id) }
                                )
                                if (index < recents.lastIndex) {
                                    OneUiDivider()
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCustomRangeDialog) {
        CustomPeriodDialog(
            initialStart = uiState.customStartDate ?: LocalDate.now().minusDays(29),
            initialEnd = uiState.customEndDate ?: LocalDate.now(),
            weekStartDay = uiState.preferences.weekStartDay,
            locale = locale,
            onApply = { start, end ->
                showCustomRangeDialog = false
                viewModel.setCustomRange(start, end)
            },
            onDismiss = { showCustomRangeDialog = false }
        )
    }
}

@Composable
private fun StatNumberCard(
    count: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(BalaghatDimens.CardCornerRadius))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(BalaghatDimens.CardCornerRadius),
        color = BalaghatTheme.colors.card,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = BalaghatTheme.colors.accent,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = BalaghatTheme.colors.secondaryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PeriodFilterPill(
    label: String,
    expanded: Boolean,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    onSelectPeriod: (StatsPeriod) -> Unit
) {
    Box {
        Surface(
            shape = CircleShape,
            color = BalaghatTheme.colors.card,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onOpen)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = BalaghatTheme.colors.primaryText
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowDown,
                    contentDescription = null,
                    tint = BalaghatTheme.colors.primaryText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismiss,
            containerColor = BalaghatTheme.colors.card
        ) {
            val items = listOf(
                StatsPeriod.TODAY to stringResource(R.string.period_today),
                StatsPeriod.WEEK to stringResource(R.string.period_week),
                StatsPeriod.MONTH to stringResource(R.string.period_month),
                StatsPeriod.YEAR to stringResource(R.string.period_year),
                StatsPeriod.CUSTOM to stringResource(R.string.period_custom)
            )
            items.forEach { (period, text) ->
                DropdownMenuItem(
                    text = { Text(text = text, color = BalaghatTheme.colors.primaryText) },
                    onClick = { onSelectPeriod(period) }
                )
            }
        }
    }
}

@Composable
private fun CustomPeriodDialog(
    initialStart: LocalDate,
    initialEnd: LocalDate,
    weekStartDay: DayOfWeek,
    locale: Locale,
    onApply: (LocalDate, LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    var start by remember { mutableStateOf(initialStart) }
    var end by remember { mutableStateOf(initialEnd) }
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BalaghatTheme.colors.card,
        title = {
            Text(
                text = stringResource(R.string.stat_custom_range_title),
                color = BalaghatTheme.colors.primaryText
            )
        },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = BalaghatTheme.colors.tabContainer,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { pickingStart = true }
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = stringResource(R.string.label_date_from),
                            style = MaterialTheme.typography.labelSmall,
                            color = BalaghatTheme.colors.secondaryText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = DateTimeUtils.formatDate(start),
                            style = MaterialTheme.typography.bodyMedium,
                            color = BalaghatTheme.colors.primaryText
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = BalaghatTheme.colors.tabContainer,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { pickingEnd = true }
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = stringResource(R.string.label_date_to),
                            style = MaterialTheme.typography.labelSmall,
                            color = BalaghatTheme.colors.secondaryText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = DateTimeUtils.formatDate(end),
                            style = MaterialTheme.typography.bodyMedium,
                            color = BalaghatTheme.colors.primaryText
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(start, end) }) {
                Text(text = stringResource(R.string.action_apply), color = BalaghatTheme.colors.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.action_cancel), color = BalaghatTheme.colors.secondaryText)
            }
        }
    )

    if (pickingStart) {
        OneUiDatePickerSheet(
            initialDate = start,
            weekStartDay = weekStartDay,
            locale = locale,
            onDateSelected = { start = it },
            onDismiss = { pickingStart = false }
        )
    }

    if (pickingEnd) {
        OneUiDatePickerSheet(
            initialDate = end,
            weekStartDay = weekStartDay,
            locale = locale,
            onDateSelected = { end = it },
            onDismiss = { pickingEnd = false }
        )
    }
}
