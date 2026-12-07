package com.rhoaias.webview.security

import android.util.Log
import com.rhoaias.webview.config.WebViewSettings
import java.io.ByteArrayInputStream
import java.io.InputStream

/**
 * Bypass de CORS para modo offline/híbrido.
 * Permite cargar recursos locales (assets) sin errores CORS.
 * También maneja Cloudflare y otros desafíos.
 */
class CorsBypass {

    private val tag = "CorsBypass"
    private var settings: WebViewSettings? = null

    fun configure(settings: WebViewSettings) {
        this.settings = settings
    }

    /**
     * Determina si se debe bypassar CORS para una URL.
     */
    fun shouldBypass(url: String, buildMode: WebViewSettings.BuildMode): Boolean {
        return when (buildMode) {
            WebViewSettings.BuildMode.OFFLINE -> isLocalAsset(url)
            WebViewSettings.BuildMode.HYBRID -> isLocalAsset(url) || isApiCall(url)
            WebViewSettings.BuildMode.ONLINE -> false
        }
    }

    private fun isLocalAsset(url: String): Boolean {
        return url.startsWith("file:///android_asset/") || 
               url.startsWith("file:///android_res/") ||
               url.startsWith("content://")
    }

    private fun isApiCall(url: String): Boolean {
        // En modo híbrido, las llamadas a API pasan normal (CORS del servidor)
        // Solo bypass para assets locales
        return isLocalAsset(url)
    }

    /**
     * Crea una respuesta que bypassa CORS para recursos locales.
     */
    fun createBypassResponse(url: String): android.webkit.WebResourceResponse {
        return try {
            val mimeType = getMimeType(url)
            val inputStream = getInputStreamForUrl(url)
            
            val headers = java.util.HashMap<String, String>().apply {
                put("Access-Control-Allow-Origin", "*")
                put("Access-Control-Allow-Methods", "GET, POST, OPTIONS")
                put("Access-Control-Allow-Headers", "Content-Type, Authorization, X-Requested-With")
                put("Access-Control-Allow-Credentials", "true")
                put("Cache-Control", "public, max-age=31536000")
            }
            
            android.webkit.WebResourceResponse(mimeType, "UTF-8", 200, "OK", headers, inputStream)
        } catch (e: Exception) {
            Log.w(tag, "Error creando bypass response para $url", e)
            android.webkit.WebResourceResponse("text/plain", "UTF-8", ByteArrayInputStream(byteArrayOf()))
        }
    }

    private fun getMimeType(url: String): String {
        return when {
            url.endsWith(".html") || url.endsWith(".htm") -> "text/html"
            url.endsWith(".css") -> "text/css"
            url.endsWith(".js") || url.endsWith(".mjs") -> "application/javascript"
            url.endsWith(".json") -> "application/json"
            url.endsWith(".wasm") -> "application/wasm"
            url.endsWith(".png") -> "image/png"
            url.endsWith(".jpg") || url.endsWith(".jpeg") -> "image/jpeg"
            url.endsWith(".webp") -> "image/webp"
            url.endsWith(".svg") -> "image/svg+xml"
            url.endsWith(".woff") -> "font/woff"
            url.endsWith(".woff2") -> "font/woff2"
            url.endsWith(".ttf") -> "font/ttf"
            url.endsWith(".otf") -> "font/otf"
            url.endsWith(".eot") -> "application/vnd.ms-fontobject"
            url.endsWith(".mp4") -> "video/mp4"
            url.endsWith(".webm") -> "video/webm"
            url.endsWith(".mp3") -> "audio/mpeg"
            url.endsWith(".ogg") -> "audio/ogg"
            url.endsWith(".pdf") -> "application/pdf"
            url.endsWith(".xml") -> "application/xml"
            url.endsWith(".txt") -> "text/plain"
            url.endsWith(".ico") -> "image/x-icon"
            url.endsWith(".manifest") -> "text/cache-manifest"
            else -> "application/octet-stream"
        }
    }

    private fun getInputStreamForUrl(url: String): InputStream {
        // En el contexto real, esto se maneja via WebViewClient.shouldInterceptRequest
        // Aquí retornamos stream vacío como fallback
        return ByteArrayInputStream(byteArrayOf())
    }

    /**
     * Maneja desafíos de Cloudflare (básico).
     * Nota: Cloudflare real requiere resolver desafíos JS, esto es solo headers.
     */
    fun handleCloudflareChallenge(response: android.webkit.WebResourceResponse): android.webkit.WebResourceResponse {
        // Cloudflare suele devolver 503 con challenge JS
        // En WebView nativo no podemos resolver JS challenges complejos
        // Lo mejor es usar User-Agent de navegador real y cookies persistentes
        return response
    }

    /**
     * Configura headers anti-fingerprinting para requests.
     */
    fun getAntiFingerprintHeaders(): Map<String, String> {
        return mapOf(
            "Sec-CH-UA" to "\"Chromium\";v=\"120\", \"Not(A:Brand\";v=\"24\", \"Google Chrome\";v=\"120\"",
            "Sec-CH-UA-Mobile" to "?0",
            "Sec-CH-UA-Platform" to "\"Android\"",
            "Sec-Fetch-Dest" to "document",
            "Sec-Fetch-Mode" to "navigate",
            "Sec-Fetch-Site" to "none",
            "Sec-Fetch-User" to "?1",
            "Upgrade-Insecure-Requests" to "1",
            "Accept" to "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,image/apng,*/*;q=0.8",
            "Accept-Language" to "es-ES,es;q=0.9,en;q=0.8",
            "Accept-Encoding" to "gzip, deflate, br",
        )
    }
}