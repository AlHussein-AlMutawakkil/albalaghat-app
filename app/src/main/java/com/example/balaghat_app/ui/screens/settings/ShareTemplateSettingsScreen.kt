package com.example.balaghat_app.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.balaghat_app.R
import com.example.balaghat_app.domain.model.AppLanguage
import com.example.balaghat_app.domain.model.AppPreferences
import com.example.balaghat_app.domain.model.SavedShareTemplate
import com.example.balaghat_app.domain.util.ReportTemplateFormatter
import com.example.balaghat_app.ui.components.OneUiCapsuleTabs
import com.example.balaghat_app.ui.components.OneUiCard
import com.example.balaghat_app.ui.components.OneUiDivider
import com.example.balaghat_app.ui.components.OneUiListRow
import com.example.balaghat_app.ui.components.OneUiSnackbarHost
import com.example.balaghat_app.ui.components.OneUiSwitch
import com.example.balaghat_app.ui.components.OneUiTopBar
import com.example.balaghat_app.ui.components.performDeleteHaptic
import com.example.balaghat_app.ui.components.performLightConfirmHaptic
import com.example.balaghat_app.ui.theme.BalaghatTheme
import kotlinx.coroutines.launch
import java.util.UUID

private data class TemplateTokenChip(
    val label: String,
    val insertText: String,
    val isConditionalWrapper: Boolean = false
)

private enum class TemplateSubScreen {
    LIST,
    SETTINGS,
    EDITOR
}

@Composable
fun ShareTemplateSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val savedMsg = stringResource(R.string.template_saved_feedback)
    val deletedMsg = stringResource(R.string.template_deleted_feedback)
    val resetMsg = stringResource(R.string.template_reset_feedback)
    val defaultName = stringResource(R.string.template_preset_default)
    val untitledLabel = stringResource(R.string.untitled_report)

    var subScreen by rememberSaveable { mutableStateOf(TemplateSubScreen.LIST) }
    var editingTemplateId by rememberSaveable { mutableStateOf<String?>(null) }

    val allTemplates = remember(preferences, defaultName) {
        ReportTemplateFormatter.allTemplates(preferences, defaultName)
    }

    BackHandler(enabled = subScreen != TemplateSubScreen.LIST) {
        subScreen = TemplateSubScreen.LIST
        editingTemplateId = null
    }

    Scaffold(
        containerColor = BalaghatTheme.colors.background,
        snackbarHost = { OneUiSnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
                .navigationBarsPadding()
                .imePadding()
        ) {
            when (subScreen) {
                TemplateSubScreen.LIST -> {
                    TemplateListContent(
                        templates = allTemplates,
                        activeTemplateId = preferences.activeShareTemplateId,
                        onBack = onBack,
                        onAddTemplate = {
                            editingTemplateId = null
                            subScreen = TemplateSubScreen.EDITOR
                        },
                        onOpenSettings = {
                            subScreen = TemplateSubScreen.SETTINGS
                        },
                        onSelectTemplate = { template ->
                            view.performLightConfirmHaptic()
                            viewModel.setActiveShareTemplate(template.id)
                        },
                        onEditTemplate = { template ->
                            editingTemplateId = template.id
                            subScreen = TemplateSubScreen.EDITOR
                        },
                        onDeleteTemplate = { template ->
                            view.performDeleteHaptic()
                            viewModel.deleteShareTemplate(template.id)
                            scope.launch { snackbarHostState.showSnackbar(deletedMsg) }
                        }
                    )
                }

                TemplateSubScreen.SETTINGS -> {
                    TemplateSettingsContent(
                        preferences = preferences,
                        onBack = { subScreen = TemplateSubScreen.LIST },
                        onTogglePostSavePreview = viewModel::setShowPostSavePreview,
                        onUpdateLocationConfig = viewModel::setLocationTemplateConfig,
                        onResetDefaults = {
                            viewModel.resetShareTemplateConfig()
                            view.performLightConfirmHaptic()
                            scope.launch { snackbarHostState.showSnackbar(resetMsg) }
                        }
                    )
                }

                TemplateSubScreen.EDITOR -> {
                    val editingTemplate = editingTemplateId?.let { targetId ->
                        allTemplates.firstOrNull { it.id == targetId }
                    }
                    TemplateEditorContent(
                        preferences = preferences,
                        editingTemplate = editingTemplate,
                        untitledLabel = untitledLabel,
                        onBack = {
                            editingTemplateId = null
                            subScreen = TemplateSubScreen.LIST
                        },
                        onSave = { savedTemplate ->
                            viewModel.saveShareTemplate(savedTemplate)
                            view.performLightConfirmHaptic()
                            editingTemplateId = null
                            subScreen = TemplateSubScreen.LIST
                            scope.launch { snackbarHostState.showSnackbar(savedMsg) }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TemplateListContent(
    templates: List<SavedShareTemplate>,
    activeTemplateId: String,
    onBack: () -> Unit,
    onAddTemplate: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectTemplate: (SavedShareTemplate) -> Unit,
    onEditTemplate: (SavedShareTemplate) -> Unit,
    onDeleteTemplate: (SavedShareTemplate) -> Unit
) {
    var deletingTarget by remember { mutableStateOf<SavedShareTemplate?>(null) }

    OneUiTopBar(
        title = stringResource(R.string.settings_share_template),
        showBack = true,
        onBackClick = onBack,
        actions = {
            IconButton(onClick = onAddTemplate) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.template_action_add),
                    tint = BalaghatTheme.colors.primaryText,
                    modifier = Modifier.size(22.dp)
                )
            }
            IconButton(onClick = onOpenSettings) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.template_settings_title),
                    tint = BalaghatTheme.colors.primaryText,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OneUiCard(contentPaddingVertical = 4.dp) {
                templates.forEachIndexed { index, template ->
                    val selected = template.id == activeTemplateId ||
                        (template.isDefault && templates.none { it.id == activeTemplateId })
                    var showMenu by remember(template.id) { mutableStateOf(false) }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectTemplate(template) }
                            .padding(start = 20.dp, top = 10.dp, end = 8.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .then(
                                    if (selected) {
                                        Modifier.background(BalaghatTheme.colors.selectionCircleFill)
                                    } else {
                                        Modifier
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = BalaghatTheme.colors.selectionCheckTint,
                                    modifier = Modifier.size(13.dp)
                                )
                            } else {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Transparent,
                                    border = BorderStroke(1.5.dp, BalaghatTheme.colors.secondaryText),
                                    modifier = Modifier.size(18.dp)
                                ) {}
                            }
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Text(
                            text = template.name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = BalaghatTheme.colors.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        if (template.isDefault) {
                            IconButton(onClick = { onEditTemplate(template) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = stringResource(R.string.action_edit),
                                    tint = BalaghatTheme.colors.secondaryText,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        } else {
                            Box {
                                IconButton(onClick = { showMenu = true }) {
                                    Icon(
                                        imageVector = Icons.Outlined.MoreVert,
                                        contentDescription = stringResource(R.string.action_more),
                                        tint = BalaghatTheme.colors.secondaryText,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                DropdownMenu(
                                    expanded = showMenu,
                                    onDismissRequest = { showMenu = false },
                                    containerColor = BalaghatTheme.colors.card
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = stringResource(R.string.action_edit),
                                                color = BalaghatTheme.colors.primaryText
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.Edit,
                                                contentDescription = null,
                                                tint = BalaghatTheme.colors.primaryText,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = {
                                            showMenu = false
                                            onEditTemplate(template)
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
                                            showMenu = false
                                            deletingTarget = template
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (index < templates.lastIndex) {
                        OneUiDivider()
                    }
                }
            }
        }
    }

    deletingTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingTarget = null },
            containerColor = BalaghatTheme.colors.card,
            title = {
                Text(
                    text = stringResource(R.string.template_delete_title),
                    color = BalaghatTheme.colors.primaryText
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.template_delete_message, target.name),
                    color = BalaghatTheme.colors.secondaryText
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        deletingTarget = null
                        onDeleteTemplate(target)
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = BalaghatTheme.colors.accent
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingTarget = null }) {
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
private fun ColumnScope.TemplateEditorContent(
    preferences: AppPreferences,
    editingTemplate: SavedShareTemplate?,
    untitledLabel: String,
    onBack: () -> Unit,
    onSave: (SavedShareTemplate) -> Unit
) {
    val isEnglish = preferences.language == AppLanguage.ENGLISH
    val isDefaultEditing = editingTemplate?.isDefault == true
    val defaultTitleName = stringResource(R.string.template_preset_default)

    var nameText by remember(editingTemplate?.id) {
        mutableStateOf(editingTemplate?.name ?: "")
    }
    var bodyField by remember(editingTemplate?.id) {
        val initBody = editingTemplate?.bodyTemplate ?: ""
        mutableStateOf(TextFieldValue(initBody, TextRange(initBody.length)))
    }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val reportTokens = remember(isEnglish) {
        if (isEnglish) {
            listOf(
                TemplateTokenChip("Title", "{title}"),
                TemplateTokenChip("Smart title", "{auto_title}"),
                TemplateTokenChip("Details", "{details}"),
                TemplateTokenChip("Type", "{type}"),
                TemplateTokenChip("Info source", "{info_source}"),
                TemplateTokenChip("Source", "{source}"),
                TemplateTokenChip("Classification", "{classification}"),
                TemplateTokenChip("All tags", "{tags}"),
                TemplateTokenChip("Date", "{date}"),
                TemplateTokenChip("Short date", "{date_short}"),
                TemplateTokenChip("Text date", "{date_textual}"),
                TemplateTokenChip("Time", "{time}"),
                TemplateTokenChip("Locations", "{locations}"),
                TemplateTokenChip("Coordinates", "{coordinates}"),
                TemplateTokenChip("Map links", "{map_links}"),
                TemplateTokenChip("Locations count", "{locations_count}"),
                TemplateTokenChip("Attachments", "{attachments_count}"),
                TemplateTokenChip("[Optional]", "[]", isConditionalWrapper = true)
            )
        } else {
            listOf(
                TemplateTokenChip("العنوان", "{العنوان}"),
                TemplateTokenChip("العنوان الذكي", "{العنوان_الذكي}"),
                TemplateTokenChip("التفاصيل", "{التفاصيل}"),
                TemplateTokenChip("النوع", "{النوع}"),
                TemplateTokenChip("مصدر المعلومة", "{مصدر_المعلومة}"),
                TemplateTokenChip("المصدر", "{المصدر}"),
                TemplateTokenChip("التصنيف", "{التصنيف}"),
                TemplateTokenChip("كل الوسوم", "{التصنيفات}"),
                TemplateTokenChip("التاريخ", "{التاريخ}"),
                TemplateTokenChip("التاريخ المختصر", "{التاريخ_المختصر}"),
                TemplateTokenChip("التاريخ النصي", "{التاريخ_النصي}"),
                TemplateTokenChip("الوقت", "{الوقت}"),
                TemplateTokenChip("المواقع", "{المواقع}"),
                TemplateTokenChip("الإحداثيات", "{الإحداثيات}"),
                TemplateTokenChip("روابط الخريطة", "{روابط_المواقع}"),
                TemplateTokenChip("عدد المواقع", "{عدد_المواقع}"),
                TemplateTokenChip("المرفقات", "{عدد_المرفقات}"),
                TemplateTokenChip("[شرطي]", "[]", isConditionalWrapper = true)
            )
        }
    }

    val previewText = remember(
        bodyField.text,
        preferences.shareLocationTemplate,
        preferences.shareLocationsSeparator,
        preferences.language,
        untitledLabel
    ) {
        val sample = ReportTemplateFormatter.sampleReport(preferences.language)
        val previewPrefs = preferences.copy(
            shareTemplate = bodyField.text,
            activeShareTemplateId = ReportTemplateFormatter.DEFAULT_TEMPLATE_ID
        )
        ReportTemplateFormatter.formatReport(
            details = sample,
            preferences = previewPrefs,
            untitledFallback = untitledLabel,
            templateIdOverride = ReportTemplateFormatter.DEFAULT_TEMPLATE_ID
        )
    }

    val canSave = bodyField.text.isNotBlank() && (isDefaultEditing || nameText.isNotBlank())
    val darkBorder = if (BalaghatTheme.colors.isDark) {
        BorderStroke(0.8.dp, BalaghatTheme.colors.divider)
    } else null

    OneUiTopBar(
        title = stringResource(
            if (editingTemplate == null) R.string.template_new_title else R.string.template_edit_title
        ),
        showBack = true,
        onBackClick = onBack,
        actions = {
            Button(
                onClick = {
                    val saved = SavedShareTemplate(
                        id = editingTemplate?.id ?: UUID.randomUUID().toString(),
                        name = if (isDefaultEditing) defaultTitleName else nameText.trim(),
                        bodyTemplate = bodyField.text,
                        isDefault = isDefaultEditing
                    )
                    onSave(saved)
                },
                enabled = canSave,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BalaghatTheme.colors.accent,
                    contentColor = BalaghatTheme.colors.onAccent
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                modifier = Modifier
                    .padding(end = 6.dp)
                    .height(34.dp)
            ) {
                Text(
                    text = stringResource(R.string.action_save),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    )

    if (!isDefaultEditing) {
        OutlinedTextField(
            value = nameText,
            onValueChange = { nameText = it },
            singleLine = true,
            label = {
                Text(
                    text = stringResource(R.string.template_name_label),
                    color = BalaghatTheme.colors.secondaryText
                )
            },
            placeholder = {
                Text(
                    text = stringResource(R.string.template_name_hint),
                    color = BalaghatTheme.colors.secondaryText
                )
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = BalaghatTheme.colors.accent,
                unfocusedBorderColor = BalaghatTheme.colors.divider,
                focusedContainerColor = BalaghatTheme.colors.card,
                unfocusedContainerColor = BalaghatTheme.colors.card,
                cursorColor = BalaghatTheme.colors.accent,
                focusedTextColor = BalaghatTheme.colors.primaryText,
                unfocusedTextColor = BalaghatTheme.colors.primaryText
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp)
        )
    }

    val tabTitles = listOf(
        stringResource(R.string.template_tab_compose),
        stringResource(R.string.template_tab_preview)
    )
    OneUiCapsuleTabs(
        tabs = tabTitles,
        selectedIndex = selectedTab,
        onSelectTab = { selectedTab = it },
        modifier = Modifier.padding(top = 6.dp, bottom = 8.dp)
    )

    if (selectedTab == 0) {
        val bodyFocusRequester = remember { FocusRequester() }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 12.dp)
                .padding(bottom = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                reportTokens.forEach { chip ->
                    TemplateChipButton(
                        label = chip.label,
                        selected = false,
                        onClick = {
                            bodyField = insertTemplateToken(bodyField, chip)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = BalaghatTheme.colors.card,
                border = darkBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clickable { bodyFocusRequester.requestFocus() }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp)
                ) {
                    BasicTextField(
                        value = bodyField,
                        onValueChange = { bodyField = it },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = BalaghatTheme.colors.primaryText,
                            lineHeight = 25.sp
                        ),
                        cursorBrush = SolidColor(BalaghatTheme.colors.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(bodyFocusRequester),
                        decorationBox = { innerTextField ->
                            if (bodyField.text.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.template_body_hint),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = BalaghatTheme.colors.secondaryText
                                )
                            }
                            innerTextField()
                        }
                    )
                }
            }
        }
    } else {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = BalaghatTheme.colors.card,
            border = darkBorder,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 12.dp)
                .padding(bottom = 12.dp)
        ) {
            Text(
                text = previewText.ifBlank { "—" },
                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 25.sp),
                color = BalaghatTheme.colors.primaryText,
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
            )
        }
    }
}

@Composable
private fun TemplateSettingsContent(
    preferences: AppPreferences,
    onBack: () -> Unit,
    onTogglePostSavePreview: (Boolean) -> Unit,
    onUpdateLocationConfig: (locationTemplate: String, locationsSeparator: String) -> Unit,
    onResetDefaults: () -> Unit
) {
    val isEnglish = preferences.language == AppLanguage.ENGLISH
    val resolvedPrefLoc = remember(preferences.shareLocationTemplate) {
        ReportTemplateFormatter.resolveActiveLocationTemplate(preferences)
    }
    var locationField by remember {
        mutableStateOf(TextFieldValue(resolvedPrefLoc, TextRange(resolvedPrefLoc.length)))
    }
    var hasUserEditedLocation by remember { mutableStateOf(false) }
    var locationsSep by remember(preferences.shareLocationsSeparator) {
        mutableStateOf(preferences.shareLocationsSeparator)
    }

    LaunchedEffect(resolvedPrefLoc) {
        if (!hasUserEditedLocation && locationField.text != resolvedPrefLoc) {
            locationField = TextFieldValue(resolvedPrefLoc, TextRange(resolvedPrefLoc.length))
        }
    }

    val locationTokens = remember(isEnglish) {
        if (isEnglish) {
            listOf(
                TemplateTokenChip("Coordinates", "{coordinates}"),
                TemplateTokenChip("Name", "{location_name}"),
                TemplateTokenChip("Format", "{format}"),
                TemplateTokenChip("Map link", "{link}"),
                TemplateTokenChip("Latitude", "{lat}"),
                TemplateTokenChip("Longitude", "{lon}"),
                TemplateTokenChip("#", "{index}"),
                TemplateTokenChip("[Optional]", "[]", isConditionalWrapper = true)
            )
        } else {
            listOf(
                TemplateTokenChip("الإحداثيات", "{الإحداثيات}"),
                TemplateTokenChip("الاسم", "{الاسم}"),
                TemplateTokenChip("الصيغة", "{الصيغة}"),
                TemplateTokenChip("الرابط", "{الرابط}"),
                TemplateTokenChip("خط العرض", "{خط_العرض}"),
                TemplateTokenChip("خط الطول", "{خط_الطول}"),
                TemplateTokenChip("الرقم", "{الرقم}"),
                TemplateTokenChip("[شرطي]", "[]", isConditionalWrapper = true)
            )
        }
    }

    val sepOptions = listOf(
        stringResource(R.string.template_sep_newline) to "\n",
        stringResource(R.string.template_sep_blank_line) to "\n\n",
        "|" to " | ",
        "،" to "، ",
        "—" to "\n---\n"
    )

    OneUiTopBar(
        title = stringResource(R.string.template_settings_title),
        showBack = true,
        onBackClick = onBack
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OneUiCard(contentPaddingVertical = 4.dp) {
                OneUiListRow(
                    title = stringResource(R.string.settings_post_save_preview_title),
                    showChevron = false,
                    onClick = { onTogglePostSavePreview(!preferences.showPostSavePreview) },
                    trailingContent = {
                        OneUiSwitch(
                            checked = preferences.showPostSavePreview,
                            onCheckedChange = onTogglePostSavePreview
                        )
                    }
                )
            }
        }

        item {
            OneUiCard(contentPaddingVertical = 14.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Text(
                        text = stringResource(R.string.template_location_item_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = BalaghatTheme.colors.primaryText
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        locationTokens.forEach { chip ->
                            TemplateChipButton(
                                label = chip.label,
                                selected = false,
                                onClick = {
                                    hasUserEditedLocation = true
                                    val updated = insertTemplateToken(locationField, chip)
                                    locationField = updated
                                    onUpdateLocationConfig(updated.text, locationsSep)
                                }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = locationField,
                        onValueChange = { updated ->
                            hasUserEditedLocation = true
                            locationField = updated
                            onUpdateLocationConfig(updated.text, locationsSep)
                        },
                        minLines = 2,
                        maxLines = 5,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BalaghatTheme.colors.accent,
                            unfocusedBorderColor = BalaghatTheme.colors.divider,
                            focusedContainerColor = BalaghatTheme.colors.tabContainer,
                            unfocusedContainerColor = BalaghatTheme.colors.tabContainer,
                            cursorColor = BalaghatTheme.colors.accent,
                            focusedTextColor = BalaghatTheme.colors.primaryText,
                            unfocusedTextColor = BalaghatTheme.colors.primaryText
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.template_locations_sep_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = BalaghatTheme.colors.secondaryText
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        sepOptions.forEach { (label, sep) ->
                            TemplateChipButton(
                                label = label,
                                selected = locationsSep == sep,
                                onClick = {
                                    locationsSep = sep
                                    onUpdateLocationConfig(locationField.text, sep)
                                }
                            )
                        }
                    }
                }
            }
        }

        item {
            OneUiCard(contentPaddingVertical = 4.dp) {
                OneUiListRow(
                    title = stringResource(R.string.template_action_reset),
                    leadingIcon = Icons.Outlined.RestartAlt,
                    showChevron = false,
                    onClick = {
                        hasUserEditedLocation = false
                        val defaultLoc = ReportTemplateFormatter.DEFAULT_LOCATION_TEMPLATE
                        locationField = TextFieldValue(defaultLoc, TextRange(defaultLoc.length))
                        locationsSep = ReportTemplateFormatter.DEFAULT_LOCATIONS_SEPARATOR
                        onResetDefaults()
                    }
                )
            }
        }
    }
}

@Composable
private fun TemplateChipButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = if (selected) BalaghatTheme.colors.accent else BalaghatTheme.colors.tabContainer,
        border = if (!selected && BalaghatTheme.colors.isDark) {
            BorderStroke(0.8.dp, BalaghatTheme.colors.divider)
        } else null,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) BalaghatTheme.colors.onAccent else BalaghatTheme.colors.primaryText,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

private fun insertTemplateToken(
    field: TextFieldValue,
    chip: TemplateTokenChip
): TextFieldValue {
    val start = minOf(field.selection.start, field.selection.end).coerceIn(0, field.text.length)
    val end = maxOf(field.selection.start, field.selection.end).coerceIn(0, field.text.length)
    if (chip.isConditionalWrapper) {
        val selected = field.text.substring(start, end)
        val wrapped = "[$selected]"
        val updated = field.text.replaceRange(start, end, wrapped)
        val cursor = if (selected.isEmpty()) start + 1 else start + wrapped.length
        return TextFieldValue(text = updated, selection = TextRange(cursor))
    }
    val updated = field.text.replaceRange(start, end, chip.insertText)
    return TextFieldValue(
        text = updated,
        selection = TextRange(start + chip.insertText.length)
    )
}
