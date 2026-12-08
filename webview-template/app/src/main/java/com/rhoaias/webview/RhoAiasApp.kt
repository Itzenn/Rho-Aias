package com.rhoaias.webview

import android.app.Application
import com.rhoaias.webview.crash.CrashCatcher

class RhoAiasApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashCatcher.install(this)
    }
}
