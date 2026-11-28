package com.example.balaghat_app.ui.screens.editor

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.example.balaghat_app.R
import com.example.balaghat_app.domain.model.AttachmentKind
import com.example.balaghat_app.domain.model.ReportAttachment
import com.example.balaghat_app.domain.model.ReportLimits
import com.example.balaghat_app.domain.model.ReportLocation
import com.example.balaghat_app.domain.model.ReportSource
import com.example.balaghat_app.domain.model.ReportType
import com.example.balaghat_app.domain.util.DateTimeUtils
import com.example.balaghat_app.ui.components.OneUiDatePickerSheet
import com.example.balaghat_app.ui.components.OneUiDivider
import com.example.balaghat_app.ui.components.OneUiListRow
import com.example.balaghat_app.ui.components.OneUiSelectionRow
import com.example.balaghat_app.ui.components.OneUiTimePickerDialog
import com.example.balaghat_app.ui.components.OneUiTopBar
import com.example.balaghat_app.ui.components.performDeleteHaptic
import com.example.balaghat_app.ui.components.performLightConfirmHaptic
import com.example.balaghat_app.ui.map.MapLocationPickerDialog
import com.example.balaghat_app.ui.map.OsmdroidSupport
import com.example.balaghat_app.ui.theme.BalaghatDimens
import com.example.balaghat_app.ui.theme.BalaghatTheme
import kotlinx.coroutines.launch
import org.osmdroid.util.GeoPoint
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val view = LocalView.current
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
    var showTypeSheet by remember { mutableStateOf(false) }
    var showNewTypeDialog by remember { mutableStateOf(false) }
    var showSourceSheet by remember { mutableStateOf(false) }
    var showNewSourceDialog by remember { mutableStateOf(false) }
    var showAttachmentSheet by remember { mutableStateOf(false) }
    var showLocationSheet by remember { mutableStateOf(false) }
    var showMapPicker by remember { mutableStateOf(false) }
    var showCameraRationale by remember { mutableStateOf(false) }
    var showLocationRationale by remember { mutableStateOf(false) }
    var pendingLocationForMapCallback by remember { mutableStateOf<((GeoPoint) -> Unit)?>(null) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    val typeNameRequiredMsg = stringResource(R.string.error_type_name_required)
    val sourceNameRequiredMsg = stringResource(R.string.error_source_name_required)
    val cameraDeniedMsg = stringResource(R.string.error_camera_denied)
    val locationDeniedMsg = stringResource(R.string.error_location_denied)
    val locationUnavailableMsg = stringResource(R.string.error_location_unavailable)
    val attachmentLimitMsg = stringResource(R.string.error_attachment_limit)
    val locationLimitMsg = stringResource(R.string.error_location_limit)
    val copyAttachmentErrorMsg = stringResource(R.string.error_copy_attachment)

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
        takePictureLauncher.launch(uri)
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
        val mapCallback = pendingLocationForMapCallback
        pendingLocationForMapCallback = null

        if (!granted) {
            scope.launch { snackbarHostState.showSnackbar(locationDeniedMsg) }
            return@rememberLauncherForActivityResult
        }

        if (mapCallback != null) {
            viewModel.fetchCurrentCoordinates { coords ->
                if (coords == null) {
                    scope.launch { snackbarHostState.showSnackbar(locationUnavailableMsg) }
                } else {
                    mapCallback(GeoPoint(coords.latitude, coords.longitude))
                }
            }
        } else {
            viewModel.addCurrentLocation(
                onLimitReached = { scope.launch { snackbarHostState.showSnackbar(locationLimitMsg) } },
                onUnavailable = { scope.launch { snackbarHostState.showSnackbar(locationUnavailableMsg) } }
            )
        }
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
        ?: stringResource(R.string.default_type_general)
    val selectedSourceName = sources.firstOrNull { it.id == uiState.selectedSourceId }?.name
        ?: stringResource(R.string.label_choose_source)

    Scaffold(
        containerColor = BalaghatTheme.colors.card,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BalaghatTheme.colors.card)
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                HorizontalDivider(thickness = 0.6.dp, color = BalaghatTheme.colors.divider)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .padding(horizontal = 8.dp),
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
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoCamera,
                            contentDescription = stringResource(R.string.label_attachment),
                            tint = BalaghatTheme.colors.primaryText
                        )
                    }
                    IconButton(
                        onClick = {
                            if (uiState.locations.size >= ReportLimits.MAX_LOCATIONS_PER_REPORT) {
                                scope.launch { snackbarHostState.showSnackbar(locationLimitMsg) }
                            } else {
                                showLocationSheet = true
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = stringResource(R.string.label_location),
                            tint = BalaghatTheme.colors.primaryText
                        )
                    }
                    IconButton(onClick = { showTimePicker = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = stringResource(R.string.label_time),
                            tint = BalaghatTheme.colors.primaryText
                        )
                    }
                    IconButton(
                        onClick = {
                            val updated = ListFormattingUtils.toggleBulletList(descriptionField)
                            descriptionField = updated
                            viewModel.updateDescription(updated.text)
                            runCatching { descriptionFocusRequester.requestFocus() }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.FormatListBulleted,
                            contentDescription = stringResource(R.string.label_bullet_list),
                            tint = BalaghatTheme.colors.primaryText
                        )
                    }
                    IconButton(
                        onClick = {
                            val updated = ListFormattingUtils.toggleNumberedList(descriptionField)
                            descriptionField = updated
                            viewModel.updateDescription(updated.text)
                            runCatching { descriptionFocusRequester.requestFocus() }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FormatListNumbered,
                            contentDescription = stringResource(R.string.label_numbered_list),
                            tint = BalaghatTheme.colors.primaryText
                        )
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
                                onSaved = { savedId ->
                                    view.performLightConfirmHaptic()
                                    onSaved(savedId)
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

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 12.dp)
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

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = BalaghatTheme.colors.tabContainer,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { showTypeSheet = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = selectedTypeName,
                                style = MaterialTheme.typography.labelLarge,
                                color = BalaghatTheme.colors.primaryText
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Outlined.KeyboardArrowDown,
                                contentDescription = null,
                                tint = BalaghatTheme.colors.primaryText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = BalaghatTheme.colors.tabContainer,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { showSourceSheet = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = selectedSourceName,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (uiState.selectedSourceId != null) {
                                    BalaghatTheme.colors.primaryText
                                } else {
                                    BalaghatTheme.colors.secondaryText
                                }
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Outlined.KeyboardArrowDown,
                                contentDescription = null,
                                tint = if (uiState.selectedSourceId != null) {
                                    BalaghatTheme.colors.primaryText
                                } else {
                                    BalaghatTheme.colors.secondaryText
                                },
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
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

                if (uiState.attachments.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        itemsIndexed(uiState.attachments) { index, attachment ->
                            EditorAttachmentChip(
                                attachment = attachment,
                                onRemove = { viewModel.removeAttachment(index) }
                            )
                        }
                    }
                }

                if (uiState.locations.isNotEmpty() || uiState.isResolvingLocation) {
                    Spacer(modifier = Modifier.height(14.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        uiState.locations.forEachIndexed { index, location ->
                            EditorLocationChip(
                                location = location,
                                onRemove = { viewModel.removeLocation(index) }
                            )
                        }
                        if (uiState.isResolvingLocation) {
                            Surface(
                                shape = CircleShape,
                                color = BalaghatTheme.colors.tabContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = BalaghatTheme.colors.accent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        OneUiDatePickerSheet(
            initialDate = uiState.selectedDate,
            weekStartDay = preferences.weekStartDay,
            locale = Locale.forLanguageTag(preferences.language.tag),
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

    if (showTypeSheet) {
        TypePickerSheet(
            types = types,
            selectedTypeId = uiState.selectedTypeId,
            onSelectType = { typeId ->
                viewModel.selectType(typeId)
                showTypeSheet = false
            },
            onRequestNewType = {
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
        SourcePickerSheet(
            sources = sources,
            selectedSourceId = uiState.selectedSourceId,
            onSelectSource = { sourceId ->
                viewModel.selectSource(sourceId)
                showSourceSheet = false
            },
            onRequestNewSource = {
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

    if (showAttachmentSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAttachmentSheet = false },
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
                        galleryPickerLauncher.launch(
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
                        filePickerLauncher.launch(arrayOf("*/*"))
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
            containerColor = BalaghatTheme.colors.card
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
                                onLimitReached = { scope.launch { snackbarHostState.showSnackbar(locationLimitMsg) } },
                                onUnavailable = { scope.launch { snackbarHostState.showSnackbar(locationUnavailableMsg) } }
                            )
                        } else {
                            pendingLocationForMapCallback = null
                            showLocationRationale = true
                        }
                    }
                )
                OneUiDivider()
                OneUiListRow(
                    title = stringResource(R.string.label_pick_from_map),
                    leadingIcon = Icons.Outlined.Map,
                    showChevron = false,
                    onClick = {
                        showLocationSheet = false
                        showMapPicker = true
                    }
                )
            }
        }
    }

    if (showMapPicker) {
        val lastLocation = uiState.locations.lastOrNull()
        MapLocationPickerDialog(
            initialCenter = lastLocation?.let { GeoPoint(it.latitude, it.longitude) },
            onRequestMyLocation = { onCenterFound ->
                if (viewModel.hasLocationPermission()) {
                    viewModel.fetchCurrentCoordinates { coords ->
                        if (coords == null) {
                            scope.launch { snackbarHostState.showSnackbar(locationUnavailableMsg) }
                        } else {
                            onCenterFound(GeoPoint(coords.latitude, coords.longitude))
                        }
                    }
                } else {
                    pendingLocationForMapCallback = onCenterFound
                    showLocationRationale = true
                }
            },
            onConfirm = { lat, lon, name ->
                showMapPicker = false
                viewModel.addLocation(
                    latitude = lat,
                    longitude = lon,
                    name = name,
                    onLimitReached = { scope.launch { snackbarHostState.showSnackbar(locationLimitMsg) } }
                )
            },
            onDismiss = { showMapPicker = false }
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
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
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
                pendingLocationForMapCallback = null
            },
            containerColor = BalaghatTheme.colors.card,
            title = { Text(text = stringResource(R.string.permission_location_title)) },
            text = { Text(text = stringResource(R.string.permission_location_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLocationRationale = false
                        locationPermissionLauncher.launch(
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
                        pendingLocationForMapCallback = null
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
}

@Composable
private fun EditorAttachmentChip(
    attachment: ReportAttachment,
    onRemove: () -> Unit
) {
    Box(modifier = Modifier.size(78.dp)) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = BalaghatTheme.colors.tabContainer,
            modifier = Modifier.fillMaxSize()
        ) {
            if (attachment.kind == AttachmentKind.IMAGE) {
                AsyncImage(
                    model = File(attachment.filePath),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Description,
                        contentDescription = null,
                        tint = BalaghatTheme.colors.primaryText,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = File(attachment.filePath).extension.uppercase().ifBlank { "FILE" },
                        style = MaterialTheme.typography.labelSmall,
                        color = BalaghatTheme.colors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Surface(
            shape = CircleShape,
            color = BalaghatTheme.colors.primaryText.copy(alpha = 0.85f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .size(20.dp)
                .clip(CircleShape)
                .clickable(onClick = onRemove)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = null,
                    tint = BalaghatTheme.colors.card,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

@Composable
private fun EditorLocationChip(
    location: ReportLocation,
    onRemove: () -> Unit
) {
    val label = location.name?.takeIf { it.isNotBlank() }
        ?: OsmdroidSupport.formatCoordinates(location.latitude, location.longitude)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = BalaghatTheme.colors.tabContainer
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.LocationOn,
                contentDescription = null,
                tint = BalaghatTheme.colors.primaryText,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = BalaghatTheme.colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = null,
                tint = BalaghatTheme.colors.secondaryText,
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onRemove)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TypePickerSheet(
    types: List<ReportType>,
    selectedTypeId: Long,
    onSelectType: (Long) -> Unit,
    onRequestNewType: () -> Unit,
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
        containerColor = BalaghatTheme.colors.card
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = stringResource(R.string.label_choose_type),
                style = MaterialTheme.typography.titleMedium,
                color = BalaghatTheme.colors.primaryText,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )
            types.forEachIndexed { index, type ->
                OneUiSelectionRow(
                    title = type.name,
                    selected = type.id == selectedTypeId,
                    onClick = { onSelectType(type.id) }
                )
                if (index < types.lastIndex) {
                    OneUiDivider()
                }
            }
            OneUiDivider()
            OneUiListRow(
                title = stringResource(R.string.label_new_type),
                titleColor = BalaghatTheme.colors.accent,
                leadingIcon = Icons.Outlined.Add,
                leadingIconTint = BalaghatTheme.colors.accent,
                showChevron = false,
                onClick = onRequestNewType
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SourcePickerSheet(
    sources: List<ReportSource>,
    selectedSourceId: Long?,
    onSelectSource: (Long?) -> Unit,
    onRequestNewSource: () -> Unit,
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
        containerColor = BalaghatTheme.colors.card
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = stringResource(R.string.label_choose_source),
                style = MaterialTheme.typography.titleMedium,
                color = BalaghatTheme.colors.primaryText,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )
            OneUiSelectionRow(
                title = stringResource(R.string.label_no_source),
                selected = selectedSourceId == null,
                onClick = { onSelectSource(null) }
            )
            sources.forEach { source ->
                OneUiDivider()
                OneUiSelectionRow(
                    title = source.name,
                    selected = source.id == selectedSourceId,
                    onClick = { onSelectSource(source.id) }
                )
            }
            OneUiDivider()
            OneUiListRow(
                title = stringResource(R.string.label_new_source),
                titleColor = BalaghatTheme.colors.accent,
                leadingIcon = Icons.Outlined.Add,
                leadingIconTint = BalaghatTheme.colors.accent,
                showChevron = false,
                onClick = onRequestNewSource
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
