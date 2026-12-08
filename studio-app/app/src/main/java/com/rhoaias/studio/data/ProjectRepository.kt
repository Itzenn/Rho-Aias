package com.rhoaias.studio.data

import android.content.Context
import com.rhoaias.studio.domain.model.AppConfig
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Guarda cada app creada como un JSON en filesDir/proyectos/<id>.json.
 * La primera vez migra el antiguo proyecto_actual.json como primer proyecto.
 */
class ProjectRepository(context: Context) {
    private val dir = File(context.filesDir, "proyectos").apply { mkdirs() }
    private val legacy = File(context.filesDir, "proyecto_actual.json")
    val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = true; coerceInputValues = true; isLenient = true }

    init {
        if (legacy.exists()) {
            try {
                val old = json.decodeFromString<AppConfig>(legacy.readText())
                save(if (old.id == 0L) old.copy(id = System.currentTimeMillis()) else old)
            } catch (_: Exception) { }
            legacy.renameTo(File(context.filesDir, "proyecto_actual.migrado.json"))
        }
    }

    fun loadAll(): List<AppConfig> = dir.listFiles { f -> f.extension == "json" }.orEmpty().mapNotNull { f ->
        try { json.decodeFromString<AppConfig>(f.readText()) } catch (_: Exception) { null }
    }

    fun save(config: AppConfig) {
        val tmp = File(dir, "${config.id}.json.tmp")
        tmp.writeText(json.encodeToString(config))
        tmp.renameTo(File(dir, "${config.id}.json"))
    }

    fun delete(id: Long) {
        File(dir, "$id.json").delete()
    }

    fun encode(config: AppConfig): String = json.encodeToString(config)
    fun decode(text: String): AppConfig = json.decodeFromString(text)
}
