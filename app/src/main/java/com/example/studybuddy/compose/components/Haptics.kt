package com.example.studybuddy.compose.components

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/** Vibraciones cortas y consistentes en toda la app. */
class Haptics(private val view: View) {
    /** Toque ligero: cambiar de pestaña, seleccionar un chip. */
    fun tick() = perform(HapticFeedbackConstants.CLOCK_TICK)

    /** Confirmación: completar una tarea, guardar. */
    fun confirm() = perform(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM
        else HapticFeedbackConstants.VIRTUAL_KEY
    )

    /** Celebración: logro, subida de nivel, fin de sesión de enfoque. */
    fun celebrate() {
        perform(HapticFeedbackConstants.LONG_PRESS)
        view.postDelayed({ perform(HapticFeedbackConstants.VIRTUAL_KEY) }, 120)
    }

    /** Rechazo: deshacer, borrar. */
    fun reject() = perform(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.REJECT
        else HapticFeedbackConstants.LONG_PRESS
    )

    private fun perform(constant: Int) {
        view.performHapticFeedback(constant)
    }
}

@Composable
fun rememberHaptics(): Haptics {
    val view = LocalView.current
    return remember(view) { Haptics(view) }
}
