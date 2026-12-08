package com.example.balaghat_app.ui.screens.editor

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.balaghat_app.R
import com.example.balaghat_app.domain.model.AttachmentKind
import com.example.balaghat_app.domain.model.AutoCoordinateExtractionMode
import com.example.balaghat_app.domain.model.InsertDateFormat
import com.example.balaghat_app.domain.model.InsertTimeFormat
import com.example.balaghat_app.domain.model.ReportLimits
import com.example.balaghat_app.domain.model.ReportLocation
import com.example.balaghat_app.domain.model.ReportWithDetails
import com.example.balaghat_app.domain.util.CoordinatesUtils
import com.example.balaghat_app.domain.util.DateTimeUtils
import com.example.balaghat_app.domain.util.ExtractedCoordinate
import com.example.balaghat_app.domain.util.ReportTemplateFormatter
import com.example.balaghat_app.ui.components.CoordinatesEntryDialog
import com.example.balaghat_app.ui.components.ExtractCoordinatesDialog
import com.example.balaghat_app.ui.components.ImageGalleryViewerDialog
import com.example.balaghat_app.ui.components.OneUiCard
import com.example.balaghat_app.ui.components.OneUiDatePickerSheet
import com.example.balaghat_app.ui.components.OneUiDivider
import com.example.balaghat_app.ui.components.OneUiListRow
import com.example.balaghat_app.ui.components.OneUiSelectionRow
import com.example.balaghat_app.ui.components.OneUiSnackbarHost
import com.example.balaghat_app.ui.components.OneUiTimePickerDialog
import com.example.balaghat_app.ui.components.OneUiTopBar
import com.example.balaghat_app.ui.components.ReportAttachmentsGridCard
import com.example.balaghat_app.ui.components.ReportLocationListRow
import com.example.balaghat_app.ui.components.ReportTextPreviewDialog
import com.example.balaghat_app.ui.components.buildFormattedShareReportIntent
import com.example.balaghat_app.ui.components.copyReportTextToClipboard
import com.example.balaghat_app.ui.components.openCoordinatesInMaps
import com.example.balaghat_app.ui.components.performDeleteHaptic
import com.example.balaghat_app.ui.components.performLightConfirmHaptic
import com.example.balaghat_app.ui.screens.lock.LocalAppLockManager
import com.example.balaghat_app.ui.screens.lock.launchExternalSafely
import com.example.balaghat_app.ui.screens.lock.startExternalActivitySafely
import com.example.balaghat_app.ui.theme.BalaghatDimens
import com.example.balaghat_app.ui.theme.BalaghatTheme
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun ReportEditorScreen(
    onClose: () -> Unit,
    onSaved: (Long) -> Unit,
    onDeleted: () -> Unit,
    viewModel: ReportEditorViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val types by viewModel.types.collectAsStateWithLifecycle()
    val sources by viewModel.sources.collectAsStateWithLifecycle()
    val primarySources by viewModel.primarySources.collectAsStateWithLifecycle()
    val classifications by viewModel.classifications.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val view = LocalView.current
    val appLockManager = LocalAppLockManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val descriptionFocusRequester = remember { FocusRequester() }

    var descriptionField by remember {
        mutableStateOf(
            TextFieldValue(
                text = uiState.description,
                selection = TextRange(uiState.description.length)
            )
        )
    }
    LaunchedEffect(uiState.description) {
        if (descriptionField.text != uiState.description) {
            descriptionField = TextFieldValue(
                text = uiState.description,
                selection = TextRange(uiState.description.length)
            )
        }
    }

    var showDiscardDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showInsertTimePicker by remember { mutableStateOf(false) }
    var showInsertDatePicker by remember { mutableStateOf(false) }
    var showTimeFormatMenu by remember { mutableStateOf(false) }
    var showDateFormatMenu by remember { mutableStateOf(false) }
    var pendingTimeInsertFormat by remember(preferences.insertTimeFormat) {
        mutableStateOf(preferences.insertTimeFormat)
    }
    var pendingDateInsertFormat by remember(preferences.insertDateFormat) {
        mutableStateOf(preferences.insertDateFormat)
    }
    var showTypeSheet by remember { mutableStateOf(false) }
    var showNewTypeDialog by remember { mutableStateOf(false) }
    var showSourceSheet by remember { mutableStateOf(false) }
    var showNewSourceDialog by remember { mutableStateOf(false) }
    var showPrimarySourceSheet by remember { mutableStateOf(false) }
    var showNewPrimarySourceDialog by remember { mutableStateOf(false) }
    var showClassificationSheet by remember { mutableStateOf(false) }
    var showNewClassificationDialog by remember { mutableStateOf(false) }
    var showAttachmentSheet by remember { mutableStateOf(false) }
    var showLocationSheet by remember { mutableStateOf(false) }
    var showManualCoordinatesDialog by remember { mutableStateOf(false) }
    var editingLocationIndex by remember { mutableStateOf<Int?>(null) }
    var extractCandidatesToReview by remember { mutableStateOf<List<ExtractedCoordinate>?>(null) }
    var showCleanupPromptBanner by remember { mutableStateOf(false) }
    var galleryStartIndex by remember { mutableStateOf<Int?>(null) }
    var showCameraRationale by remember { mutableStateOf(false) }
    var showLocationRationale by remember { mutableStateOf(false) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var postSavePreviewDetails by remember { mutableStateOf<ReportWithDetails?>(null) }

    val typeNameRequiredMsg = stringResource(R.string.error_type_name_required)
    val sourceNameRequiredMsg = stringResource(R.string.error_source_name_required)
    val primarySourceNameRequiredMsg = stringResource(R.string.error_primary_source_name_required)
    val classificationNameRequiredMsg = stringResource(R.string.error_classification_name_required)
    val cameraDeniedMsg = stringResource(R.string.error_camera_denied)
    val locationDeniedMsg = stringResource(R.string.error_location_denied)
    val locationUnavailableMsg = stringResource(R.string.error_location_unavailable)
    val attachmentLimitMsg = stringResource(R.string.error_attachment_limit)
    val copyAttachmentErrorMsg = stringResource(R.string.error_copy_attachment)
    val noFileAppMsg = stringResource(R.string.error_no_app_for_file)
    val noMapsAppMsg = stringResource(R.string.error_no_maps_app)
    val extractAddedTemplate = stringResource(R.string.extract_coordinates_added)
    val extractNoNewMsg = stringResource(R.string.extract_coordinates_none)
    val removedFromTextMsg = stringResource(R.string.extract_removed_from_text)
    val undoLabel = stringResource(R.string.action_undo)
    val reportCopiedMsg = stringResource(R.string.report_copied)
    val shareTitle = stringResource(R.string.action_share)
    val untitledLabel = stringResource(R.string.untitled_report)
    val locale = remember(preferences.language) {
        Locale.forLanguageTag(preferences.language.tag)
    }

    val insertSnippetIntoDescription: (String) -> Unit = { snippet ->
        val updated = ListFormattingUtils.insertTextAtCursor(descriptionField, snippet)
        descriptionField = updated
        viewModel.updateDescription(updated.text)
        runCatching { descriptionFocusRequester.requestFocus() }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val file = pendingCameraFile
        pendingCameraFile = null
        if (success && file != null) {
            viewModel.addCapturedPhoto(
                tempFile = file,
                onLimitReached = { scope.launch { snackbarHostState.showSnackbar(attachmentLimitMsg) } },
                onError = { scope.launch { snackbarHostState.showSnackbar(copyAttachmentErrorMsg) } }
            )
        } else {
            runCatching { file?.delete() }
        }
    }

    val launchCameraCapture = {
        val (file, uri) = viewModel.createCameraCaptureTarget()
        pendingCameraFile = file
        appLockManager.launchExternalSafely(takePictureLauncher, uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            scope.launch { snackbarHostState.showSnackbar(cameraDeniedMsg) }
        }
    }

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(
            maxItems = ReportLimits.MAX_ATTACHMENTS_PER_REPORT
        )
    ) { uris ->
        viewModel.addAttachmentsFromUris(
            uris = uris,
            kind = AttachmentKind.IMAGE,
            onLimitReached = { scope.launch { snackbarHostState.showSnackbar(attachmentLimitMsg) } },
            onError = { scope.launch { snackbarHostState.showSnackbar(copyAttachmentErrorMsg) } }
        )
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        viewModel.addAttachmentsFromUris(
            uris = uris,
            kind = AttachmentKind.FILE,
            onLimitReached = { scope.launch { snackbarHostState.showSnackbar(attachmentLimitMsg) } },
            onError = { scope.launch { snackbarHostState.showSnackbar(copyAttachmentErrorMsg) } }
        )
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true

        if (!granted) {
            scope.launch { snackbarHostState.showSnackbar(locationDeniedMsg) }
            return@rememberLauncherForActivityResult
        }

        viewModel.addCurrentLocation(
            onUnavailable = { scope.launch { snackbarHostState.showSnackbar(locationUnavailableMsg) } }
        )
    }

    val attemptClose = {
        if (uiState.hasUnsavedChanges) {
            showDiscardDialog = true
        } else {
            viewModel.discardUnsavedFiles()
            onClose()
        }
    }

    BackHandler(enabled = !uiState.isSaving) {
        attemptClose()
    }

    val selectedTypeName = types.firstOrNull { it.id == uiState.selectedTypeId }?.name
        ?: stringResource(R.string.label_choose_type)
    val selectedSourceName = sources.firstOrNull { it.id == uiState.selectedSourceId }?.name
        ?: stringResource(R.string.label_choose_source)
    val selectedPrimarySourceName = primarySources
        .firstOrNull { it.id == uiState.selectedPrimarySourceId }?.name
        ?: stringResource(R.string.label_choose_primary_source)
    val selectedClassificationName = classifications
        .firstOrNull { it.id == uiState.selectedClassificationId }?.name
        ?: stringResource(R.string.label_choose_classification)
    val liveSuggestedCoordinates = remember(
        descriptionField.text,
        uiState.locations,
        preferences.coordinateExtractionMode
    ) {
        if (preferences.coordinateExtractionMode != AutoCoordinateExtractionMode.SUGGEST_CONFIRM) {
            emptyList()
        } else {
            CoordinatesUtils.extractFromText(descriptionField.text).filterNot { candidate ->
                uiState.locations.any { existing ->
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

    val highlightedRangesInDescription = remember(descriptionField.text, uiState.locations) {
        if (uiState.locations.isEmpty()) {
            emptyList()
        } else {
            CoordinatesUtils.findMatchingCoordinateRanges(
                rawText = descriptionField.text,
                targets = uiState.locations.map { it.latitude to it.longitude }
            )
        }
    }
    val highlightBgColor = if (BalaghatTheme.colors.isDark) {
        Color.White.copy(alpha = 0.16f)
    } else {
        BalaghatTheme.colors.accent.copy(alpha = 0.14f)
    }
    val highlightTextColor = if (BalaghatTheme.colors.isDark) {
        Color(0xFFE5E5E5)
    } else {
        BalaghatTheme.colors.accent
    }
    val coordinateHighlightTransformation = remember(
        highlightedRangesInDescription,
        highlightBgColor,
        highlightTextColor
    ) {
        CoordinateHighlightTransformation(
            ranges = highlightedRangesInDescription,
            highlightBackground = highlightBgColor,
            highlightTextColor = highlightTextColor
        )
    }
    val removeExtractedFromDescription: () -> Unit = {
        if (highlightedRangesInDescription.isNotEmpty()) {
            val previousField = descriptionField
            val cleanedText = CoordinatesUtils.removeRangesFromText(
                rawText = previousField.text,
                rangesToRemove = highlightedRangesInDescription
            )
            val newCursor = previousField.selection.start.coerceIn(0, cleanedText.length)
            descriptionField = TextFieldValue(
                text = cleanedText,
                selection = TextRange(newCursor)
            )
            viewModel.updateDescription(cleanedText)
            showCleanupPromptBanner = false
            view.performLightConfirmHaptic()
            scope.launch {
                val result = snackbarHostState.showSnackbar(
                    message = removedFromTextMsg,
                    actionLabel = undoLabel,
                    duration = SnackbarDuration.Short
                )
                if (result == SnackbarResult.ActionPerformed) {
                    descriptionField = previousField
                    viewModel.updateDescription(previousField.text)
                    showCleanupPromptBanner = true
                }
            }
        }
    }

    Scaffold(
        containerColor = BalaghatTheme.colors.card,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            OneUiSnackbarHost(
                hostState = snackbarHostState,
                bottomPadding = 16.dp,
                applyNavigationBarsPadding = false,
                applyImePadding = false
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BalaghatTheme.colors.card)
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                AnimatedVisibility(
                    visible = showCleanupPromptBanner && highlightedRangesInDescription.isNotEmpty()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(thickness = 0.6.dp, color = BalaghatTheme.colors.divider)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = highlightBgColor
                            ) {
                                Box(
                                    modifier = Modifier.padding(6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteSweep,
                                        contentDescription = null,
                                        tint = highlightTextColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.extract_remove_from_text_prompt),
                                style = MaterialTheme.typography.labelLarge,
                                color = BalaghatTheme.colors.primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = removeExtractedFromDescription) {
                                Text(
                                    text = stringResource(R.string.action_remove_from_text),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = highlightTextColor
                                )
                            }
                            IconButton(
                                onClick = { showCleanupPromptBanner = false },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.action_cancel),
                                    tint = BalaghatTheme.colors.secondaryText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
                AnimatedVisibility(visible = liveSuggestedCoordinates.isNotEmpty()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(thickness = 0.6.dp, color = BalaghatTheme.colors.divider)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { extractCandidatesToReview = liveSuggestedCoordinates }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = BalaghatTheme.colors.decorativeNavy
                            ) {
                                Box(
                                    modifier = Modifier.padding(6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = null,
                                        tint = BalaghatTheme.colors.accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = stringResource(
                                    R.string.extract_coordinates_banner,
                                    liveSuggestedCoordinates.size
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = BalaghatTheme.colors.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 6.dp),
                    shape = CircleShape,
                    color = BalaghatTheme.colors.decorativeNavy,
                    shadowElevation = 0.dp,
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        IconButton(
                            onClick = {
                                if (uiState.attachments.size >= ReportLimits.MAX_ATTACHMENTS_PER_REPORT) {
                                    scope.launch { snackbarHostState.showSnackbar(attachmentLimitMsg) }
                                } else {
                                    showAttachmentSheet = true
                                }
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoCamera,
                                contentDescription = stringResource(R.string.label_attachment),
                                tint = BalaghatTheme.colors.primaryText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = { showLocationSheet = true },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = stringResource(R.string.label_location),
                                tint = BalaghatTheme.colors.primaryText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Box {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .combinedClickable(
                                        onClick = {
                                            pendingTimeInsertFormat = preferences.insertTimeFormat
                                            showInsertTimePicker = true
                                        },
                                        onLongClick = {
                                            view.performLightConfirmHaptic()
                                            showTimeFormatMenu = true
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Schedule,
                                    contentDescription = stringResource(R.string.label_insert_time),
                                    tint = BalaghatTheme.colors.primaryText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            DropdownMenu(
                                expanded = showTimeFormatMenu,
                                onDismissRequest = { showTimeFormatMenu = false },
                                containerColor = BalaghatTheme.colors.card
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(R.string.action_insert_now_time),
                                            color = BalaghatTheme.colors.primaryText,
                                            fontWeight = FontWeight.Medium
                                        )
                                    },
                                    onClick = {
                                        showTimeFormatMenu = false
                                        insertSnippetIntoDescription(
                                            DateTimeUtils.formatTimeForInsert(
                                                LocalTime.now(),
                                                preferences.insertTimeFormat,
                                                locale
                                            )
                                        )
                                    }
                                )
                                HorizontalDivider(thickness = 0.6.dp, color = BalaghatTheme.colors.divider)
                                val timeFormats = listOf(
                                    InsertTimeFormat.NUMERIC_24H to stringResource(R.string.format_time_numeric_24),
                                    InsertTimeFormat.NUMERIC_12H to stringResource(R.string.format_time_numeric_12),
                                    InsertTimeFormat.TEXTUAL to stringResource(R.string.format_time_textual)
                                )
                                timeFormats.forEach { (fmt, label) ->
                                    val selected = preferences.insertTimeFormat == fmt
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = label,
                                                color = BalaghatTheme.colors.primaryText
                                            )
                                        },
                                        trailingIcon = if (selected) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Outlined.Check,
                                                    contentDescription = null,
                                                    tint = BalaghatTheme.colors.accent,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        } else {
                                            null
                                        },
                                        onClick = {
                                            showTimeFormatMenu = false
                                            viewModel.setInsertTimeFormat(fmt)
                                            pendingTimeInsertFormat = fmt
                                            showInsertTimePicker = true
                                        }
                                    )
                                }
                            }
                        }

                        Box {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .combinedClickable(
                                        onClick = {
                                            pendingDateInsertFormat = preferences.insertDateFormat
                                            showInsertDatePicker = true
                                        },
                                        onLongClick = {
                                            view.performLightConfirmHaptic()
                                            showDateFormatMenu = true
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarToday,
                                    contentDescription = stringResource(R.string.label_insert_date),
                                    tint = BalaghatTheme.colors.primaryText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            DropdownMenu(
                                expanded = showDateFormatMenu,
                                onDismissRequest = { showDateFormatMenu = false },
                                containerColor = BalaghatTheme.colors.card
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(R.string.action_insert_today_date),
                                            color = BalaghatTheme.colors.primaryText,
                                            fontWeight = FontWeight.Medium
                                        )
                                    },
                                    onClick = {
                                        showDateFormatMenu = false
                                        insertSnippetIntoDescription(
                                            DateTimeUtils.formatDateForInsert(
                                                LocalDate.now(),
                                                preferences.insertDateFormat,
                                                locale
                                            )
                                        )
                                    }
                                )
                                HorizontalDivider(thickness = 0.6.dp, color = BalaghatTheme.colors.divider)
                                val dateFormats = listOf(
                                    InsertDateFormat.NUMERIC to stringResource(R.string.format_date_numeric),
                                    InsertDateFormat.TEXTUAL_SHORT to stringResource(R.string.format_date_textual_short),
                                    InsertDateFormat.TEXTUAL_FULL to stringResource(R.string.format_date_textual_full)
                                )
                                dateFormats.forEach { (fmt, label) ->
                                    val selected = preferences.insertDateFormat == fmt
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = label,
                                                color = BalaghatTheme.colors.primaryText
                                            )
                                        },
                                        trailingIcon = if (selected) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Outlined.Check,
                                                    contentDescription = null,
                                                    tint = BalaghatTheme.colors.accent,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        } else {
                                            null
                                        },
                                        onClick = {
                                            showDateFormatMenu = false
                                            viewModel.setInsertDateFormat(fmt)
                                            pendingDateInsertFormat = fmt
                                            showInsertDatePicker = true
                                        }
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = {
                                val updated = ListFormattingUtils.toggleBulletList(descriptionField)
                                descriptionField = updated
                                viewModel.updateDescription(updated.text)
                                runCatching { descriptionFocusRequester.requestFocus() }
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.FormatListBulleted,
                                contentDescription = stringResource(R.string.label_bullet_list),
                                tint = BalaghatTheme.colors.primaryText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                val updated = ListFormattingUtils.toggleNumberedList(descriptionField)
                                descriptionField = updated
                                viewModel.updateDescription(updated.text)
                                runCatching { descriptionFocusRequester.requestFocus() }
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FormatListNumbered,
                                contentDescription = stringResource(R.string.label_numbered_list),
                                tint = BalaghatTheme.colors.primaryText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = BalaghatTheme.colors.accent)
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            OneUiTopBar(
                title = "",
                showBack = true,
                onBackClick = attemptClose,
                titleContent = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = DateTimeUtils.formatDate(uiState.selectedDate),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = BalaghatTheme.colors.primaryText,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showDatePicker = true }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = DateTimeUtils.formatTime(uiState.selectedTime),
                            style = MaterialTheme.typography.bodyMedium,
                            color = BalaghatTheme.colors.secondaryText,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showTimePicker = true }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                },
                actions = {
                    if (uiState.isEditMode) {
                        Box {
                            IconButton(onClick = { showMoreMenu = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.MoreVert,
                                    contentDescription = stringResource(R.string.action_more),
                                    tint = BalaghatTheme.colors.secondaryText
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
                                            text = stringResource(R.string.action_delete),
                                            color = BalaghatTheme.colors.primaryText
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = null,
                                            tint = BalaghatTheme.colors.primaryText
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

                    Button(
                        enabled = !uiState.isSaving,
                        onClick = {
                            viewModel.saveReport(
                                onSaved = { savedId, previewDetails ->
                                    view.performLightConfirmHaptic()
                                    if (previewDetails != null) {
                                        postSavePreviewDetails = previewDetails
                                    } else {
                                        onSaved(savedId)
                                    }
                                }
                            )
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BalaghatTheme.colors.accent,
                            contentColor = BalaghatTheme.colors.onAccent
                        ),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .height(36.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.action_save),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
            )

            val hasLocationsSection = uiState.locations.isNotEmpty() || uiState.isResolvingLocation
            val hasAttachmentsSection = uiState.attachments.isNotEmpty()
            val sectionCardColor = if (BalaghatTheme.colors.isDark) {
                BalaghatTheme.colors.selectedTabSurface
            } else {
                BalaghatTheme.colors.background
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 12.dp, bottom = 24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                ) {
                    BasicTextField(
                        value = uiState.title,
                        onValueChange = viewModel::updateTitle,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = BalaghatTheme.colors.primaryText
                        ),
                        cursorBrush = SolidColor(BalaghatTheme.colors.accent),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = { innerTextField ->
                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (uiState.title.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.hint_report_title),
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = BalaghatTheme.colors.secondaryText.copy(alpha = 0.65f)
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(thickness = 0.8.dp, color = BalaghatTheme.colors.divider)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EditorCategoryChip(
                            label = selectedTypeName,
                            isSelected = uiState.selectedTypeId != null,
                            onClick = { showTypeSheet = true }
                        )
                        EditorCategoryChip(
                            label = selectedSourceName,
                            isSelected = uiState.selectedSourceId != null,
                            onClick = { showSourceSheet = true }
                        )
                        EditorCategoryChip(
                            label = selectedPrimarySourceName,
                            isSelected = uiState.selectedPrimarySourceId != null,
                            onClick = { showPrimarySourceSheet = true }
                        )
                        EditorCategoryChip(
                            label = selectedClassificationName,
                            isSelected = uiState.selectedClassificationId != null,
                            onClick = { showClassificationSheet = true }
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    BasicTextField(
                        value = descriptionField,
                        onValueChange = { incoming ->
                            val formatted = ListFormattingUtils.handleTextChangeWithAutoList(
                                previous = descriptionField,
                                incoming = incoming
                            )
                            descriptionField = formatted
                            viewModel.updateDescription(formatted.text)
                        },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            lineHeight = 26.sp,
                            color = BalaghatTheme.colors.primaryText
                        ),
                        cursorBrush = SolidColor(BalaghatTheme.colors.accent),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences
                        ),
                        visualTransformation = coordinateHighlightTransformation,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 180.dp)
                            .focusRequester(descriptionFocusRequester),
                        decorationBox = { innerTextField ->
                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (descriptionField.text.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.hint_report_description),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = BalaghatTheme.colors.secondaryText.copy(alpha = 0.7f)
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )
                }

                if (hasLocationsSection) {
                    Spacer(modifier = Modifier.height(16.dp))
                    OneUiCard(
                        containerColor = sectionCardColor,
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
                            if (highlightedRangesInDescription.isNotEmpty() && !showCleanupPromptBanner) {
                                TextButton(onClick = removeExtractedFromDescription) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteSweep,
                                        contentDescription = null,
                                        tint = highlightTextColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.action_remove_from_text),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = highlightTextColor
                                    )
                                }
                            }
                        }
                        uiState.locations.forEachIndexed { index, location ->
                            ReportLocationListRow(
                                location = location,
                                onClick = { editingLocationIndex = index },
                                trailingContent = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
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
                                        IconButton(
                                            onClick = { viewModel.removeLocation(index) }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = null,
                                                tint = BalaghatTheme.colors.secondaryText,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            )
                            if (index < uiState.locations.lastIndex || uiState.isResolvingLocation) {
                                OneUiDivider()
                            }
                        }
                        if (uiState.isResolvingLocation) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = BalaghatTheme.colors.accent
                                )
                            }
                        }
                    }
                }

                if (hasAttachmentsSection) {
                    val editorImagePaths = remember(uiState.attachments) {
                        uiState.attachments
                            .filter { it.kind == AttachmentKind.IMAGE }
                            .map { it.filePath }
                    }
                    Spacer(modifier = Modifier.height(if (hasLocationsSection) 12.dp else 16.dp))
                    ReportAttachmentsGridCard(
                        attachments = uiState.attachments,
                        formatSize = viewModel::formatAttachmentSize,
                        onItemClick = { _, attachment ->
                            if (attachment.kind == AttachmentKind.IMAGE) {
                                val imgIndex = editorImagePaths.indexOf(attachment.filePath)
                                galleryStartIndex = imgIndex.coerceAtLeast(0)
                            } else {
                                val uri = viewModel.createAttachmentContentUri(attachment.filePath)
                                if (uri == null) {
                                    scope.launch { snackbarHostState.showSnackbar(noFileAppMsg) }
                                } else {
                                    val mime = viewModel.resolveAttachmentMimeType(attachment.filePath)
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
                        },
                        onRemoveItem = { index, _ ->
                            viewModel.removeAttachment(index)
                        },
                        cardContainerColor = sectionCardColor,
                        tileContainerColor = BalaghatTheme.colors.card,
                        cardCornerRadius = BalaghatDimens.CompactCardCornerRadius,
                        tileCornerRadius = BalaghatDimens.TileCornerRadius
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        OneUiDatePickerSheet(
            initialDate = uiState.selectedDate,
            weekStartDay = preferences.weekStartDay,
            locale = locale,
            onDateSelected = viewModel::updateDate,
            onDismiss = { showDatePicker = false }
        )
    }

    if (showTimePicker) {
        OneUiTimePickerDialog(
            initialTime = uiState.selectedTime,
            onTimeSelected = viewModel::updateTime,
            onDismiss = { showTimePicker = false }
        )
    }

    if (showInsertDatePicker) {
        OneUiDatePickerSheet(
            initialDate = LocalDate.now(),
            weekStartDay = preferences.weekStartDay,
            locale = locale,
            onDateSelected = {},
            onDismiss = { showInsertDatePicker = false },
            titleText = stringResource(R.string.label_insert_date),
            initialInsertFormat = pendingDateInsertFormat,
            onInsertFormatted = { date, format ->
                viewModel.setInsertDateFormat(format)
                insertSnippetIntoDescription(
                    DateTimeUtils.formatDateForInsert(date, format, locale)
                )
            }
        )
    }

    if (showInsertTimePicker) {
        OneUiTimePickerDialog(
            initialTime = LocalTime.now().withSecond(0).withNano(0),
            onTimeSelected = {},
            onDismiss = { showInsertTimePicker = false },
            titleText = stringResource(R.string.label_insert_time),
            locale = locale,
            initialInsertFormat = pendingTimeInsertFormat,
            onInsertFormatted = { time, format ->
                viewModel.setInsertTimeFormat(format)
                insertSnippetIntoDescription(
                    DateTimeUtils.formatTimeForInsert(time, format, locale)
                )
            }
        )
    }

    if (showTypeSheet) {
        OptionalCategoryPickerSheet(
            title = stringResource(R.string.label_choose_type),
            noItemLabel = stringResource(R.string.label_no_type),
            newItemLabel = stringResource(R.string.label_new_type),
            items = types.map { it.id to it.name },
            selectedId = uiState.selectedTypeId,
            onSelect = { typeId ->
                viewModel.selectType(typeId)
                showTypeSheet = false
            },
            onRequestNew = {
                showTypeSheet = false
                showNewTypeDialog = true
            },
            onDismiss = { showTypeSheet = false }
        )
    }

    if (showNewTypeDialog) {
        NewCategoryDialog(
            title = stringResource(R.string.label_new_type),
            placeholder = stringResource(R.string.hint_new_type_name),
            onConfirm = { name ->
                viewModel.createNewTypeAndSelect(
                    name = name,
                    onError = { scope.launch { snackbarHostState.showSnackbar(typeNameRequiredMsg) } }
                )
                showNewTypeDialog = false
            },
            onDismiss = { showNewTypeDialog = false }
        )
    }

    if (showSourceSheet) {
        OptionalCategoryPickerSheet(
            title = stringResource(R.string.label_choose_source),
            noItemLabel = stringResource(R.string.label_no_source),
            newItemLabel = stringResource(R.string.label_new_source),
            items = sources.map { it.id to it.name },
            selectedId = uiState.selectedSourceId,
            onSelect = { sourceId ->
                viewModel.selectSource(sourceId)
                showSourceSheet = false
            },
            onRequestNew = {
                showSourceSheet = false
                showNewSourceDialog = true
            },
            onDismiss = { showSourceSheet = false }
        )
    }

    if (showNewSourceDialog) {
        NewCategoryDialog(
            title = stringResource(R.string.label_new_source),
            placeholder = stringResource(R.string.hint_new_source_name),
            onConfirm = { name ->
                viewModel.createNewSourceAndSelect(
                    name = name,
                    onError = { scope.launch { snackbarHostState.showSnackbar(sourceNameRequiredMsg) } }
                )
                showNewSourceDialog = false
            },
            onDismiss = { showNewSourceDialog = false }
        )
    }

    if (showPrimarySourceSheet) {
        OptionalCategoryPickerSheet(
            title = stringResource(R.string.label_choose_primary_source),
            noItemLabel = stringResource(R.string.label_no_primary_source),
            newItemLabel = stringResource(R.string.label_new_primary_source),
            items = primarySources.map { it.id to it.name },
            selectedId = uiState.selectedPrimarySourceId,
            onSelect = { id ->
                viewModel.selectPrimarySource(id)
                showPrimarySourceSheet = false
            },
            onRequestNew = {
                showPrimarySourceSheet = false
                showNewPrimarySourceDialog = true
            },
            onDismiss = { showPrimarySourceSheet = false }
        )
    }

    if (showNewPrimarySourceDialog) {
        NewCategoryDialog(
            title = stringResource(R.string.label_new_primary_source),
            placeholder = stringResource(R.string.hint_new_primary_source_name),
            onConfirm = { name ->
                viewModel.createNewPrimarySourceAndSelect(
                    name = name,
                    onError = { scope.launch { snackbarHostState.showSnackbar(primarySourceNameRequiredMsg) } }
                )
                showNewPrimarySourceDialog = false
            },
            onDismiss = { showNewPrimarySourceDialog = false }
        )
    }

    if (showClassificationSheet) {
        OptionalCategoryPickerSheet(
            title = stringResource(R.string.label_choose_classification),
            noItemLabel = stringResource(R.string.label_no_classification),
            newItemLabel = stringResource(R.string.label_new_classification),
            items = classifications.map { it.id to it.name },
            selectedId = uiState.selectedClassificationId,
            onSelect = { id ->
                viewModel.selectClassification(id)
                showClassificationSheet = false
            },
            onRequestNew = {
                showClassificationSheet = false
                showNewClassificationDialog = true
            },
            onDismiss = { showClassificationSheet = false }
        )
    }

    if (showNewClassificationDialog) {
        NewCategoryDialog(
            title = stringResource(R.string.label_new_classification),
            placeholder = stringResource(R.string.hint_new_classification_name),
            onConfirm = { name ->
                viewModel.createNewClassificationAndSelect(
                    name = name,
                    onError = { scope.launch { snackbarHostState.showSnackbar(classificationNameRequiredMsg) } }
                )
                showNewClassificationDialog = false
            },
            onDismiss = { showNewClassificationDialog = false }
        )
    }

    if (showAttachmentSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAttachmentSheet = false },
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
                OneUiListRow(
                    title = stringResource(R.string.label_take_photo),
                    leadingIcon = Icons.Outlined.PhotoCamera,
                    showChevron = false,
                    onClick = {
                        showAttachmentSheet = false
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            launchCameraCapture()
                        } else {
                            showCameraRationale = true
                        }
                    }
                )
                OneUiDivider()
                OneUiListRow(
                    title = stringResource(R.string.label_pick_gallery),
                    leadingIcon = Icons.Outlined.PhotoLibrary,
                    showChevron = false,
                    onClick = {
                        showAttachmentSheet = false
                        appLockManager.launchExternalSafely(
                            galleryPickerLauncher,
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
                OneUiDivider()
                OneUiListRow(
                    title = stringResource(R.string.label_pick_file),
                    leadingIcon = Icons.Outlined.AttachFile,
                    showChevron = false,
                    onClick = {
                        showAttachmentSheet = false
                        appLockManager.launchExternalSafely(filePickerLauncher, arrayOf("*/*"))
                    }
                )
            }
        }
    }

    if (showLocationSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showLocationSheet = false },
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
                OneUiListRow(
                    title = stringResource(R.string.label_current_location),
                    leadingIcon = Icons.Outlined.MyLocation,
                    showChevron = false,
                    onClick = {
                        showLocationSheet = false
                        if (viewModel.hasLocationPermission()) {
                            viewModel.addCurrentLocation(
                                onUnavailable = { scope.launch { snackbarHostState.showSnackbar(locationUnavailableMsg) } }
                            )
                        } else {
                            showLocationRationale = true
                        }
                    }
                )
                OneUiDivider()
                OneUiListRow(
                    title = stringResource(R.string.label_manual_coordinates),
                    leadingIcon = Icons.Outlined.Edit,
                    showChevron = false,
                    onClick = {
                        showLocationSheet = false
                        editingLocationIndex = null
                        showManualCoordinatesDialog = true
                    }
                )
                OneUiDivider()
                OneUiListRow(
                    title = stringResource(R.string.extract_coordinates_action),
                    leadingIcon = Icons.Outlined.Search,
                    showChevron = false,
                    onClick = {
                        showLocationSheet = false
                        val found = CoordinatesUtils.extractFromText(descriptionField.text)
                            .filterNot { candidate ->
                                uiState.locations.any { existing ->
                                    CoordinatesUtils.isNearEqual(
                                        existing.latitude,
                                        existing.longitude,
                                        candidate.latitude,
                                        candidate.longitude
                                    )
                                }
                            }
                        if (found.isEmpty()) {
                            scope.launch { snackbarHostState.showSnackbar(extractNoNewMsg) }
                        } else {
                            extractCandidatesToReview = found
                        }
                    }
                )
            }
        }
    }

    val editIndex = editingLocationIndex
    val editingLocation = editIndex?.let { uiState.locations.getOrNull(it) }
    if (showManualCoordinatesDialog || editingLocation != null) {
        CoordinatesEntryDialog(
            initialLocation = editingLocation,
            onConfirm = { lat, lon, name, formatKind, formattedText ->
                showManualCoordinatesDialog = false
                if (editIndex != null && editingLocation != null) {
                    editingLocationIndex = null
                    viewModel.updateLocation(
                        index = editIndex,
                        latitude = lat,
                        longitude = lon,
                        name = name,
                        formatKind = formatKind,
                        formattedText = formattedText
                    )
                } else {
                    viewModel.addLocation(
                        latitude = lat,
                        longitude = lon,
                        name = name,
                        formatKind = formatKind,
                        formattedText = formattedText
                    )
                }
            },
            onDismiss = {
                showManualCoordinatesDialog = false
                editingLocationIndex = null
            }
        )
    }

    if (galleryStartIndex != null) {
        val editorImagePaths = uiState.attachments
            .filter { it.kind == AttachmentKind.IMAGE }
            .map { it.filePath }
        ImageGalleryViewerDialog(
            imagePaths = editorImagePaths,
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
                val added = viewModel.addExtractedLocations(items = selectedLocations)
                if (added > 0) {
                    val updatedTargets = (uiState.locations + selectedLocations).map { it.latitude to it.longitude }
                    if (CoordinatesUtils.findMatchingCoordinateRanges(descriptionField.text, updatedTargets).isNotEmpty()) {
                        showCleanupPromptBanner = true
                    }
                    scope.launch {
                        snackbarHostState.showSnackbar(String.format(extractAddedTemplate, added))
                    }
                }
            },
            onDismiss = { extractCandidatesToReview = null }
        )
    }

    if (showCameraRationale) {
        AlertDialog(
            onDismissRequest = { showCameraRationale = false },
            containerColor = BalaghatTheme.colors.card,
            title = { Text(text = stringResource(R.string.permission_camera_title)) },
            text = { Text(text = stringResource(R.string.permission_camera_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCameraRationale = false
                        appLockManager.launchExternalSafely(
                            cameraPermissionLauncher,
                            Manifest.permission.CAMERA
                        )
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_allow),
                        color = BalaghatTheme.colors.accent
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showCameraRationale = false }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = BalaghatTheme.colors.secondaryText
                    )
                }
            }
        )
    }

    if (showLocationRationale) {
        AlertDialog(
            onDismissRequest = {
                showLocationRationale = false
            },
            containerColor = BalaghatTheme.colors.card,
            title = { Text(text = stringResource(R.string.permission_location_title)) },
            text = { Text(text = stringResource(R.string.permission_location_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLocationRationale = false
                        appLockManager.launchExternalSafely(
                            locationPermissionLauncher,
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_allow),
                        color = BalaghatTheme.colors.accent
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showLocationRationale = false
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = BalaghatTheme.colors.secondaryText
                    )
                }
            }
        )
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            containerColor = BalaghatTheme.colors.card,
            title = {
                Text(
                    text = stringResource(R.string.dialog_discard_title),
                    color = BalaghatTheme.colors.primaryText
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.dialog_discard_message),
                    color = BalaghatTheme.colors.secondaryText
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        viewModel.discardUnsavedFiles()
                        onClose()
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_discard),
                        color = BalaghatTheme.colors.accent
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text(
                        text = stringResource(R.string.action_keep_editing),
                        color = BalaghatTheme.colors.secondaryText
                    )
                }
            }
        )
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

    postSavePreviewDetails?.let { savedDetails ->
        ReportTextPreviewDialog(
            details = savedDetails,
            preferences = preferences,
            untitledFallback = untitledLabel,
            onCopy = { formattedText ->
                copyReportTextToClipboard(context, view, formattedText)
                scope.launch { snackbarHostState.showSnackbar(reportCopiedMsg) }
            },
            onShare = { selectedTemplateId ->
                val imageUris = savedDetails.attachments
                    .filter { it.kind == AttachmentKind.IMAGE }
                    .mapNotNull { viewModel.createContentUri(it.filePath) }
                val shareIntent = buildFormattedShareReportIntent(
                    details = savedDetails,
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
            onDone = {
                val savedId = savedDetails.report.id
                postSavePreviewDetails = null
                onSaved(savedId)
            }
        )
    }
}

@Composable
private fun EditorCategoryChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val contentColor = if (isSelected) {
        BalaghatTheme.colors.primaryText
    } else {
        BalaghatTheme.colors.secondaryText
    }
    Surface(
        shape = CircleShape,
        color = BalaghatTheme.colors.decorativeNavy,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OptionalCategoryPickerSheet(
    title: String,
    noItemLabel: String,
    newItemLabel: String,
    items: List<Pair<Long, String>>,
    selectedId: Long?,
    onSelect: (Long?) -> Unit,
    onRequestNew: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = BalaghatTheme.colors.primaryText,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                OneUiSelectionRow(
                    title = noItemLabel,
                    selected = selectedId == null,
                    onClick = { onSelect(null) }
                )
                items.forEach { (id, name) ->
                    OneUiDivider()
                    OneUiSelectionRow(
                        title = name,
                        selected = id == selectedId,
                        onClick = { onSelect(id) }
                    )
                }
            }
            OneUiDivider()
            OneUiListRow(
                title = newItemLabel,
                titleColor = BalaghatTheme.colors.accent,
                leadingIcon = Icons.Outlined.Add,
                leadingIconTint = BalaghatTheme.colors.accent,
                showChevron = false,
                onClick = onRequestNew
            )
        }
    }
}

@Composable
private fun NewCategoryDialog(
    title: String,
    placeholder: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BalaghatTheme.colors.card,
        title = {
            Text(
                text = title,
                color = BalaghatTheme.colors.primaryText
            )
        },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                placeholder = {
                    Text(
                        text = placeholder,
                        color = BalaghatTheme.colors.secondaryText
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BalaghatTheme.colors.accent,
                    unfocusedBorderColor = BalaghatTheme.colors.divider,
                    focusedContainerColor = BalaghatTheme.colors.tabContainer,
                    unfocusedContainerColor = BalaghatTheme.colors.tabContainer,
                    cursorColor = BalaghatTheme.colors.accent,
                    focusedTextColor = BalaghatTheme.colors.primaryText,
                    unfocusedTextColor = BalaghatTheme.colors.primaryText
                ),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name) },
                enabled = name.isNotBlank()
            ) {
                Text(
                    text = stringResource(R.string.action_save),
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

private class CoordinateHighlightTransformation(
    private val ranges: List<IntRange>,
    private val highlightBackground: Color,
    private val highlightTextColor: Color
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        if (ranges.isEmpty() || text.isEmpty()) {
            return TransformedText(text, OffsetMapping.Identity)
        }
        val builder = AnnotatedString.Builder(text)
        for (range in ranges) {
            val start = range.first.coerceIn(0, text.length)
            val end = (range.last + 1).coerceIn(start, text.length)
            if (start < end) {
                builder.addStyle(
                    style = SpanStyle(
                        background = highlightBackground,
                        color = highlightTextColor,
                        fontWeight = FontWeight.Medium,
                        textDecoration = TextDecoration.Underline
                    ),
                    start = start,
                    end = end
                )
            }
        }
        return TransformedText(builder.toAnnotatedString(), OffsetMapping.Identity)
    }

    override fun equals(other: Any?): Boolean =
        other is CoordinateHighlightTransformation &&
            ranges == other.ranges &&
            highlightBackground == other.highlightBackground &&
            highlightTextColor == other.highlightTextColor

    override fun hashCode(): Int {
        var result = ranges.hashCode()
        result = 31 * result + highlightBackground.hashCode()
        result = 31 * result + highlightTextColor.hashCode()
        return result
    }
}
