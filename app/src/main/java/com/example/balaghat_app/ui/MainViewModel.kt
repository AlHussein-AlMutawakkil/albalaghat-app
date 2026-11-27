package com.example.balaghat_app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    val preferences: StateFlow<AppPreferences> = preferencesRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = AppPreferences()
        )

    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private var backgroundTimestampMillis: Long = 0L

    init {
        viewModelScope.launch {
            val initial = preferencesRepository.preferences.first()
            _isLocked.value = initial.appLockMode != AppLockMode.DISABLED
            _isReady.value = true
        }
    }

    fun onAppBackgrounded() {
        backgroundTimestampMillis = System.currentTimeMillis()
    }

    fun onAppForegrounded() {
        val prefs = preferences.value
        if (prefs.appLockMode == AppLockMode.DISABLED) {
            _isLocked.value = false
            backgroundTimestampMillis = 0L
            return
        }
        val bgTime = backgroundTimestampMillis
        if (bgTime > 0L) {
            val elapsed = System.currentTimeMillis() - bgTime
            if (elapsed >= prefs.autoLockTimeout.durationMillis) {
                _isLocked.value = true
            }
            backgroundTimestampMillis = 0L
        }
    }

    fun unlock() {
        _isLocked.value = false
    }

    fun verifyPassword(password: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            onResult(preferencesRepository.verifyPassword(password))
        }
    }
}
