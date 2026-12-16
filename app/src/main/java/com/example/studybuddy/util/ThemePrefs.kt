package com.example.studybuddy.util

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

/** Guarda y aplica el tema elegido (sistema, claro u oscuro) entre reinicios. */
object ThemePrefs {
    private const val PREFS = "app_prefs"
    private const val KEY_MODE = "night_mode"

    fun get(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getInt(KEY_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)

    fun set(context: Context, mode: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_MODE, mode).apply()
        AppCompatDelegate.setDefaultNightMode(mode)
    }

    fun apply(context: Context) = AppCompatDelegate.setDefaultNightMode(get(context))
}
