package com.example.doodlefrontend.utils

import android.view.View
import androidx.core.view.HapticFeedbackConstantsCompat
import androidx.core.view.ViewCompat

object HapticUtils {
    fun performButtonHaptic(view: View) {
        ViewCompat.performHapticFeedback(view, HapticFeedbackConstantsCompat.TOGGLE_ON)
    }

    fun performSubmitHaptic(view: View) {
        ViewCompat.performHapticFeedback(view, HapticFeedbackConstantsCompat.CONFIRM)
    }

    fun performPreviewTapHaptic(view: View) {
        ViewCompat.performHapticFeedback(view, HapticFeedbackConstantsCompat.KEYBOARD_TAP)
    }
}
