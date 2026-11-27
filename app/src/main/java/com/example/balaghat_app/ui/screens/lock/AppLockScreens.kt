package com.example.balaghat_app.ui.screens.lock

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.balaghat_app.R
import com.example.balaghat_app.domain.model.AppLockMode
import com.example.balaghat_app.domain.model.AutoLockTimeout
import com.example.balaghat_app.ui.components.OneUiCard
import com.example.balaghat_app.ui.components.OneUiDivider
import com.example.balaghat_app.ui.components.OneUiListRow
import com.example.balaghat_app.ui.components.OneUiSelectionRow
import com.example.balaghat_app.ui.components.OneUiTopBar
import com.example.balaghat_app.ui.screens.settings.SettingsViewModel
import com.example.balaghat_app.ui.theme.BalaghatTheme
import kotlinx.coroutines.launch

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
fun AppLockSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var pendingPasswordMode by remember { mutableStateOf<AppLockMode?>(null) }
    var showSetPasswordDialog by remember { mutableStateOf(false) }
    var verifyPurpose by remember { mutableStateOf<VerifyPurpose?>(null) }
    var showTimeoutDialog by remember { mutableStateOf(false) }

    val biometricUnavailableMsg = stringResource(R.string.lock_biometric_unavailable)
    val wrongPasswordMsg = stringResource(R.string.lock_wrong_password)

    val timeoutLabel = when (preferences.autoLockTimeout) {
        AutoLockTimeout.IMMEDIATE -> stringResource(R.string.lock_timeout_immediate)
        AutoLockTimeout.ONE_MINUTE -> stringResource(R.string.lock_timeout_1m)
        AutoLockTimeout.FIVE_MINUTES -> stringResource(R.string.lock_timeout_5m)
        AutoLockTimeout.FIFTEEN_MINUTES -> stringResource(R.string.lock_timeout_15m)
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
            OneUiTopBar(
                title = stringResource(R.string.settings_app_lock),
                showBack = true,
                onBackClick = onBack
            )

            Spacer(modifier = Modifier.height(8.dp))

            OneUiCard(contentPaddingVertical = 2.dp) {
                val modeOptions = listOf(
                    AppLockMode.DISABLED to stringResource(R.string.lock_disabled),
                    AppLockMode.BIOMETRIC_ONLY to stringResource(R.string.lock_biometric_only),
                    AppLockMode.PASSWORD_ONLY to stringResource(R.string.lock_password_only),
                    AppLockMode.BIOMETRIC_AND_PASSWORD to stringResource(R.string.lock_biometric_and_password)
                )
                modeOptions.forEachIndexed { index, (mode, label) ->
                    OneUiSelectionRow(
                        title = label,
                        selected = preferences.appLockMode == mode,
                        onClick = {
                            if (preferences.appLockMode == mode) return@OneUiSelectionRow
                            val needsBiometric = mode == AppLockMode.BIOMETRIC_ONLY ||
                                mode == AppLockMode.BIOMETRIC_AND_PASSWORD
                            if (needsBiometric && !BiometricHelper.isBiometricAvailable(context)) {
                                scope.launch { snackbarHostState.showSnackbar(biometricUnavailableMsg) }
                                return@OneUiSelectionRow
                            }

                            val needsPassword = mode == AppLockMode.PASSWORD_ONLY ||
                                mode == AppLockMode.BIOMETRIC_AND_PASSWORD
                            val currentlyProtectedByPassword = preferences.appLockMode == AppLockMode.PASSWORD_ONLY ||
                                preferences.appLockMode == AppLockMode.BIOMETRIC_AND_PASSWORD

                            when {
                                currentlyProtectedByPassword && mode == AppLockMode.DISABLED -> {
                                    verifyPurpose = VerifyPurpose.SwitchMode(mode)
                                }
                                currentlyProtectedByPassword && mode == AppLockMode.BIOMETRIC_ONLY -> {
                                    verifyPurpose = VerifyPurpose.SwitchMode(mode)
                                }
                                needsPassword && !preferences.hasPassword -> {
                                    pendingPasswordMode = mode
                                    showSetPasswordDialog = true
                                }
                                else -> viewModel.setAppLockMode(mode)
                            }
                        }
                    )
                    if (index < modeOptions.lastIndex) {
                        OneUiDivider()
                    }
                }
            }

            if (preferences.appLockMode != AppLockMode.DISABLED) {
                Spacer(modifier = Modifier.height(12.dp))
                OneUiCard(contentPaddingVertical = 2.dp) {
                    val passwordRowTitle = if (preferences.hasPassword) {
                        stringResource(R.string.lock_change_password)
                    } else {
                        stringResource(R.string.lock_set_password)
                    }
                    OneUiListRow(
                        title = passwordRowTitle,
                        leadingIcon = Icons.Outlined.Lock,
                        showChevron = false,
                        onClick = {
                            if (preferences.hasPassword) {
                                verifyPurpose = VerifyPurpose.ChangePassword
                            } else {
                                pendingPasswordMode = null
                                showSetPasswordDialog = true
                            }
                        }
                    )
                    OneUiDivider()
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

    verifyPurpose?.let { purpose ->
        var verifyError by remember { mutableStateOf<String?>(null) }
        PasswordPromptDialog(
            title = stringResource(R.string.lock_verify_current_title),
            hint = stringResource(R.string.lock_enter_current_hint),
            errorMessage = verifyError,
            onConfirm = { entered ->
                viewModel.verifyPassword(entered) { valid ->
                    if (valid) {
                        verifyError = null
                        verifyPurpose = null
                        when (purpose) {
                            is VerifyPurpose.SwitchMode -> viewModel.setAppLockMode(purpose.targetMode)
                            VerifyPurpose.ChangePassword -> {
                                pendingPasswordMode = null
                                showSetPasswordDialog = true
                            }
                        }
                    } else {
                        verifyError = wrongPasswordMsg
                    }
                }
            },
            onDismiss = { verifyPurpose = null }
        )
    }

    if (showSetPasswordDialog) {
        SetPasswordDialog(
            onConfirm = { newPass ->
                val targetMode = pendingPasswordMode
                pendingPasswordMode = null
                showSetPasswordDialog = false
                viewModel.setPasswordAndMode(password = newPass, mode = targetMode)
            },
            onDismiss = {
                pendingPasswordMode = null
                showSetPasswordDialog = false
            }
        )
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
                        AutoLockTimeout.FIVE_MINUTES to stringResource(R.string.lock_timeout_5m),
                        AutoLockTimeout.FIFTEEN_MINUTES to stringResource(R.string.lock_timeout_15m)
                    )
                    timeoutOptions.forEach { (timeout, label) ->
                        OneUiSelectionRow(
                            title = label,
                            selected = preferences.autoLockTimeout == timeout,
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

private sealed interface VerifyPurpose {
    data class SwitchMode(val targetMode: AppLockMode) : VerifyPurpose
    data object ChangePassword : VerifyPurpose
}

@Composable
private fun PasswordPromptDialog(
    title: String,
    hint: String,
    errorMessage: String?,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = BalaghatTheme.colors.card,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = BalaghatTheme.colors.primaryText,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))
                LockPasswordField(
                    value = password,
                    onValueChange = { password = it },
                    hint = hint,
                    visible = visible,
                    onToggleVisible = { visible = !visible },
                    onDone = { if (password.isNotEmpty()) onConfirm(password) }
                )
                if (!errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.labelMedium,
                        color = BalaghatTheme.colors.accent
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
                    val isConfirmReady = password.length >= 4
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isConfirmReady) {
                            BalaghatTheme.colors.accent
                        } else {
                            BalaghatTheme.colors.tabContainer
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(enabled = password.isNotEmpty()) { onConfirm(password) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(R.string.action_confirm),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = when {
                                    isConfirmReady -> BalaghatTheme.colors.onAccent
                                    password.isNotEmpty() -> BalaghatTheme.colors.primaryText
                                    else -> BalaghatTheme.colors.secondaryText
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SetPasswordDialog(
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
            pass1.length < 4 -> errorMsg = shortMsg
            pass1 != pass2 -> errorMsg = mismatchMsg
            else -> onConfirm(pass1)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = BalaghatTheme.colors.card,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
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
                        color = BalaghatTheme.colors.accent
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
                    val isSetReady = pass1.length >= 4 && pass2.length >= 4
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
    }
}

@Composable
fun AppLockOverlayScreen(
    lockMode: AppLockMode,
    onVerifyPassword: (String, (Boolean) -> Unit) -> Unit,
    onUnlocked: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val biometricAllowed = lockMode == AppLockMode.BIOMETRIC_ONLY ||
        lockMode == AppLockMode.BIOMETRIC_AND_PASSWORD
    val passwordAllowed = lockMode == AppLockMode.PASSWORD_ONLY ||
        lockMode == AppLockMode.BIOMETRIC_AND_PASSWORD

    val wrongPasswordMsg = stringResource(R.string.lock_wrong_password)
    val promptTitle = stringResource(R.string.lock_biometric_prompt_title)
    val promptSubtitle = stringResource(R.string.lock_biometric_prompt_subtitle)
    val cancelLabel = stringResource(R.string.action_cancel)

    val triggerBiometric = {
        if (activity != null && BiometricHelper.isBiometricAvailable(context)) {
            BiometricHelper.authenticate(
                activity = activity,
                title = promptTitle,
                subtitle = promptSubtitle,
                negativeButtonText = cancelLabel,
                onSuccess = onUnlocked,
                onError = { msg -> errorMessage = msg }
            )
        }
    }

    LaunchedEffect(lockMode) {
        if (biometricAllowed) {
            triggerBiometric()
        }
    }

    val attemptPasswordUnlock = {
        if (password.isNotEmpty()) {
            onVerifyPassword(password) { ok ->
                if (ok) {
                    errorMessage = null
                    password = ""
                    onUnlocked()
                } else {
                    errorMessage = wrongPasswordMsg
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
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_app_logo),
                contentDescription = null,
                tint = BalaghatTheme.colors.primaryText,
                modifier = Modifier.size(58.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = BalaghatTheme.colors.primaryText
            )

            if (passwordAllowed) {
                Spacer(modifier = Modifier.height(28.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = BalaghatTheme.colors.card,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LockPasswordField(
                        value = password,
                        onValueChange = {
                            password = it
                            errorMessage = null
                        },
                        hint = stringResource(R.string.lock_enter_password_hint),
                        visible = visible,
                        onToggleVisible = { visible = !visible },
                        containerColor = BalaghatTheme.colors.card,
                        onDone = attemptPasswordUnlock
                    )
                }

                val isUnlockReady = password.length >= 4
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
                    onClick = attemptPasswordUnlock,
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

            if (!errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = BalaghatTheme.colors.accent,
                    textAlign = TextAlign.Center
                )
            }

            if (biometricAllowed) {
                Spacer(modifier = Modifier.height(28.dp))
                IconButton(
                    onClick = triggerBiometric,
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Fingerprint,
                        contentDescription = stringResource(R.string.lock_biometric_prompt_title),
                        tint = BalaghatTheme.colors.primaryText,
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
    containerColor: Color = BalaghatTheme.colors.background,
    onDone: () -> Unit = {}
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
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
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            focusedTextColor = BalaghatTheme.colors.primaryText,
            unfocusedTextColor = BalaghatTheme.colors.primaryText,
            cursorColor = BalaghatTheme.colors.accent
        ),
        modifier = Modifier.fillMaxWidth()
    )
}
