package com.example.balaghat_app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.balaghat_app.R
import com.example.balaghat_app.data.export.ExcelColumnRole
import com.example.balaghat_app.data.export.ExcelImportConfig
import com.example.balaghat_app.data.export.ExcelImportPreview
import com.example.balaghat_app.data.export.ExcelRowParser
import com.example.balaghat_app.ui.theme.BalaghatDimens
import com.example.balaghat_app.ui.theme.BalaghatTheme

/**
 * Interactive Excel import dialog supporting arbitrary spreadsheets: allows sheet selection,
 * header-row toggling, unmapped-column merging, per-column role mapping with live cell previews,
 * and duplicate skipping.
 */
@Composable
fun ExcelImportPreviewDialog(
    preview: ExcelImportPreview,
    onConfirm: (configuredPreview: ExcelImportPreview, skipDuplicates: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var config by remember(preview) { mutableStateOf(preview.initialConfig) }
    var skipDuplicates by remember(preview) { mutableStateOf(true) }

    val livePreview = remember(preview, config) {
        preview.rebuildWithConfig(config)
    }

    val sheets = preview.importContext.sheets
    val activeSheet = sheets.getOrNull(config.sheetIndex) ?: sheets.firstOrNull()
    val maxCols = remember(activeSheet, config.columnRoles) {
        maxOf(
            activeSheet?.rows?.maxOfOrNull { it.size } ?: 0,
            config.columnRoles.size
        )
    }

    val optionsBgColor = if (BalaghatTheme.colors.isDark) {
        BalaghatTheme.colors.selectedTabSurface
    } else {
        BalaghatTheme.colors.background
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(BalaghatDimens.DialogCornerRadius),
            color = BalaghatTheme.colors.card,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .widthIn(max = 440.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp, bottom = 10.dp)
            ) {
                Text(
                    text = stringResource(R.string.import_excel_preview_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = BalaghatTheme.colors.primaryText,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )

                if (sheets.size > 1) {
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    ) {
                        itemsIndexed(sheets) { sIdx, sheet ->
                            val selected = sIdx == config.sheetIndex
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) {
                                    BalaghatTheme.colors.accent
                                } else {
                                    BalaghatTheme.colors.tabContainer
                                },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        if (sIdx != config.sheetIndex) {
                                            config = ExcelRowParser.suggestInitialConfig(sheet, sheetIndex = sIdx)
                                        }
                                    }
                            ) {
                                Text(
                                    text = sheet.sheetName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) {
                                        BalaghatTheme.colors.onAccent
                                    } else {
                                        BalaghatTheme.colors.primaryText
                                    },
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Quick simplification options
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = optionsBgColor,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                            ImportSwitchRow(
                                label = stringResource(R.string.import_excel_first_row_header),
                                checked = config.hasHeaderRow,
                                onCheckedChange = { checked ->
                                    val firstNonEmpty = activeSheet?.rows
                                        ?.indexOfFirst { r -> r.any { it.isNotBlank() } }
                                        ?.coerceAtLeast(0)
                                        ?: 0
                                    config = config.copy(
                                        hasHeaderRow = checked,
                                        headerRowIndex = if (checked) firstNonEmpty else 0
                                    )
                                }
                            )
                            HorizontalDivider(color = BalaghatTheme.colors.divider.copy(alpha = 0.5f))
                            ImportSwitchRow(
                                label = stringResource(R.string.import_excel_merge_unmapped),
                                checked = config.mergeUnmappedIntoDescription,
                                onCheckedChange = { checked ->
                                    config = config.copy(mergeUnmappedIntoDescription = checked)
                                }
                            )
                            HorizontalDivider(color = BalaghatTheme.colors.divider.copy(alpha = 0.5f))
                            ImportSwitchRow(
                                label = stringResource(R.string.import_excel_extract_coords),
                                checked = config.extractCoordsFromDescription,
                                onCheckedChange = { checked ->
                                    config = config.copy(extractCoordsFromDescription = checked)
                                }
                            )
                        }
                    }

                    // Column mapping list
                    if (maxCols > 0 && activeSheet != null) {
                        Text(
                            text = stringResource(R.string.import_excel_columns_mapping),
                            style = MaterialTheme.typography.labelLarge,
                            color = BalaghatTheme.colors.secondaryText,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = optionsBgColor,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val dataStart = if (config.hasHeaderRow) config.headerRowIndex + 1 else 0
                            val headerRow = if (config.hasHeaderRow) {
                                activeSheet.rows.getOrNull(config.headerRowIndex).orEmpty()
                            } else {
                                emptyList()
                            }

                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 240.dp)
                            ) {
                                items(maxCols) { colIdx ->
                                    val role = config.columnRoles.getOrElse(colIdx) { ExcelColumnRole.IGNORE }
                                    val colTitle = if (config.hasHeaderRow) {
                                        headerRow.getOrNull(colIdx)?.trim()?.takeIf { it.isNotEmpty() }
                                            ?: stringResource(R.string.import_excel_column_numbered, colIdx + 1)
                                    } else {
                                        stringResource(R.string.import_excel_column_numbered, colIdx + 1)
                                    }
                                    val sampleText = (dataStart until activeSheet.rows.size)
                                        .asSequence()
                                        .mapNotNull { r ->
                                            activeSheet.rows[r].getOrNull(colIdx)?.trim()?.takeIf { it.isNotEmpty() }
                                        }
                                        .firstOrNull()

                                    ExcelColumnMappingRow(
                                        columnTitle = colTitle,
                                        sampleValue = sampleText,
                                        selectedRole = role,
                                        onSelectRole = { newRole ->
                                            val updatedRoles = MutableList(maxCols) { idx ->
                                                config.columnRoles.getOrElse(idx) { ExcelColumnRole.IGNORE }
                                            }
                                            updatedRoles[colIdx] = newRole
                                            config = config.copy(columnRoles = updatedRoles)
                                        }
                                    )
                                    if (colIdx < maxCols - 1) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 12.dp),
                                            thickness = 0.6.dp,
                                            color = BalaghatTheme.colors.divider.copy(alpha = 0.6f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Live summary card
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = BalaghatTheme.colors.tabContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.import_excel_summary_rows, livePreview.validReportsCount),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = BalaghatTheme.colors.primaryText
                            )
                            Text(
                                text = stringResource(R.string.import_excel_summary_locations, livePreview.locationsCount),
                                style = MaterialTheme.typography.bodySmall,
                                color = BalaghatTheme.colors.secondaryText
                            )
                            if (
                                livePreview.newTypesCount > 0 ||
                                livePreview.newSourcesCount > 0 ||
                                livePreview.newPrimarySourcesCount > 0 ||
                                livePreview.newClassificationsCount > 0
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.import_excel_new_meta,
                                        livePreview.newTypesCount,
                                        livePreview.newSourcesCount,
                                        livePreview.newPrimarySourcesCount,
                                        livePreview.newClassificationsCount
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BalaghatTheme.colors.accent
                                )
                            }
                            if (livePreview.duplicateReportsCount > 0) {
                                Text(
                                    text = stringResource(
                                        R.string.import_excel_duplicates_found,
                                        livePreview.duplicateReportsCount
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BalaghatTheme.colors.secondaryText
                                )
                            }
                            if (livePreview.skippedRowsCount > 0) {
                                Text(
                                    text = stringResource(
                                        R.string.import_excel_skipped_rows,
                                        livePreview.skippedRowsCount
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BalaghatTheme.colors.secondaryText
                                )
                            }
                        }
                    }

                    if (livePreview.duplicateReportsCount > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { skipDuplicates = !skipDuplicates }
                                .padding(vertical = 2.dp)
                        ) {
                            Checkbox(
                                checked = skipDuplicates,
                                onCheckedChange = { skipDuplicates = it },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = BalaghatTheme.colors.accent,
                                    checkmarkColor = BalaghatTheme.colors.onAccent
                                )
                            )
                            Text(
                                text = stringResource(R.string.import_excel_skip_duplicates),
                                style = MaterialTheme.typography.bodyMedium,
                                color = BalaghatTheme.colors.primaryText,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = BalaghatTheme.colors.divider.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            color = BalaghatTheme.colors.secondaryText
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    TextButton(
                        enabled = livePreview.validReportsCount > 0,
                        onClick = { onConfirm(livePreview, skipDuplicates) }
                    ) {
                        Text(
                            text = stringResource(R.string.import_excel_action),
                            color = if (livePreview.validReportsCount > 0) {
                                BalaghatTheme.colors.accent
                            } else {
                                BalaghatTheme.colors.secondaryText.copy(alpha = 0.5f)
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ImportSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = BalaghatTheme.colors.primaryText,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        OneUiSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun ExcelColumnMappingRow(
    columnTitle: String,
    sampleValue: String?,
    selectedRole: ExcelColumnRole,
    onSelectRole: (ExcelColumnRole) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val isMapped = selectedRole != ExcelColumnRole.IGNORE

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp)
        ) {
            Text(
                text = columnTitle,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = BalaghatTheme.colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (sampleValue != null) {
                    stringResource(R.string.import_excel_sample_value, sampleValue)
                } else {
                    stringResource(R.string.import_excel_empty_sample)
                },
                style = MaterialTheme.typography.labelSmall,
                color = BalaghatTheme.colors.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isMapped) {
                    BalaghatTheme.colors.accent.copy(alpha = 0.14f)
                } else {
                    BalaghatTheme.colors.card
                },
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { expanded = true }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = columnRoleLabel(selectedRole),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isMapped) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = if (isMapped) {
                            BalaghatTheme.colors.accent
                        } else {
                            BalaghatTheme.colors.secondaryText
                        },
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Icon(
                        imageVector = Icons.Outlined.KeyboardArrowDown,
                        contentDescription = null,
                        tint = if (isMapped) {
                            BalaghatTheme.colors.accent
                        } else {
                            BalaghatTheme.colors.secondaryText
                        },
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = BalaghatTheme.colors.card,
                shape = RoundedCornerShape(14.dp)
            ) {
                ExcelColumnRole.entries.forEach { role ->
                    val current = role == selectedRole
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = columnRoleLabel(role),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
                                color = if (current) {
                                    BalaghatTheme.colors.accent
                                } else {
                                    BalaghatTheme.colors.primaryText
                                }
                            )
                        },
                        onClick = {
                            expanded = false
                            onSelectRole(role)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun columnRoleLabel(role: ExcelColumnRole): String = when (role) {
    ExcelColumnRole.IGNORE -> stringResource(R.string.import_excel_role_ignore)
    ExcelColumnRole.TITLE -> stringResource(R.string.import_excel_role_title)
    ExcelColumnRole.DESCRIPTION -> stringResource(R.string.import_excel_role_description)
    ExcelColumnRole.APPEND_DESCRIPTION -> stringResource(R.string.import_excel_role_append_description)
    ExcelColumnRole.TYPE -> stringResource(R.string.import_excel_role_type)
    ExcelColumnRole.SOURCE -> stringResource(R.string.import_excel_role_source)
    ExcelColumnRole.PRIMARY_SOURCE -> stringResource(R.string.import_excel_role_primary_source)
    ExcelColumnRole.CLASSIFICATION -> stringResource(R.string.import_excel_role_classification)
    ExcelColumnRole.DATE -> stringResource(R.string.import_excel_role_date)
    ExcelColumnRole.TIME -> stringResource(R.string.import_excel_role_time)
    ExcelColumnRole.COORDINATES -> stringResource(R.string.import_excel_role_coordinates)
    ExcelColumnRole.LATITUDE -> stringResource(R.string.import_excel_role_latitude)
    ExcelColumnRole.LONGITUDE -> stringResource(R.string.import_excel_role_longitude)
    ExcelColumnRole.LOCATION_NAME -> stringResource(R.string.import_excel_role_location_name)
}
