package com.rhoaias.webview.security

import android.util.Log
import java.util.concurrent.ConcurrentHashMap
import java.util.regex.Pattern

/**
 * Guardián de privacidad - Bloqueo de tracking, fingerprinting, parámetros UTM, etc.
 * Trabaja en conjunto con AdBlocker pero se enfoca en privacidad de datos.
 */
class PrivacyGuard {

    private val tag = "PrivacyGuard"
    private val blockedTrackerPatterns = ConcurrentHashMap<String, Pattern>()
    private val utmParams = setOf(
        "utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content",
        "fbclid", "gclid", "msclkid", "ttclid", "li_fat_id", "_hsenc", "_hsmi",
        "mc_cid", "mc_eid", "ref", "referrer", "source", "medium", "campaign"
    )
    private val fingerprintingPatterns = mutableListOf<Pattern>()
    private var initialized = false

    init {
        initializeDefaultPatterns()
    }

    private fun initializeDefaultPatterns() {
        // Dominios de trackers conocidos
        val trackerDomains = listOf(
            "google-analytics.com", "googletagmanager.com", "facebook.net", "connect.facebook.net",
            "hotjar.com", "fullstory.com", "mixpanel.com", "segment.com", "amplitude.com",
            "heap.com", "pendo.io", "intercom.io", "drift.com", "hubspot.com",
            "marketo.com", "pardot.com", "eloqua.com", "act-on.com",
            "crazyegg.com", "mouseflow.com", "luckyorange.com", "inspectlet.com",
            "clicktale.com", "contentsquare.com", "decibel.io", "quantcast.com",
            "scorecardresearch.com", "doubleclick.net", "adsrvr.org", "adnxs.com",
            "rubiconproject.com", "pubmatic.com", "openx.net", "criteo.com",
            "casalemedia.com", "bluekai.com", "demdex.net", "krxd.net",
            "mathtag.com", "everesttech.net", "rfihub.com", "bidswitch.net",
            "adform.net", "360yield.com", "yieldmo.com", "gumgum.com"
        )

        for (domain in trackerDomains) {
            blockedTrackerPatterns[domain] = Pattern.compile(".*\\b$domain\\b.*", Pattern.CASE_INSENSITIVE)
        }

        // Patrones de fingerprinting (scripts que acceden a APIs sensibles)
        fingerprintingPatterns.addAll(listOf(
            Pattern.compile("canvas\\.toDataURL", Pattern.CASE_INSENSITIVE),
            Pattern.compile("getClientRects", Pattern.CASE_INSENSITIVE),
            Pattern.compile("navigator\\.hardwareConcurrency", Pattern.CASE_INSENSITIVE),
            Pattern.compile("navigator\\.deviceMemory", Pattern.CASE_INSENSITIVE),
            Pattern.compile("screen\\.colorDepth", Pattern.CASE_INSENSITIVE),
            Pattern.compile("AudioContext|webkitAudioContext", Pattern.CASE_INSENSITIVE),
            Pattern.compile("RTCPeerConnection", Pattern.CASE_INSENSITIVE),
            Pattern.compile("battery\\.level", Pattern.CASE_INSENSITIVE),
            Pattern.compile("DeviceOrientationEvent", Pattern.CASE_INSENSITIVE),
            Pattern.compile("DeviceMotionEvent", Pattern.CASE_INSENSITIVE),
        ))

        initialized = true
        Log.d(tag, "PrivacyGuard inicializado con ${blockedTrackerPatterns.size} dominios de trackers")
    }

    /**
     * Verifica si una request debe ser bloqueada por tracking.
     */
    fun shouldBlockRequest(url: String): Boolean {
        if (!initialized) initializeDefaultPatterns()
        
        // Verificar dominios de trackers
        for (pattern in blockedTrackerPatterns.values) {
            if (pattern.matcher(url).find()) {
                Log.d(tag, "Bloqueado tracker: $url")
                return true
            }
        }
        return false
    }

    /**
     * Limpia parámetros de tracking de una URL (UTM, fbclid, etc.).
     */
    fun cleanTrackingParams(url: String): String {
        return try {
            val uri = android.net.Uri.parse(url)
            val builder = uri.buildUpon()
            val queryParams = uri.queryParameterNames
            
            for (param in queryParams) {
                if (utmParams.contains(param.toLowerCase()) || isTrackingParam(param)) {
                    // No agregar este parámetro
                } else {
                    uri.getQueryParameter(param)?.let { value ->
                        builder.appendQueryParameter(param, value)
                    }
                }
            }
            builder.build().toString()
        } catch (e: Exception) {
            url
        }
    }

    private fun isTrackingParam(param: String): Boolean {
        val lower = param.toLowerCase()
        return lower.contains("track") || lower.contains("click") || 
               lower.contains("affiliate") || lower.contains("ref_") ||
               lower.matches(".*[._-]id$".toRegex())
    }

    /**
     * Genera JavaScript para bloquear APIs de fingerprinting en el WebView.
     */
    fun generateAntiFingerprintScript(): String {
        return """
            (function() {
                'use strict';
                
                // Bloquear Canvas Fingerprinting
                const originalToDataURL = HTMLCanvasElement.prototype.toDataURL;
                HTMLCanvasElement.prototype.toDataURL = function(type) {
                    if (arguments.length === 0 || type === 'image/png') {
                        const ctx = this.getContext('2d');
                        if (ctx) {
                            // Añadir ruido aleatorio
                            const noise = Math.random() * 0.0001;
                            ctx.fillStyle = 'rgba(0,0,0,' + noise + ')';
                            ctx.fillRect(0, 0, 1, 1);
                        }
                    }
                    return originalToDataURL.apply(this, arguments);
                };
                
                // Bloquear getClientRects fingerprinting
                const originalGetClientRects = Element.prototype.getClientRects;
                Element.prototype.getClientRects = function() {
                    const rects = originalGetClientRects.apply(this, arguments);
                    // Redondear para reducir entropía
                    return Array.from(rects).map(r => ({
                        ...r,
                        x: Math.round(r.x * 100) / 100,
                        y: Math.round(r.y * 100) / 100,
                        width: Math.round(r.width * 100) / 100,
                        height: Math.round(r.height * 100) / 100,
                        top: Math.round(r.top * 100) / 100,
                        right: Math.round(r.right * 100) / 100,
                        bottom: Math.round(r.bottom * 100) / 100,
                        left: Math.round(r.left * 100) / 100
                    }));
                };
                
                // Reducir entropía de navigator
                if (!navigator.__rhoaias_spoofed) {
                    Object.defineProperty(navigator, 'hardwareConcurrency', {
                        get: () => 4, // Valor común
                        configurable: true
                    });
                    Object.defineProperty(navigator, 'deviceMemory', {
                        get: () => 4, // Valor común
                        configurable: true
                    });
                    navigator.__rhoaias_spoofed = true;
                }
                
                // Bloquear Battery API
                if (navigator.getBattery) {
                    navigator.getBattery = () => Promise.resolve({
                        charging: true,
                        chargingTime: 0,
                        dischargingTime: Infinity,
                        level: 1
                    });
                }
                
                // Bloquear WebRTC IP leak
                window.RTCPeerConnection = undefined;
                window.webkitRTCPeerConnection = undefined;
                window.mozRTCPeerConnection = undefined;
                
                // Bloquear AudioContext fingerprinting
                const OriginalAudioContext = window.AudioContext || window.webkitAudioContext;
                if (OriginalAudioContext) {
                    window.AudioContext = function() {
                        const ctx = new OriginalAudioContext();
                        const originalCreateAnalyser = ctx.createAnalyser;
                        ctx.createAnalyser = () => {
                            const analyser = originalCreateAnalyser.call(ctx);
                            const originalGetFloatFrequencyData = analyser.getFloatFrequencyData;
                            analyser.getFloatFrequencyData = (array) => {
                                originalGetFloatFrequencyData.call(analyser, array);
                                // Añadir ruido
                                for (let i = 0; i < array.length; i++) {
                                    array[i] += (Math.random() - 0.5) * 0.001;
                                }
                            };
                            return analyser;
                        };
                        return ctx;
                    };
                    window.AudioContext.prototype = OriginalAudioContext.prototype;
                }
                
            })();
        """.trimIndent()
    }

    /**
     * Verifica si un origen está permitido para APIs sensibles.
     */
    fun isOriginAllowed(origin: String): Boolean {
        // Lista blanca de orígenes confiables
        val allowedOrigins = setOf(
            "https://accounts.google.com",
            "https://github.com",
            "https://stackoverflow.com",
        )
        return allowedOrigins.contains(origin)
    }

    /**
     * Obtiene headers de privacidad para requests.
     */
    fun getPrivacyHeaders(): Map<String, String> {
        return mapOf(
            "DNT" to "1", // Do Not Track
            "Sec-GPC" to "1", // Global Privacy Control
            "X-Do-Not-Track" to "1",
        )
    }
}