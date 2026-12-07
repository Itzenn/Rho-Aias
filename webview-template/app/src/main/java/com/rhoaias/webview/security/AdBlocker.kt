package com.rhoaias.webview.security

import android.util.Log
import com.rhoaias.webview.config.WebViewSettings
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.regex.Pattern

/**
 * Motor de bloqueo de anuncios y rastreadores.
 * Usa listas de patrones (EasyList, EasyPrivacy, etc.) compilados a regex.
 * Soporta actualización remota de listas.
 */
class AdBlocker {

    private val tag = "AdBlocker"
    private val blockedPatterns = ConcurrentHashMap<String, Pattern>()
    private val allowedPatterns = ConcurrentHashMap<String, Pattern>()
    private var initialized = false

    // Listas por defecto embebidas (versión mínima)
    private val defaultBlockLists = listOf(
        // Banners y anuncios comunes
        "||doubleclick.net^",
        "||googlesyndication.com^",
        "||googleadservices.com^",
        "||adsense.com^",
        "||adwords.com^",
        "||amazon-adsystem.com^",
        "||adnxs.com^",
        "||rubiconproject.com^",
        "||pubmatic.com^",
        "||openx.net^",
        "||criteo.com^",
        "||outbrain.com^",
        "||taboola.com^",
        "||ads.yahoo.com^",
        "||advertising.com^",
        // Pop-ups y pop-unders
        "##.popup",
        "##.popover",
        "##.modal-overlay",
        "##[class*='popup']",
        "##[id*='popup']",
        // Píxeles de seguimiento
        "||facebook.net/tr^",
        "||google-analytics.com/collect^",
        "||googletagmanager.com/gtm^",
        "||connect.facebook.net^",
        "||static.hotjar.com^",
        "||fullstory.com^",
        "||mixpanel.com^",
        "||segment.com^",
        "||amplitude.com^",
        // Fingerprinting
        "||fingerprintjs.com^",
        "||clientjs.org^",
        // Redes sociales widgets
        "||platform.twitter.com/widgets.js^",
        "||connect.facebook.net/en_US/sdk.js^",
        "||apis.google.com/js/platform.js^",
        // Video ads
        "||ima3ads.googleapis.com^",
        "||pubads.g.doubleclick.net^",
        "||ad.doubleclick.net^",
        // URL tracking params (se manejan en PrivacyGuard)
    )

    private val defaultAllowLists = listOf(
        "@@||google.com^",
        "@@||youtube.com^",
        "@@||github.com^",
        "@@||stackoverflow.com^",
    )

    /**
     * Inicializa el bloqueador con listas por defecto y personalizadas.
     */
    fun initialize(customBlockLists: List<String> = emptyList(), customAllowLists: List<String> = emptyList()) {
        if (initialized) return
        
        (defaultBlockLists + customBlockLists).forEach { rule ->
            parseRule(rule, isAllow = false)
        }
        
        (defaultAllowLists + customAllowLists).forEach { rule ->
            parseRule(rule, isAllow = true)
        }
        
        initialized = true
        Log.d(tag, "AdBlocker inicializado: ${blockedPatterns.size} patrones de bloqueo, ${allowedPatterns.size} de excepción")
    }

    private fun parseRule(rule: String, isAllow: Boolean) {
        val trimmed = rule.trim()
        if (trimmed.isEmpty() || trimmed.startsWith("!") || trimmed.startsWith("[")) return

        val targetMap = if (isAllow) allowedPatterns else blockedPatterns
        
        try {
            val pattern = convertAdblockRuleToRegex(trimmed)
            val key = if (isAllow) "@@$trimmed" else trimmed
            targetMap[key] = pattern
        } catch (e: Exception) {
            Log.w(tag, "Error parseando regla: $trimmed", e)
        }
    }

    /**
     * Convierte una regla estilo Adblock Plus a regex Java.
     * Soporta: ||domain^ , ##selector , @@excepción , * comodín
     */
    private fun convertAdblockRuleToRegex(rule: String): Pattern {
        var regex = rule
            .replace(".", "\\.")
            .replace("*", ".*")
            .replace("^", "[^a-zA-Z0-9_.-]")
            .replace("||", "https?://([^/]*\\.)?")
            .replace("|", "^|$")
        
        // Selectores CSS element hiding (##) - se manejan aparte inyectando CSS
        if (regex.startsWith("##")) {
            // No convertible a regex de URL, se usa para CSS injection
            return Pattern.compile("\\A(?!)\\z") // Nunca coincide
        }
        
        // Excepciones (@@)
        if (regex.startsWith("@@")) {
            regex = regex.substring(2)
        }
        
        return Pattern.compile(regex, Pattern.CASE_INSENSITIVE)
    }

    /**
     * Verifica si una URL debe ser bloqueada.
     */
    fun shouldBlock(url: String): Boolean {
        if (!initialized) initialize()
        
        // Primero verificar excepciones (allowlist)
        for (pattern in allowedPatterns.values) {
            if (pattern.matcher(url).find()) {
                return false
            }
        }
        
        // Luego verificar bloqueos
        for (pattern in blockedPatterns.values) {
            if (pattern.matcher(url).find()) {
                Log.d(tag, "Bloqueado: $url")
                return true
            }
        }
        
        return false
    }

    /**
     * Genera CSS para ocultar elementos (element hiding rules).
     */
    fun generateHidingCSS(): String {
        val cssRules = mutableListOf<String>()
        
        for (rule in blockedPatterns.keys) {
            if (rule.startsWith("##")) {
                val selector = rule.substring(2)
                cssRules.add("$selector { display: none !important; visibility: hidden !important; opacity: 0 !important; height: 0 !important; width: 0 !important; }")
            }
        }
        
        return cssRules.joinToString("\n")
    }

    /**
     * Inyecta CSS de ocultación en el WebView.
     */
    fun injectHidingStyles(webView: android.webkit.WebView) {
        val css = generateHidingCSS()
        if (css.isNotBlank()) {
            val js = """
                (function() {
                    var style = document.createElement('style');
                    style.id = 'adblock-hiding';
                    style.textContent = ${jsonEncode(css)};
                    document.head.appendChild(style);
                })();
            """.trimIndent()
            webView.evaluateJavascript(js, null)
        }
    }

    private fun jsonEncode(str: String): String {
        return "\"" + str
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t") + "\""
    }

    /**
     * Actualiza listas desde servidor remoto.
     */
    suspend fun updateFromRemote(blockListUrl: String, allowListUrl: String) {
        // TODO: Implementar descarga y parsing de listas EasyList/EasyPrivacy
        // Formato: una regla por línea
    }
}