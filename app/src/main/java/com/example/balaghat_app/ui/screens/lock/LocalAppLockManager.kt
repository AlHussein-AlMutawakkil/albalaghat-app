package com.example.balaghat_app.ui.screens.lock

import android.content.Context
import android.content.Intent
import androidx.activity.result.ActivityResultLauncher
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.balaghat_app.data.security.AppLockManager

val LocalAppLockManager = staticCompositionLocalOf<AppLockManager?> { null }

/**
 * Marks the next background transition as suppressed before leaving the app for a system dialog
 * or external viewer/share chooser, clearing suppression if launching fails.
 */
fun AppLockManager?.startExternalActivitySafely(context: Context, intent: Intent): Boolean {
    this?.suppressNextLockOnce()
    val started = runCatching {
        context.startActivity(intent)
        true
    }.getOrDefault(false)
    if (!started) {
        this?.clearSuppressedLock()
    }
    return started
}

/**
 * Marks the next background transition as suppressed before launching an ActivityResultLauncher
 * (e.g., file/gallery/document picker, camera capture, or permission prompt).
 */
fun <I> AppLockManager?.launchExternalSafely(
    launcher: ActivityResultLauncher<I>,
    input: I
): Boolean {
    this?.suppressNextLockOnce()
    val launched = runCatching {
        launcher.launch(input)
        true
    }.getOrDefault(false)
    if (!launched) {
        this?.clearSuppressedLock()
    }
    return launched
}
