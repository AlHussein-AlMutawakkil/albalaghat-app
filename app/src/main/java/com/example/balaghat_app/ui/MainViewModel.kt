package com.example.balaghat_app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.balaghat_app.data.security.AppLockManager
import com.example.balaghat_app.data.security.LockVerifyResult
import com.example.balaghat_app.domain.model.AppLockMode
import com.example.balaghat_app.domain.model.AppPreferences
import com.example.balaghat_app.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    preferencesRepository: PreferencesRepository,
    val appLockManager: AppLockManager
) : ViewModel() {

    val preferences: StateFlow<AppPreferences> = preferencesRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = AppPreferences()
        )

    val lockMode: StateFlow<AppLockMode> = appLockManager.lockMode
    val isLocked: StateFlow<Boolean> = appLockManager.isLocked
    val lockoutUntilMillis: StateFlow<Long> = appLockManager.lockoutUntilMillis

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    init {
        viewModelScope.launch {
            preferencesRepository.preferences.first()
            _isReady.value = true
        }
    }

    fun onAppBackgrounded() {
        appLockManager.onAppBackgrounded()
    }

    fun onAppForegrounded() {
        appLockManager.onAppForegrounded()
    }

    fun unlock() {
        appLockManager.unlock()
    }

    fun unlockWithBiometric(): Boolean =
        appLockManager.unlockWithBiometric()

    fun verifyCurrentCredential(secret: String, onResult: (LockVerifyResult) -> Unit) {
        viewModelScope.launch {
            onResult(appLockManager.verifyCurrentCredential(secret))
        }
    }
}
