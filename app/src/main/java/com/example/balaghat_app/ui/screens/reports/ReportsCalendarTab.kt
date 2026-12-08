package com.example.balaghat_app.ui.screens.reports

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.balaghat_app.R
import com.example.balaghat_app.domain.model.ReportWithDetails
import com.example.balaghat_app.domain.model.UntitledDisplayMode
import com.example.balaghat_app.domain.util.DateTimeUtils
import com.example.balaghat_app.ui.components.OneUiDivider
import com.example.balaghat_app.ui.components.OneUiEmptyState
import com.example.balaghat_app.ui.theme.BalaghatDimens
import com.example.balaghat_app.ui.theme.BalaghatTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

/**
 * Day One-inspired vertically scrolling multi-month calendar (Screenshot 3)
 * rendered in Samsung One UI monochrome light/dark colors.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ReportsCalendarTab(
    selectedDate: LocalDate,
    dayReports: List<ReportWithDetails>,
    dayCounts: Map<LocalDate, Int>,
    weekStartDay: DayOfWeek,
    untitledDisplayMode: UntitledDisplayMode,
    locale: Locale,
    onSelectDate: (LocalDate) -> Unit,
    onOpenReport: (Long) -> Unit,
    onCreateReportForDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = remember { LocalDate.now() }
    val months = remember {
        val current = YearMonth.now()
        (-24..12).map { offset -> current.plusMonths(offset.toLong()) }
    }
    val initialMonthIndex = remember(selectedDate) {
        val target = YearMonth.from(selectedDate)
        months.indexOf(target).takeIf { it >= 0 } ?: 24
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialMonthIndex)
    val orderedDays = remember(weekStartDay) { DateTimeUtils.orderedDaysOfWeek(weekStartDay) }

    var sheetDate by remember { mutableStateOf<LocalDate?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BalaghatTheme.colors.background)
    ) {
        // Persistent weekday header row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            orderedDays.forEach { day ->
                Text(
                    text = DateTimeUtils.dayShortName(day, locale),
                    style = MaterialTheme.typography.labelMedium,
                    color = BalaghatTheme.colors.secondaryText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp).let {
                PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 96.dp)
            },
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            items(
                items = months,
                key = { it.toString() }
            ) { yearMonth ->
                ContinuousMonthSection(
                    yearMonth = yearMonth,
                    selectedDate = selectedDate,
                    today = today,
                    weekStartDay = weekStartDay,
                    locale = locale,
                    dayCounts = dayCounts,
                    onTapDate = { date ->
                        onSelectDate(date)
                        sheetDate = date
                    },
                    onLongPressEmptyDate = { date ->
                        onSelectDate(date)
                        onCreateReportForDate(date)
                    }
                )
            }
        }
    }

    if (sheetDate != null) {
        val activeSheetDate = sheetDate!!
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { sheetDate = null },
            sheetState = sheetState,
            shape = RoundedCornerShape(
                topStart = BalaghatDimens.BottomSheetCornerRadius,
                topEnd = BalaghatDimens.BottomSheetCornerRadius
            ),
            containerColor = BalaghatTheme.colors.card,
            tonalElevation = 0.dp,
            scrimColor = Color.Black.copy(alpha = if (BalaghatTheme.colors.isDark) 0.72f else 0.36f),
            dragHandle = {
                BottomSheetDefaults.DragHandle(color = BalaghatTheme.colors.divider)
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = DateTimeUtils.formatDate(activeSheetDate),
                        style = MaterialTheme.typography.titleMedium,
                        color = BalaghatTheme.colors.primaryText
                    )
                    Button(
                        onClick = {
                            sheetDate = null
                            onCreateReportForDate(activeSheetDate)
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BalaghatTheme.colors.accent,
                            contentColor = BalaghatTheme.colors.onAccent
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_add_report),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                OneUiDivider()

                if (dayReports.isEmpty()) {
                    OneUiEmptyState(
                        icon = Icons.Outlined.Description,
                        message = stringResource(R.string.empty_reports_day)
                    )
                } else {
                    dayReports.forEachIndexed { index, item ->
                        DailyNoteReportItem(
                            item = item,
                            showFullDate = false,
                            untitledDisplayMode = untitledDisplayMode,
                            onClick = {
                                sheetDate = null
                                onOpenReport(item.report.id)
                            }
                        )
                        if (index < dayReports.lastIndex) {
                            OneUiDivider()
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ContinuousMonthSection(
    yearMonth: YearMonth,
    selectedDate: LocalDate,
    today: LocalDate,
    weekStartDay: DayOfWeek,
    locale: Locale,
    dayCounts: Map<LocalDate, Int>,
    onTapDate: (LocalDate) -> Unit,
    onLongPressEmptyDate: (LocalDate) -> Unit
) {
    val firstDay = yearMonth.atDay(1)
    val leadingEmpty = ((firstDay.dayOfWeek.value - weekStartDay.value) + 7) % 7
    val totalDays = yearMonth.lengthOfMonth()
    val totalSlots = leadingEmpty + totalDays
    val rowCount = (totalSlots + 6) / 7

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = DateTimeUtils.formatMonthYear(yearMonth, locale),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = BalaghatTheme.colors.primaryText,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
        )

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (week in 0 until rowCount) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (col in 0 until 7) {
                        val slot = week * 7 + col
                        val dayNum = slot - leadingEmpty + 1
                        if (dayNum < 1 || dayNum > totalDays) {
                            Spacer(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(0.92f)
                            )
                        } else {
                            val date = yearMonth.atDay(dayNum)
                            val count = dayCounts[date] ?: 0
                            val isSelected = date == selectedDate
                            val isToday = date == today

                            val cellShape = RoundedCornerShape(10.dp)
                            val todayBorder = if (isToday) {
                                Modifier.border(
                                    width = 1.2.dp,
                                    color = BalaghatTheme.colors.primaryText,
                                    shape = cellShape
                                )
                            } else {
                                Modifier
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(0.92f)
                                    .clip(cellShape)
                                    .background(BalaghatTheme.colors.card)
                                    .then(todayBorder)
                                    .combinedClickable(
                                        onClick = { onTapDate(date) },
                                        onLongClick = {
                                            if (count == 0) {
                                                onLongPressEmptyDate(date)
                                            }
                                        }
                                    )
                                    .padding(vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) BalaghatTheme.colors.accent
                                                else androidx.compose.ui.graphics.Color.Transparent
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = dayNum.toString(),
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Normal
                                            ),
                                            color = if (isSelected) {
                                                BalaghatTheme.colors.onAccent
                                            } else {
                                                BalaghatTheme.colors.primaryText
                                            }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(3.dp))

                                    if (count > 0) {
                                        Box(
                                            modifier = Modifier
                                                .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
                                                .height(18.dp)
                                                .clip(CircleShape)
                                                .background(BalaghatTheme.colors.accent)
                                                .padding(horizontal = 4.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = count.toString(),
                                                fontSize = 10.sp,
                                                lineHeight = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = BalaghatTheme.colors.onAccent
                                            )
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.height(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
