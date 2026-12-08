package com.example.balaghat_app.ui.screens.reports

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import com.example.balaghat_app.R
import com.example.balaghat_app.domain.model.ReportClassification
import com.example.balaghat_app.domain.model.ReportFilter
import com.example.balaghat_app.domain.model.ReportPrimarySource
import com.example.balaghat_app.domain.model.ReportSource
import com.example.balaghat_app.domain.model.ReportType
import com.example.balaghat_app.domain.util.DateTimeUtils
import com.example.balaghat_app.ui.components.OneUiDatePickerSheet
import com.example.balaghat_app.ui.components.OneUiDivider
import com.example.balaghat_app.ui.components.OneUiListRow
import com.example.balaghat_app.ui.components.OneUiSwitch
import com.example.balaghat_app.ui.theme.BalaghatDimens
import com.example.balaghat_app.ui.theme.BalaghatTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReportsSearchFilterSheet(
    currentFilter: ReportFilter,
    types: List<ReportType>,
    sources: List<ReportSource>,
    primarySources: List<ReportPrimarySource>,
    classifications: List<ReportClassification>,
    weekStartDay: DayOfWeek,
    locale: Locale,
    onApply: (ReportFilter) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember(currentFilter) { mutableStateOf(currentFilter.query) }
    var selectedTypeIds by remember(currentFilter) { mutableStateOf(currentFilter.typeIds) }
    var selectedSourceIds by remember(currentFilter) { mutableStateOf(currentFilter.sourceIds) }
    var selectedPrimarySourceIds by remember(currentFilter) {
        mutableStateOf(currentFilter.primarySourceIds)
    }
    var selectedClassificationIds by remember(currentFilter) {
        mutableStateOf(currentFilter.classificationIds)
    }
    var startDate by remember(currentFilter) {
        mutableStateOf(currentFilter.startDateMillis?.let { DateTimeUtils.toLocalDate(it) })
    }
    var endDate by remember(currentFilter) {
        mutableStateOf(currentFilter.endDateMillis?.let { DateTimeUtils.toLocalDate(it) })
    }
    var onlyWithoutLocation by remember(currentFilter) {
        mutableStateOf(currentFilter.onlyWithoutLocation)
    }
    var pickingStartDate by remember { mutableStateOf(false) }
    var pickingEndDate by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.label_search_and_filter),
                    style = MaterialTheme.typography.titleMedium,
                    color = BalaghatTheme.colors.primaryText
                )
                TextButton(
                    onClick = {
                        query = ""
                        selectedTypeIds = emptySet()
                        selectedSourceIds = emptySet()
                        selectedPrimarySourceIds = emptySet()
                        selectedClassificationIds = emptySet()
                        startDate = null
                        endDate = null
                        onlyWithoutLocation = false
                        onApply(ReportFilter())
                        onDismiss()
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_clear_filter),
                        color = BalaghatTheme.colors.accent
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                shape = CircleShape,
                placeholder = {
                    Text(
                        text = stringResource(R.string.hint_search_reports),
                        color = BalaghatTheme.colors.secondaryText
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = BalaghatTheme.colors.secondaryText
                    )
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = null,
                                tint = BalaghatTheme.colors.secondaryText
                            )
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BalaghatTheme.colors.accent,
                    unfocusedBorderColor = if (BalaghatTheme.colors.isDark) BalaghatTheme.colors.divider else Color.Transparent,
                    focusedContainerColor = BalaghatTheme.colors.tabContainer,
                    unfocusedContainerColor = BalaghatTheme.colors.tabContainer,
                    cursorColor = BalaghatTheme.colors.accent,
                    focusedTextColor = BalaghatTheme.colors.primaryText,
                    unfocusedTextColor = BalaghatTheme.colors.primaryText
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (types.isNotEmpty()) {
                FilterChipSection(
                    title = stringResource(R.string.label_filter_by_type),
                    allLabel = stringResource(R.string.label_filter_all_types),
                    items = types.map { it.id to it.name },
                    selectedIds = selectedTypeIds,
                    onToggle = { selectedTypeIds = toggleFilterId(selectedTypeIds, it) }
                )
            }

            if (sources.isNotEmpty()) {
                FilterChipSection(
                    title = stringResource(R.string.label_filter_by_source),
                    allLabel = stringResource(R.string.label_filter_all_types),
                    items = sources.map { it.id to it.name },
                    selectedIds = selectedSourceIds,
                    onToggle = { selectedSourceIds = toggleFilterId(selectedSourceIds, it) }
                )
            }

            if (primarySources.isNotEmpty()) {
                FilterChipSection(
                    title = stringResource(R.string.label_filter_by_primary_source),
                    allLabel = stringResource(R.string.label_filter_all_types),
                    items = primarySources.map { it.id to it.name },
                    selectedIds = selectedPrimarySourceIds,
                    onToggle = {
                        selectedPrimarySourceIds = toggleFilterId(selectedPrimarySourceIds, it)
                    }
                )
            }

            if (classifications.isNotEmpty()) {
                FilterChipSection(
                    title = stringResource(R.string.label_filter_by_classification),
                    allLabel = stringResource(R.string.label_filter_all_types),
                    items = classifications.map { it.id to it.name },
                    selectedIds = selectedClassificationIds,
                    onToggle = {
                        selectedClassificationIds = toggleFilterId(selectedClassificationIds, it)
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            OneUiDivider(inset = 0.dp)
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.label_filter_date_range),
                style = MaterialTheme.typography.labelLarge,
                color = BalaghatTheme.colors.secondaryText
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = BalaghatTheme.colors.tabContainer,
                    border = if (BalaghatTheme.colors.isDark) {
                        BorderStroke(0.8.dp, BalaghatTheme.colors.divider)
                    } else null,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { pickingStartDate = true }
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text(
                            text = stringResource(R.string.label_date_from),
                            style = MaterialTheme.typography.labelSmall,
                            color = BalaghatTheme.colors.secondaryText
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = startDate?.let { DateTimeUtils.formatDate(it) }
                                ?: stringResource(R.string.label_all_dates),
                            style = MaterialTheme.typography.bodyMedium,
                            color = BalaghatTheme.colors.primaryText
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = BalaghatTheme.colors.tabContainer,
                    border = if (BalaghatTheme.colors.isDark) {
                        BorderStroke(0.8.dp, BalaghatTheme.colors.divider)
                    } else null,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { pickingEndDate = true }
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text(
                            text = stringResource(R.string.label_date_to),
                            style = MaterialTheme.typography.labelSmall,
                            color = BalaghatTheme.colors.secondaryText
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = endDate?.let { DateTimeUtils.formatDate(it) }
                                ?: stringResource(R.string.label_all_dates),
                            style = MaterialTheme.typography.bodyMedium,
                            color = BalaghatTheme.colors.primaryText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = BalaghatTheme.colors.tabContainer,
                border = if (BalaghatTheme.colors.isDark) {
                    BorderStroke(0.8.dp, BalaghatTheme.colors.divider)
                } else null,
                modifier = Modifier.fillMaxWidth()
            ) {
                OneUiListRow(
                    title = stringResource(R.string.label_without_location_only),
                    showChevron = false,
                    onClick = { onlyWithoutLocation = !onlyWithoutLocation },
                    trailingContent = {
                        OneUiSwitch(
                            checked = onlyWithoutLocation,
                            onCheckedChange = { onlyWithoutLocation = it }
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = {
                    val normalizedStart = startDate
                    val normalizedEnd = endDate
                    val finalStart = if (normalizedStart != null && normalizedEnd != null && normalizedStart > normalizedEnd) {
                        normalizedEnd
                    } else {
                        normalizedStart
                    }
                    val finalEnd = if (normalizedStart != null && normalizedEnd != null && normalizedStart > normalizedEnd) {
                        normalizedStart
                    } else {
                        normalizedEnd
                    }
                    onApply(
                        currentFilter.copy(
                            query = query.trim(),
                            typeIds = selectedTypeIds,
                            sourceIds = selectedSourceIds,
                            primarySourceIds = selectedPrimarySourceIds,
                            classificationIds = selectedClassificationIds,
                            startDateMillis = finalStart?.let { DateTimeUtils.startOfDayMillis(it) },
                            endDateMillis = finalEnd?.let { DateTimeUtils.endOfDayMillis(it) },
                            onlyWithoutLocation = onlyWithoutLocation
                        )
                    )
                    onDismiss()
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BalaghatTheme.colors.accent,
                    contentColor = BalaghatTheme.colors.onAccent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(
                    text = stringResource(R.string.action_apply),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }

    if (pickingStartDate) {
        OneUiDatePickerSheet(
            initialDate = startDate ?: LocalDate.now(),
            weekStartDay = weekStartDay,
            locale = locale,
            onDateSelected = { startDate = it },
            onDismiss = { pickingStartDate = false }
        )
    }

    if (pickingEndDate) {
        OneUiDatePickerSheet(
            initialDate = endDate ?: startDate ?: LocalDate.now(),
            weekStartDay = weekStartDay,
            locale = locale,
            onDateSelected = { endDate = it },
            onDismiss = { pickingEndDate = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterChipSection(
    title: String,
    allLabel: String,
    items: List<Pair<Long, String>>,
    selectedIds: Set<Long>,
    onToggle: (Long?) -> Unit
) {
    Spacer(modifier = Modifier.height(16.dp))
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = BalaghatTheme.colors.secondaryText
    )
    Spacer(modifier = Modifier.height(8.dp))

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterCapsuleChip(
            label = allLabel,
            selected = selectedIds.isEmpty(),
            onClick = { onToggle(null) }
        )
        items.forEach { (id, name) ->
            FilterCapsuleChip(
                label = name,
                selected = id in selectedIds,
                onClick = { onToggle(id) }
            )
        }
    }
}

private fun toggleFilterId(current: Set<Long>, target: Long?): Set<Long> =
    if (target == null) emptySet()
    else if (target in current) current - target
    else current + target

@Composable
fun FilterCapsuleChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = if (selected) BalaghatTheme.colors.accent else BalaghatTheme.colors.tabContainer,
        border = if (!selected && BalaghatTheme.colors.isDark) {
            BorderStroke(0.8.dp, BalaghatTheme.colors.divider)
        } else null,
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) BalaghatTheme.colors.onAccent else BalaghatTheme.colors.primaryText,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}
