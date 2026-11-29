package com.example.balaghat_app.ui.screens.lock

import android.app.Activity
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.balaghat_app.R
import com.example.balaghat_app.data.security.LockVerifyResult
import com.example.balaghat_app.domain.model.AppLockMode
import com.example.balaghat_app.domain.model.AutoLockTimeout
import com.example.balaghat_app.domain.model.LockCredentialType
import com.example.balaghat_app.domain.security.LockCredentialHelper
import com.example.balaghat_app.ui.components.OneUiCard
import com.example.balaghat_app.ui.components.OneUiDivider
import com.example.balaghat_app.ui.components.OneUiListRow
import com.example.balaghat_app.ui.components.OneUiSelectionRow
import com.example.balaghat_app.ui.components.OneUiTopBar
import com.example.balaghat_app.ui.screens.settings.SettingsViewModel
import com.example.balaghat_app.ui.theme.BalaghatTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.ceil

private val ErrorRedColor = Color(0xFFE53935)

object BiometricHelper {
    fun isBiometricAvailable(context: Context): Boolean {
        val manager = BiometricManager.from(context)
        val result = manager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK
        )
        return result == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun authenticate(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        negativeButtonText: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    if (errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                        errorCode != BiometricPrompt.ERROR_USER_CANCELED
                    ) {
                        onError(errString.toString())
                    }
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText(negativeButtonText)
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK
            )
            .build()
        prompt.authenticate(info)
    }
}

@Composable
private fun rememberLockoutRemainingSeconds(lockoutUntilMillis: Long): Int {
    var remaining by remember(lockoutUntilMillis) {
        val now = System.currentTimeMillis()
        mutableIntStateOf(
            if (lockoutUntilMillis > now) {
                ceil((lockoutUntilMillis - now) / 1000.0).toInt().coerceAtLeast(1)
            } else {
                0
            }
        )
    }
    LaunchedEffect(lockoutUntilMillis) {
        while (true) {
            val now = System.currentTimeMillis()
            if (lockoutUntilMillis <= now) {
                remaining = 0
                break
            }
            remaining = ceil((lockoutUntilMillis - now) / 1000.0).toInt().coerceAtLeast(1)
            delay(500L)
        }
    }
    return remaining
}

@Composable
fun AppLockSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val lockMode by viewModel.lockMode.collectAsStateWithLifecycle()
    val autoLockTimeout by viewModel.autoLockTimeout.collectAsStateWithLifecycle()
    val lockoutUntilMillis by viewModel.lockoutUntilMillis.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var verifyAction by remember { mutableStateOf<SettingsVerifyAction?>(null) }
    var activeSetupRequest by remember { mutableStateOf<CredentialSetupRequest?>(null) }
    var showTimeoutDialog by remember { mutableStateOf(false) }

    val biometricUnavailableMsg = stringResource(R.string.lock_biometric_unavailable)
    val promptTitle = stringResource(R.string.lock_biometric_prompt_title)
    val promptSubtitle = stringResource(R.string.lock_biometric_prompt_subtitle)
    val cancelLabel = stringResource(R.string.action_cancel)

    val timeoutLabel = when (autoLockTimeout) {
        AutoLockTimeout.IMMEDIATE -> stringResource(R.string.lock_timeout_immediate)
        AutoLockTimeout.ONE_MINUTE -> stringResource(R.string.lock_timeout_1m)
        AutoLockTimeout.FIVE_MINUTES -> stringResource(R.string.lock_timeout_5m)
    }

    val activeCredentialType = lockMode.credentialType()

    Scaffold(
        containerColor = BalaghatTheme.colors.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            OneUiTopBar(
                title = stringResource(R.string.settings_app_lock),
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
                // Card 1: 4 primary options only (Disabled / PIN / Pattern / Passcode)
                OneUiCard(contentPaddingVertical = 2.dp) {
                    val options = listOf(
                        null to stringResource(R.string.lock_disabled),
                        LockCredentialType.PIN to stringResource(R.string.lock_type_pin),
                        LockCredentialType.PATTERN to stringResource(R.string.lock_type_pattern),
                        LockCredentialType.PASSCODE to stringResource(R.string.lock_type_passcode)
                    )
                    options.forEachIndexed { index, (targetType, label) ->
                        val selected = if (targetType == null) {
                            lockMode == AppLockMode.DISABLED
                        } else {
                            activeCredentialType == targetType
                        }
                        OneUiSelectionRow(
                            title = label,
                            selected = selected,
                            onClick = {
                                if (selected) return@OneUiSelectionRow
                                val keepBiometric = lockMode.usesBiometric() &&
                                    BiometricHelper.isBiometricAvailable(context)
                                if (activeCredentialType != null) {
                                    verifyAction = if (targetType == null) {
                                        SettingsVerifyAction.DisableLock(activeCredentialType)
                                    } else {
                                        SettingsVerifyAction.SwitchToType(
                                            currentType = activeCredentialType,
                                            targetType = targetType,
                                            withBiometric = keepBiometric
                                        )
                                    }
                                } else {
                                    if (targetType == null) {
                                        viewModel.disableAppLock()
                                    } else {
                                        activeSetupRequest = CredentialSetupRequest(
                                            type = targetType,
                                            withBiometric = keepBiometric
                                        )
                                    }
                                }
                            }
                        )
                        if (index < options.lastIndex) {
                            OneUiDivider()
                        }
                    }
                }

                if (lockMode != AppLockMode.DISABLED) {
                    OneUiCard(contentPaddingVertical = 2.dp) {
                        if (activeCredentialType != null) {
                            val changeTitle = when (activeCredentialType) {
                                LockCredentialType.PIN -> stringResource(R.string.lock_change_pin)
                                LockCredentialType.PATTERN -> stringResource(R.string.lock_change_pattern)
                                LockCredentialType.PASSCODE -> stringResource(R.string.lock_change_password)
                            }
                            OneUiListRow(
                                title = changeTitle,
                                leadingIcon = Icons.Outlined.Lock,
                                showChevron = false,
                                onClick = {
                                    verifyAction = SettingsVerifyAction.EditCurrent(activeCredentialType)
                                }
                            )
                            OneUiDivider()

                            val biometricChecked = lockMode.usesBiometric()
                            OneUiListRow(
                                title = stringResource(R.string.lock_biometric_with_lock),
                                leadingIcon = Icons.Outlined.Fingerprint,
                                showChevron = false,
                                onClick = {
                                    if (!biometricChecked) {
                                        if (activity == null || !BiometricHelper.isBiometricAvailable(context)) {
                                            scope.launch { snackbarHostState.showSnackbar(biometricUnavailableMsg) }
                                        } else {
                                            BiometricHelper.authenticate(
                                                activity = activity,
                                                title = promptTitle,
                                                subtitle = promptSubtitle,
                                                negativeButtonText = cancelLabel,
                                                onSuccess = {
                                                    viewModel.setAppLockMode(lockMode.withBiometric(true))
                                                },
                                                onError = { msg ->
                                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                                }
                                            )
                                        }
                                    } else {
                                        verifyAction = SettingsVerifyAction.DisableBiometric(activeCredentialType)
                                    }
                                },
                                trailingContent = {
                                    Switch(
                                        checked = biometricChecked,
                                        onCheckedChange = { enable ->
                                            if (enable) {
                                                if (activity == null || !BiometricHelper.isBiometricAvailable(context)) {
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar(biometricUnavailableMsg)
                                                    }
                                                } else {
                                                    BiometricHelper.authenticate(
                                                        activity = activity,
                                                        title = promptTitle,
                                                        subtitle = promptSubtitle,
                                                        negativeButtonText = cancelLabel,
                                                        onSuccess = {
                                                            viewModel.setAppLockMode(lockMode.withBiometric(true))
                                                        },
                                                        onError = { msg ->
                                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                                        }
                                                    )
                                                }
                                            } else {
                                                verifyAction = SettingsVerifyAction.DisableBiometric(activeCredentialType)
                                            }
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedTrackColor = BalaghatTheme.colors.switchCheckedTrack,
                                            checkedThumbColor = BalaghatTheme.colors.switchCheckedThumb,
                                            uncheckedTrackColor = BalaghatTheme.colors.switchUncheckedTrack,
                                            uncheckedThumbColor = BalaghatTheme.colors.switchUncheckedThumb,
                                            uncheckedBorderColor = Color.Transparent
                                        )
                                    )
                                }
                            )
                            OneUiDivider()
                        }

                        OneUiListRow(
                            title = stringResource(R.string.lock_auto_lock),
                            trailingText = timeoutLabel,
                            leadingIcon = Icons.Outlined.Timer,
                            showChevron = false,
                            onClick = { showTimeoutDialog = true }
                        )
                    }
                }
            }
        }
    }

    val pendingVerify = verifyAction
    if (pendingVerify != null) {
        val currentType = when (pendingVerify) {
            is SettingsVerifyAction.DisableLock -> pendingVerify.currentType
            is SettingsVerifyAction.EditCurrent -> pendingVerify.currentType
            is SettingsVerifyAction.SwitchToType -> pendingVerify.currentType
            is SettingsVerifyAction.DisableBiometric -> pendingVerify.currentType
        }
        CredentialVerifyDialog(
            credentialType = currentType,
            lockoutUntilMillis = lockoutUntilMillis,
            onVerify = { input, callback ->
                viewModel.verifyCredential(currentType, input, callback)
            },
            onVerified = {
                verifyAction = null
                when (pendingVerify) {
                    is SettingsVerifyAction.DisableLock -> viewModel.disableAppLock()
                    is SettingsVerifyAction.EditCurrent -> {
                        activeSetupRequest = CredentialSetupRequest(
                            type = pendingVerify.currentType,
                            withBiometric = lockMode.usesBiometric()
                        )
                    }
                    is SettingsVerifyAction.SwitchToType -> {
                        activeSetupRequest = CredentialSetupRequest(
                            type = pendingVerify.targetType,
                            withBiometric = pendingVerify.withBiometric
                        )
                    }
                    is SettingsVerifyAction.DisableBiometric -> {
                        viewModel.setAppLockMode(lockMode.withBiometric(false))
                    }
                }
            },
            onDismiss = { verifyAction = null }
        )
    }

    val setupRequest = activeSetupRequest
    if (setupRequest != null) {
        val saveAndClose: (String) -> Unit = { secret ->
            val targetMode = AppLockMode.forCredential(setupRequest.type, setupRequest.withBiometric)
            activeSetupRequest = null
            viewModel.saveCredentialAndMode(
                type = setupRequest.type,
                secret = secret,
                targetMode = targetMode
            )
        }
        when (setupRequest.type) {
            LockCredentialType.PIN -> {
                PinEditDialog(
                    onConfirm = saveAndClose,
                    onDismiss = { activeSetupRequest = null }
                )
            }
            LockCredentialType.PATTERN -> {
                PatternEditDialog(
                    onConfirm = saveAndClose,
                    onDismiss = { activeSetupRequest = null }
                )
            }
            LockCredentialType.PASSCODE -> {
                PasscodeEditDialog(
                    onConfirm = saveAndClose,
                    onDismiss = { activeSetupRequest = null }
                )
            }
        }
    }

    if (showTimeoutDialog) {
        AlertDialog(
            onDismissRequest = { showTimeoutDialog = false },
            containerColor = BalaghatTheme.colors.card,
            title = {
                Text(
                    text = stringResource(R.string.lock_auto_lock),
                    color = BalaghatTheme.colors.primaryText
                )
            },
            text = {
                Column {
                    val timeoutOptions = listOf(
                        AutoLockTimeout.IMMEDIATE to stringResource(R.string.lock_timeout_immediate),
                        AutoLockTimeout.ONE_MINUTE to stringResource(R.string.lock_timeout_1m),
                        AutoLockTimeout.FIVE_MINUTES to stringResource(R.string.lock_timeout_5m)
                    )
                    timeoutOptions.forEach { (timeout, label) ->
                        OneUiSelectionRow(
                            title = label,
                            selected = autoLockTimeout == timeout,
                            onClick = {
                                viewModel.setAutoLockTimeout(timeout)
                                showTimeoutDialog = false
                            }
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showTimeoutDialog = false }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = BalaghatTheme.colors.secondaryText
                    )
                }
            }
        )
    }
}

private sealed interface SettingsVerifyAction {
    data class DisableLock(val currentType: LockCredentialType) : SettingsVerifyAction
    data class EditCurrent(val currentType: LockCredentialType) : SettingsVerifyAction
    data class SwitchToType(
        val currentType: LockCredentialType,
        val targetType: LockCredentialType,
        val withBiometric: Boolean
    ) : SettingsVerifyAction
    data class DisableBiometric(val currentType: LockCredentialType) : SettingsVerifyAction
}

private data class CredentialSetupRequest(
    val type: LockCredentialType,
    val withBiometric: Boolean
)

@Composable
private fun CredentialVerifyDialog(
    credentialType: LockCredentialType,
    lockoutUntilMillis: Long,
    onVerify: (String, (LockVerifyResult) -> Unit) -> Unit,
    onVerified: () -> Unit,
    onDismiss: () -> Unit
) {
    val lockoutSeconds = rememberLockoutRemainingSeconds(lockoutUntilMillis)
    val isLockedOut = lockoutSeconds > 0
    val lockedOutTemplate = stringResource(R.string.lock_locked_out_seconds)

    val wrongPinMsg = stringResource(R.string.lock_wrong_pin)
    val wrongPatternMsg = stringResource(R.string.lock_wrong_pattern)
    val wrongPasscodeMsg = stringResource(R.string.lock_wrong_password)
    val patternShortMsg = stringResource(R.string.lock_pattern_short)

    var pin by remember { mutableStateOf("") }
    var passcode by remember { mutableStateOf("") }
    var passcodeVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isInputError by remember { mutableStateOf(false) }
    var patternResetSignal by remember { mutableIntStateOf(0) }

    val displayedError = if (isLockedOut) {
        String.format(lockedOutTemplate, lockoutSeconds)
    } else {
        errorMessage
    }

    val titleRes = when (credentialType) {
        LockCredentialType.PIN -> R.string.lock_verify_pin_title
        LockCredentialType.PATTERN -> R.string.lock_verify_pattern_title
        LockCredentialType.PASSCODE -> R.string.lock_verify_current_title
    }

    LockDialogContainer(onDismiss = onDismiss) {
        Text(
            text = stringResource(titleRes),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = BalaghatTheme.colors.primaryText,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(14.dp))

        when (credentialType) {
            LockCredentialType.PIN -> {
                PinCodeEntrySection(
                    pin = pin,
                    onPinChange = {
                        pin = it
                        errorMessage = null
                        isInputError = false
                    },
                    onConfirm = { entered ->
                        onVerify(entered) { result ->
                            when (result) {
                                LockVerifyResult.Success -> {
                                    errorMessage = null
                                    isInputError = false
                                    onVerified()
                                }
                                LockVerifyResult.Invalid -> {
                                    pin = ""
                                    isInputError = true
                                    errorMessage = wrongPinMsg
                                }
                                is LockVerifyResult.LockedOut -> {
                                    pin = ""
                                    isInputError = true
                                    errorMessage = null
                                }
                            }
                        }
                    },
                    enabled = !isLockedOut,
                    isError = isInputError
                )
            }

            LockCredentialType.PATTERN -> {
                PatternLockCanvas(
                    modifier = Modifier.size(252.dp),
                    enabled = !isLockedOut,
                    isError = isInputError,
                    keepPatternAfterRelease = false,
                    resetSignal = patternResetSignal,
                    onPatternChanged = {
                        errorMessage = null
                    },
                    onPatternCompleted = { nodes ->
                        if (!LockCredentialHelper.isValidPattern(nodes)) {
                            errorMessage = patternShortMsg
                            isInputError = true
                        } else {
                            val encoded = LockCredentialHelper.encodePattern(nodes)
                            onVerify(encoded) { result ->
                                when (result) {
                                    LockVerifyResult.Success -> {
                                        patternResetSignal++
                                        errorMessage = null
                                        isInputError = false
                                        onVerified()
                                    }
                                    LockVerifyResult.Invalid -> {
                                        errorMessage = wrongPatternMsg
                                        isInputError = true
                                    }
                                    is LockVerifyResult.LockedOut -> {
                                        errorMessage = null
                                        isInputError = true
                                    }
                                }
                            }
                        }
                    },
                    onErrorFinished = {
                        isInputError = false
                    }
                )
            }

            LockCredentialType.PASSCODE -> {
                LockPasswordField(
                    value = passcode,
                    onValueChange = {
                        passcode = it
                        errorMessage = null
                    },
                    hint = stringResource(R.string.lock_enter_current_hint),
                    visible = passcodeVisible,
                    enabled = !isLockedOut,
                    onToggleVisible = { passcodeVisible = !passcodeVisible },
                    onDone = {
                        if (!isLockedOut && passcode.isNotEmpty()) {
                            onVerify(passcode) { result ->
                                when (result) {
                                    LockVerifyResult.Success -> onVerified()
                                    LockVerifyResult.Invalid -> errorMessage = wrongPasscodeMsg
                                    is LockVerifyResult.LockedOut -> errorMessage = null
                                }
                            }
                        }
                    }
                )
            }
        }

        if (!displayedError.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = displayedError,
                style = MaterialTheme.typography.labelMedium,
                color = ErrorRedColor,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (credentialType == LockCredentialType.PASSCODE) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                ) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = BalaghatTheme.colors.secondaryText
                    )
                }
                val isReady = !isLockedOut && LockCredentialHelper.isValidPasscode(passcode)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isReady) BalaghatTheme.colors.accent else BalaghatTheme.colors.tabContainer,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(enabled = !isLockedOut && passcode.isNotEmpty()) {
                            onVerify(passcode) { result ->
                                when (result) {
                                    LockVerifyResult.Success -> onVerified()
                                    LockVerifyResult.Invalid -> errorMessage = wrongPasscodeMsg
                                    is LockVerifyResult.LockedOut -> errorMessage = null
                                }
                            }
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(R.string.action_confirm),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isReady) BalaghatTheme.colors.onAccent else BalaghatTheme.colors.secondaryText
                        )
                    }
                }
            }
        } else {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    color = BalaghatTheme.colors.secondaryText
                )
            }
        }
    }
}

@Composable
private fun PinEditDialog(
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var step by remember { mutableIntStateOf(1) }
    var firstPin by remember { mutableStateOf("") }
    var currentPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    val mismatchMsg = stringResource(R.string.lock_pin_mismatch)

    LockDialogContainer(onDismiss = onDismiss) {
        Text(
            text = stringResource(
                if (step == 1) R.string.lock_set_pin_title else R.string.lock_confirm_pin_title
            ),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = BalaghatTheme.colors.primaryText,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.lock_enter_pin_hint),
            style = MaterialTheme.typography.bodySmall,
            color = BalaghatTheme.colors.secondaryText,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(14.dp))

        PinCodeEntrySection(
            pin = currentPin,
            onPinChange = {
                currentPin = it
                errorMessage = null
                isError = false
            },
            onConfirm = { entered ->
                if (!LockCredentialHelper.isValidPin(entered)) return@PinCodeEntrySection
                if (step == 1) {
                    firstPin = entered
                    currentPin = ""
                    errorMessage = null
                    isError = false
                    step = 2
                } else {
                    if (entered == firstPin) {
                        onConfirm(entered)
                    } else {
                        currentPin = ""
                        isError = true
                        errorMessage = mismatchMsg
                    }
                }
            },
            isError = isError
        )

        if (!errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = errorMessage.orEmpty(),
                style = MaterialTheme.typography.labelMedium,
                color = ErrorRedColor,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
        ) {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    color = BalaghatTheme.colors.secondaryText
                )
            }
            if (step == 2) {
                TextButton(
                    onClick = {
                        step = 1
                        firstPin = ""
                        currentPin = ""
                        errorMessage = null
                        isError = false
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_back),
                        color = BalaghatTheme.colors.accent
                    )
                }
            }
        }
    }
}

@Composable
private fun PatternEditDialog(
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var step by remember { mutableIntStateOf(1) }
    var step1Nodes by remember { mutableStateOf<List<Int>>(emptyList()) }
    var resetSignal by remember { mutableIntStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    val shortMsg = stringResource(R.string.lock_pattern_short)
    val mismatchMsg = stringResource(R.string.lock_pattern_mismatch)

    val isStep1Valid = LockCredentialHelper.isValidPattern(step1Nodes)

    LockDialogContainer(onDismiss = onDismiss) {
        Text(
            text = stringResource(
                if (step == 1) R.string.lock_set_pattern_title else R.string.lock_confirm_pattern_title
            ),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = BalaghatTheme.colors.primaryText,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(
                if (step == 1) R.string.lock_draw_pattern_hint else R.string.lock_redraw_pattern_hint
            ),
            style = MaterialTheme.typography.bodySmall,
            color = BalaghatTheme.colors.secondaryText,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(14.dp))

        PatternLockCanvas(
            modifier = Modifier.size(252.dp),
            isError = isError,
            keepPatternAfterRelease = (step == 1),
            resetSignal = resetSignal,
            onPatternChanged = {
                errorMessage = null
                if (step == 1) {
                    step1Nodes = emptyList()
                }
            },
            onPatternCompleted = { nodes ->
                if (step == 1) {
                    if (LockCredentialHelper.isValidPattern(nodes)) {
                        step1Nodes = nodes
                        errorMessage = null
                    } else {
                        step1Nodes = emptyList()
                        errorMessage = shortMsg
                        isError = true
                    }
                } else {
                    if (!LockCredentialHelper.isValidPattern(nodes)) {
                        errorMessage = shortMsg
                        isError = true
                    } else if (LockCredentialHelper.encodePattern(nodes) ==
                        LockCredentialHelper.encodePattern(step1Nodes)
                    ) {
                        onConfirm(LockCredentialHelper.encodePattern(nodes))
                    } else {
                        errorMessage = mismatchMsg
                        isError = true
                    }
                }
            },
            onErrorFinished = {
                isError = false
            }
        )

        if (!errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = errorMessage.orEmpty(),
                style = MaterialTheme.typography.labelMedium,
                color = ErrorRedColor,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (step == 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextButton(
                    onClick = {
                        if (step1Nodes.isNotEmpty()) {
                            step1Nodes = emptyList()
                            errorMessage = null
                            isError = false
                            resetSignal++
                        } else {
                            onDismiss()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                ) {
                    Text(
                        text = stringResource(
                            if (step1Nodes.isNotEmpty()) R.string.lock_action_retry else R.string.action_cancel
                        ),
                        color = BalaghatTheme.colors.secondaryText
                    )
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isStep1Valid) {
                        BalaghatTheme.colors.accent
                    } else {
                        BalaghatTheme.colors.tabContainer
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(enabled = isStep1Valid) {
                            step = 2
                            errorMessage = null
                            isError = false
                            resetSignal++
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(R.string.lock_action_continue),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isStep1Valid) {
                                BalaghatTheme.colors.onAccent
                            } else {
                                BalaghatTheme.colors.secondaryText
                            }
                        )
                    }
                }
            }
            if (step1Nodes.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                TextButton(onClick = onDismiss) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = BalaghatTheme.colors.secondaryText
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
            ) {
                TextButton(onClick = onDismiss) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = BalaghatTheme.colors.secondaryText
                    )
                }
                TextButton(
                    onClick = {
                        step = 1
                        step1Nodes = emptyList()
                        errorMessage = null
                        isError = false
                        resetSignal++
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_back),
                        color = BalaghatTheme.colors.accent
                    )
                }
            }
        }
    }
}

@Composable
private fun PasscodeEditDialog(
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var pass1 by remember { mutableStateOf("") }
    var pass2 by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val shortMsg = stringResource(R.string.lock_password_short)
    val mismatchMsg = stringResource(R.string.lock_password_mismatch)

    val submit = {
        when {
            !LockCredentialHelper.isValidPasscode(pass1) -> errorMsg = shortMsg
            pass1 != pass2 -> errorMsg = mismatchMsg
            else -> onConfirm(pass1)
        }
    }

    LockDialogContainer(onDismiss = onDismiss) {
        Text(
            text = stringResource(R.string.lock_set_new_title),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = BalaghatTheme.colors.primaryText,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        LockPasswordField(
            value = pass1,
            onValueChange = {
                pass1 = it
                errorMsg = null
            },
            hint = stringResource(R.string.lock_enter_new_hint),
            visible = visible,
            onToggleVisible = { visible = !visible }
        )
        Spacer(modifier = Modifier.height(10.dp))
        LockPasswordField(
            value = pass2,
            onValueChange = {
                pass2 = it
                errorMsg = null
            },
            hint = stringResource(R.string.lock_confirm_new_hint),
            visible = visible,
            onToggleVisible = { visible = !visible },
            onDone = submit
        )
        if (!errorMsg.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = errorMsg.orEmpty(),
                style = MaterialTheme.typography.labelMedium,
                color = ErrorRedColor,
                textAlign = TextAlign.Center
            )
        }
        Spacer(modifier = Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
            ) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    color = BalaghatTheme.colors.secondaryText
                )
            }
            val isSetReady = LockCredentialHelper.isValidPasscode(pass1) &&
                LockCredentialHelper.isValidPasscode(pass2)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (isSetReady) {
                    BalaghatTheme.colors.accent
                } else {
                    BalaghatTheme.colors.tabContainer
                },
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = submit)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.action_confirm),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = if (isSetReady) {
                            BalaghatTheme.colors.onAccent
                        } else {
                            BalaghatTheme.colors.primaryText
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun AppLockOverlayScreen(
    lockMode: AppLockMode,
    lockoutUntilMillis: Long,
    onVerifyCredential: (String, (LockVerifyResult) -> Unit) -> Unit,
    onVerifyBiometricSuccess: () -> Boolean,
    onUnlocked: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val lockoutSeconds = rememberLockoutRemainingSeconds(lockoutUntilMillis)
    val isLockedOut = lockoutSeconds > 0

    BackHandler {
        (context as? Activity)?.moveTaskToBack(true)
    }

    var pin by remember { mutableStateOf("") }
    var passcode by remember { mutableStateOf("") }
    var passcodeVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isInputError by remember { mutableStateOf(false) }
    var patternResetSignal by remember { mutableIntStateOf(0) }

    val biometricAllowed = lockMode.usesBiometric()
    val credentialType = lockMode.credentialType()

    val wrongPinMsg = stringResource(R.string.lock_wrong_pin)
    val wrongPatternMsg = stringResource(R.string.lock_wrong_pattern)
    val wrongPasscodeMsg = stringResource(R.string.lock_wrong_password)
    val patternShortMsg = stringResource(R.string.lock_pattern_short)
    val lockedOutTemplate = stringResource(R.string.lock_locked_out_seconds)

    val promptTitle = stringResource(R.string.lock_biometric_prompt_title)
    val promptSubtitle = stringResource(R.string.lock_biometric_prompt_subtitle)
    val cancelLabel = stringResource(R.string.action_cancel)

    val triggerBiometric = {
        if (!isLockedOut && activity != null && BiometricHelper.isBiometricAvailable(context)) {
            BiometricHelper.authenticate(
                activity = activity,
                title = promptTitle,
                subtitle = promptSubtitle,
                negativeButtonText = cancelLabel,
                onSuccess = {
                    if (onVerifyBiometricSuccess()) {
                        onUnlocked()
                    }
                },
                onError = { msg -> errorMessage = msg }
            )
        }
    }

    LaunchedEffect(lockMode) {
        if (biometricAllowed && !isLockedOut) {
            triggerBiometric()
        }
    }

    val displayedError = if (isLockedOut) {
        String.format(lockedOutTemplate, lockoutSeconds)
    } else {
        errorMessage
    }

    val attemptPasscodeUnlock = {
        if (!isLockedOut && passcode.isNotEmpty()) {
            onVerifyCredential(passcode) { result ->
                when (result) {
                    LockVerifyResult.Success -> {
                        errorMessage = null
                        passcode = ""
                        onUnlocked()
                    }
                    LockVerifyResult.Invalid -> {
                        errorMessage = wrongPasscodeMsg
                    }
                    is LockVerifyResult.LockedOut -> {
                        passcode = ""
                        errorMessage = null
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BalaghatTheme.colors.background)
            .imePadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val isDark = BalaghatTheme.colors.isDark
            val logoRes = if (isDark) R.drawable.ic_app_logo_dark else R.drawable.ic_app_logo
            Image(
                painter = painterResource(logoRes),
                contentDescription = stringResource(R.string.app_name),
                modifier = Modifier.size(76.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = BalaghatTheme.colors.primaryText
            )

            Spacer(modifier = Modifier.height(26.dp))

            when (credentialType) {
                LockCredentialType.PIN -> {
                    PinCodeEntrySection(
                        pin = pin,
                        onPinChange = {
                            pin = it
                            errorMessage = null
                            isInputError = false
                        },
                        onConfirm = { entered ->
                            onVerifyCredential(entered) { result ->
                                when (result) {
                                    LockVerifyResult.Success -> {
                                        pin = ""
                                        errorMessage = null
                                        isInputError = false
                                        onUnlocked()
                                    }
                                    LockVerifyResult.Invalid -> {
                                        pin = ""
                                        isInputError = true
                                        errorMessage = wrongPinMsg
                                    }
                                    is LockVerifyResult.LockedOut -> {
                                        pin = ""
                                        isInputError = true
                                        errorMessage = null
                                    }
                                }
                            }
                        },
                        enabled = !isLockedOut,
                        isError = isInputError
                    )
                }

                LockCredentialType.PATTERN -> {
                    PatternLockCanvas(
                        modifier = Modifier.size(264.dp),
                        enabled = !isLockedOut,
                        isError = isInputError,
                        keepPatternAfterRelease = false,
                        resetSignal = patternResetSignal,
                        onPatternChanged = {
                            errorMessage = null
                        },
                        onPatternCompleted = { nodes ->
                            if (!LockCredentialHelper.isValidPattern(nodes)) {
                                errorMessage = patternShortMsg
                                isInputError = true
                            } else {
                                onVerifyCredential(LockCredentialHelper.encodePattern(nodes)) { result ->
                                    when (result) {
                                        LockVerifyResult.Success -> {
                                            patternResetSignal++
                                            errorMessage = null
                                            isInputError = false
                                            onUnlocked()
                                        }
                                        LockVerifyResult.Invalid -> {
                                            errorMessage = wrongPatternMsg
                                            isInputError = true
                                        }
                                        is LockVerifyResult.LockedOut -> {
                                            errorMessage = null
                                            isInputError = true
                                        }
                                    }
                                }
                            }
                        },
                        onErrorFinished = {
                            isInputError = false
                        }
                    )
                }

                LockCredentialType.PASSCODE -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = BalaghatTheme.colors.card,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        LockPasswordField(
                            value = passcode,
                            onValueChange = {
                                passcode = it
                                errorMessage = null
                            },
                            hint = stringResource(R.string.lock_enter_password_hint),
                            visible = passcodeVisible,
                            enabled = !isLockedOut,
                            onToggleVisible = { passcodeVisible = !passcodeVisible },
                            containerColor = BalaghatTheme.colors.card,
                            onDone = attemptPasscodeUnlock
                        )
                    }

                    val isUnlockReady = !isLockedOut && LockCredentialHelper.isValidPasscode(passcode)
                    val buttonContainerColor by animateColorAsState(
                        targetValue = if (isUnlockReady) {
                            BalaghatTheme.colors.accent
                        } else {
                            BalaghatTheme.colors.tabContainer
                        },
                        label = "unlockButtonContainer"
                    )
                    val buttonContentColor by animateColorAsState(
                        targetValue = if (isUnlockReady) {
                            BalaghatTheme.colors.onAccent
                        } else {
                            BalaghatTheme.colors.secondaryText
                        },
                        label = "unlockButtonContent"
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = attemptPasscodeUnlock,
                        enabled = !isLockedOut,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = buttonContainerColor,
                            contentColor = buttonContentColor
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.lock_unlock_app),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium)
                        )
                    }
                }

                null -> Unit
            }

            if (!displayedError.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = displayedError,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ErrorRedColor,
                    textAlign = TextAlign.Center
                )
            }

            if (biometricAllowed) {
                Spacer(modifier = Modifier.height(22.dp))
                IconButton(
                    onClick = triggerBiometric,
                    enabled = !isLockedOut,
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Fingerprint,
                        contentDescription = stringResource(R.string.lock_biometric_prompt_title),
                        tint = if (isLockedOut) {
                            BalaghatTheme.colors.secondaryText.copy(alpha = 0.4f)
                        } else {
                            BalaghatTheme.colors.primaryText
                        },
                        modifier = Modifier.size(44.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LockPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    visible: Boolean,
    onToggleVisible: () -> Unit,
    enabled: Boolean = true,
    containerColor: Color = BalaghatTheme.colors.background,
    onDone: () -> Unit = {}
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        singleLine = true,
        placeholder = {
            Text(
                text = hint,
                style = MaterialTheme.typography.bodyMedium,
                color = BalaghatTheme.colors.secondaryText
            )
        },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        trailingIcon = {
            IconButton(onClick = onToggleVisible) {
                Icon(
                    imageVector = if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = null,
                    tint = BalaghatTheme.colors.secondaryText
                )
            }
        },
        shape = RoundedCornerShape(18.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = containerColor,
            unfocusedContainerColor = containerColor,
            disabledContainerColor = containerColor,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            focusedTextColor = BalaghatTheme.colors.primaryText,
            unfocusedTextColor = BalaghatTheme.colors.primaryText,
            cursorColor = BalaghatTheme.colors.accent
        ),
        modifier = Modifier.fillMaxWidth()
    )
}
