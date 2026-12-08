package com.rhoaias.studio.data

import android.content.Context
import com.rhoaias.studio.domain.model.AppConfig
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/** Guarda la configuración del proyecto actual como JSON en el almacenamiento interno. */
class ConfigStore(context: Context) {
    private val file = File(context.filesDir, "proyecto_actual.json")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = true; coerceInputValues = true }

    fun load(): AppConfig = try {
        if (file.exists()) json.decodeFromString<AppConfig>(file.readText()) else AppConfig()
    } catch (_: Exception) {
        AppConfig()
    }

    fun save(config: AppConfig) {
        file.writeText(json.encodeToString(config))
    }
}
