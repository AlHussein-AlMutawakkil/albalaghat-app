package com.example.balaghat_app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.balaghat_app.domain.model.ThemeMode
import com.example.balaghat_app.ui.MainViewModel
import com.example.balaghat_app.ui.navigation.BalaghatAppRoot
import com.example.balaghat_app.ui.screens.lock.AppLockOverlayScreen
import com.example.balaghat_app.ui.screens.lock.LocalAppLockManager
import com.example.balaghat_app.ui.theme.BalaghatTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private val mainViewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val preferences by mainViewModel.preferences.collectAsStateWithLifecycle()
            val lockMode by mainViewModel.lockMode.collectAsStateWithLifecycle()
            val isLocked by mainViewModel.isLocked.collectAsStateWithLifecycle()
            val lockoutUntilMillis by mainViewModel.lockoutUntilMillis.collectAsStateWithLifecycle()
            val isReady by mainViewModel.isReady.collectAsStateWithLifecycle()
            val lifecycleOwner = LocalLifecycleOwner.current

            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_STOP -> {
                            if (!isChangingConfigurations) {
                                mainViewModel.onAppBackgrounded()
                            }
                        }
                        Lifecycle.Event.ON_START -> {
                            mainViewModel.onAppForegrounded()
                        }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            LaunchedEffect(preferences.language) {
                val desiredLocales = LocaleListCompat.forLanguageTags(preferences.language.tag)
                if (AppCompatDelegate.getApplicationLocales().toLanguageTags() != desiredLocales.toLanguageTags()) {
                    AppCompatDelegate.setApplicationLocales(desiredLocales)
                }
            }

            val isDarkTheme = when (preferences.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            DisposableEffect(isDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDarkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDarkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
                onDispose {}
            }

            CompositionLocalProvider(LocalAppLockManager provides mainViewModel.appLockManager) {
                BalaghatTheme(
                    themeMode = preferences.themeMode,
                    language = preferences.language
                ) {
                    Box(
                        modifier = androidx.compose.ui.Modifier
                            .fillMaxSize()
                            .background(BalaghatTheme.colors.background)
                    ) {
                        if (isReady) {
                            BalaghatAppRoot()
                            if (isLocked) {
                                AppLockOverlayScreen(
                                    lockMode = lockMode,
                                    lockoutUntilMillis = lockoutUntilMillis,
                                    onVerifyCredential = mainViewModel::verifyCurrentCredential,
                                    onVerifyBiometricSuccess = mainViewModel::unlockWithBiometric,
                                    onUnlocked = mainViewModel::unlock
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
