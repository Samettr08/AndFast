package com.andfast.browser

import android.app.Application
import com.andfast.browser.core.security.ZeroTraceWiper

class AndFastApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Ensure clean ephemeral state on fresh start
        ZeroTraceWiper.wipeAllTraces(this)
    }
}
