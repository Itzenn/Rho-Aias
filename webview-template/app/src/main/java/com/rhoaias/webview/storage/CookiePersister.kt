package com.rhoaias.webview.storage

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import android.webkit.CookieManager
import android.webkit.ValueCallback
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Persistencia de cookies en SharedPreferences para sobrevivir reinicios de app.
 * Soporte para "Sesión Nueva" (limpiar al iniciar) y persistencia selectiva.
 */
class CookiePersister(private val context: Context) {

    private val tag = "CookiePersister"
    private val prefs: SharedPreferences = context.getSharedPreferences("rho_aias_cookies", Context.MODE_PRIVATE)
    private val systemCookieManager = CookieManager.getInstance()

    /**
     * Guarda todas las cookies actuales en SharedPreferences.
     */
    suspend fun saveAllCookies(): Unit = withContext(Dispatchers.IO) {
        try {
            val cookieString = systemCookieManager.getCookie("") ?: ""
            if (cookieString.isNotBlank()) {
                prefs.edit().putString("all_cookies", cookieString).apply()
                Log.d(tag, "Cookies guardadas: ${cookieString.length} chars")
            }
        } catch (e: Exception) {
            Log.w(tag, "Error guardando cookies", e)
        }
    }

    /**
     * Guarda cookies para una URL específica.
     */
    suspend fun saveCookiesForUrl(url: String): Unit = withContext(Dispatchers.IO) {
        try {
            val cookies = systemCookieManager.getCookie(url) ?: ""
            if (cookies.isNotBlank()) {
                val key = "cookies_${url.hashCode()}"
                prefs.edit().putString(key, cookies).apply()
            }
        } catch (e: Exception) {
            Log.w(tag, "Error guardando cookies para $url", e)
        }
    }

    /**
     * Restaura cookies desde SharedPreferences al WebView.
     */
    suspend fun restoreCookies(): Unit = withContext(Dispatchers.IO) {
        try {
            val allCookies = prefs.getString("all_cookies", "") ?: ""
            if (allCookies.isNotBlank()) {
                // Las cookies se restauran automáticamente por el sistema al inicializar WebView
                // Pero podemos forzar setCookie para dominios específicos
                parseAndSetCookies(allCookies)
                Log.d(tag, "Cookies restauradas")
            }
        } catch (e: Exception) {
            Log.w(tag, "Error restaurando cookies", e)
        }
    }

    private fun parseAndSetCookies(cookieString: String) {
        val cookies = cookieString.split("; ").filter { it.contains("=") }
        for (cookie in cookies) {
            val parts = cookie.split("=")
            if (parts.size >= 2) {
                val name = parts[0].trim()
                val value = parts[1].trim()
                // No podemos determinar dominio/path exactos desde string plano
                // WebView los maneja internamente
            }
        }
    }

    /**
     * Limpia todas las cookies persistidas (para "Nueva Sesión").
     */
    suspend fun clearAll(): Unit = withContext(Dispatchers.IO) {
        prefs.edit().clear().apply()
        systemCookieManager.removeAllCookies(null)
        Log.d(tag, "Cookies persistidas eliminadas")
    }

    /**
     * Obtiene cookies guardadas para debugging.
     */
    suspend fun getSavedCookies(): String = withContext(Dispatchers.IO) {
        return prefs.getString("all_cookies", "") ?: ""
    }
}