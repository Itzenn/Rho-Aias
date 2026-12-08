package com.rhoaias.studio

import android.app.Application
import com.rhoaias.studio.crash.CrashCatcher

class StudioApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashCatcher.install(this)
    }
}
