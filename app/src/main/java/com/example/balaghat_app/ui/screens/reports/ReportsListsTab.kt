package com.example.balaghat_app.ui.screens.reports

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import com.example.balaghat_app.R
import com.example.balaghat_app.domain.model.ReportFilter
import com.example.balaghat_app.domain.model.ReportWithDetails
import com.example.balaghat_app.domain.util.DateTimeUtils
import com.example.balaghat_app.ui.components.MonthlyCalendarGrid
import com.example.balaghat_app.ui.components.OneUiEmptyState
import com.example.balaghat_app.ui.theme.BalaghatTheme
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

private const val INITIAL_PAGER_INDEX = 1200

/**
 * Daily Note-inspired list tab (Screenshots 1 & 4):
 * clean pure white surface, centered date between two thin gray lines,
 * top-corner `...` button for search/filter, and sliding swipeable monthly calendar.
 */
@Composable
fun ReportsListsTab(
    selectedDate: LocalDate,
    dayReports: List<ReportWithDetails>,
    pagedFilteredReports: LazyPagingItems<ReportWithDetails>,
    filter: ReportFilter,
    dayCounts: Map<LocalDate, Int>,
    weekStartDay: DayOfWeek,
    locale: Locale,
    onSelectDate: (LocalDate) -> Unit,
    onOpenSearchFilter: () -> Unit,
    onOpenReport: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var isCalendarExpanded by rememberSaveable { mutableStateOf(false) }
    val baseMonth = remember { YearMonth.from(selectedDate) }
    val pagerState = rememberPagerState(
        initialPage = INITIAL_PAGER_INDEX,
        pageCount = { INITIAL_PAGER_INDEX * 2 + 1 }
    )
    val scope = rememberCoroutineScope()

    LaunchedEffect(selectedDate) {
        val targetOffset = java.time.temporal.ChronoUnit.MONTHS.between(
            baseMonth,
            YearMonth.from(selectedDate)
        ).toInt()
        val targetPage = (INITIAL_PAGER_INDEX + targetOffset).coerceIn(0, INITIAL_PAGER_INDEX * 2)
        if (pagerState.currentPage != targetPage) {
            pagerState.scrollToPage(targetPage)
        }
    }

    val isGlobalFilterMode = filter.isGlobalList

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BalaghatTheme.colors.card)
            .animateContentSize()
    ) {
        // Corner three-dots menu (top-left in RTL)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                IconButton(onClick = onOpenSearchFilter) {
                    Icon(
                        imageVector = Icons.Outlined.MoreHoriz,
                        contentDescription = stringResource(R.string.label_search_and_filter),
                        tint = BalaghatTheme.colors.secondaryText
                    )
                }
                if (filter.isActive) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 10.dp, end = 10.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(BalaghatTheme.colors.accent)
                    )
                }
            }
        }

        // Centered date between two hairline gray lines (Screenshots 1 & 4)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { isCalendarExpanded = !isCalendarExpanded }
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                thickness = 0.8.dp,
                color = BalaghatTheme.colors.divider
            )
            Text(
                text = DateTimeUtils.formatDate(selectedDate),
                style = MaterialTheme.typography.bodyMedium,
                color = BalaghatTheme.colors.secondaryText,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                thickness = 0.8.dp,
                color = BalaghatTheme.colors.divider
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

        // Report items on clean borderless background
        if (isGlobalFilterMode) {
            if (pagedFilteredReports.itemCount == 0) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    OneUiEmptyState(
                        icon = Icons.Outlined.SearchOff,
                        message = stringResource(R.string.empty_reports_filter)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp)
                ) {
                    items(
                        count = pagedFilteredReports.itemCount,
                        key = pagedFilteredReports.itemKey { it.report.id }
                    ) { index ->
                        val item = pagedFilteredReports[index] ?: return@items
                        DailyNoteReportItem(
                            item = item,
                            showFullDate = true,
                            onClick = { onOpenReport(item.report.id) }
                        )
                    }
                }
            }
        } else if (dayReports.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                OneUiEmptyState(
                    icon = Icons.Outlined.Description,
                    message = stringResource(R.string.empty_reports_day)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp)
            ) {
                items(
                    items = dayReports,
                    key = { it.report.id }
                ) { item ->
                    DailyNoteReportItem(
                        item = item,
                        showFullDate = false,
                        onClick = { onOpenReport(item.report.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun DailyNoteReportItem(
    item: ReportWithDetails,
    showFullDate: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = item.report.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = BalaghatTheme.colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(12.dp))
            val datePrefix = if (showFullDate) {
                "${DateTimeUtils.formatDate(item.report.reportDate)} · "
            } else {
                ""
            }
            Text(
                text = "$datePrefix${item.type.name} · ${DateTimeUtils.formatTime(item.report.reportDate)}",
                style = MaterialTheme.typography.labelMedium,
                color = BalaghatTheme.colors.secondaryText,
                maxLines = 1
            )
        }
        if (item.report.description.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = item.report.description,
                style = MaterialTheme.typography.bodyMedium,
                color = BalaghatTheme.colors.secondaryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
