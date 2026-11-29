package com.example.balaghat_app.ui.screens.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Message
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.example.balaghat_app.ui.screens.lock.LocalAppLockManager
import com.example.balaghat_app.ui.screens.lock.launchExternalSafely
import com.example.balaghat_app.ui.screens.lock.startExternalActivitySafely
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.balaghat_app.BuildConfig
import com.example.balaghat_app.R
import com.example.balaghat_app.domain.model.ReportWithDetails
import com.example.balaghat_app.domain.util.DateTimeUtils
import com.example.balaghat_app.ui.components.OneUiCard
import com.example.balaghat_app.ui.components.OneUiDivider
import com.example.balaghat_app.ui.components.OneUiEmptyState
import com.example.balaghat_app.ui.components.OneUiTopBar
import com.example.balaghat_app.ui.components.performDeleteHaptic
import com.example.balaghat_app.ui.components.performLightConfirmHaptic
import com.example.balaghat_app.ui.theme.BalaghatTheme

@Composable
fun TrashScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val trashed by viewModel.trashedReports.collectAsStateWithLifecycle()
    val view = LocalView.current
    val untitledLabel = stringResource(R.string.untitled_report)

    var showEmptyConfirm by remember { mutableStateOf(false) }
    var deletingOne by remember { mutableStateOf<ReportWithDetails?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BalaghatTheme.colors.background)
            .navigationBarsPadding()
    ) {
        OneUiTopBar(
            title = stringResource(R.string.settings_trash),
            showBack = true,
            onBackClick = onBack,
            actions = {
                if (trashed.isNotEmpty()) {
                    TextButton(onClick = { showEmptyConfirm = true }) {
                        Text(
                            text = stringResource(R.string.trash_empty_action),
                            color = BalaghatTheme.colors.accent
                        )
                    }
                }
            }
        )

        if (trashed.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                OneUiEmptyState(
                    icon = Icons.Outlined.DeleteOutline,
                    message = stringResource(R.string.trash_empty)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    OneUiCard(contentPaddingVertical = 4.dp) {
                        trashed.forEachIndexed { index, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.report.displayTitle(untitledLabel),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = BalaghatTheme.colors.primaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = item.type.name,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = BalaghatTheme.colors.secondaryText
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "·",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = BalaghatTheme.colors.secondaryText
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        val deletedDate = item.report.deletedAt?.let {
                                            DateTimeUtils.formatDate(it)
                                        } ?: DateTimeUtils.formatDate(item.report.reportDate)
                                        Text(
                                            text = stringResource(R.string.trash_deleted_at, deletedDate),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = BalaghatTheme.colors.secondaryText
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                var menuOpen by remember { mutableStateOf(false) }
                                Box {
                                    IconButton(onClick = { menuOpen = true }) {
                                        Icon(
                                            imageVector = Icons.Outlined.MoreVert,
                                            contentDescription = stringResource(R.string.action_more),
                                            tint = BalaghatTheme.colors.secondaryText,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = menuOpen,
                                        onDismissRequest = { menuOpen = false },
                                        containerColor = BalaghatTheme.colors.card,
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = stringResource(R.string.trash_restore),
                                                    color = BalaghatTheme.colors.primaryText
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Outlined.RestoreFromTrash,
                                                    contentDescription = null,
                                                    tint = BalaghatTheme.colors.accent,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            onClick = {
                                                menuOpen = false
                                                view.performLightConfirmHaptic()
                                                viewModel.restoreFromTrash(item.report.id)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = stringResource(R.string.trash_delete_forever),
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
                                                menuOpen = false
                                                deletingOne = item
                                            }
                                        )
                                    }
                                }
                            }
                            if (index < trashed.lastIndex) {
                                OneUiDivider()
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEmptyConfirm) {
        AlertDialog(
            onDismissRequest = { showEmptyConfirm = false },
            containerColor = BalaghatTheme.colors.card,
            title = { Text(text = stringResource(R.string.trash_empty_confirm_title)) },
            text = { Text(text = stringResource(R.string.trash_empty_confirm_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showEmptyConfirm = false
                        view.performDeleteHaptic()
                        viewModel.emptyTrash()
                    }
                ) {
                    Text(
                        text = stringResource(R.string.trash_empty_action),
                        color = BalaghatTheme.colors.accent
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmptyConfirm = false }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = BalaghatTheme.colors.secondaryText
                    )
                }
            }
        )
    }

    deletingOne?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingOne = null },
            containerColor = BalaghatTheme.colors.card,
            title = { Text(text = stringResource(R.string.trash_delete_one_title)) },
            text = { Text(text = stringResource(R.string.trash_delete_one_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        deletingOne = null
                        view.performDeleteHaptic()
                        viewModel.permanentlyDeleteFromTrash(target.report.id)
                    }
                ) {
                    Text(
                        text = stringResource(R.string.trash_delete_forever),
                        color = BalaghatTheme.colors.accent
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingOne = null }) {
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
fun PermissionsScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val appLockManager = LocalAppLockManager.current
    var refreshTick by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { refreshTick++ }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { refreshTick++ }

    val openAppSettings: () -> Unit = {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        )
        appLockManager.startExternalActivitySafely(context, intent)
    }

    val isCameraGranted = remember(refreshTick) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }
    val isLocationGranted = remember(refreshTick) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BalaghatTheme.colors.background)
            .navigationBarsPadding()
    ) {
        OneUiTopBar(
            title = stringResource(R.string.settings_permissions),
            showBack = true,
            onBackClick = onBack
        )
        Spacer(modifier = Modifier.height(8.dp))
        OneUiCard(contentPaddingVertical = 2.dp) {
            PermissionStatusRow(
                icon = Icons.Outlined.PhotoCamera,
                title = stringResource(R.string.perm_camera),
                granted = isCameraGranted,
                onClick = {
                    if (isCameraGranted) {
                        openAppSettings()
                    } else {
                        appLockManager.launchExternalSafely(cameraLauncher, Manifest.permission.CAMERA)
                    }
                }
            )
            OneUiDivider()
            PermissionStatusRow(
                icon = Icons.Outlined.LocationOn,
                title = stringResource(R.string.perm_location),
                granted = isLocationGranted,
                onClick = {
                    if (isLocationGranted) {
                        openAppSettings()
                    } else {
                        appLockManager.launchExternalSafely(
                            locationLauncher,
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                }
            )
            OneUiDivider()
            PermissionStatusRow(
                icon = Icons.Outlined.PhotoLibrary,
                title = stringResource(R.string.perm_media),
                granted = true,
                onClick = openAppSettings
            )
        }
    }
}

@Composable
private fun PermissionStatusRow(
    icon: ImageVector,
    title: String,
    granted: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = BalaghatTheme.colors.primaryText,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = BalaghatTheme.colors.primaryText,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (granted) Color(0xFF28965A) else Color(0xFF9EA5B0)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (granted) Icons.Outlined.Check else Icons.Outlined.Close,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
fun AboutScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val appLockManager = LocalAppLockManager.current
    var policyDialog by remember { mutableStateOf<Pair<String, String>?>(null) }

    val serviceTitle = stringResource(R.string.about_service_agreement)
    val serviceBody = stringResource(R.string.about_service_agreement_body)
    val termsTitle = stringResource(R.string.about_terms_of_use)
    val termsBody = stringResource(R.string.about_terms_of_use_body)
    val privacyTitle = stringResource(R.string.about_privacy_policy)
    val privacyBody = stringResource(R.string.about_privacy_policy_body)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BalaghatTheme.colors.background)
            .navigationBarsPadding()
    ) {
        OneUiTopBar(
            title = stringResource(R.string.about_screen_title),
            showBack = true,
            onBackClick = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card 1: App identity, description, version (matching Screenshot 4)
            OneUiCard(contentPaddingVertical = 16.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val isDark = BalaghatTheme.colors.isDark
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isDark) BalaghatTheme.colors.tabContainer else Color.White,
                            border = BorderStroke(0.8.dp, BalaghatTheme.colors.divider),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Image(
                                    painter = androidx.compose.ui.res.painterResource(
                                        if (isDark) R.drawable.ic_app_logo_dark else R.drawable.ic_app_logo
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = BalaghatTheme.colors.primaryText
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = stringResource(R.string.about_app_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = BalaghatTheme.colors.secondaryText
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.about_app_version),
                            style = MaterialTheme.typography.bodyLarge,
                            color = BalaghatTheme.colors.primaryText
                        )
                        Text(
                            text = BuildConfig.VERSION_NAME,
                            style = MaterialTheme.typography.bodyMedium,
                            color = BalaghatTheme.colors.secondaryText
                        )
                    }
                }
            }

            // Card 2: Developer & Contact card
            OneUiCard(contentPaddingVertical = 4.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = "Eng. Al-Hussein Al-Mutawakel",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = BalaghatTheme.colors.primaryText
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.about_dev_role),
                        style = MaterialTheme.typography.bodyMedium,
                        color = BalaghatTheme.colors.secondaryText
                    )
                }
                OneUiDivider()
                ContactPhoneRow(
                    phone = "776472265",
                    onDial = {
                        appLockManager.startExternalActivitySafely(
                            context,
                            Intent(Intent.ACTION_DIAL, "tel:776472265".toUri())
                        )
                    },
                    onSms = {
                        appLockManager.startExternalActivitySafely(
                            context,
                            Intent(Intent.ACTION_SENDTO, "smsto:776472265".toUri())
                        )
                    }
                )
                OneUiDivider()
                ContactPhoneRow(
                    phone = "730118144",
                    onDial = {
                        appLockManager.startExternalActivitySafely(
                            context,
                            Intent(Intent.ACTION_DIAL, "tel:730118144".toUri())
                        )
                    },
                    onSms = {
                        appLockManager.startExternalActivitySafely(
                            context,
                            Intent(Intent.ACTION_SENDTO, "smsto:730118144".toUri())
                        )
                    }
                )
                OneUiDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            appLockManager.startExternalActivitySafely(
                                context,
                                Intent(
                                    Intent.ACTION_SENDTO,
                                    "mailto:alhussein.ali.almutawakel@gmail.com".toUri()
                                )
                            )
                        }
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Email,
                        contentDescription = null,
                        tint = BalaghatTheme.colors.primaryText,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "alhussein.ali.almutawakel@gmail.com",
                        style = MaterialTheme.typography.bodyMedium,
                        color = BalaghatTheme.colors.primaryText
                    )
                }
            }

            // Card 3: Agreements & Policies
            OneUiCard(contentPaddingVertical = 2.dp) {
                AboutPolicyRow(
                    title = serviceTitle,
                    onClick = { policyDialog = serviceTitle to serviceBody }
                )
                OneUiDivider()
                AboutPolicyRow(
                    title = termsTitle,
                    onClick = { policyDialog = termsTitle to termsBody }
                )
                OneUiDivider()
                AboutPolicyRow(
                    title = privacyTitle,
                    onClick = { policyDialog = privacyTitle to privacyBody }
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.about_rights_footer),
                style = MaterialTheme.typography.labelMedium,
                color = BalaghatTheme.colors.secondaryText,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            )
        }
    }

    policyDialog?.let { (title, body) ->
        AlertDialog(
            onDismissRequest = { policyDialog = null },
            containerColor = BalaghatTheme.colors.card,
            title = { Text(text = title, color = BalaghatTheme.colors.primaryText) },
            text = { Text(text = body, color = BalaghatTheme.colors.secondaryText) },
            confirmButton = {
                TextButton(onClick = { policyDialog = null }) {
                    Text(
                        text = stringResource(R.string.action_close),
                        color = BalaghatTheme.colors.accent
                    )
                }
            }
        )
    }
}

@Composable
private fun ContactPhoneRow(
    phone: String,
    onDial: () -> Unit,
    onSms: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onDial)
            .padding(start = 20.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.Phone,
            contentDescription = null,
            tint = BalaghatTheme.colors.primaryText,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = phone,
            style = MaterialTheme.typography.bodyLarge,
            color = BalaghatTheme.colors.primaryText,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onSms) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.Message,
                contentDescription = null,
                tint = BalaghatTheme.colors.secondaryText,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun AboutPolicyRow(
    title: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = BalaghatTheme.colors.primaryText
        )
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = BalaghatTheme.colors.secondaryText,
            modifier = Modifier.size(20.dp)
        )
    }
}
