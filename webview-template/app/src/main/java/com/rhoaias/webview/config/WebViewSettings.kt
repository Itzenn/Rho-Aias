package com.rhoaias.webview.config

import android.os.Parcel
import android.os.Parcelable
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private val parcelJson = Json { ignoreUnknownKeys = true }

/**
 * Configuración completa del WebView generado.
 * Se serializa en build time e inyecta en el APK.
 */
@Serializable
data class WebViewSettings(
    // ============================================================
    // IDENTIDAD Y MODO DE COMPILACIÓN
    // ============================================================
    val applicationId: String = "com.rhoaias.webview",
    val appName: String = "RhoAias WebView",
    val versionCode: Int = 1,
    val versionName: String = "1.0.0",
    val buildMode: BuildMode = BuildMode.ONLINE,
    val minSdk: Int = 21,
    val targetSdk: Int = 34,

    // ============================================================
    // URL Y CARGA INICIAL
    // ============================================================
    val startUrl: String = "https://example.com",
    val offlineAssetsPath: String = "offline/", // Relativo a assets/
    val deepLinks: List<DeepLinkConfig> = emptyList(),

    // ============================================================
    // PERMISOS (Inyectados en Manifest + Runtime)
    // ============================================================
    val allowInternet: Boolean = true,
    val allowStorageRead: Boolean = false,
    val allowStorageWrite: Boolean = false,
    val allowCamera: Boolean = false,
    val allowMicrophone: Boolean = false,
    val allowLocation: Boolean = false,
    val allowBluetooth: Boolean = false,
    val allowWifiState: Boolean = false,
    val allowWakeLock: Boolean = false,
    val allowSystemAlertWindow: Boolean = false,
    val allowNotifications: Boolean = false,
    val allowVibrate: Boolean = false,
    val allowInstallPackages: Boolean = false,

    // ============================================================
    // CONFIGURACIÓN DEL NAVEGADOR (WebSettings)
    // ============================================================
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

    // ============================================================
    // SEGURIDAD Y PRIVACIDAD
    // ============================================================
    val allowThirdPartyCookies: Boolean = false,
    val persistCookies: Boolean = true,
    val clearCookiesOnNewSession: Boolean = false, // "Sesión Nueva"
    val enableIndexedDB: Boolean = true,
    val enableWebSQL: Boolean = false, // Deprecated pero algunos lo usan
    val blockJsDialogs: Boolean = false,
    val enableJavaScriptInterface: Boolean = true,

    // ============================================================
    // AD-BLOCK Y PRIVACY
    // ============================================================
    val enableAdBlocker: Boolean = true,
    val enablePrivacyGuard: Boolean = true,
    val customBlockLists: List<String> = emptyList(),
    val customAllowLists: List<String> = emptyList(),

    // Configuración granular de bloqueo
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
    val blockUrlTrackers: Boolean = true, // UTM, fbclid, etc.
    val blockSupercookies: Boolean = true,
    val blockLocalStorage: Boolean = false,

    // ============================================================
    // UI Y COMPORTAMIENTO
    // ============================================================
    val toolbarConfig: ToolbarConfig = ToolbarConfig(),
    val fullscreenEnabled: Boolean = true,
    val contextMenuStyle: ContextMenuStyle = ContextMenuStyle.FULL,
    val allowTextSelection: Boolean = true,
    val allowCopyPaste: Boolean = true,
    val allowContextMenu: Boolean = true,
    val saveScrollPosition: Boolean = true,
    val restoreScrollPosition: Boolean = true,
    val preserveHistoryState: Boolean = true, // No recargar al retroceder
    val softInputMode: SoftInputMode = SoftInputMode.ADJUST_RESIZE,
    val launchMode: LaunchMode = LaunchMode.SINGLE_TASK,
    val resizeableActivity: Boolean = true,
    val allowBackup: Boolean = true,
    val usesCleartextTraffic: Boolean = true,

    // Media
    val mediaAutoPlay: Boolean = false,
    val mediaBackgroundPlayback: Boolean = false,
    val mediaLockScreenControls: Boolean = true,
    val mediaAndroidAuto: Boolean = false,

    // Arquitecturas
    val abiFilters: List<String> = listOf("arm64-v8a", "armeabi-v7a"),

    // Firmado
    val signingConfig: SigningConfig? = null,

    // Descargas
    val allowDownloads: Boolean = true,

    // Modo online: un sitio o navegador multi-sitio
    val onlineSubMode: OnlineSubMode = OnlineSubMode.SINGLE_SITE,
    val multiSiteConfig: MultiSiteConfig = MultiSiteConfig(),
    val uiConfig: UiConfig = UiConfig(),
) : Parcelable {

    constructor(parcel: Parcel) : this(
        applicationId = parcel.readString() ?: "",
        appName = parcel.readString() ?: "",
        versionCode = parcel.readInt(),
        versionName = parcel.readString() ?: "",
        buildMode = BuildMode.valueOf(parcel.readString() ?: "ONLINE"),
        minSdk = parcel.readInt(),
        targetSdk = parcel.readInt(),
        startUrl = parcel.readString() ?: "",
        offlineAssetsPath = parcel.readString() ?: "",
        deepLinks = parcel.createTypedArrayList(DeepLinkConfig.CREATOR) ?: emptyList(),
        allowInternet = parcel.readInt() == 1,
        allowStorageRead = parcel.readInt() == 1,
        allowStorageWrite = parcel.readInt() == 1,
        allowCamera = parcel.readInt() == 1,
        allowMicrophone = parcel.readInt() == 1,
        allowLocation = parcel.readInt() == 1,
        allowBluetooth = parcel.readInt() == 1,
        allowWifiState = parcel.readInt() == 1,
        allowWakeLock = parcel.readInt() == 1,
        allowSystemAlertWindow = parcel.readInt() == 1,
        allowNotifications = parcel.readInt() == 1,
        allowVibrate = parcel.readInt() == 1,
        allowInstallPackages = parcel.readInt() == 1,
        javaScriptEnabled = parcel.readInt() == 1,
        domStorageEnabled = parcel.readInt() == 1,
        databaseEnabled = parcel.readInt() == 1,
        appCacheEnabled = parcel.readInt() == 1,
        allowMixedContent = parcel.readInt() == 1,
        loadsImagesAutomatically = parcel.readInt() == 1,
        blockNetworkImages = parcel.readInt() == 1,
        supportZoom = parcel.readInt() == 1,
        builtInZoomControls = parcel.readInt() == 1,
        textZoomPercent = parcel.readInt(),
        useCache = parcel.readInt() == 1,
        mediaPlaybackRequiresUserGesture = parcel.readInt() == 1,
        forceDesktopMode = parcel.readInt() == 1,
        customUserAgent = parcel.readString() ?: "",
        safeBrowsingEnabled = parcel.readInt() == 1,
        forceDarkMode = parcel.readInt() == 1,
        autoDarkModeAlgorithm = parcel.readInt() == 1,
        ignoreSslErrors = parcel.readInt() == 1,
        saveFormData = parcel.readInt() == 1,
        savePasswords = parcel.readInt() == 1,
        allowGeolocation = parcel.readInt() == 1,
        allowProtectedMedia = parcel.readInt() == 1,
        blockExternalLinks = parcel.readInt() == 1,
        autoRecoverCrash = parcel.readInt() == 1,
        showErrorPages = parcel.readInt() == 1,
        allowThirdPartyCookies = parcel.readInt() == 1,
        persistCookies = parcel.readInt() == 1,
        clearCookiesOnNewSession = parcel.readInt() == 1,
        enableIndexedDB = parcel.readInt() == 1,
        enableWebSQL = parcel.readInt() == 1,
        blockJsDialogs = parcel.readInt() == 1,
        enableJavaScriptInterface = parcel.readInt() == 1,
        enableAdBlocker = parcel.readInt() == 1,
        enablePrivacyGuard = parcel.readInt() == 1,
        customBlockLists = parcel.createStringArrayList() ?: emptyList(),
        customAllowLists = parcel.createStringArrayList() ?: emptyList(),
        blockBanners = parcel.readInt() == 1,
        blockPopups = parcel.readInt() == 1,
        blockPopunders = parcel.readInt() == 1,
        blockNativeAds = parcel.readInt() == 1,
        blockVideoAds = parcel.readInt() == 1,
        blockTrackingCookies = parcel.readInt() == 1,
        blockRedirectTracking = parcel.readInt() == 1,
        blockTrackingPixels = parcel.readInt() == 1,
        blockFingerprinting = parcel.readInt() == 1,
        blockAnalyticsScripts = parcel.readInt() == 1,
        blockSocialWidgets = parcel.readInt() == 1,
        blockUrlTrackers = parcel.readInt() == 1,
        blockSupercookies = parcel.readInt() == 1,
        blockLocalStorage = parcel.readInt() == 1,
        toolbarConfig = parcel.readParcelable(ToolbarConfig::class.java.classLoader) ?: ToolbarConfig(),
        fullscreenEnabled = parcel.readInt() == 1,
        contextMenuStyle = ContextMenuStyle.valueOf(parcel.readString() ?: "FULL"),
        allowTextSelection = parcel.readInt() == 1,
        allowCopyPaste = parcel.readInt() == 1,
        allowContextMenu = parcel.readInt() == 1,
        saveScrollPosition = parcel.readInt() == 1,
        restoreScrollPosition = parcel.readInt() == 1,
        preserveHistoryState = parcel.readInt() == 1,
        softInputMode = SoftInputMode.valueOf(parcel.readString() ?: "ADJUST_RESIZE"),
        launchMode = LaunchMode.valueOf(parcel.readString() ?: "SINGLE_TASK"),
        resizeableActivity = parcel.readInt() == 1,
        allowBackup = parcel.readInt() == 1,
        usesCleartextTraffic = parcel.readInt() == 1,
        mediaAutoPlay = parcel.readInt() == 1,
        mediaBackgroundPlayback = parcel.readInt() == 1,
        mediaLockScreenControls = parcel.readInt() == 1,
        mediaAndroidAuto = parcel.readInt() == 1,
        abiFilters = parcel.createStringArrayList() ?: emptyList(),
        signingConfig = parcel.readParcelable(SigningConfig::class.java.classLoader),
        allowDownloads = parcel.readInt() == 1,
        onlineSubMode = OnlineSubMode.valueOf(parcel.readString() ?: "SINGLE_SITE"),
        multiSiteConfig = parcelJson.decodeFromString(MultiSiteConfig.serializer(), parcel.readString() ?: "{}"),
        uiConfig = parcelJson.decodeFromString(UiConfig.serializer(), parcel.readString() ?: "{}"),
    ) {
        // Parcelable constructor
    }

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(applicationId)
        parcel.writeString(appName)
        parcel.writeInt(versionCode)
        parcel.writeString(versionName)
        parcel.writeString(buildMode.name)
        parcel.writeInt(minSdk)
        parcel.writeInt(targetSdk)
        parcel.writeString(startUrl)
        parcel.writeString(offlineAssetsPath)
        parcel.writeTypedList(deepLinks)
        parcel.writeInt(if (allowInternet) 1 else 0)
        parcel.writeInt(if (allowStorageRead) 1 else 0)
        parcel.writeInt(if (allowStorageWrite) 1 else 0)
        parcel.writeInt(if (allowCamera) 1 else 0)
        parcel.writeInt(if (allowMicrophone) 1 else 0)
        parcel.writeInt(if (allowLocation) 1 else 0)
        parcel.writeInt(if (allowBluetooth) 1 else 0)
        parcel.writeInt(if (allowWifiState) 1 else 0)
        parcel.writeInt(if (allowWakeLock) 1 else 0)
        parcel.writeInt(if (allowSystemAlertWindow) 1 else 0)
        parcel.writeInt(if (allowNotifications) 1 else 0)
        parcel.writeInt(if (allowVibrate) 1 else 0)
        parcel.writeInt(if (allowInstallPackages) 1 else 0)
        parcel.writeInt(if (javaScriptEnabled) 1 else 0)
        parcel.writeInt(if (domStorageEnabled) 1 else 0)
        parcel.writeInt(if (databaseEnabled) 1 else 0)
        parcel.writeInt(if (appCacheEnabled) 1 else 0)
        parcel.writeInt(if (allowMixedContent) 1 else 0)
        parcel.writeInt(if (loadsImagesAutomatically) 1 else 0)
        parcel.writeInt(if (blockNetworkImages) 1 else 0)
        parcel.writeInt(if (supportZoom) 1 else 0)
        parcel.writeInt(if (builtInZoomControls) 1 else 0)
        parcel.writeInt(textZoomPercent)
        parcel.writeInt(if (useCache) 1 else 0)
        parcel.writeInt(if (mediaPlaybackRequiresUserGesture) 1 else 0)
        parcel.writeInt(if (forceDesktopMode) 1 else 0)
        parcel.writeString(customUserAgent)
        parcel.writeInt(if (safeBrowsingEnabled) 1 else 0)
        parcel.writeInt(if (forceDarkMode) 1 else 0)
        parcel.writeInt(if (autoDarkModeAlgorithm) 1 else 0)
        parcel.writeInt(if (ignoreSslErrors) 1 else 0)
        parcel.writeInt(if (saveFormData) 1 else 0)
        parcel.writeInt(if (savePasswords) 1 else 0)
        parcel.writeInt(if (allowGeolocation) 1 else 0)
        parcel.writeInt(if (allowProtectedMedia) 1 else 0)
        parcel.writeInt(if (blockExternalLinks) 1 else 0)
        parcel.writeInt(if (autoRecoverCrash) 1 else 0)
        parcel.writeInt(if (showErrorPages) 1 else 0)
        parcel.writeInt(if (allowThirdPartyCookies) 1 else 0)
        parcel.writeInt(if (persistCookies) 1 else 0)
        parcel.writeInt(if (clearCookiesOnNewSession) 1 else 0)
        parcel.writeInt(if (enableIndexedDB) 1 else 0)
        parcel.writeInt(if (enableWebSQL) 1 else 0)
        parcel.writeInt(if (blockJsDialogs) 1 else 0)
        parcel.writeInt(if (enableJavaScriptInterface) 1 else 0)
        parcel.writeInt(if (enableAdBlocker) 1 else 0)
        parcel.writeInt(if (enablePrivacyGuard) 1 else 0)
        parcel.writeStringList(customBlockLists)
        parcel.writeStringList(customAllowLists)
        parcel.writeInt(if (blockBanners) 1 else 0)
        parcel.writeInt(if (blockPopups) 1 else 0)
        parcel.writeInt(if (blockPopunders) 1 else 0)
        parcel.writeInt(if (blockNativeAds) 1 else 0)
        parcel.writeInt(if (blockVideoAds) 1 else 0)
        parcel.writeInt(if (blockTrackingCookies) 1 else 0)
        parcel.writeInt(if (blockRedirectTracking) 1 else 0)
        parcel.writeInt(if (blockTrackingPixels) 1 else 0)
        parcel.writeInt(if (blockFingerprinting) 1 else 0)
        parcel.writeInt(if (blockAnalyticsScripts) 1 else 0)
        parcel.writeInt(if (blockSocialWidgets) 1 else 0)
        parcel.writeInt(if (blockUrlTrackers) 1 else 0)
        parcel.writeInt(if (blockSupercookies) 1 else 0)
        parcel.writeInt(if (blockLocalStorage) 1 else 0)
        parcel.writeParcelable(toolbarConfig, flags)
        parcel.writeInt(if (fullscreenEnabled) 1 else 0)
        parcel.writeString(contextMenuStyle.name)
        parcel.writeInt(if (allowTextSelection) 1 else 0)
        parcel.writeInt(if (allowCopyPaste) 1 else 0)
        parcel.writeInt(if (allowContextMenu) 1 else 0)
        parcel.writeInt(if (saveScrollPosition) 1 else 0)
        parcel.writeInt(if (restoreScrollPosition) 1 else 0)
        parcel.writeInt(if (preserveHistoryState) 1 else 0)
        parcel.writeString(softInputMode.name)
        parcel.writeString(launchMode.name)
        parcel.writeInt(if (resizeableActivity) 1 else 0)
        parcel.writeInt(if (allowBackup) 1 else 0)
        parcel.writeInt(if (usesCleartextTraffic) 1 else 0)
        parcel.writeInt(if (mediaAutoPlay) 1 else 0)
        parcel.writeInt(if (mediaBackgroundPlayback) 1 else 0)
        parcel.writeInt(if (mediaLockScreenControls) 1 else 0)
        parcel.writeInt(if (mediaAndroidAuto) 1 else 0)
        parcel.writeStringList(abiFilters)
        parcel.writeParcelable(signingConfig, flags)
        parcel.writeInt(if (allowDownloads) 1 else 0)
        parcel.writeString(onlineSubMode.name)
        parcel.writeString(parcelJson.encodeToString(MultiSiteConfig.serializer(), multiSiteConfig))
        parcel.writeString(parcelJson.encodeToString(UiConfig.serializer(), uiConfig))
    }

    override fun describeContents(): Int = 0

    companion object {
        @Suppress("UNUSED_PARAMETER")
        val CREATOR: Parcelable.Creator<WebViewSettings> = object : Parcelable.Creator<WebViewSettings> {
            override fun createFromParcel(parcel: Parcel): WebViewSettings = WebViewSettings(parcel)
            override fun newArray(size: Int): Array<WebViewSettings?> = arrayOfNulls(size)
        }
    }

    // ============================================================
    // ENUMS Y SUB-CONFIGS
    // ============================================================
    enum class OnlineSubMode {
        SINGLE_SITE,  // Una sola URL maestra
        MULTI_SITE    // Navegador ligero multi-sitio
    }

    enum class BuildMode {
        ONLINE,     // Solo URL remota
        OFFLINE,    // Solo assets locales
        HYBRID      // Assets base + API remota
    }

    enum class LaunchMode {
        STANDARD,
        SINGLE_TOP,
        SINGLE_TASK,
        SINGLE_INSTANCE
    }

    enum class SoftInputMode {
        ADJUST_RESIZE,
        ADJUST_PAN,
        ADJUST_NOTHING,
        STATE_UNCHANGED
    }

    enum class ContextMenuStyle {
        FULL,       // Menú completo con opciones
        SIMPLE,     // Solo Copiar/Abrir
        IOS_STYLE,  // Estilo iOS (burbuja)
        NONE        // Sin menú
    }

    @Serializable
    data class DeepLinkConfig(
        val scheme: String,
        val host: String,
        val pathPrefix: String = "",
        val autoVerify: Boolean = false
    ) : Parcelable {
        constructor(parcel: Parcel) : this(
            scheme = parcel.readString() ?: "",
            host = parcel.readString() ?: "",
            pathPrefix = parcel.readString() ?: "",
            autoVerify = parcel.readInt() == 1
        )
        override fun writeToParcel(parcel: Parcel, flags: Int) {
            parcel.writeString(scheme)
            parcel.writeString(host)
            parcel.writeString(pathPrefix)
            parcel.writeInt(if (autoVerify) 1 else 0)
        }
        override fun describeContents(): Int = 0
        companion object {
            @Suppress("UNUSED_PARAMETER")
            val CREATOR: Parcelable.Creator<DeepLinkConfig> = object : Parcelable.Creator<DeepLinkConfig> {
                override fun createFromParcel(parcel: Parcel): DeepLinkConfig = DeepLinkConfig(parcel)
                override fun newArray(size: Int): Array<DeepLinkConfig?> = arrayOfNulls(size)
            }
        }
    }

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
    ) : Parcelable {
        constructor(parcel: Parcel) : this(
            visible = parcel.readInt() == 1,
            showTitle = parcel.readInt() == 1,
            showUrl = parcel.readInt() == 1,
            showBackButton = parcel.readInt() == 1,
            showForwardButton = parcel.readInt() == 1,
            showReloadButton = parcel.readInt() == 1,
            showConsoleButton = parcel.readInt() == 1,
            showSearchButton = parcel.readInt() == 1,
            showMenuButton = parcel.readInt() == 1,
            backgroundColor = parcel.readString() ?: "#FFFFFF",
            textColor = parcel.readString() ?: "#000000",
            iconColor = parcel.readString() ?: "#000000",
            elevation = parcel.readFloat(),
        )
        override fun writeToParcel(parcel: Parcel, flags: Int) {
            parcel.writeInt(if (visible) 1 else 0)
            parcel.writeInt(if (showTitle) 1 else 0)
            parcel.writeInt(if (showUrl) 1 else 0)
            parcel.writeInt(if (showBackButton) 1 else 0)
            parcel.writeInt(if (showForwardButton) 1 else 0)
            parcel.writeInt(if (showReloadButton) 1 else 0)
            parcel.writeInt(if (showConsoleButton) 1 else 0)
            parcel.writeInt(if (showSearchButton) 1 else 0)
            parcel.writeInt(if (showMenuButton) 1 else 0)
            parcel.writeString(backgroundColor)
            parcel.writeString(textColor)
            parcel.writeString(iconColor)
            parcel.writeFloat(elevation)
        }
        override fun describeContents(): Int = 0
        companion object {
            @Suppress("UNUSED_PARAMETER")
            val CREATOR: Parcelable.Creator<ToolbarConfig> = object : Parcelable.Creator<ToolbarConfig> {
                override fun createFromParcel(parcel: Parcel): ToolbarConfig = ToolbarConfig(parcel)
                override fun newArray(size: Int): Array<ToolbarConfig?> = arrayOfNulls(size)
            }
        }
    }

    @Serializable
    data class SigningConfig(
        val storeFile: String = "",
        val storePassword: String = "",
        val keyAlias: String = "",
        val keyPassword: String = "",
    ) : Parcelable {
        constructor(parcel: Parcel) : this(
            storeFile = parcel.readString() ?: "",
            storePassword = parcel.readString() ?: "",
            keyAlias = parcel.readString() ?: "",
            keyPassword = parcel.readString() ?: "",
        )
        override fun writeToParcel(parcel: Parcel, flags: Int) {
            parcel.writeString(storeFile)
            parcel.writeString(storePassword)
            parcel.writeString(keyAlias)
            parcel.writeString(keyPassword)
        }
        override fun describeContents(): Int = 0
        companion object {
            @Suppress("UNUSED_PARAMETER")
            val CREATOR: Parcelable.Creator<SigningConfig> = object : Parcelable.Creator<SigningConfig> {
                override fun createFromParcel(parcel: Parcel): SigningConfig = SigningConfig(parcel)
                override fun newArray(size: Int): Array<SigningConfig?> = arrayOfNulls(size)
            }
        }
    }
}