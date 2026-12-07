package com.rhoaias.studio.data.local

import androidx.room.TypeConverter
import com.rhoaias.studio.domain.model.*
import kotlinx.serialization.json.Json

class Converters {
    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun fromBuildMode(value: String?): BuildMode {
        return value?.let { BuildMode.valueOf(it) } ?: BuildMode.ONLINE
    }

    @TypeConverter
    fun toBuildMode(value: BuildMode): String = value.name

    @TypeConverter
    fun fromLaunchMode(value: String?): LaunchMode {
        return value?.let { LaunchMode.valueOf(it) } ?: LaunchMode.SINGLE_TASK
    }

    @TypeConverter
    fun toLaunchMode(value: LaunchMode): String = value.name

    @TypeConverter
    fun fromSoftInputMode(value: String?): SoftInputMode {
        return value?.let { SoftInputMode.valueOf(it) } ?: SoftInputMode.ADJUST_RESIZE
    }

    @TypeConverter
    fun toSoftInputMode(value: SoftInputMode): String = value.name

    @TypeConverter
    fun fromContextMenuStyle(value: String?): ContextMenuStyle {
        return value?.let { ContextMenuStyle.valueOf(it) } ?: ContextMenuStyle.FULL
    }

    @TypeConverter
    fun toContextMenuStyle(value: ContextMenuStyle): String = value.name

    @TypeConverter
    fun fromPermissionConfig(value: String?): PermissionConfig {
        return value?.let { json.decodeFromString(it) } ?: PermissionConfig()
    }

    @TypeConverter
    fun toPermissionConfig(value: PermissionConfig): String = json.encodeToString(value)

    @TypeConverter
    fun fromWebViewSettingsConfig(value: String?): WebViewSettingsConfig {
        return value?.let { json.decodeFromString(it) } ?: WebViewSettingsConfig()
    }

    @TypeConverter
    fun toWebViewSettingsConfig(value: WebViewSettingsConfig): String = json.encodeToString(value)

    @TypeConverter
    fun fromSecurityConfig(value: String?): SecurityConfig {
        return value?.let { json.decodeFromString(it) } ?: SecurityConfig()
    }

    @TypeConverter
    fun toSecurityConfig(value: SecurityConfig): String = json.encodeToString(value)

    @TypeConverter
    fun fromUiConfig(value: String?): UiConfig {
        return value?.let { json.decodeFromString(it) } ?: UiConfig()
    }

    @TypeConverter
    fun toUiConfig(value: UiConfig): String = json.encodeToString(value)

    @TypeConverter
    fun fromToolbarConfig(value: String?): ToolbarConfig {
        return value?.let { json.decodeFromString(it) } ?: ToolbarConfig()
    }

    @TypeConverter
    fun toToolbarConfig(value: ToolbarConfig): String = json.encodeToString(value)

    @TypeConverter
    fun fromMediaConfig(value: String?): MediaConfig {
        return value?.let { json.decodeFromString(it) } ?: MediaConfig()
    }

    @TypeConverter
    fun toMediaConfig(value: MediaConfig): String = json.encodeToString(value)

    @TypeConverter
    fun fromSigningConfig(value: String?): SigningConfig {
        return value?.let { json.decodeFromString(it) } ?: SigningConfig()
    }

    @TypeConverter
    fun toSigningConfig(value: SigningConfig): String = json.encodeToString(value)

    @TypeConverter
    fun fromDeepLinkConfigList(value: String?): List<DeepLinkConfig> {
        return value?.let { json.decodeFromString(it) } ?: emptyList()
    }

    @TypeConverter
    fun toDeepLinkConfigList(value: List<DeepLinkConfig>): String = json.encodeToString(value)

    @TypeConverter
    fun fromStringList(value: String?): List<String> {
        return value?.let { json.decodeFromString(it) } ?: emptyList()
    }

    @TypeConverter
    fun toStringList(value: List<String>): String = json.encodeToString(value)
}