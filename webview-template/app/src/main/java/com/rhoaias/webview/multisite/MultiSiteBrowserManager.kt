package com.rhoaias.webview.multisite

import android.app.Activity
import android.content.Context
import android.os.Build
import android.util.Log
import android.view.View
import android.webkit.WebView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleObserver
import androidx.lifecycle.OnLifecycleEvent
import com.rhoaias.webview.WebViewEngine
import com.rhoaias.webview.config.WebViewSettings
import com.rhoaias.webview.security.AdBlocker
import com.rhoaias.webview.security.PrivacyGuard
import com.rhoaias.webview.security.CookieManager
import com.rhoaias.webview.security.CorsBypass
import com.rhoaias.webview.storage.CookiePersister
import com.rhoaias.webview.storage.WebStorageManager
import com.rhoaias.webview.ui.ContextMenuHandler
import com.rhoaias.webview.ui.FullscreenManager
import com.rhoaias.webview.ui.ToolbarController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * Gestor principal del navegador multi-sitio.
 * Maneja múltiples instancias de WebViewEngine, aislamiento de procesos,
 * pausa/reanudación inteligente y limpieza de memoria.
 */
class MultiSiteBrowserManager(
    private val activity: Activity,
    private val settings: WebViewSettings,
    private val multiSiteConfig: com.rhoaias.webview.config.MultiSiteConfig,
    private val uiConfig: com.rhoaias.webview.config.UiConfig,
    private val toolbarController: ToolbarController?,
    private val onSiteChanged: (String) -> Unit, // siteId
    private val onSiteClosed: (String) -> Unit,  // siteId
    private val onActiveSitesChanged: (List<SiteInstance>) -> Unit
) : LifecycleObserver {

    private val tag = "MultiSiteBrowserManager"
    private val sites = ConcurrentHashMap<String, SiteInstance>()
    private val siteOrder = mutableListOf<String>() // Orden de pestañas
    private var activeSiteId: String? = null
    private val scope = CoroutineScope(Dispatchers.Main.immediate)
    private val siteCounter = AtomicInteger(0)
    private val isMultiProcess = multiSiteConfig.isolateProcesses && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O

    // Componentes compartidos
    private val adBlocker = AdBlocker()
    private val privacyGuard = PrivacyGuard()
    private val corsBypass = CorsBypass()
    private val cookieManager = CookieManager(activity)
    private val cookiePersister = CookiePersister(activity)
    private val webStorageManager = WebStorageManager(activity)

    init {
        adBlocker.initialize()
        cookieManager.configure(settings)
        corsBypass.configure(settings)
        webStorageManager.initialize()
    }

    // ============================================================
    // GESTIÓN DE SITIOS
    // ============================================================

    /**
     * Añade un nuevo sitio al navegador.
     */
    fun addSite(name: String, url: String, iconUrl: String = "", isPinned: Boolean = false): String {
        val siteId = "site_${siteCounter.incrementAndGet()}_${System.currentTimeMillis()}"
        
        val siteInstance = SiteInstance(
            id = siteId,
            name = name,
            url = url,
            iconUrl = iconUrl,
            isPinned = isPinned,
            createdAt = System.currentTimeMillis()
        )
        
        sites[siteId] = siteInstance
        siteOrder.add(siteId)
        
        // Crear WebViewEngine para este sitio
        createWebViewEngine(siteInstance)
        
        // Si es el primero, activarlo
        if (activeSiteId == null) {
            activateSite(siteId)
        }
        
        notifyActiveSitesChanged()
        Log.d(tag, "Sitio añadido: $name ($siteId)")
        return siteId
    }

    /**
     * Carga sitios predefinidos desde configuración.
     */
    fun loadPredefinedSites(sites: List<com.rhoaias.webview.config.SiteEntry>) {
        sites.forEach { entry ->
            addSite(entry.name, entry.url, entry.iconUrl, entry.isPinned)
        }
        
        // Activar el primer sitio no fijado o el primero
        val firstSite = siteOrder.firstOrNull { !sites[it]?.isPinned == true } ?: siteOrder.firstOrNull()
        firstSite?.let { activateSite(it) }
    }

    /**
     * Activa un sitio (lo muestra en pantalla).
     */
    fun activateSite(siteId: String) {
        val site = sites[siteId] ?: return
        
        // Pausar sitio anterior
        activeSiteId?.let { prevId ->
            sites[prevId]?.webViewEngine?.let { engine ->
                if (multiSiteConfig.pauseInactiveSites) {
                    engine.stopLoading()
                    // Pausar timers, animaciones, etc.
                }
            }
        }
        
        activeSiteId = siteId
        site.lastActiveAt = System.currentTimeMillis()
        
        // Mostrar WebView del sitio
        showSiteWebView(site)
        
        // Notificar cambio
        onSiteChanged(siteId)
        notifyActiveSitesChanged()
        
        Log.d(tag, "Sitio activado: ${site.name} ($siteId)")
    }

    /**
     * Cierra un sitio y libera recursos.
     */
    fun closeSite(siteId: String) {
        val site = sites.remove(siteId) ?: return
        siteOrder.remove(siteId)
        
        // Destruir WebViewEngine
        site.webViewEngine?.destroy()
        site.webView = null
        site.webViewEngine = null
        
        // Limpiar cookies/storage si está configurado
        if (multiSiteConfig.allowRemoveSites) {
            scope.launch {
                cookiePersister.clearAll()
                webStorageManager.clearAll()
            }
        }
        
        // Si era el activo, activar otro
        if (activeSiteId == siteId) {
            activeSiteId = null
            val nextSite = siteOrder.firstOrNull { !sites[it]?.isPinned == true } ?: siteOrder.firstOrNull()
            nextSite?.let { activateSite(it) }
        }
        
        onSiteClosed(siteId)
        notifyActiveSitesChanged()
        Log.d(tag, "Sitio cerrado: ${site.name} ($siteId)")
    }

    /**
     * "Mata" un sitio forzosamente (limpieza agresiva).
     */
    fun killSite(siteId: String) {
        val site = sites[siteId] ?: return
        
        // Detener carga inmediata
        site.webViewEngine?.stopLoading()
        
        // Destruir WebView
        site.webView?.destroy()
        site.webView = null
        site.webViewEngine = null
        
        // Limpiar TODO: cookies, cache, storage
        scope.launch {
            cookiePersister.clearAll()
            webStorageManager.clearAll()
            // Limpiar cache del WebView
            android.webkit.WebViewDatabase.getInstance(activity).clearFormData()
            android.webkit.WebViewDatabase.getInstance(activity).clearHttpAuthUsernamePassword()
            android.webkit.WebViewDatabase.getInstance(activity).clearUsernamePassword()
        }
        
        // Forzar GC
        System.gc()
        
        Log.w(tag, "Sitio MATADO forzosamente: ${site.name} ($siteId)")
    }

    // ============================================================
    // CREACIÓN DE WEBVIEW ENGINE
    // ============================================================

    private fun createWebViewEngine(site: SiteInstance) {
        val webView = createWebView(site.id)
        site.webView = webView
        
        val engine = WebViewEngine(
            activity = activity,
            webView = webView,
            settings = settings.copy(startUrl = site.url),
            toolbarController = toolbarController,
            fullscreenManager = FullscreenManager(activity, webView, toolbarController!!),
            contextMenuHandler = ContextMenuHandler(activity, webView, uiConfig.contextMenuStyle)
        )
        
        // Configurar componentes de seguridad compartidos
        engine.adBlocker = adBlocker
        engine.privacyGuard = privacyGuard
        engine.corsBypass = corsBypass
        engine.cookieManager = cookieManager
        engine.cookiePersister = cookiePersister
        engine.webStorageManager = webStorageManager
        
        engine.initialize()
        site.webViewEngine = engine
    }

    private fun createWebView(siteId: String): WebView {
        val webView = WebView(activity).apply {
            id = View.generateViewId()
            layoutParams = android.view.ViewGroup.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.MATCH_PARENT
            )
            isVisible = false
        }
        
        // Configurar aislamiento de procesos si está habilitado
        if (isMultiProcess) {
            // WebView en proceso aislado requiere configuración adicional
            // Se maneja via android:process en Manifest
        }
        
        return webView
    }

    private fun showSiteWebView(site: SiteInstance) {
        site.webView?.isVisible = true
        // El contenedor principal maneja la visibilidad
    }

    // ============================================================
    // CICLO DE VIDA
    // ============================================================

    @OnLifecycleEvent(Lifecycle.Event.ON_PAUSE)
    fun onPause() {
        sites.values.forEach { site ->
            site.webViewEngine?.onPause()
            site.webView?.onPause()
            if (multiSiteConfig.pauseInactiveSites && site.id != activeSiteId) {
                site.webViewEngine?.stopLoading()
            }
        }
        cookiePersister.saveAllCookies()
    }

    @OnLifecycleEvent(Lifecycle.Event.ON_RESUME)
    fun onResume() {
        activeSiteId?.let { id ->
            sites[id]?.webViewEngine?.onResume()
            sites[id]?.webView?.onResume()
        }
        cookiePersister.restoreCookies()
    }

    @OnLifecycleEvent(Lifecycle.Event.ON_DESTROY)
    fun onDestroy() {
        scope.cancel()
        sites.values.forEach { site ->
            site.webViewEngine?.destroy()
            site.webView?.destroy()
        }
        sites.clear()
        siteOrder.clear()
        cookiePersister.saveAllCookies()
    }

    // ============================================================
    // GETTERS
    // ============================================================

    fun getActiveSite(): SiteInstance? = activeSiteId?.let { sites[it] }
    fun getActiveSiteId(): String? = activeSiteId
    fun getAllSites(): List<SiteInstance> = siteOrder.mapNotNull { sites[it] }
    fun getSite(siteId: String): SiteInstance? = sites[siteId]
    fun getSiteCount(): Int = sites.size
    fun canAddMoreSites(): Boolean = sites.size < multiSiteConfig.maxConcurrentSites

    private fun notifyActiveSitesChanged() {
        onActiveSitesChanged(getAllSites())
    }

    // ============================================================
    // CLASE INTERNA: SiteInstance
    // ============================================================
    class SiteInstance(
        val id: String,
        val name: String,
        val url: String,
        val iconUrl: String = "",
        var isPinned: Boolean = false,
        val createdAt: Long,
        var lastActiveAt: Long = System.currentTimeMillis(),
        var webView: WebView? = null,
        var webViewEngine: WebViewEngine? = null,
        var isLoading: Boolean = false,
        var loadingProgress: Int = 0,
        var title: String = "",
        var favicon: android.graphics.Bitmap? = null,
        var canGoBack: Boolean = false,
        var canGoForward: Boolean = false,
    ) {
        fun getMemoryUsage(): Long {
            return webView?.let { android.os.Debug.getNativeHeapAllocatedSize() } ?: 0
        }
    }
}