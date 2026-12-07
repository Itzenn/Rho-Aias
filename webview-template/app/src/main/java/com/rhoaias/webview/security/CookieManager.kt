package com.rhoaias.webview.security

import android.content.Context
import android.util.Log
import android.webkit.CookieManager as SystemCookieManager
import android.webkit.ValueCallback
import com.rhoaias.webview.config.WebViewSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpCookie
import java.util.concurrent.ConcurrentHashMap

/**
 * Gestor avanzado de cookies con persistencia, SameSite, third-party blocking.
 */
class CookieManager(private val context: Context) {

    private val tag = "CookieManager"
    private val systemCookieManager = SystemCookieManager.getInstance()
    private val memoryCache = ConcurrentHashMap<String, String>()
    private var settings: WebViewSettings? = null
    private var initialized = false

    init {
        // Configuración base
        systemCookieManager.setAcceptCookie(true)
    }

    /**
     * Aplica la política de cookies de terceros a un WebView concreto.
     * setAcceptThirdPartyCookies exige un WebView real: pasar null crashea.
     */
    fun attach(webView: android.webkit.WebView) {
        val allow = settings?.allowThirdPartyCookies ?: true
        systemCookieManager.setAcceptThirdPartyCookies(webView, allow)
        attachedViews.removeAll { it.get() == null }
        attachedViews.add(java.lang.ref.WeakReference(webView))
    }

    private val attachedViews = mutableListOf<java.lang.ref.WeakReference<android.webkit.WebView>>()

    fun configure(settings: WebViewSettings) {
        this.settings = settings
        
        // La política third-party se aplica por WebView en attach()
        
        // SameSite policy (API 21+)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP_MR1) {
            // WebView maneja SameSite automáticamente, pero podemos forzar
        }
        
        initialized = true
        Log.d(tag, "CookieManager configurado: thirdParty=${settings.allowThirdPartyCookies}, persist=${settings.persistCookies}")
    }

    fun onPageStarted(url: String?) {
        url?.let { memoryCache["_last_url"] = it }
    }

    fun onPageFinished(url: String?) {
        if (settings?.persistCookies == true) {
            // Las cookies se guardan automáticamente por el sistema
            // Pero forzamos flush para persistencia inmediata
            flush()
        }
    }

    /**
     * Obtiene todas las cookies para una URL.
     */
    fun getCookies(url: String): String {
        return systemCookieManager.getCookie(url) ?: ""
    }

    /**
     * Establece una cookie manualmente.
     */
    fun setCookie(url: String, name: String, value: String, domain: String? = null, path: String = "/", 
                  secure: Boolean = true, httpOnly: Boolean = true, sameSite: String = "Lax", 
                  maxAge: Long = 31536000) { // 1 año por defecto
        val cookie = HttpCookie(name, value).apply {
            this.domain = domain ?: extractDomain(url)
            this.path = path
            this.secure = secure
            this.isHttpOnly = httpOnly
            this.maxAge = maxAge
            // SameSite no está en HttpCookie, se maneja via header
        }
        
        val cookieString = buildCookieString(cookie, sameSite)
        systemCookieManager.setCookie(url, cookieString)
        memoryCache[url] = cookieString
    }

    private fun buildCookieString(cookie: HttpCookie, sameSite: String): String {
        val sb = StringBuilder("${cookie.name}=${cookie.value}")
        cookie.domain?.let { sb.append("; Domain=$it") }
        sb.append("; Path=${cookie.path}")
        if (cookie.secure) sb.append("; Secure")
        if (cookie.isHttpOnly) sb.append("; HttpOnly")
        sb.append("; SameSite=$sameSite")
        if (cookie.maxAge > 0) sb.append("; Max-Age=${cookie.maxAge}")
        return sb.toString()
    }

    private fun extractDomain(url: String): String {
        return try {
            val uri = java.net.URI(url)
            uri.host ?: ""
        } catch (e: Exception) {
            ""
        }
    }

    /**
     * Elimina todas las cookies (para "Nueva Sesión").
     */
    fun removeAllCookies(callback: ValueCallback<Boolean>? = null) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP_MR1) {
            systemCookieManager.removeAllCookies(callback)
        } else {
            systemCookieManager.removeAllCookie()
            callback?.onReceiveValue(true)
        }
        memoryCache.clear()
        Log.d(tag, "Todas las cookies eliminadas")
    }

    /**
     * Elimina cookies de sesión (maxAge = 0).
     */
    fun removeSessionCookies(callback: ValueCallback<Boolean>? = null) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP_MR1) {
            systemCookieManager.removeSessionCookies(callback)
        } else {
            // En APIs antiguas, no hay distinción
            removeAllCookies(callback)
        }
    }

    /**
     * Fuerza guardado de cookies a almacenamiento persistente.
     */
    fun flush() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP_MR1) {
            systemCookieManager.flush()
        }
    }

    /**
     * Verifica si las third-party cookies están habilitadas.
     */
    fun areThirdPartyCookiesEnabled(): Boolean {
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
            // No hay API directa para leer, usar configuración
            settings?.allowThirdPartyCookies == true
        } else {
            true
        }
    }

    /**
     * Bloquea/desbloquea third-party cookies en runtime.
     */
    fun setThirdPartyCookiesEnabled(enabled: Boolean) {
        attachedViews.mapNotNull { it.get() }.forEach {
            systemCookieManager.setAcceptThirdPartyCookies(it, enabled)
        }
    }

    /**
     * Obtiene estadísticas de cookies.
     */
    suspend fun getCookieStats(): CookieStats {
        return withContext(Dispatchers.IO) {
            // WebView no expone conteo directo, estimamos
            val allCookies = systemCookieManager.getCookie(memoryCache["_last_url"] ?: "") ?: ""
            val count = allCookies.split(";").size
            CookieStats(count = count, domains = setOf(), totalSize = allCookies.length.toLong())
        }
    }

    data class CookieStats(
        val count: Int,
        val domains: Set<String>,
        val totalSize: Long
    )
}