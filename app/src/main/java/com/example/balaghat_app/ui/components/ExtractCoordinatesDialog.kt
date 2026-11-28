package com.example.balaghat_app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.balaghat_app.R
import com.example.balaghat_app.domain.model.ReportLocation
import com.example.balaghat_app.domain.util.CoordinateFormatKind
import com.example.balaghat_app.domain.util.CoordinatesUtils
import com.example.balaghat_app.domain.util.ExtractedCoordinate
import com.example.balaghat_app.ui.theme.BalaghatTheme

private class ExtractCandidateDraft(
    val coordinate: ExtractedCoordinate,
    initialSelected: Boolean = true,
    initialLabel: String = ""
) {
    val selectedState = androidx.compose.runtime.mutableStateOf(initialSelected)
    val labelState = androidx.compose.runtime.mutableStateOf(initialLabel)
}

@Composable
fun ExtractCoordinatesDialog(
    candidates: List<ExtractedCoordinate>,
    onConfirm: (List<ReportLocation>) -> Unit,
    onDismiss: () -> Unit
) {
    val drafts = remember(candidates) {
        mutableStateListOf<ExtractCandidateDraft>().apply {
            candidates.forEach { add(ExtractCandidateDraft(it)) }
        }
    }
    val hasSelected = drafts.any { it.selectedState.value }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BalaghatTheme.colors.card,
        title = {
            Text(
                text = stringResource(R.string.extract_coordinates_title),
                color = BalaghatTheme.colors.primaryText
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.extract_coordinates_found, candidates.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = BalaghatTheme.colors.secondaryText
                )

                drafts.forEach { draft ->
                    val checked = draft.selectedState.value
                    val coord = draft.coordinate
                    val formatLabel = when (coord.formatKind) {
                        CoordinateFormatKind.DD -> stringResource(R.string.coord_format_dd)
                        CoordinateFormatKind.DMS -> stringResource(R.string.coord_format_dms)
                        CoordinateFormatKind.DDM -> stringResource(R.string.coord_format_ddm)
                        CoordinateFormatKind.LINK -> stringResource(R.string.coord_format_link)
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = BalaghatTheme.colors.tabContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { draft.selectedState.value = !checked }
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { draft.selectedState.value = it },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = BalaghatTheme.colors.accent,
                                        checkmarkColor = BalaghatTheme.colors.onAccent
                                    )
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = BalaghatTheme.colors.accent.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = formatLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = BalaghatTheme.colors.accent,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = CoordinatesUtils.format(coord.latitude, coord.longitude),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = BalaghatTheme.colors.primaryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = coord.rawText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BalaghatTheme.colors.secondaryText,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (checked) {
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = draft.labelState.value,
                                    onValueChange = { draft.labelState.value = it },
                                    singleLine = true,
                                    placeholder = {
                                        Text(
                                            text = stringResource(R.string.hint_location_name),
                                            color = BalaghatTheme.colors.secondaryText
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = hasSelected,
                onClick = {
                    val selectedLocations = drafts
                        .filter { it.selectedState.value }
                        .map { draft ->
                            ReportLocation(
                                latitude = draft.coordinate.latitude,
                                longitude = draft.coordinate.longitude,
                                name = draft.labelState.value.trim().ifBlank { null }
                            )
                        }
                    onConfirm(selectedLocations)
                }
            ) {
                Text(
                    text = stringResource(R.string.action_save),
                    color = if (hasSelected) BalaghatTheme.colors.accent else BalaghatTheme.colors.secondaryText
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
