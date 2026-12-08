package com.example.balaghat_app.ui.screens.reports

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import com.example.balaghat_app.R
import com.example.balaghat_app.domain.model.ReportFilter
import com.example.balaghat_app.domain.model.ReportWithDetails
import com.example.balaghat_app.domain.model.UntitledDisplayMode
import com.example.balaghat_app.domain.util.DateTimeUtils
import com.example.balaghat_app.ui.components.MonthlyCalendarGrid
import com.example.balaghat_app.ui.components.OneUiDivider
import com.example.balaghat_app.ui.components.OneUiEmptyState
import com.example.balaghat_app.ui.theme.BalaghatTheme
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

private const val INITIAL_PAGER_INDEX = 1200
private const val DAY_PAGER_CENTER = 3650

/**
 * Daily Note-inspired list tab:
 * - Default (no active filter): displays only the selected day's reports under a clickable
 *   date header (`════ yyyy/MM/dd ════`) with horizontal dividers between reports.
 * - When filtering (`filter.isActive`): displays all matching reports across all dates,
 *   grouped by date headers (`════ yyyy/MM/dd ════`) and separated by horizontal dividers.
 */
@Composable
fun ReportsListsTab(
    selectedDate: LocalDate,
    dayReports: List<ReportWithDetails>,
    pagedGroupedReports: LazyPagingItems<ReportListEntry>,
    filter: ReportFilter,
    dayCounts: Map<LocalDate, Int>,
    weekStartDay: DayOfWeek,
    untitledDisplayMode: UntitledDisplayMode,
    locale: Locale,
    onSelectDate: (LocalDate) -> Unit,
    onOpenReport: (Long) -> Unit,
    selectedReportIds: Set<Long> = emptySet(),
    isSelectionMode: Boolean = false,
    onLongPressReport: (Long) -> Unit = {},
    onToggleReportSelection: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var isCalendarExpanded by rememberSaveable { mutableStateOf(false) }
    var pendingScrollDate by remember { mutableStateOf<LocalDate?>(null) }

    val baseMonth = remember { YearMonth.from(selectedDate) }
    val pagerState = rememberPagerState(
        initialPage = INITIAL_PAGER_INDEX,
        pageCount = { INITIAL_PAGER_INDEX * 2 + 1 }
    )
    val baseDay = remember { LocalDate.now() }
    val dayPagerState = rememberPagerState(
        initialPage = (DAY_PAGER_CENTER + java.time.temporal.ChronoUnit.DAYS.between(baseDay, selectedDate).toInt())
            .coerceIn(0, DAY_PAGER_CENTER * 2),
        pageCount = { DAY_PAGER_CENTER * 2 + 1 }
    )
    val filteredListState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val latestSelectedDate by rememberUpdatedState(selectedDate)
    val latestIsFilterMode by rememberUpdatedState(filter.isActive)

    val isFilterMode = filter.isActive

    LaunchedEffect(selectedDate) {
        val targetOffset = java.time.temporal.ChronoUnit.MONTHS.between(
            baseMonth,
            YearMonth.from(selectedDate)
        ).toInt()
        val targetPage = (INITIAL_PAGER_INDEX + targetOffset).coerceIn(0, INITIAL_PAGER_INDEX * 2)
        if (pagerState.currentPage != targetPage) {
            pagerState.scrollToPage(targetPage)
        }
        val dayOffset = java.time.temporal.ChronoUnit.DAYS.between(baseDay, selectedDate).toInt()
        val targetDayPage = (DAY_PAGER_CENTER + dayOffset).coerceIn(0, DAY_PAGER_CENTER * 2)
        if (dayPagerState.currentPage != targetDayPage) {
            dayPagerState.scrollToPage(targetDayPage)
        }
    }

    LaunchedEffect(dayPagerState) {
        snapshotFlow { dayPagerState.settledPage }.collect { page ->
            if (!latestIsFilterMode) {
                val pageDate = baseDay.plusDays((page - DAY_PAGER_CENTER).toLong())
                if (pageDate != latestSelectedDate) {
                    onSelectDate(pageDate)
                }
            }
        }
    }

    LaunchedEffect(
        pendingScrollDate,
        isFilterMode,
        pagedGroupedReports.itemCount,
        pagedGroupedReports.loadState.append
    ) {
        if (!isFilterMode) {
            pendingScrollDate = null
            return@LaunchedEffect
        }
        val target = pendingScrollDate ?: return@LaunchedEffect
        val snapshot = pagedGroupedReports.itemSnapshotList
        val targetIdx = snapshot.items.indexOfFirst {
            it is ReportListEntry.DateHeader && it.date == target
        }
        if (targetIdx >= 0) {
            filteredListState.animateScrollToItem(targetIdx)
            pendingScrollDate = null
        } else if ((dayCounts[target] ?: 0) > 0 &&
            pagedGroupedReports.loadState.append !is LoadState.Loading &&
            !pagedGroupedReports.loadState.append.endOfPaginationReached &&
            pagedGroupedReports.itemCount > 0
        ) {
            pagedGroupedReports[pagedGroupedReports.itemCount - 1]
        } else if (pagedGroupedReports.loadState.append.endOfPaginationReached ||
            (dayCounts[target] ?: 0) == 0
        ) {
            pendingScrollDate = null
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BalaghatTheme.colors.card)
            .animateContentSize()
    ) {
        if (!isFilterMode) {
            val headerDate = if (dayPagerState.isScrollInProgress) {
                baseDay.plusDays((dayPagerState.targetPage - DAY_PAGER_CENTER).toLong())
            } else {
                selectedDate
            }
            DateHeaderRow(
                date = headerDate,
                onClick = { isCalendarExpanded = !isCalendarExpanded }
            )
        }

        // Slide-down borderless monthly calendar with horizontal swipe & swipe-up collapse
        AnimatedVisibility(
            visible = isCalendarExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            var verticalDragAccumulated by remember { mutableFloatStateOf(0f) }
            val currentMonth = baseMonth.plusMonths((pagerState.currentPage - INITIAL_PAGER_INDEX).toLong())

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = { verticalDragAccumulated = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                verticalDragAccumulated += dragAmount
                                if (verticalDragAccumulated < -60f) {
                                    isCalendarExpanded = false
                                }
                            }
                        )
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = DateTimeUtils.formatMonthYear(currentMonth, locale),
                        style = MaterialTheme.typography.titleMedium,
                        color = BalaghatTheme.colors.primaryText
                    )
                    TextButton(
                        onClick = {
                            val today = LocalDate.now()
                            onSelectDate(today)
                            if (isFilterMode) {
                                pendingScrollDate = today
                            }
                            scope.launch {
                                val offset = java.time.temporal.ChronoUnit.MONTHS.between(
                                    baseMonth,
                                    YearMonth.from(today)
                                ).toInt()
                                pagerState.animateScrollToPage(
                                    (INITIAL_PAGER_INDEX + offset).coerceIn(0, INITIAL_PAGER_INDEX * 2)
                                )
                            }
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.action_today),
                            style = MaterialTheme.typography.labelLarge,
                            color = BalaghatTheme.colors.accent
                        )
                    }
                }

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxWidth()
                ) { page ->
                    val pageMonth = baseMonth.plusMonths((page - INITIAL_PAGER_INDEX).toLong())
                    MonthlyCalendarGrid(
                        displayedMonth = pageMonth,
                        selectedDate = selectedDate,
                        weekStartDay = weekStartDay,
                        locale = locale,
                        reportCountsByDate = dayCounts,
                        showMonthHeader = false,
                        onSelectDate = { date ->
                            onSelectDate(date)
                            if (isFilterMode) {
                                pendingScrollDate = date
                            }
                            isCalendarExpanded = false
                        },
                        onPreviousMonth = {},
                        onNextMonth = {},
                        onTodayClick = {}
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(thickness = 0.8.dp, color = BalaghatTheme.colors.divider)
            }
        }

        if (isFilterMode) {
            val isInitialLoading = pagedGroupedReports.loadState.refresh is LoadState.Loading &&
                pagedGroupedReports.itemCount == 0

            when {
                isInitialLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = BalaghatTheme.colors.accent)
                    }
                }

                pagedGroupedReports.itemCount == 0 -> {
                    DateHeaderRow(
                        date = selectedDate,
                        onClick = { isCalendarExpanded = !isCalendarExpanded }
                    )
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        OneUiEmptyState(
                            icon = Icons.Outlined.SearchOff,
                            message = stringResource(R.string.empty_reports_filter)
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        state = filteredListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 96.dp)
                    ) {
                        items(
                            count = pagedGroupedReports.itemCount,
                            key = pagedGroupedReports.itemKey { entry ->
                                when (entry) {
                                    is ReportListEntry.DateHeader -> "header_${entry.date}"
                                    is ReportListEntry.ReportItem -> "report_${entry.details.report.id}"
                                    is ReportListEntry.Divider -> entry.key
                                }
                            }
                        ) { index ->
                            when (val entry = pagedGroupedReports[index]) {
                                is ReportListEntry.DateHeader -> {
                                    DateHeaderRow(
                                        date = entry.date,
                                        onClick = { isCalendarExpanded = !isCalendarExpanded }
                                    )
                                }

                                is ReportListEntry.ReportItem -> {
                                    val reportId = entry.details.report.id
                                    DailyNoteReportItem(
                                        item = entry.details,
                                        showFullDate = false,
                                        untitledDisplayMode = untitledDisplayMode,
                                        isSelectionMode = isSelectionMode,
                                        isSelected = reportId in selectedReportIds,
                                        onLongClick = { onLongPressReport(reportId) },
                                        onClick = {
                                            if (isSelectionMode) {
                                                onToggleReportSelection(reportId)
                                            } else {
                                                onOpenReport(reportId)
                                            }
                                        }
                                    )
                                }

                                is ReportListEntry.Divider -> {
                                    OneUiDivider(inset = 24.dp)
                                }

                                null -> Unit
                            }
                        }
                    }
                }
            }
        } else {
            HorizontalPager(
                state = dayPagerState,
                userScrollEnabled = !isSelectionMode,
                beyondViewportPageCount = 1,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val pageDate = baseDay.plusDays((page - DAY_PAGER_CENTER).toLong())
                val pageHasReports = (dayCounts[pageDate] ?: 0) > 0
                when {
                    pageDate != selectedDate && !pageHasReports -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            OneUiEmptyState(
                                icon = Icons.Outlined.Description,
                                message = stringResource(R.string.empty_reports_day)
                            )
                        }
                    }

                    pageDate != selectedDate -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = BalaghatTheme.colors.accent)
                        }
                    }

                    dayReports.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            OneUiEmptyState(
                                icon = Icons.Outlined.Description,
                                message = stringResource(R.string.empty_reports_day)
                            )
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 4.dp, bottom = 96.dp)
                        ) {
                            itemsIndexed(
                                items = dayReports,
                                key = { _, item -> item.report.id }
                            ) { index, item ->
                                val reportId = item.report.id
                                DailyNoteReportItem(
                                    item = item,
                                    showFullDate = false,
                                    untitledDisplayMode = untitledDisplayMode,
                                    isSelectionMode = isSelectionMode,
                                    isSelected = reportId in selectedReportIds,
                                    onLongClick = { onLongPressReport(reportId) },
                                    onClick = {
                                        if (isSelectionMode) {
                                            onToggleReportSelection(reportId)
                                        } else {
                                            onOpenReport(reportId)
                                        }
                                    }
                                )
                                OneUiDivider(inset = 24.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DateHeaderRow(
    date: LocalDate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(top = 12.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.6.dp,
            color = BalaghatTheme.colors.divider
        )
        Text(
            text = DateTimeUtils.formatDate(date),
            style = MaterialTheme.typography.bodyMedium,
            color = BalaghatTheme.colors.secondaryText,
            modifier = Modifier.padding(horizontal = 14.dp)
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.6.dp,
            color = BalaghatTheme.colors.divider
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DailyNoteReportItem(
    item: ReportWithDetails,
    showFullDate: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    untitledDisplayMode: UntitledDisplayMode = UntitledDisplayMode.HIDE_TITLE,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    onLongClick: (() -> Unit)? = null
) {
    val untitledLabel = stringResource(R.string.untitled_report)
    val resolvedTitle = item.report.resolveTitle(
        untitledFallback = untitledLabel,
        mode = untitledDisplayMode
    )
    val parts = buildList {
        if (showFullDate) add(DateTimeUtils.formatDate(item.report.reportDate))
        item.type?.name?.let(::add)
        item.source?.name?.let(::add)
        item.primarySource?.name?.let(::add)
        item.classification?.name?.let(::add)
        add(DateTimeUtils.formatTime(item.report.reportDate))
    }
    val metaText = parts.joinToString(" · ")

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                if (isSelected) BalaghatTheme.colors.decorativeNavy.copy(alpha = 0.65f)
                else Color.Transparent
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isSelectionMode) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) BalaghatTheme.colors.accent
                        else Color.Transparent
                    )
                    .then(
                        if (!isSelected) {
                            Modifier.border(
                                width = 1.5.dp,
                                color = BalaghatTheme.colors.secondaryText,
                                shape = CircleShape
                            )
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        tint = BalaghatTheme.colors.onAccent,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (resolvedTitle != null) {
                    Text(
                        text = resolvedTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = BalaghatTheme.colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
                Text(
                    text = metaText,
                    style = MaterialTheme.typography.labelMedium,
                    color = BalaghatTheme.colors.secondaryText,
                    maxLines = 1
                )
            }
            if (item.report.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.report.description,
                    style = if (resolvedTitle != null) {
                        MaterialTheme.typography.bodyMedium
                    } else {
                        MaterialTheme.typography.bodyLarge
                    },
                    color = if (resolvedTitle != null) {
                        BalaghatTheme.colors.secondaryText
                    } else {
                        BalaghatTheme.colors.primaryText
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
