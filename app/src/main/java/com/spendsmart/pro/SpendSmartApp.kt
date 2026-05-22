package com.spendsmart.pro

import android.app.Application
import com.spendsmart.pro.utils.ThemeManager

// Application class = runs BEFORE any Activity
// Perfect place to apply theme before UI loads (prevents white flash)
class SpendSmartApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Apply saved theme as soon as app starts
        ThemeManager.loadTheme(this)
    }
}