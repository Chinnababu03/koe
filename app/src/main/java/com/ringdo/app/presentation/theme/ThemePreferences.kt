package com.ringdo.app.presentation.theme

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Persists user theme preference:
 * - null: Follow system (Bento Spatial Glass in dark, Warm Editorial Daylight in light)
 * - true: Force Dark Mode (Bento Spatial Glass)
 * - false: Force Light Mode (Warm Editorial Daylight)
 */
object ThemePreferences {
    private const val PREFS_NAME = "ringdo_theme_prefs"
    private const val KEY_DARK_MODE = "dark_mode_override"

    private val _darkModeOverride = MutableStateFlow<Boolean?>(null)
    val darkModeOverride: StateFlow<Boolean?> = _darkModeOverride.asStateFlow()

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _darkModeOverride.value = when (prefs.getInt(KEY_DARK_MODE, -1)) {
            1 -> true
            0 -> false
            else -> null
        }
    }

    fun setDarkMode(context: Context, dark: Boolean?) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val stored = when (dark) {
            true -> 1
            false -> 0
            null -> -1
        }
        prefs.edit().putInt(KEY_DARK_MODE, stored).apply()
        _darkModeOverride.value = dark
    }
}
