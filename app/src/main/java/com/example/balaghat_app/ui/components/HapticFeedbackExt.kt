package com.example.balaghat_app.ui.components

import android.view.HapticFeedbackConstants
import android.view.View

fun View.performLightConfirmHaptic() {
    performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
}

fun View.performDeleteHaptic() {
    performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
}
