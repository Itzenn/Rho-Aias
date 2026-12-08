package com.rhoaias.studio.domain.model

import kotlinx.serialization.Serializable

/**
 * Configuración completa de la app a generar.
 * Es el modelo de datos central del Studio.
 */
@Serializable
data class AppConfig(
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

    // Inicio del Estudio (no se exportan al APK)
    val color: Long = 0xFF6750A4,
    val emoji: String = "",
    val notes: String = "",
    val pinned: Boolean = false,
    val builds: List<BuildRecord> = emptyList(),
)

/** Una compilación hecha desde el Estudio. */
@Serializable
data class BuildRecord(
    val at: Long = System.currentTimeMillis(),
    val versionCode: Int = 1,
    val versionName: String = "1.0.0",
    val release: Boolean = true,
    val success: Boolean = false,
    val apkPath: String = "",
)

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
