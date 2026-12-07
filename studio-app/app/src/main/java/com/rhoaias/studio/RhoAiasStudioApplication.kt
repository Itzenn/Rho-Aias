package com.rhoaias.studio

import android.app.Application
import androidx.room.Room
import com.rhoaias.studio.data.local.AppDatabase

class RhoAiasStudioApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        // Inicializar Room database
        AppDatabase.initialize(this)
    }
}