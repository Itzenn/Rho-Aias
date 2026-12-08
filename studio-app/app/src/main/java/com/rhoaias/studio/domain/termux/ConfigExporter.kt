package com.rhoaias.studio.domain.termux

import com.rhoaias.studio.domain.model.AppConfig
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject

/**
 * Convierte la configuración del Estudio al config.json que lee la plantilla
 * (WebViewSettings). La plantilla tiene los ajustes "planos", así que se suben
 * a la raíz los de webViewSettings, securityConfig y mediaConfig.
 */
object ConfigExporter {
    private val json = Json { encodeDefaults = true; prettyPrint = true }

    fun toTemplateJson(config: AppConfig): String {
        val root = json.encodeToJsonElement(config).jsonObject
        val merged = LinkedHashMap<String, kotlinx.serialization.json.JsonElement>()
        listOf("webViewSettings", "securityConfig", "mediaConfig").forEach { key ->
            root[key]?.jsonObject?.forEach { (k, v) -> merged[k] = v }
        }
        root.forEach { (k, v) -> merged[k] = v }
        // Nunca meter datos de firma (contraseñas) dentro del APK
        merged.remove("signingConfig")
        listOf("builds", "notes", "emoji", "color", "pinned").forEach { merged.remove(it) }
        merged["appName"] = JsonPrimitive(config.name)
        merged["applicationId"] = JsonPrimitive(config.packageName)
        return json.encodeToString(JsonObject.serializer(), JsonObject(merged))
    }

    fun permissionsXml(config: AppConfig): String {
        val p = config.permissions
        val out = mutableListOf<String>()
        fun perm(name: String, extra: String = "") =
            out.add("    <uses-permission android:name=\"android.permission.$name\"$extra />")
        if (p.storageRead) perm("READ_EXTERNAL_STORAGE")
        if (p.storageWrite) perm("WRITE_EXTERNAL_STORAGE", " android:maxSdkVersion=\"28\"")
        if (p.camera) perm("CAMERA")
        if (p.microphone) { perm("RECORD_AUDIO"); perm("MODIFY_AUDIO_SETTINGS") }
        if (p.location) { perm("ACCESS_FINE_LOCATION"); perm("ACCESS_COARSE_LOCATION") }
        if (p.bluetoothConnect) perm("BLUETOOTH_CONNECT")
        if (p.bluetoothScan) perm("BLUETOOTH_SCAN")
        if (p.wifiState) perm("ACCESS_WIFI_STATE")
        if (p.wakeLock) perm("WAKE_LOCK")
        if (p.systemAlertWindow) perm("SYSTEM_ALERT_WINDOW")
        if (p.notifications) perm("POST_NOTIFICATIONS")
        if (p.vibrate) perm("VIBRATE")
        if (p.installPackages) perm("REQUEST_INSTALL_PACKAGES")
        if (config.mediaConfig.backgroundPlayback) { perm("FOREGROUND_SERVICE"); perm("FOREGROUND_SERVICE_MEDIA_PLAYBACK") }
        return out.joinToString("\n") + "\n"
    }
}
