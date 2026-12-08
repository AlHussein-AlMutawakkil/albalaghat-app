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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.balaghat_app.domain.util.ReportTemplateFormatter
import com.example.balaghat_app.ui.components.CoordinatesEntryDialog
import com.example.balaghat_app.ui.components.ExtractCoordinatesDialog
import com.example.balaghat_app.ui.components.ImageGalleryViewerDialog
import com.example.balaghat_app.ui.components.LeadingIconWithFormatBadge
import com.example.balaghat_app.ui.components.OneUiCard
import com.example.balaghat_app.ui.components.OneUiDivider
import com.example.balaghat_app.ui.components.OneUiSnackbarHost
import com.example.balaghat_app.ui.components.OneUiTopBar
import com.example.balaghat_app.ui.components.ReportAttachmentsGridCard
import com.example.balaghat_app.ui.components.ReportLocationListRow
import com.example.balaghat_app.ui.components.ReportTextPreviewDialog
import com.example.balaghat_app.ui.components.VerticalCoordinatesBlock
import com.example.balaghat_app.ui.components.buildFormattedShareReportIntent
import com.example.balaghat_app.ui.components.copyReportTextToClipboard
import com.example.balaghat_app.ui.components.openCoordinatesInMaps
import com.example.balaghat_app.ui.components.performDeleteHaptic
import com.example.balaghat_app.ui.components.performLightConfirmHaptic
import com.example.balaghat_app.ui.screens.lock.LocalAppLockManager
import com.example.balaghat_app.ui.screens.lock.startExternalActivitySafely
import com.example.balaghat_app.ui.theme.BalaghatDimens
import com.example.balaghat_app.ui.theme.BalaghatTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportDetailScreen(
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onOpenTemplateSettings: () -> Unit = {},
    onDeleted: () -> Unit,
    scopedReportIds: List<Long> = emptyList(),
    viewModel: ReportDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val extractionMode by viewModel.coordinateExtractionMode.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current
    val appLockManager = LocalAppLockManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val contentState = uiState as? ReportDetailUiState.Content
    val pageIds = remember(scopedReportIds, contentState) {
        if (contentState == null) {
            emptyList()
        } else {
            val liveScoped = scopedReportIds.filter { it in contentState.reportsById }
            when {
                contentState.initialReportId in liveScoped -> liveScoped
                contentState.initialReportId in contentState.reportsById -> listOf(contentState.initialReportId)
                else -> emptyList()
            }
        }
    }

    var currentReportId by remember { mutableStateOf(viewModel.initialReportId) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showPreviewDialog by remember { mutableStateOf(false) }
    var galleryStartIndex by remember { mutableStateOf<Int?>(null) }
    var extractCandidatesToReview by remember { mutableStateOf<List<ExtractedCoordinate>?>(null) }
    var editingLocationIndex by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(currentReportId) {
        showDeleteDialog = false
        showMoreMenu = false
        showPreviewDialog = false
        galleryStartIndex = null
        extractCandidatesToReview = null
        editingLocationIndex = null
    }

    val noFileAppMsg = stringResource(R.string.error_no_app_for_file)
    val noMapsAppMsg = stringResource(R.string.error_no_maps_app)
    val coordinatesCopiedMsg = stringResource(R.string.coordinates_copied)
    val reportCopiedMsg = stringResource(R.string.report_copied)
    val extractAddedTemplate = stringResource(R.string.extract_coordinates_added)
    val shareTitle = stringResource(R.string.action_share)
    val untitledLabel = stringResource(R.string.untitled_report)

    val copyCoordinates: (ReportLocation) -> Unit = { location ->
        val formatted = location.resolvedCoordinateText()
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        clipboard?.setPrimaryClip(ClipData.newPlainText("coordinates", formatted))
        scope.launch { snackbarHostState.showSnackbar(coordinatesCopiedMsg) }
    }

    val currentDetails = contentState?.reportsById?.get(currentReportId)
        ?: pageIds.firstOrNull()?.let { contentState?.reportsById?.get(it) }
    val currentImagePaths = remember(currentDetails) {
        currentDetails?.attachments
            ?.filter { it.kind == AttachmentKind.IMAGE }
            ?.map { it.filePath }
            .orEmpty()
    }

    Scaffold(
        containerColor = BalaghatTheme.colors.background,
        snackbarHost = { OneUiSnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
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
                                val text = ReportTemplateFormatter.formatReport(
                                    details = currentDetails,
                                    preferences = preferences,
                                    untitledFallback = untitledLabel
                                )
                                copyReportTextToClipboard(context, view, text)
                                scope.launch { snackbarHostState.showSnackbar(reportCopiedMsg) }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = stringResource(R.string.action_copy),
                                tint = BalaghatTheme.colors.primaryText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                val imageUris = currentImagePaths.mapNotNull { path ->
                                    viewModel.createContentUri(path)
                                }
                                val shareIntent = buildFormattedShareReportIntent(
                                    details = currentDetails,
                                    preferences = preferences,
                                    imageUris = imageUris,
                                    untitledFallback = untitledLabel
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
                        Box {
                            IconButton(onClick = { showMoreMenu = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.MoreVert,
                                    contentDescription = stringResource(R.string.action_more),
                                    tint = BalaghatTheme.colors.primaryText,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = showMoreMenu,
                                onDismissRequest = { showMoreMenu = false },
                                containerColor = BalaghatTheme.colors.card
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(R.string.action_preview),
                                            color = BalaghatTheme.colors.primaryText
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Visibility,
                                            contentDescription = null,
                                            tint = BalaghatTheme.colors.primaryText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        showPreviewDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(R.string.action_delete),
                                            color = BalaghatTheme.colors.primaryText
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = null,
                                            tint = BalaghatTheme.colors.secondaryText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        showDeleteDialog = true
                                    }
                                )
                            }
                        }
                    }
                }
            )

            when {
                contentState == null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = BalaghatTheme.colors.accent)
                    }
                }

                pageIds.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(R.string.report_not_found),
                            style = MaterialTheme.typography.bodyLarge,
                            color = BalaghatTheme.colors.secondaryText
                        )
                    }
                }

                else -> {
                    val pagerState = rememberPagerState(
                        initialPage = pageIds.indexOf(contentState.initialReportId).coerceAtLeast(0),
                        pageCount = { pageIds.size }
                    )
                    val activePageReportId = pageIds.getOrNull(pagerState.currentPage)
                    LaunchedEffect(activePageReportId) {
                        if (activePageReportId != null) {
                            currentReportId = activePageReportId
                        }
                    }

                    HorizontalPager(
                        state = pagerState,
                        key = { index -> pageIds[index] },
                        userScrollEnabled = pageIds.size > 1,
                        beyondViewportPageCount = 1,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) { page ->
                        val pageReportId = pageIds[page]
                        val details = contentState.reportsById[pageReportId]
                        if (details != null) {
                            val pageImagePaths = remember(details.attachments) {
                                details.attachments
                                    .filter { it.kind == AttachmentKind.IMAGE }
                                    .map { it.filePath }
                            }
                            ReportDetailPageContent(
                                details = details,
                                untitledLabel = untitledLabel,
                                extractionMode = extractionMode,
                                onExtractCoordinates = { candidates ->
                                    extractCandidatesToReview = candidates
                                },
                                onCopyCoordinates = copyCoordinates,
                                onEditLocation = { index ->
                                    view.performLightConfirmHaptic()
                                    editingLocationIndex = index
                                },
                                onOpenCoordinatesInMaps = { location ->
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
                                },
                                formatAttachmentSize = viewModel::formatAttachmentSize,
                                onAttachmentClick = { attachmentPath, isImage ->
                                    if (isImage) {
                                        val idx = pageImagePaths.indexOf(attachmentPath)
                                        galleryStartIndex = idx.coerceAtLeast(0)
                                    } else {
                                        val uri = viewModel.createContentUri(attachmentPath)
                                        if (uri == null) {
                                            scope.launch { snackbarHostState.showSnackbar(noFileAppMsg) }
                                        } else {
                                            val mime = viewModel.resolveMimeType(attachmentPath)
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

                    val activeDetails = currentDetails
                    if (galleryStartIndex != null && activeDetails != null) {
                        ImageGalleryViewerDialog(
                            imagePaths = currentImagePaths,
                            initialIndex = galleryStartIndex ?: 0,
                            onDismiss = { galleryStartIndex = null }
                        )
                    }

                    val reviewCandidates = extractCandidatesToReview
                    if (reviewCandidates != null && activeDetails != null) {
                        val targetReportId = activeDetails.report.id
                        ExtractCoordinatesDialog(
                            candidates = reviewCandidates,
                            onConfirm = { selectedLocations ->
                                extractCandidatesToReview = null
                                viewModel.addExtractedLocations(targetReportId, selectedLocations) { addedCount ->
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
                    val targetEditingLocation = editLocIdx?.let { activeDetails?.locations?.getOrNull(it) }
                    if (editLocIdx != null && targetEditingLocation != null && activeDetails != null) {
                        val targetReportId = activeDetails.report.id
                        CoordinatesEntryDialog(
                            initialLocation = targetEditingLocation,
                            onConfirm = { lat, lon, name, formatKind, formattedText ->
                                editingLocationIndex = null
                                viewModel.updateLocation(
                                    targetReportId = targetReportId,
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

    val previewDetails = currentDetails
    if (showPreviewDialog && previewDetails != null) {
        ReportTextPreviewDialog(
            details = previewDetails,
            preferences = preferences,
            untitledFallback = untitledLabel,
            onCopy = { formattedText ->
                copyReportTextToClipboard(context, view, formattedText)
                scope.launch { snackbarHostState.showSnackbar(reportCopiedMsg) }
            },
            onShare = { selectedTemplateId ->
                val imageUris = currentImagePaths.mapNotNull { path ->
                    viewModel.createContentUri(path)
                }
                val shareIntent = buildFormattedShareReportIntent(
                    details = previewDetails,
                    preferences = preferences,
                    imageUris = imageUris,
                    untitledFallback = untitledLabel,
                    templateIdOverride = selectedTemplateId
                )
                appLockManager.startExternalActivitySafely(
                    context = context,
                    intent = Intent.createChooser(shareIntent, shareTitle)
                )
            },
            onDone = { showPreviewDialog = false }
        )
    }

    val deleteTargetId = currentDetails?.report?.id
    if (showDeleteDialog && deleteTargetId != null) {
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
                        viewModel.deleteReport(deleteTargetId, onDeleted = onDeleted)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReportDetailPageContent(
    details: ReportWithDetails,
    untitledLabel: String,
    extractionMode: AutoCoordinateExtractionMode,
    onExtractCoordinates: (List<ExtractedCoordinate>) -> Unit,
    onCopyCoordinates: (ReportLocation) -> Unit,
    onEditLocation: (Int) -> Unit,
    onOpenCoordinatesInMaps: (ReportLocation) -> Unit,
    formatAttachmentSize: (Long?) -> String?,
    onAttachmentClick: (filePath: String, isImage: Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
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
                val metadataChips = listOfNotNull(
                    details.type?.name,
                    details.source?.name,
                    details.primarySource?.name,
                    details.classification?.name
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    FlowRow(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(end = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        metadataChips.forEachIndexed { chipIndex, chipLabel ->
                            Surface(
                                shape = CircleShape,
                                color = BalaghatTheme.colors.decorativeNavy
                            ) {
                                Text(
                                    text = chipLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (chipIndex == 0 && details.type != null) {
                                        BalaghatTheme.colors.primaryText
                                    } else if (BalaghatTheme.colors.isDark) {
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
                            onClick = { onExtractCoordinates(extractedCandidates) }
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
                            .clickable { onExtractCoordinates(extractedCandidates) }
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
                        onClick = { onCopyCoordinates(location) },
                        onLongClick = { onEditLocation(index) },
                        trailingContent = {
                            TextButton(
                                onClick = { onOpenCoordinatesInMaps(location) }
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
                formatSize = formatAttachmentSize,
                cardCornerRadius = BalaghatDimens.CompactCardCornerRadius,
                tileCornerRadius = BalaghatDimens.TileCornerRadius,
                onItemClick = { _, attachment ->
                    onAttachmentClick(
                        attachment.filePath,
                        attachment.kind == AttachmentKind.IMAGE
                    )
                }
            )
        }
    }
}
