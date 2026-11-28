package com.example.balaghat_app.data.security

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.example.balaghat_app.domain.model.AppLockMode
import com.example.balaghat_app.domain.model.AutoLockTimeout
import com.example.balaghat_app.domain.model.LockCredentialType
import com.example.balaghat_app.domain.security.CryptoHelper
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.ceil

sealed interface LockVerifyResult {
    data object Success : LockVerifyResult
    data object Invalid : LockVerifyResult
    data class LockedOut(val remainingSeconds: Int, val lockoutUntilMillis: Long) : LockVerifyResult
}

/**
 * Manages app lock state, credentials (PBKDF2-HMAC-SHA256 in `app_lock_prefs`),
 * brute-force rate limiting, lifecycle auto-lock timing, and external-intent lock suppression.
 */
@Singleton
class AppLockManager @Inject constructor(
    @param:ApplicationContext context: Context
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _lockMode = MutableStateFlow(loadLockMode())
    val lockMode: StateFlow<AppLockMode> = _lockMode.asStateFlow()

    private val _autoLockTimeout = MutableStateFlow(loadAutoLockTimeout())
    val autoLockTimeout: StateFlow<AutoLockTimeout> = _autoLockTimeout.asStateFlow()

    private val _isLocked = MutableStateFlow(_lockMode.value != AppLockMode.DISABLED)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _failedAttempts = MutableStateFlow(prefs.getInt(KEY_FAILED_ATTEMPTS, 0))
    val failedAttempts: StateFlow<Int> = _failedAttempts.asStateFlow()

    private val _lockoutUntilMillis = MutableStateFlow(prefs.getLong(KEY_LOCKOUT_UNTIL, 0L))
    val lockoutUntilMillis: StateFlow<Long> = _lockoutUntilMillis.asStateFlow()

    private var backgroundTimestampMillis: Long = 0L
    private var suppressNextLock: Boolean = false

    fun loadLockMode(): AppLockMode {
        val raw = AppLockMode.fromRaw(prefs.getString(KEY_LOCK_MODE, null))
        val requiredType = raw.credentialType()
        val resolved = if (requiredType != null && !hasCredential(requiredType)) {
            val fallback = if (raw.usesBiometric()) {
                AppLockMode.BIOMETRIC_ONLY
            } else {
                AppLockMode.DISABLED
            }
            prefs.edit { putString(KEY_LOCK_MODE, fallback.name) }
            fallback
        } else {
            raw
        }
        return resolved
    }

    private fun loadAutoLockTimeout(): AutoLockTimeout =
        AutoLockTimeout.fromRaw(prefs.getString(KEY_AUTO_LOCK_TIMEOUT, null))

    fun hasCredential(type: LockCredentialType): Boolean {
        val (hashKey, saltKey) = credentialKeys(type)
        return !prefs.getString(hashKey, null).isNullOrBlank() &&
            !prefs.getString(saltKey, null).isNullOrBlank()
    }

    suspend fun saveCredentialAndMode(
        type: LockCredentialType,
        secret: String,
        targetMode: AppLockMode
    ) = withContext(Dispatchers.Default) {
        val (hash, salt) = CryptoHelper.encodeSecretWithSalt(secret)
        val (hashKey, saltKey) = credentialKeys(type)
        prefs.edit {
            putString(hashKey, hash)
            putString(saltKey, salt)
            putString(KEY_LOCK_MODE, targetMode.name)
            putInt(KEY_FAILED_ATTEMPTS, 0)
            putLong(KEY_LOCKOUT_UNTIL, 0L)
        }
        _lockMode.value = targetMode
        _failedAttempts.value = 0
        _lockoutUntilMillis.value = 0L
    }

    fun setLockMode(mode: AppLockMode) {
        val resolved = if (mode.credentialType() != null && !hasCredential(mode.credentialType()!!)) {
            if (mode.usesBiometric()) AppLockMode.BIOMETRIC_ONLY else AppLockMode.DISABLED
        } else {
            mode
        }
        prefs.edit {
            putString(KEY_LOCK_MODE, resolved.name)
            if (resolved == AppLockMode.DISABLED) {
                putInt(KEY_FAILED_ATTEMPTS, 0)
                putLong(KEY_LOCKOUT_UNTIL, 0L)
            }
        }
        _lockMode.value = resolved
        if (resolved == AppLockMode.DISABLED) {
            _failedAttempts.value = 0
            _lockoutUntilMillis.value = 0L
            _isLocked.value = false
        }
    }

    fun disableLock() {
        setLockMode(AppLockMode.DISABLED)
    }

    fun setAutoLockTimeout(timeout: AutoLockTimeout) {
        prefs.edit { putString(KEY_AUTO_LOCK_TIMEOUT, timeout.name) }
        _autoLockTimeout.value = timeout
    }

    fun remainingLockoutSeconds(now: Long = System.currentTimeMillis()): Int {
        val until = _lockoutUntilMillis.value
        if (until <= now) return 0
        return ceil((until - now) / 1000.0).toInt().coerceAtLeast(1)
    }

    fun isLockedOut(now: Long = System.currentTimeMillis()): Boolean =
        _lockoutUntilMillis.value > now

    suspend fun verifyCurrentCredential(secret: String): LockVerifyResult {
        val currentType = _lockMode.value.credentialType()
            ?: return LockVerifyResult.Invalid
        return verifyCredential(currentType, secret)
    }

    suspend fun verifyCredential(
        type: LockCredentialType,
        secret: String
    ): LockVerifyResult = withContext(Dispatchers.Default) {
        val now = System.currentTimeMillis()
        val currentLockout = _lockoutUntilMillis.value
        if (currentLockout > now) {
            return@withContext LockVerifyResult.LockedOut(
                remainingSeconds = remainingLockoutSeconds(now),
                lockoutUntilMillis = currentLockout
            )
        }

        // Reset stale failed attempts after lockout expiry before checking new input
        var priorFailures = _failedAttempts.value
        if (currentLockout in 1L..now) {
            priorFailures = 0
            prefs.edit {
                putInt(KEY_FAILED_ATTEMPTS, 0)
                putLong(KEY_LOCKOUT_UNTIL, 0L)
            }
            _failedAttempts.value = 0
            _lockoutUntilMillis.value = 0L
        }

        val (hashKey, saltKey) = credentialKeys(type)
        val expectedHash = prefs.getString(hashKey, null)
        val salt = prefs.getString(saltKey, null)
        val isMatch = CryptoHelper.verifySecret(secret, salt, expectedHash)

        if (isMatch) {
            resetRateLimit()
            LockVerifyResult.Success
        } else {
            val newFailures = priorFailures + 1
            if (newFailures >= MAX_FAILED_ATTEMPTS) {
                val lockoutUntil = now + LOCKOUT_DURATION_MS
                prefs.edit {
                    putInt(KEY_FAILED_ATTEMPTS, newFailures)
                    putLong(KEY_LOCKOUT_UNTIL, lockoutUntil)
                }
                _failedAttempts.value = newFailures
                _lockoutUntilMillis.value = lockoutUntil
                LockVerifyResult.LockedOut(
                    remainingSeconds = remainingLockoutSeconds(now),
                    lockoutUntilMillis = lockoutUntil
                )
            } else {
                prefs.edit { putInt(KEY_FAILED_ATTEMPTS, newFailures) }
                _failedAttempts.value = newFailures
                LockVerifyResult.Invalid
            }
        }
    }

    fun unlockWithBiometric(): Boolean {
        if (isLockedOut()) return false
        unlock()
        return true
    }

    fun unlock() {
        resetRateLimit()
        backgroundTimestampMillis = 0L
        suppressNextLock = false
        _isLocked.value = false
    }

    fun resetRateLimit() {
        prefs.edit {
            putInt(KEY_FAILED_ATTEMPTS, 0)
            putLong(KEY_LOCKOUT_UNTIL, 0L)
        }
        _failedAttempts.value = 0
        _lockoutUntilMillis.value = 0L
    }

    fun suppressNextLockOnce() {
        suppressNextLock = true
    }

    fun clearSuppressedLock() {
        suppressNextLock = false
    }

    fun onAppBackgrounded() {
        if (_lockMode.value == AppLockMode.DISABLED) {
            backgroundTimestampMillis = 0L
            return
        }
        if (suppressNextLock) {
            return
        }
        backgroundTimestampMillis = System.currentTimeMillis()
        if (_autoLockTimeout.value == AutoLockTimeout.IMMEDIATE) {
            _isLocked.value = true
        }
    }

    fun onAppForegrounded() {
        if (_lockMode.value == AppLockMode.DISABLED) {
            _isLocked.value = false
            backgroundTimestampMillis = 0L
            suppressNextLock = false
            return
        }
        if (suppressNextLock) {
            suppressNextLock = false
            backgroundTimestampMillis = 0L
            return
        }
        val bgTime = backgroundTimestampMillis
        backgroundTimestampMillis = 0L
        if (!_isLocked.value && bgTime > 0L) {
            val elapsed = System.currentTimeMillis() - bgTime
            if (elapsed >= _autoLockTimeout.value.durationMillis) {
                _isLocked.value = true
            }
        }
    }

    private fun credentialKeys(type: LockCredentialType): Pair<String, String> = when (type) {
        LockCredentialType.PIN -> KEY_PIN_HASH to KEY_PIN_SALT
        LockCredentialType.PATTERN -> KEY_PATTERN_HASH to KEY_PATTERN_SALT
        LockCredentialType.PASSCODE -> KEY_PASSCODE_HASH to KEY_PASSCODE_SALT
    }

    companion object {
        private const val PREFS_NAME = "app_lock_prefs"
        private const val KEY_LOCK_MODE = "app_lock_mode"
        private const val KEY_AUTO_LOCK_TIMEOUT = "auto_lock_timeout"
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_PIN_SALT = "pin_salt"
        private const val KEY_PATTERN_HASH = "pattern_hash"
        private const val KEY_PATTERN_SALT = "pattern_salt"
        private const val KEY_PASSCODE_HASH = "passcode_hash"
        private const val KEY_PASSCODE_SALT = "passcode_salt"
        private const val KEY_FAILED_ATTEMPTS = "failed_attempts"
        private const val KEY_LOCKOUT_UNTIL = "lockout_until"

        const val MAX_FAILED_ATTEMPTS = 5
        const val LOCKOUT_DURATION_MS = 30_000L
    }
}
