package com.spendsmart.pro.utils

import android.content.Context
import android.content.SharedPreferences
import androidx.appcompat.app.AppCompatDelegate

object ThemeManager {

    private const val PREF_NAME = "theme_prefs"
    private const val KEY_THEME = "selected_theme"

    // Theme mode constants
    const val MODE_LIGHT = 0
    const val MODE_DARK = 1
    const val MODE_SYSTEM = 2

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }

    // Save the user's theme choice
    fun saveTheme(context: Context, mode: Int) {
        getPrefs(context).edit().putInt(KEY_THEME, mode).apply()
        applyTheme(mode)
    }

    // Read saved theme and apply it
    fun applyTheme(mode: Int) {
        when (mode) {
            MODE_LIGHT -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            MODE_DARK -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            else -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        }
    }

    // Load saved theme (call this in Application class)
    fun loadTheme(context: Context) {
        val mode = getPrefs(context).getInt(KEY_THEME, MODE_SYSTEM)
        applyTheme(mode)
    }

    // Get current saved mode
    fun getCurrentMode(context: Context): Int {
        return getPrefs(context).getInt(KEY_THEME, MODE_SYSTEM)
    }
}