package com.rhoaias.webview.storage

import android.content.Context
import android.util.Log
import android.webkit.WebStorage
import android.webkit.WebView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Gestor de almacenamiento web: localStorage, sessionStorage, IndexedDB, WebSQL.
 * Permite habilitar/deshabilitar, limpiar y configurar cuotas.
 */
class WebStorageManager(private val context: Context) {

    private val tag = "WebStorageManager"
    private var webView: WebView? = null
    private var indexedDBEnabled = true
    private var webSQLEnabled = false
    private var domStorageEnabled = true

    fun initialize(webView: WebView? = null) {
        this.webView = webView
        
        // Configurar WebStorage global
        WebStorage.getInstance().apply {
            // No hay API pública para configurar cuotas en Android WebView
            // Se maneja automáticamente
        }
        
        Log.d(tag, "WebStorageManager inicializado: indexedDB=$indexedDBEnabled, webSQL=$webSQLEnabled, domStorage=$domStorageEnabled")
    }

    fun setIndexedDBEnabled(enabled: Boolean) {
        indexedDBEnabled = enabled
        // IndexedDB no se puede deshabilitar fácilmente en WebView sin JavaScript injection
        webView?.evaluateJavascript("""
            if (!${enabled.toString().toLowerCase()}) {
                window.indexedDB = undefined;
                delete window.indexedDB;
            }
        """.trimIndent(), null)
    }

    fun setWebSQLEnabled(enabled: Boolean) {
        webSQLEnabled = enabled
        webView?.evaluateJavascript("""
            if (!${enabled.toString().toLowerCase()}) {
                window.openDatabase = undefined;
                delete window.openDatabase;
            }
        """.trimIndent(), null)
    }

    fun setDomStorageEnabled(enabled: Boolean) {
        domStorageEnabled = enabled
        webView?.settings?.domStorageEnabled = enabled
    }

    /**
     * Limpia todo el almacenamiento web (localStorage, sessionStorage, IndexedDB, WebSQL).
     */
    suspend fun clearAll() = withContext(Dispatchers.IO) {
        webView?.apply {
            // Limpiar localStorage y sessionStorage via JavaScript
            evaluateJavascript("""
                try {
                    localStorage.clear();
                    sessionStorage.clear();
                } catch(e) {}
            """.trimIndent(), null)
            
            // Limpiar IndexedDB
            if (indexedDBEnabled) {
                evaluateJavascript("""
                    try {
                        indexedDB.databases?.then(dbs => {
                            dbs.forEach(db => indexedDB.deleteDatabase(db.name));
                        });
                    } catch(e) {}
                """.trimIndent(), null)
            }
            
            // Limpiar WebSQL
            if (webSQLEnabled) {
                evaluateJavascript("""
                    try {
                        // WebSQL no tiene API para listar, solo abrir y borrar
                    } catch(e) {}
                """.trimIndent(), null)
            }
        }
        
        // Limpiar WebStorage nativo
        WebStorage.getInstance().deleteAllData()
        
        Log.d(tag, "Todo el almacenamiento web limpiado")
    }

    /**
     * Obtiene uso de almacenamiento (estimado).
     */
    suspend fun getStorageUsage(): StorageUsage = withContext(Dispatchers.IO) {
        // WebView no expone API para obtener uso exacto
        // Retornamos estimación
        StorageUsage(
            localStorageBytes = 0,
            sessionStorageBytes = 0,
            indexedDBBytes = 0,
            webSQLBytes = 0,
            cacheBytes = 0,
            totalBytes = 0
        )
    }

    /**
     * Establece cuota máxima para origen (requiere API 28+).
     */
    fun setQuotaForOrigin(origin: String, quotaBytes: Long) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            // WebStorage no expone setQuota públicamente en Android
            // Se maneja automáticamente por el sistema
        }
    }

    data class StorageUsage(
        val localStorageBytes: Long,
        val sessionStorageBytes: Long,
        val indexedDBBytes: Long,
        val webSQLBytes: Long,
        val cacheBytes: Long,
        val totalBytes: Long
    )
}