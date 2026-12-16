package com.example.studybuddy.util

import android.content.Context

/** Indicador de "bienvenida ya vista", para mostrarla solo la primera vez. */
object OnboardingPrefs {
    private const val PREFS = "app_prefs"
    private const val KEY_DONE = "onboarding_done"

    fun isDone(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_DONE, false)

    fun setDone(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_DONE, true).apply()
    }
}
