package com.example.balaghat_app.ui.screens.detail

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.balaghat_app.R
import com.example.balaghat_app.domain.model.AttachmentKind
import com.example.balaghat_app.domain.model.AutoCoordinateExtractionMode
import com.example.balaghat_app.domain.model.ReportLocation
import com.example.balaghat_app.domain.model.ReportWithDetails
import com.example.balaghat_app.domain.util.CoordinateFormatKind
import com.example.balaghat_app.domain.util.CoordinatesUtils
import com.example.balaghat_app.domain.util.DateTimeUtils
import com.example.balaghat_app.domain.util.ExtractedCoordinate
import com.example.balaghat_app.ui.components.CoordinatesEntryDialog
import com.example.balaghat_app.ui.components.ExtractCoordinatesDialog
import com.example.balaghat_app.ui.components.ImageGalleryViewerDialog
import com.example.balaghat_app.ui.components.LeadingIconWithFormatBadge
import com.example.balaghat_app.ui.components.OneUiCard
import com.example.balaghat_app.ui.components.OneUiDivider
import com.example.balaghat_app.ui.components.OneUiTopBar
import com.example.balaghat_app.ui.components.ReportAttachmentsGridCard
import com.example.balaghat_app.ui.components.ReportLocationListRow
import com.example.balaghat_app.ui.components.VerticalCoordinatesBlock
import com.example.balaghat_app.ui.components.openCoordinatesInMaps
import com.example.balaghat_app.ui.components.performDeleteHaptic
import com.example.balaghat_app.ui.components.performLightConfirmHaptic
import com.example.balaghat_app.ui.screens.lock.LocalAppLockManager
import com.example.balaghat_app.ui.screens.lock.startExternalActivitySafely
import com.example.balaghat_app.ui.theme.BalaghatDimens
import com.example.balaghat_app.ui.theme.BalaghatTheme
import kotlinx.coroutines.launch

@Composable
fun ReportDetailScreen(
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onDeleted: () -> Unit,
    viewModel: ReportDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val extractionMode by viewModel.coordinateExtractionMode.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current
    val appLockManager = LocalAppLockManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showDeleteDialog by remember { mutableStateOf(false) }
    var galleryStartIndex by remember { mutableStateOf<Int?>(null) }
    var extractCandidatesToReview by remember { mutableStateOf<List<ExtractedCoordinate>?>(null) }
    var editingLocationIndex by remember { mutableStateOf<Int?>(null) }

    val noFileAppMsg = stringResource(R.string.error_no_app_for_file)
    val noMapsAppMsg = stringResource(R.string.error_no_maps_app)
    val coordinatesCopiedMsg = stringResource(R.string.coordinates_copied)
    val extractAddedTemplate = stringResource(R.string.extract_coordinates_added)
    val shareTitle = stringResource(R.string.action_share)
    val untitledLabel = stringResource(R.string.untitled_report)

    val copyCoordinates: (ReportLocation) -> Unit = { location ->
        val formatted = location.resolvedCoordinateText()
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        clipboard?.setPrimaryClip(ClipData.newPlainText("coordinates", formatted))
        scope.launch { snackbarHostState.showSnackbar(coordinatesCopiedMsg) }
    }

    Scaffold(
        containerColor = BalaghatTheme.colors.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            val currentDetails = (uiState as? ReportDetailUiState.Content)?.details
            val currentImagePaths = remember(currentDetails) {
                currentDetails?.attachments
                    ?.filter { it.kind == AttachmentKind.IMAGE }
                    ?.map { it.filePath }
                    .orEmpty()
            }

            OneUiTopBar(
                title = stringResource(R.string.title_report_details),
                showBack = true,
                onBackClick = onBack,
                actions = {
                    if (currentDetails != null) {
                        IconButton(onClick = { onEdit(currentDetails.report.id) }) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = stringResource(R.string.action_edit),
                                tint = BalaghatTheme.colors.primaryText,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                val imageUris = currentImagePaths.mapNotNull { path ->
                                    viewModel.createContentUri(path)
                                }
                                val shareIntent = buildShareReportIntent(
                                    currentDetails,
                                    imageUris,
                                    untitledLabel
                                )
                                appLockManager.startExternalActivitySafely(
                                    context = context,
                                    intent = Intent.createChooser(shareIntent, shareTitle)
                                )
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = stringResource(R.string.action_share),
                                tint = BalaghatTheme.colors.primaryText,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.action_delete),
                                tint = BalaghatTheme.colors.primaryText,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            )

            when (val state = uiState) {
                ReportDetailUiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = BalaghatTheme.colors.accent)
                    }
                }

                ReportDetailUiState.NotFound -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(R.string.report_not_found),
                            style = MaterialTheme.typography.bodyLarge,
                            color = BalaghatTheme.colors.secondaryText
                        )
                    }
                }

                is ReportDetailUiState.Content -> {
                    val details = state.details
                    val imagePaths = remember(details.attachments) {
                        details.attachments
                            .filter { it.kind == AttachmentKind.IMAGE }
                            .map { it.filePath }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Summary card
                        OneUiCard(
                            cornerRadius = BalaghatDimens.CompactCardCornerRadius,
                            contentPaddingVertical = 16.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = BalaghatTheme.colors.decorativeNavy
                                        ) {
                                            Text(
                                                text = details.type.name,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = BalaghatTheme.colors.primaryText,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                            )
                                        }
                                        details.source?.let { src ->
                                            Surface(
                                                shape = CircleShape,
                                                color = BalaghatTheme.colors.decorativeNavy
                                            ) {
                                                Text(
                                                    text = src.name,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (BalaghatTheme.colors.isDark) {
                                                        BalaghatTheme.colors.primaryText.copy(alpha = 0.85f)
                                                    } else {
                                                        BalaghatTheme.colors.secondaryText
                                                    },
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "${DateTimeUtils.formatDate(details.report.reportDate)} · ${DateTimeUtils.formatTime(details.report.reportDate)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = BalaghatTheme.colors.secondaryText
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Text(
                                    text = details.report.displayTitle(untitledLabel),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = BalaghatTheme.colors.primaryText
                                )

                                if (details.report.description.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(14.dp))
                                    OneUiDivider(inset = 0.dp)
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Text(
                                        text = details.report.description,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = BalaghatTheme.colors.primaryText
                                    )
                                }
                            }
                        }

                        val extractedCandidates = remember(details.report.description, details.locations, extractionMode) {
                            if (extractionMode == AutoCoordinateExtractionMode.MANUAL_ONLY) {
                                emptyList()
                            } else {
                                CoordinatesUtils.extractFromText(details.report.description)
                                    .filterNot { candidate ->
                                        details.locations.any { existing ->
                                            CoordinatesUtils.isNearEqual(
                                                existing.latitude,
                                                existing.longitude,
                                                candidate.latitude,
                                                candidate.longitude
                                            )
                                        }
                                    }
                            }
                        }

                        // Locations card
                        if (details.locations.isNotEmpty() || extractedCandidates.isNotEmpty()) {
                            OneUiCard(
                                cornerRadius = BalaghatDimens.CompactCardCornerRadius,
                                contentPaddingVertical = 8.dp
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 20.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = stringResource(R.string.label_locations),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = BalaghatTheme.colors.secondaryText
                                    )
                                    if (extractedCandidates.isNotEmpty()) {
                                        TextButton(
                                            onClick = { extractCandidatesToReview = extractedCandidates }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Search,
                                                contentDescription = null,
                                                tint = BalaghatTheme.colors.accent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = stringResource(R.string.extract_coordinates_action),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = BalaghatTheme.colors.accent
                                            )
                                        }
                                    }
                                }
                                if (details.locations.isEmpty()) {
                                    val firstCandidate = extractedCandidates.first()
                                    val firstText = if (firstCandidate.formatKind == CoordinateFormatKind.LINK) {
                                        CoordinatesUtils.format(firstCandidate.latitude, firstCandidate.longitude)
                                    } else {
                                        firstCandidate.rawText
                                    }
                                    val (line1, line2) = CoordinatesUtils.splitVerticalLines(
                                        rawText = firstText,
                                        kind = firstCandidate.formatKind,
                                        latitude = firstCandidate.latitude,
                                        longitude = firstCandidate.longitude
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { extractCandidatesToReview = extractedCandidates }
                                            .padding(horizontal = 20.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        LeadingIconWithFormatBadge(
                                            icon = Icons.Outlined.Search,
                                            formatBadge = firstCandidate.formatKind.shortBadge()
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = stringResource(
                                                    R.string.extract_coordinates_found,
                                                    extractedCandidates.size
                                                ),
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = BalaghatTheme.colors.primaryText,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            VerticalCoordinatesBlock(
                                                line1 = line1,
                                                line2 = line2,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = BalaghatTheme.colors.secondaryText
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = BalaghatTheme.colors.secondaryText,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                details.locations.forEachIndexed { index, location ->
                                    ReportLocationListRow(
                                        location = location,
                                        onClick = { copyCoordinates(location) },
                                        onLongClick = {
                                            view.performLightConfirmHaptic()
                                            editingLocationIndex = index
                                        },
                                        trailingContent = {
                                            TextButton(
                                                onClick = {
                                                    if (!openCoordinatesInMaps(
                                                            context = context,
                                                            appLockManager = appLockManager,
                                                            latitude = location.latitude,
                                                            longitude = location.longitude,
                                                            label = location.name
                                                        )
                                                    ) {
                                                        scope.launch { snackbarHostState.showSnackbar(noMapsAppMsg) }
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
                                        }
                                    )
                                    if (index < details.locations.lastIndex) {
                                        OneUiDivider()
                                    }
                                }
                            }
                        }

                        // Attachments grid card
                        if (details.attachments.isNotEmpty()) {
                            ReportAttachmentsGridCard(
                                attachments = details.attachments,
                                formatSize = viewModel::formatAttachmentSize,
                                cardCornerRadius = BalaghatDimens.CompactCardCornerRadius,
                                tileCornerRadius = BalaghatDimens.TileCornerRadius,
                                onItemClick = { _, attachment ->
                                    if (attachment.kind == AttachmentKind.IMAGE) {
                                        val idx = imagePaths.indexOf(attachment.filePath)
                                        galleryStartIndex = idx.coerceAtLeast(0)
                                    } else {
                                        val uri = viewModel.createContentUri(attachment.filePath)
                                        if (uri == null) {
                                            scope.launch { snackbarHostState.showSnackbar(noFileAppMsg) }
                                        } else {
                                            val mime = viewModel.resolveMimeType(attachment.filePath)
                                            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                                setDataAndType(uri, mime)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            val opened = appLockManager.startExternalActivitySafely(
                                                context = context,
                                                intent = viewIntent
                                            )
                                            if (!opened) {
                                                scope.launch { snackbarHostState.showSnackbar(noFileAppMsg) }
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }

                    if (galleryStartIndex != null) {
                        ImageGalleryViewerDialog(
                            imagePaths = imagePaths,
                            initialIndex = galleryStartIndex ?: 0,
                            onDismiss = { galleryStartIndex = null }
                        )
                    }

                    val reviewCandidates = extractCandidatesToReview
                    if (reviewCandidates != null) {
                        ExtractCoordinatesDialog(
                            candidates = reviewCandidates,
                            onConfirm = { selectedLocations ->
                                extractCandidatesToReview = null
                                viewModel.addExtractedLocations(selectedLocations) { addedCount ->
                                    scope.launch {
                                        if (addedCount > 0) {
                                            snackbarHostState.showSnackbar(
                                                String.format(extractAddedTemplate, addedCount)
                                            )
                                        }
                                    }
                                }
                            },
                            onDismiss = { extractCandidatesToReview = null }
                        )
                    }

                    val editLocIdx = editingLocationIndex
                    val targetEditingLocation = editLocIdx?.let { details.locations.getOrNull(it) }
                    if (editLocIdx != null && targetEditingLocation != null) {
                        CoordinatesEntryDialog(
                            initialLocation = targetEditingLocation,
                            onConfirm = { lat, lon, name, formatKind, formattedText ->
                                editingLocationIndex = null
                                viewModel.updateLocation(
                                    index = editLocIdx,
                                    latitude = lat,
                                    longitude = lon,
                                    name = name,
                                    formatKind = formatKind,
                                    formattedText = formattedText,
                                    onDone = { view.performLightConfirmHaptic() }
                                )
                            },
                            onDismiss = { editingLocationIndex = null }
                        )
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = BalaghatTheme.colors.card,
            title = {
                Text(
                    text = stringResource(R.string.dialog_move_to_trash_title),
                    color = BalaghatTheme.colors.primaryText
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.dialog_move_to_trash_message),
                    color = BalaghatTheme.colors.secondaryText
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        view.performDeleteHaptic()
                        viewModel.deleteReport(onDeleted = onDeleted)
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = BalaghatTheme.colors.accent
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = BalaghatTheme.colors.secondaryText
                    )
                }
            }
        )
    }
}

private fun buildShareReportIntent(
    details: ReportWithDetails,
    imageUris: List<Uri>,
    untitledFallback: String
): Intent {
    val displayTitle = details.report.displayTitle(untitledFallback)
    val text = buildString {
        appendLine(displayTitle)
        val sourcePart = details.source?.let { " · ${it.name}" }.orEmpty()
        appendLine("${details.type.name}$sourcePart · ${DateTimeUtils.formatDate(details.report.reportDate)} ${DateTimeUtils.formatTime(details.report.reportDate)}")
        if (details.locations.isNotEmpty()) {
            val locText = details.locations.joinToString(" | ") { loc ->
                val badge = "[${loc.formatKind.shortBadge()}]"
                val coords = loc.resolvedCoordinateText()
                if (!loc.name.isNullOrBlank()) "$badge ${loc.name} · $coords" else "$badge $coords"
            }
            appendLine(locText)
        }
        if (details.report.description.isNotBlank()) {
            appendLine()
            append(details.report.description)
        }
    }

    return when {
        imageUris.isEmpty() -> Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, displayTitle)
            putExtra(Intent.EXTRA_TEXT, text)
        }

        imageUris.size == 1 -> Intent(Intent.ACTION_SEND).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_SUBJECT, displayTitle)
            putExtra(Intent.EXTRA_TEXT, text)
            putExtra(Intent.EXTRA_STREAM, imageUris.first())
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        else -> Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_SUBJECT, displayTitle)
            putExtra(Intent.EXTRA_TEXT, text)
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(imageUris))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
