package com.example.balaghat_app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.balaghat_app.R
import com.example.balaghat_app.domain.util.DateTimeUtils
import com.example.balaghat_app.ui.theme.BalaghatDimens
import com.example.balaghat_app.ui.theme.BalaghatTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.util.Locale

@Composable
fun MonthlyCalendarGrid(
    displayedMonth: YearMonth,
    selectedDate: LocalDate?,
    weekStartDay: DayOfWeek,
    locale: Locale,
    onSelectDate: (LocalDate) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onTodayClick: () -> Unit,
    modifier: Modifier = Modifier,
    reportCountsByDate: Map<LocalDate, Int> = emptyMap(),
    showMonthHeader: Boolean = true
) {
    val today = remember { LocalDate.now() }
    val orderedDays = remember(weekStartDay) { DateTimeUtils.orderedDaysOfWeek(weekStartDay) }
    val cells = remember(displayedMonth, weekStartDay) {
        DateTimeUtils.buildMonthGrid(displayedMonth, weekStartDay)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (showMonthHeader) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onPreviousMonth) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                            contentDescription = null,
                            tint = BalaghatTheme.colors.primaryText
                        )
                    }
                    Text(
                        text = DateTimeUtils.formatMonthYear(displayedMonth, locale),
                        style = MaterialTheme.typography.titleMedium,
                        color = BalaghatTheme.colors.primaryText
                    )
                    IconButton(onClick = onNextMonth) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = null,
                            tint = BalaghatTheme.colors.primaryText
                        )
                    }
                }
                TextButton(onClick = onTodayClick) {
                    Text(
                        text = stringResource(R.string.action_today),
                        style = MaterialTheme.typography.labelLarge,
                        color = BalaghatTheme.colors.accent
                    )
                }
            }
        }

        // Weekday headers
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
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

        // 6-week borderless grid
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
        ) {
            for (week in 0 until 6) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (col in 0 until 7) {
                        val date = cells[week * 7 + col]
                        val isCurrentMonth = date.month == displayedMonth.month && date.year == displayedMonth.year
                        val isSelected = date == selectedDate
                        val isToday = date == today
                        val hasReports = (reportCountsByDate[date] ?: 0) > 0

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1.1f)
                                .clip(CircleShape)
                                .clickable { onSelectDate(date) },
                            contentAlignment = Alignment.Center
                        ) {
                            val circleModifier = when {
                                isSelected -> Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(BalaghatTheme.colors.accent)
                                isToday -> Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = 1.dp,
                                        color = BalaghatTheme.colors.accent,
                                        shape = CircleShape
                                    )
                                else -> Modifier.size(38.dp)
                            }

                            Box(
                                modifier = circleModifier,
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = date.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = when {
                                        isSelected -> BalaghatTheme.colors.onAccent
                                        !isCurrentMonth -> BalaghatTheme.colors.secondaryText
                                        else -> BalaghatTheme.colors.primaryText
                                    },
                                    modifier = Modifier.alpha(if (isCurrentMonth || isSelected) 1f else 0.45f)
                                )
                            }

                            if (hasReports) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 3.dp)
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) BalaghatTheme.colors.onAccent.copy(alpha = 0.85f)
                                            else BalaghatTheme.colors.secondaryText
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OneUiDatePickerSheet(
    initialDate: LocalDate,
    weekStartDay: DayOfWeek,
    locale: Locale,
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var displayedMonth by remember(initialDate) { mutableStateOf(YearMonth.from(initialDate)) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(
            topStart = BalaghatDimens.BottomSheetCornerRadius,
            topEnd = BalaghatDimens.BottomSheetCornerRadius
        ),
        containerColor = BalaghatTheme.colors.card
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = stringResource(R.string.label_pick_date),
                style = MaterialTheme.typography.titleMedium,
                color = BalaghatTheme.colors.primaryText,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
            MonthlyCalendarGrid(
                displayedMonth = displayedMonth,
                selectedDate = initialDate,
                weekStartDay = weekStartDay,
                locale = locale,
                onSelectDate = { date ->
                    onDateSelected(date)
                    onDismiss()
                },
                onPreviousMonth = { displayedMonth = displayedMonth.minusMonths(1) },
                onNextMonth = { displayedMonth = displayedMonth.plusMonths(1) },
                onTodayClick = {
                    val today = LocalDate.now()
                    displayedMonth = YearMonth.from(today)
                    onDateSelected(today)
                    onDismiss()
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OneUiTimePickerDialog(
    initialTime: LocalTime,
    onTimeSelected: (LocalTime) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberTimePickerState(
        initialHour = initialTime.hour,
        initialMinute = initialTime.minute,
        is24Hour = true
    )
    var useKeyboardInput by remember { mutableStateOf(false) }

    val pickerColors = TimePickerDefaults.colors(
        clockDialColor = BalaghatTheme.colors.background,
        selectorColor = BalaghatTheme.colors.accent,
        containerColor = BalaghatTheme.colors.card,
        clockDialSelectedContentColor = BalaghatTheme.colors.onAccent,
        clockDialUnselectedContentColor = BalaghatTheme.colors.primaryText,
        timeSelectorSelectedContainerColor = BalaghatTheme.colors.accent.copy(alpha = 0.14f),
        timeSelectorUnselectedContainerColor = BalaghatTheme.colors.background,
        timeSelectorSelectedContentColor = BalaghatTheme.colors.accent,
        timeSelectorUnselectedContentColor = BalaghatTheme.colors.primaryText
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = BalaghatTheme.colors.card,
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .widthIn(max = 360.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.label_pick_time),
                        style = MaterialTheme.typography.titleMedium,
                        color = BalaghatTheme.colors.primaryText
                    )
                    IconButton(onClick = { useKeyboardInput = !useKeyboardInput }) {
                        Icon(
                            imageVector = if (useKeyboardInput) Icons.Outlined.Schedule else Icons.Outlined.Keyboard,
                            contentDescription = stringResource(R.string.label_switch_time_input),
                            tint = BalaghatTheme.colors.primaryText
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Keep clock dial & 24h HH:MM fields in LTR so hour/minute order stays intuitive
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    if (useKeyboardInput) {
                        TimeInput(state = state, colors = pickerColors)
                    } else {
                        TimePicker(state = state, colors = pickerColors)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            color = BalaghatTheme.colors.secondaryText
                        )
                    }
                    TextButton(
                        onClick = {
                            onTimeSelected(LocalTime.of(state.hour, state.minute))
                            onDismiss()
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.action_confirm),
                            color = BalaghatTheme.colors.accent
                        )
                    }
                }
            }
        }
    }
}
