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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.balaghat_app.R
import com.example.balaghat_app.domain.model.ReportLocation
import com.example.balaghat_app.domain.util.CoordinateFormatKind
import com.example.balaghat_app.domain.util.CoordinatesUtils
import com.example.balaghat_app.domain.util.ExtractedCoordinate
import com.example.balaghat_app.ui.screens.lock.LocalAppLockManager
import com.example.balaghat_app.ui.theme.BalaghatDimens
import com.example.balaghat_app.ui.theme.BalaghatTheme

private class ExtractCandidateDraft(
    initialLocation: ReportLocation,
    selected: Boolean = true
) {
    val locationState = mutableStateOf(initialLocation)
    val selectedState = mutableStateOf(selected)
}

/**
 * Dialog presenting coordinates automatically extracted from pasted or typed text using the exact
 * location row design from report details. Short tap toggles selection, and long-press opens
 * [CoordinatesEntryDialog] to edit coordinates or assign a name.
 */
@Composable
fun ExtractCoordinatesDialog(
    candidates: List<ExtractedCoordinate>,
    onConfirm: (List<ReportLocation>) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val appLockManager = LocalAppLockManager.current
    val noMapsAppMsg = stringResource(R.string.error_no_maps_app)
    var mapErrorMessage by remember { mutableStateOf<String?>(null) }
    var editingDraftIndex by remember { mutableStateOf<Int?>(null) }

    val drafts = remember(candidates) {
        mutableStateListOf<ExtractCandidateDraft>().apply {
            candidates.forEach { c ->
                add(
                    ExtractCandidateDraft(
                        initialLocation = ReportLocation(
                            latitude = c.latitude,
                            longitude = c.longitude,
                            name = null,
                            formatKind = c.formatKind,
                            formattedText = resolveExtractDisplayText(c)
                        )
                    )
                )
            }
        }
    }
    val hasSelected = drafts.any { it.selectedState.value }
    val allSelected = drafts.isNotEmpty() && drafts.all { it.selectedState.value }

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
                .widthIn(max = 420.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp, bottom = 12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.extract_coordinates_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = BalaghatTheme.colors.primaryText
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.extract_coordinates_found, candidates.size),
                            style = MaterialTheme.typography.bodyMedium,
                            color = BalaghatTheme.colors.secondaryText,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (candidates.size > 1) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        val nextValue = !allSelected
                                        drafts.forEach { it.selectedState.value = nextValue }
                                    }
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = allSelected,
                                    onCheckedChange = { checked ->
                                        drafts.forEach { it.selectedState.value = checked }
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = BalaghatTheme.colors.accent,
                                        uncheckedColor = BalaghatTheme.colors.secondaryText
                                    )
                                )
                                Text(
                                    text = stringResource(R.string.action_select_all),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = BalaghatTheme.colors.primaryText
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                OneUiDivider(inset = 16.dp)

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                ) {
                    itemsIndexed(drafts) { index, draft ->
                        val isSelected = draft.selectedState.value
                        val location = draft.locationState.value
                        Box(modifier = Modifier.alpha(if (isSelected) 1f else 0.55f)) {
                            ReportLocationListRow(
                                location = location,
                                onClick = { draft.selectedState.value = !isSelected },
                                onLongClick = {
                                    view.performLightConfirmHaptic()
                                    editingDraftIndex = index
                                },
                                trailingContent = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                mapErrorMessage = null
                                                if (!openCoordinatesInMaps(
                                                        context = context,
                                                        appLockManager = appLockManager,
                                                        latitude = location.latitude,
                                                        longitude = location.longitude,
                                                        label = location.name
                                                    )
                                                ) {
                                                    mapErrorMessage = noMapsAppMsg
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                                contentDescription = stringResource(R.string.label_open_in_maps),
                                                tint = BalaghatTheme.colors.accent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Checkbox(
                                            checked = isSelected,
                                            onCheckedChange = { draft.selectedState.value = it },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = BalaghatTheme.colors.accent,
                                                uncheckedColor = BalaghatTheme.colors.secondaryText
                                            )
                                        )
                                    }
                                }
                            )
                        }
                        if (index < drafts.lastIndex) {
                            OneUiDivider()
                        }
                    }
                }

                if (!mapErrorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = mapErrorMessage.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = BalaghatTheme.colors.accent,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }

                HorizontalDivider(color = BalaghatTheme.colors.divider.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(6.dp))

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
                        enabled = hasSelected,
                        onClick = {
                            val selectedLocations = drafts
                                .filter { it.selectedState.value }
                                .map { it.locationState.value }
                            onConfirm(selectedLocations)
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.action_save),
                            color = if (hasSelected) {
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

    val editIdx = editingDraftIndex
    val editingDraft = editIdx?.let { drafts.getOrNull(it) }
    if (editIdx != null && editingDraft != null) {
        CoordinatesEntryDialog(
            initialLocation = editingDraft.locationState.value,
            onConfirm = { lat, lon, name, formatKind, formattedText ->
                editingDraftIndex = null
                editingDraft.locationState.value = editingDraft.locationState.value.copy(
                    latitude = lat,
                    longitude = lon,
                    name = name,
                    formatKind = formatKind,
                    formattedText = formattedText
                )
                editingDraft.selectedState.value = true
                view.performLightConfirmHaptic()
            },
            onDismiss = { editingDraftIndex = null }
        )
    }
}

private fun resolveExtractDisplayText(coord: ExtractedCoordinate): String =
    if (coord.formatKind == CoordinateFormatKind.LINK) {
        CoordinatesUtils.format(coord.latitude, coord.longitude)
    } else {
        coord.rawText.trim().ifEmpty {
            CoordinatesUtils.formatByKind(coord.latitude, coord.longitude, coord.formatKind)
        }
    }
