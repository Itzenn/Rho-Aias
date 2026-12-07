package com.rhoaias.studio.domain.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import kotlinx.serialization.Serializable
import java.io.Serializable

/**
 * Configuración completa de la app a generar.
 * Es el modelo de datos central del Studio.
 */
@Serializable
@Entity(tableName = "app_configs")
@TypeConverters(Converters::class)
data class AppConfig(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    
    // Identidad
    val name: String = "Mi WebView App",
    val packageName: String = "com.example.webview",
    val versionCode: Int = 1,
    val versionName: String = "1.0.0",
    
    // Modo de compilación
    val buildMode: BuildMode = BuildMode.ONLINE,
    
    // Sub-modo Online (solo aplica si buildMode == ONLINE)
    val onlineSubMode: OnlineSubMode = OnlineSubMode.SINGLE_SITE,
    
    // Configuración Multi-Site (para OnlineSubMode.MULTI_SITE)
    val multiSiteConfig: MultiSiteConfig = MultiSiteConfig(),
    
    // URL y Assets
    val startUrl: String = "https://example.com",
    val offlineAssetsPath: String = "",
    
    // SDK
    val minSdk: Int = 21,
    val targetSdk: Int = 34,
    
    // Permisos
    val permissions: PermissionConfig = PermissionConfig(),
    
    // Configuración WebView
    val webViewSettings: WebViewSettingsConfig = WebViewSettingsConfig(),
    
    // Seguridad y Privacidad
    val securityConfig: SecurityConfig = SecurityConfig(),
    
    // UI/UX Global (Material 3 Expressive)
    val uiConfig: UiConfig = UiConfig(),
    
    // Media
    val mediaConfig: MediaConfig = MediaConfig(),
    
    // Firmado
    val signingConfig: SigningConfig = SigningConfig(),
    
    // Metadatos
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) : Serializable

// ============================================================
// SUB-MODELOS
// ============================================================

enum class BuildMode {
    ONLINE,   // Solo URL remota
    OFFLINE,  // Assets locales embebidos
    HYBRID    // Assets base + API remota
}

enum class OnlineSubMode {
    SINGLE_SITE,  // Una sola URL maestra
    MULTI_SITE    // Navegador ligero multi-sitio
}

/**
 * Configuración para el modo Multi-Site Browser
 */
@Serializable
data class MultiSiteConfig(
    // Lista de sitios predefinidos
    val sites: List<SiteEntry> = emptyList(),
    
    // Estilo de navegación
    val navigationStyle: NavigationStyle = NavigationStyle.TABS,
    
    // Posicionamiento de la barra de navegación
    val navigationPosition: NavigationPosition = NavigationPosition.TOP,
    
    // Para Sidebar: dirección del drawer
    val sidebarDirection: SidebarDirection = SidebarDirection.LEFT,
    
    // Para Floating: posición de la píldora
    val floatingPosition: FloatingPosition = FloatingPosition.BOTTOM,
    
    // Configuración de comportamiento
    val allowAddSitesAtRuntime: Boolean = true,
    val allowRemoveSites: Boolean = true,
    val maxConcurrentSites: Int = 10,
    val pauseInactiveSites: Boolean = true,
    val isolateProcesses: Boolean = true,
    
    // Importación desde Markdown
    val markdownImportEnabled: Boolean = true,
)

@Serializable
data class SiteEntry(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String,
    val url: String,
    val iconUrl: String = "",
    val isPinned: Boolean = false,
    val addedAt: Long = System.currentTimeMillis(),
)

enum class NavigationStyle {
    TABS,       // Pestañas con scroll horizontal + botón X + menú overflow
    SIDEBAR,    // Barra lateral (drawer) con lista vertical
    FLOATING,   // Píldora flotante + modal
}

enum class NavigationPosition {
    TOP,
    BOTTOM,
}

enum class SidebarDirection {
    LEFT,
    RIGHT,
}

enum class FloatingPosition {
    TOP,
    BOTTOM,
}

@Serializable
data class PermissionConfig(
    val internet: Boolean = true,
    val networkState: Boolean = true,
    val storageRead: Boolean = false,
    val storageWrite: Boolean = false,
    val camera: Boolean = false,
    val microphone: Boolean = false,
    val location: Boolean = false,
    val bluetoothConnect: Boolean = false,
    val bluetoothScan: Boolean = false,
    val wifiState: Boolean = false,
    val wakeLock: Boolean = false,
    val systemAlertWindow: Boolean = false,
    val notifications: Boolean = false,
    val vibrate: Boolean = false,
    val installPackages: Boolean = false,
)

@Serializable
data class WebViewSettingsConfig(
    val javaScriptEnabled: Boolean = true,
    val domStorageEnabled: Boolean = true,
    val databaseEnabled: Boolean = true,
    val appCacheEnabled: Boolean = true,
    val allowMixedContent: Boolean = true,
    val loadsImagesAutomatically: Boolean = true,
    val blockNetworkImages: Boolean = false,
    val supportZoom: Boolean = true,
    val builtInZoomControls: Boolean = true,
    val textZoomPercent: Int = 100,
    val useCache: Boolean = true,
    val mediaPlaybackRequiresUserGesture: Boolean = false,
    val forceDesktopMode: Boolean = false,
    val customUserAgent: String = "",
    val safeBrowsingEnabled: Boolean = true,
    val forceDarkMode: Boolean = false,
    val autoDarkModeAlgorithm: Boolean = true,
    val ignoreSslErrors: Boolean = false,
    val saveFormData: Boolean = false,
    val savePasswords: Boolean = false,
    val allowGeolocation: Boolean = false,
    val allowProtectedMedia: Boolean = false,
    val blockExternalLinks: Boolean = false,
    val autoRecoverCrash: Boolean = true,
    val showErrorPages: Boolean = true,
    val allowThirdPartyCookies: Boolean = false,
    val persistCookies: Boolean = true,
    val clearCookiesOnNewSession: Boolean = false,
    val enableIndexedDB: Boolean = true,
    val enableWebSQL: Boolean = false,
    val blockJsDialogs: Boolean = false,
    val enableJavaScriptInterface: Boolean = true,
)

@Serializable
data class SecurityConfig(
    val enableAdBlocker: Boolean = true,
    val enablePrivacyGuard: Boolean = true,
    val customBlockLists: List<String> = emptyList(),
    val customAllowLists: List<String> = emptyList(),
    
    // Bloqueo granular
    val blockBanners: Boolean = true,
    val blockPopups: Boolean = true,
    val blockPopunders: Boolean = true,
    val blockNativeAds: Boolean = true,
    val blockVideoAds: Boolean = true,
    val blockTrackingCookies: Boolean = true,
    val blockRedirectTracking: Boolean = true,
    val blockTrackingPixels: Boolean = true,
    val blockFingerprinting: Boolean = true,
    val blockAnalyticsScripts: Boolean = true,
    val blockSocialWidgets: Boolean = true,
    val blockUrlTrackers: Boolean = true,
    val blockSupercookies: Boolean = true,
    val blockLocalStorage: Boolean = false,
)

/**
 * Configuración de UI/UX Global - Material 3 Expressive
 */
@Serializable
data class UiConfig(
    // Toolbar principal (para Single-Site)
    val toolbar: ToolbarConfig = ToolbarConfig(),
    
    // Configuración Multi-Site Navigation
    val multiSiteNavigation: MultiSiteNavigationConfig = MultiSiteNavigationConfig(),
    
    // Comportamiento general
    val fullscreenEnabled: Boolean = true,
    val contextMenuStyle: ContextMenuStyle = ContextMenuStyle.FULL,
    val allowTextSelection: Boolean = true,
    val allowCopyPaste: Boolean = true,
    val allowContextMenu: Boolean = true,
    val saveScrollPosition: Boolean = true,
    val restoreScrollPosition: Boolean = true,
    val preserveHistoryState: Boolean = true,
    val softInputMode: SoftInputMode = SoftInputMode.ADJUST_RESIZE,
    val launchMode: LaunchMode = LaunchMode.SINGLE_TASK,
    val resizeableActivity: Boolean = true,
    val allowBackup: Boolean = true,
    val usesCleartextTraffic: Boolean = true,
    
    // Material 3 Expressive
    val useDynamicColor: Boolean = true,
    val enableHapticFeedback: Boolean = true,
    val enableShimmerLoading: Boolean = true,
    val enableSmoothTransitions: Boolean = true,
)

@Serializable
data class MultiSiteNavigationConfig(
    // Estilo visual
    val style: NavigationStyle = NavigationStyle.TABS,
    val position: NavigationPosition = NavigationPosition.TOP,
    val sidebarDirection: SidebarDirection = SidebarDirection.LEFT,
    val floatingPosition: FloatingPosition = FloatingPosition.BOTTOM,
    
    // Apariencia
    val tabHeight: Int = 48,
    val tabIconSize: Int = 20,
    val showCloseButtons: Boolean = true,
    val showOverflowMenu: Boolean = true,
    val floatingPillCornerRadius: Int = 24,
    val floatingPillElevation: Float = 8f,
    val sidebarWidth: Int = 280,
    val sidebarElevation: Float = 16f,
    
    // Animaciones
    val animateTabSwitch: Boolean = true,
    val animateDrawer: Boolean = true,
    val animateModal: Boolean = true,
    val transitionDurationMs: Int = 300,
)

@Serializable
data class ToolbarConfig(
    val visible: Boolean = true,
    val showTitle: Boolean = true,
    val showUrl: Boolean = true,
    val showBackButton: Boolean = true,
    val showForwardButton: Boolean = true,
    val showReloadButton: Boolean = true,
    val showConsoleButton: Boolean = false,
    val showSearchButton: Boolean = false,
    val showMenuButton: Boolean = true,
    val backgroundColor: String = "#FFFFFF",
    val textColor: String = "#000000",
    val iconColor: String = "#000000",
    val elevation: Float = 4f,
)

enum class ContextMenuStyle { FULL, SIMPLE, IOS_STYLE, NONE }
enum class SoftInputMode { ADJUST_RESIZE, ADJUST_PAN, ADJUST_NOTHING, STATE_UNCHANGED }
enum class LaunchMode { STANDARD, SINGLE_TOP, SINGLE_TASK, SINGLE_INSTANCE }

@Serializable
data class MediaConfig(
    val autoPlay: Boolean = false,
    val backgroundPlayback: Boolean = false,
    val lockScreenControls: Boolean = true,
    val androidAuto: Boolean = false,
)

@Serializable
data class SigningConfig(
    val storeFile: String = "",
    val storePassword: String = "",
    val keyAlias: String = "",
    val keyPassword: String = "",
    val enabled: Boolean = false,
)

// ============================================================
// DEEP LINKS
// ============================================================
@Serializable
data class DeepLinkConfig(
    val scheme: String = "",
    val host: String = "",
    val pathPrefix: String = "",
    val autoVerify: Boolean = false,
)

/**
 * Conversores para Room (enums y listas complejas)
 */
object Converters {
    @androidx.room.TypeConverter
    fun fromBuildMode(value: String): BuildMode = BuildMode.valueOf(value)
    
    @androidx.room.TypeConverter
    fun toBuildMode(value: BuildMode): String = value.name
    
    @androidx.room.TypeConverter
    fun fromOnlineSubMode(value: String): OnlineSubMode = OnlineSubMode.valueOf(value)
    
    @androidx.room.TypeConverter
    fun toOnlineSubMode(value: OnlineSubMode): String = value.name
    
    @androidx.room.TypeConverter
    fun fromNavigationStyle(value: String): NavigationStyle = NavigationStyle.valueOf(value)
    
    @androidx.room.TypeConverter
    fun toNavigationStyle(value: NavigationStyle): String = value.name
    
    @androidx.room.TypeConverter
    fun fromNavigationPosition(value: String): NavigationPosition = NavigationPosition.valueOf(value)
    
    @androidx.room.TypeConverter
    fun toNavigationPosition(value: NavigationPosition): String = value.name
    
    @androidx.room.TypeConverter
    fun fromSidebarDirection(value: String): SidebarDirection = SidebarDirection.valueOf(value)
    
    @androidx.room.TypeConverter
    fun toSidebarDirection(value: SidebarDirection): String = value.name
    
    @androidx.room.TypeConverter
    fun fromFloatingPosition(value: String): FloatingPosition = FloatingPosition.valueOf(value)
    
    @androidx.room.TypeConverter
    fun toFloatingPosition(value: FloatingPosition): String = value.name
    
    @androidx.room.TypeConverter
    fun fromContextMenuStyle(value: String): ContextMenuStyle = ContextMenuStyle.valueOf(value)
    
    @androidx.room.TypeConverter
    fun toContextMenuStyle(value: ContextMenuStyle): String = value.name
    
    @androidx.room.TypeConverter
    fun fromSoftInputMode(value: String): SoftInputMode = SoftInputMode.valueOf(value)
    
    @androidx.room.TypeConverter
    fun toSoftInputMode(value: SoftInputMode): String = value.name
    
    @androidx.room.TypeConverter
    fun fromLaunchMode(value: String): LaunchMode = LaunchMode.valueOf(value)
    
    @androidx.room.TypeConverter
    fun toLaunchMode(value: LaunchMode): String = value.name
    
    @androidx.room.TypeConverter
    fun fromPermissionConfig(value: String): PermissionConfig {
        return kotlinx.serialization.json.Json { ignoreUnknownKeys = true }.decodeFromString(value)
    }
    
    @androidx.room.TypeConverter
    fun toPermissionConfig(value: PermissionConfig): String = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }.encodeToString(value)
    
    @androidx.room.TypeConverter
    fun fromWebViewSettingsConfig(value: String): WebViewSettingsConfig {
        return kotlinx.serialization.json.Json { ignoreUnknownKeys = true }.decodeFromString(value)
    }
    
    @androidx.room.TypeConverter
    fun toWebViewSettingsConfig(value: WebViewSettingsConfig): String = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }.encodeToString(value)
    
    @androidx.room.TypeConverter
    fun fromSecurityConfig(value: String): SecurityConfig {
        return kotlinx.serialization.json.Json { ignoreUnknownKeys = true }.decodeFromString(value)
    }
    
    @androidx.room.TypeConverter
    fun toSecurityConfig(value: SecurityConfig): String = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }.encodeToString(value)
    
    @androidx.room.TypeConverter
    fun fromUiConfig(value: String): UiConfig {
        return kotlinx.serialization.json.Json { ignoreUnknownKeys = true }.decodeFromString(value)
    }
    
    @androidx.room.TypeConverter
    fun toUiConfig(value: UiConfig): String = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }.encodeToString(value)
    
    @androidx.room.TypeConverter
    fun fromToolbarConfig(value: String): ToolbarConfig {
        return kotlinx.serialization.json.Json { ignoreUnknownKeys = true }.decodeFromString(value)
    }
    
    @androidx.room.TypeConverter
    fun toToolbarConfig(value: ToolbarConfig): String = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }.encodeToString(value)
    
    @androidx.room.TypeConverter
    fun fromMultiSiteConfig(value: String): MultiSiteConfig {
        return kotlinx.serialization.json.Json { ignoreUnknownKeys = true }.decodeFromString(value)
    }
    
    @androidx.room.TypeConverter
    fun toMultiSiteConfig(value: MultiSiteConfig): String = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }.encodeToString(value)
    
    @androidx.room.TypeConverter
    fun fromMultiSiteNavigationConfig(value: String): MultiSiteNavigationConfig {
        return kotlinx.serialization.json.Json { ignoreUnknownKeys = true }.decodeFromString(value)
    }
    
    @androidx.room.TypeConverter
    fun toMultiSiteNavigationConfig(value: MultiSiteNavigationConfig): String = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }.encodeToString(value)
    
    @androidx.room.TypeConverter
    fun fromMediaConfig(value: String): MediaConfig {
        return kotlinx.serialization.json.Json { ignoreUnknownKeys = true }.decodeFromString(value)
    }
    
    @androidx.room.TypeConverter
    fun toMediaConfig(value: MediaConfig): String = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }.encodeToString(value)
    
    @androidx.room.TypeConverter
    fun fromSigningConfig(value: String): SigningConfig {
        return kotlinx.serialization.json.Json { ignoreUnknownKeys = true }.decodeFromString(value)
    }
    
    @androidx.room.TypeConverter
    fun toSigningConfig(value: SigningConfig): String = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }.encodeToString(value)
    
    @androidx.room.TypeConverter
    fun fromDeepLinkConfigList(value: String): List<DeepLinkConfig> {
        return kotlinx.serialization.json.Json { ignoreUnknownKeys = true }.decodeFromString(value)
    }
    
    @androidx.room.TypeConverter
    fun toDeepLinkConfigList(value: List<DeepLinkConfig>): String = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }.encodeToString(value)
    
    @androidx.room.TypeConverter
    fun fromStringList(value: String): List<String> {
        return kotlinx.serialization.json.Json { ignoreUnknownKeys = true }.decodeFromString(value)
    }
    
    @androidx.room.TypeConverter
    fun toStringList(value: List<String>): String = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }.encodeToString(value)
}