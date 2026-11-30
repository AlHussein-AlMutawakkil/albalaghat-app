package com.example.balaghat_app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.ui.unit.dp
import com.example.balaghat_app.R
import com.example.balaghat_app.data.export.ExcelImportPreview
import com.example.balaghat_app.ui.theme.BalaghatTheme

@Composable
fun ExcelImportPreviewDialog(
    preview: ExcelImportPreview,
    onConfirm: (skipDuplicates: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var skipDuplicates by remember(preview) { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BalaghatTheme.colors.card,
        title = {
            Text(
                text = stringResource(R.string.import_excel_preview_title),
                color = BalaghatTheme.colors.primaryText
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BalaghatTheme.colors.tabContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.import_excel_summary_rows, preview.validReportsCount),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = BalaghatTheme.colors.primaryText
                        )
                        Text(
                            text = stringResource(R.string.import_excel_summary_locations, preview.locationsCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = BalaghatTheme.colors.secondaryText
                        )
                        if (preview.newTypesCount > 0 || preview.newSourcesCount > 0) {
                            Text(
                                text = stringResource(
                                    R.string.import_excel_new_meta,
                                    preview.newTypesCount,
                                    preview.newSourcesCount
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = BalaghatTheme.colors.accent
                            )
                        }
                        if (preview.duplicateReportsCount > 0) {
                            Text(
                                text = stringResource(
                                    R.string.import_excel_duplicates_found,
                                    preview.duplicateReportsCount
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = BalaghatTheme.colors.secondaryText
                            )
                        }
                        if (preview.skippedRowsCount > 0) {
                            Text(
                                text = stringResource(
                                    R.string.import_excel_skipped_rows,
                                    preview.skippedRowsCount
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = BalaghatTheme.colors.secondaryText
                            )
                        }
                    }
                }

                if (preview.duplicateReportsCount > 0) {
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
        },
        confirmButton = {
            TextButton(
                enabled = preview.validReportsCount > 0,
                onClick = { onConfirm(skipDuplicates) }
            ) {
                Text(
                    text = stringResource(R.string.import_excel_action),
                    color = BalaghatTheme.colors.accent
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    color = BalaghatTheme.colors.secondaryText
                )
            }
        }
    )
}
