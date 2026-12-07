# Modelo de Seguridad y Privacidad — Rho Aias

## Resumen Ejecutivo

Rho Aias implementa **defensa en profundidad** para WebView: bloqueo en capa de red (AdBlocker), inyección JS en capa de renderer (PrivacyGuard), gestión de cookies SameSite (CookieManager), y bypass CORS controlado (CorsBypass). Todo configurable granularmente desde el Studio.

---

## Arquitectura de Seguridad

```
┌─────────────────────────────────────────────────────────────────┐
│                    WEBVIEW RUNTIME                              │
│  ┌───────────────────────────────────────────────────────────┐  │
│  │                  JAVA/KOTLIN LAYER                         │  │
│  │  WebViewClient.shouldInterceptRequest()                    │  │
│  │       │                                                    │  │
│  │       ├─► AdBlocker.shouldBlock(url)          → Block/Allow│  │
│  │       ├─► PrivacyGuard.shouldBlockRequest(url) → Block/Allow│  │
│  │       ├─► CorsBypass.shouldBypass(url, mode)  → Headers    │  │
│  │       └─► CookieManager (System + Custom)                 │  │
│  └───────────────────────────────────────────────────────────┘  │
│                            │                                    │
│                            ▼                                    │
│  ┌───────────────────────────────────────────────────────────┐  │
│  │                  JAVASCRIPT LAYER (Injected)              │  │
│  │  PrivacyGuard.generateAntiFingerprintScript()             │  │
│  │       ├─► Canvas toDataURL noise                          │  │
│  │       ├─► getClientRects rounding                         │  │
│  │       ├─► navigator spoofing (hwConcurrency, deviceMemory)│  │
│  │       ├─► AudioContext noise                              │  │
│  │       ├─► RTCPeerConnection undefined                     │  │
│  │       ├─► Battery API mock                                │  │
│  │       └─► WebRTC IP leak prevention                       │  │
│  │                                                             │  │
│  │  AdBlocker.generateHidingCSS()                            │  │
│  │       └─► ##selector { display:none!important }           │  │
│  │                                                             │  │
│  │  Post-load scripts (force dark, block selection, etc.)    │  │
│  └───────────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────┘
```

---

## 1. AdBlocker — Capa de Red

### Listas Embebidas (Basadas en EasyList/EasyPrivacy)
```kotlin
// ~80 dominios + selectores CSS
defaultBlockLists = listOf(
    // Redes publicitarias
    "||doubleclick.net^", "||googlesyndication.com^", "||googleadservices.com^",
    "||adsense.com^", "||adwords.com^", "||amazon-adsystem.com^",
    "||adnxs.com^", "||rubiconproject.com^", "||pubmatic.com^",
    // Trackers
    "||facebook.net/tr^", "||google-analytics.com/collect^",
    "||googletagmanager.com/gtm^", "||connect.facebook.net^",
    // Fingerprinting
    "||fingerprintjs.com^", "||clientjs.org^",
    // Video ads
    "||ima3ads.googleapis.com^", "||pubads.g.doubleclick.net^",
)
```

### Conversión Regla → Regex
| Regla Adblock | Regex Java Generado |
|---------------|---------------------|
| `||example.com^` | `https?://([^/]*\.)?example\.com[^a-zA-Z0-9_.-]` |
| `||example.com/path^` | `https?://([^/]*\.)?example\.com/path[^a-zA-Z0-9_.-]` |
| `##.banner` | CSS injection (no regex) |
| `@@||allow.com^` | Excepción (allowlist) |

### Element Hiding (CSS Injection)
```javascript
// Inyectado via WebView.evaluateJavascript()
var style = document.createElement('style');
style.id = 'adblock-hiding';
style.textContent = `
  .banner { display: none !important; visibility: hidden !important; }
  #ad-sidebar { display: none !important; }
  [class*="ad-"] { display: none !important; }
`;
document.head.appendChild(style);
```

### Configuración Granular (Studio → SecurityConfig)
```kotlin
SecurityConfig(
    blockBanners = true,           // ||*banner*
    blockPopups = true,            // window.open, target=_blank
    blockPopunders = true,         // popunder scripts
    blockNativeAds = true,         // ##.native-ad, ##.sponsored
    blockVideoAds = true,          // VAST, VPAID, IMA SDK domains
    blockTrackingCookies = true,   // 3rd party cookie domains
    blockRedirectTracking = true,  // click tracking redirects
    blockTrackingPixels = true,    // 1x1 img beacons
    blockFingerprinting = true,    // JS injection (ver PrivacyGuard)
    blockAnalyticsScripts = true,  // GA, Mixpanel, Hotjar, etc.
    blockSocialWidgets = true,     // FB Like, Twitter, LinkedIn buttons
    blockUrlTrackers = true,       // UTM, fbclid, gclid cleaning
    blockSupercookies = true,      // localStorage tracking keys
    blockLocalStorage = false,     // Nuclear option
)
```

---

## 2. PrivacyGuard — Capa de Renderer (JS Injection)

### Anti-Fingerprinting Script (Inyectado en `onPageFinished`)

#### Canvas Fingerprinting
```javascript
const originalToDataURL = HTMLCanvasElement.prototype.toDataURL;
HTMLCanvasElement.prototype.toDataURL = function(type) {
    if (!type || type === 'image/png') {
        const ctx = this.getContext('2d');
        if (ctx) {
            // Ruido aleatorio imperceptible (0.01% opacity)
            const noise = Math.random() * 0.0001;
            ctx.fillStyle = 'rgba(0,0,0,' + noise + ')';
            ctx.fillRect(0, 0, 1, 1);
        }
    }
    return originalToDataURL.apply(this, arguments);
};
```

#### getClientRects Rounding
```javascript
const originalGetClientRects = Element.prototype.getClientRects;
Element.prototype.getClientRects = function() {
    const rects = originalGetClientRects.apply(this, arguments);
    return Array.from(rects).map(r => ({
        ...r,
        x: Math.round(r.x * 100) / 100,      // 2 decimales
        y: Math.round(r.y * 100) / 100,
        width: Math.round(r.width * 100) / 100,
        height: Math.round(r.height * 100) / 100,
    }));
};
```

#### Navigator Spoofing (Valores Comunes)
```javascript
Object.defineProperty(navigator, 'hardwareConcurrency', { get: () => 4 });
Object.defineProperty(navigator, 'deviceMemory', { get: () => 4 });
// 4 cores, 4GB RAM = percentil 50-60, máxima entropía común
```

#### AudioContext Noise
```javascript
const OriginalAudioContext = window.AudioContext || window.webkitAudioContext;
window.AudioContext = function() {
    const ctx = new OriginalAudioContext();
    const originalCreateAnalyser = ctx.createAnalyser;
    ctx.createAnalyser = () => {
        const analyser = originalCreateAnalyser.call(ctx);
        const originalGetFloatFrequencyData = analyser.getFloatFrequencyData;
        analyser.getFloatFrequencyData = (array) => {
            originalGetFloatFrequencyData.call(analyser, array);
            for (let i = 0; i < array.length; i++) {
                array[i] += (Math.random() - 0.5) * 0.001; // Ruido -0.05dB a +0.05dB
            }
        };
        return analyser;
    };
    return ctx;
};
```

#### WebRTC IP Leak Prevention
```javascript
window.RTCPeerConnection = undefined;
window.webkitRTCPeerConnection = undefined;
window.mozRTCPeerConnection = undefined;
```

#### Battery API Mock
```javascript
navigator.getBattery = () => Promise.resolve({
    charging: true,
    chargingTime: 0,
    dischargingTime: Infinity,
    level: 1  // 100% siempre
});
```

### URL Tracking Cleaner (PrivacyGuard.cleanTrackingParams)
```kotlin
// Parámetros eliminados automáticamente de TODAS las URLs
val utmParams = setOf(
    "utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content",
    "fbclid", "gclid", "msclkid", "ttclid", "li_fat_id",
    "_hsenc", "_hsmi", "mc_cid", "mc_eid",
    "ref", "referrer", "source", "medium", "campaign"
)
// + detección heurística: *track*, *click*, *affiliate*, *ref_*, *_id
```

### Headers de Privacidad (PrivacyGuard.getPrivacyHeaders)
```http
DNT: 1
Sec-GPC: 1
X-Do-Not-Track: 1
```

---

## 3. CookieManager — Gestión Avanzada

### SameSite Policy
```kotlin
// Configurable por build
val sameSite = when {
    settings.allowThirdPartyCookies -> "None"  // Requiere Secure
    settings.forceStrictSameSite -> "Strict"
    else -> "Lax"  // Default moderno
}
```

### Third-Party Cookies (Default: BLOQUEADAS)
```kotlin
// API 21+
CookieManager.getInstance().setAcceptThirdPartyCookies(webView, false)
// Solo habilita si: allowThirdPartyCookies = true EN Studio
```

### Persistencia (CookiePersister)
```kotlin
// SharedPreferences "rho_aias_cookies"
// Key: "all_cookies" = string plano "name=value; Domain=.x; Path=/; Secure; HttpOnly; SameSite=Lax"
// Sync: cada 30s + onPageFinished + onDestroy
```

### "Sesión Nueva" (Clear on Launch)
```kotlin
// Si clearCookiesOnNewSession = true
override fun onCreate() {
    if (settings.clearCookiesOnNewSession) {
        cookieManager.removeAllCookies()
        cookiePersister.clearAll()
    }
}
```

---

## 4. CorsBypass — Offline/Híbrido Seguro

### Cuándo Activa
| Modo | shouldBypass() |
|------|----------------|
| ONLINE | `false` (nunca) |
| OFFLINE | `url.startsWith("file:///android_asset/")` |
| HYBRID | `url.startsWith("file:///android_asset/")` |

### Headers Inyectados
```http
Access-Control-Allow-Origin: *
Access-Control-Allow-Methods: GET, POST, OPTIONS
Access-Control-Allow-Headers: Content-Type, Authorization, X-Requested-With
Access-Control-Allow-Credentials: true
Cache-Control: public, max-age=31536000
```

### Anti-Fingerprint Headers (Todas las requests)
```http
Sec-CH-UA: "Chromium";v="120", "Not(A:Brand";v="24", "Google Chrome";v="120"
Sec-CH-UA-Mobile: ?0
Sec-CH-UA-Platform: "Android"
Sec-Fetch-Dest: document
Sec-Fetch-Mode: navigate
Sec-Fetch-Site: none
Sec-Fetch-User: ?1
Upgrade-Insecure-Requests: 1
Accept: text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,image/apng,*/*;q=0.8
Accept-Language: es-ES,es;q=0.9,en;q=0.8
Accept-Encoding: gzip, deflate, br
```

---

## 5. Configuración Granular en Studio

### Pestaña Seguridad → Ad-Blocker
| Toggle | Qué bloquea | Impacto |
|--------|-------------|---------|
| Banners | `||*banner*`, `##.banner`, `##[id*="banner"]` | Alto |
| Pop-ups | `window.open`, `target="_blank"` intercept | Medio |
| Pop-unders | Scripts `blur()` + `focus()` tricks | Bajo |
| Native Ads | `##.native-ad`, `##.sponsored`, `##[data-ad]` | Medio |
| Video Ads | IMA SDK, VAST, VPAID domains | Alto (si usa video) |

### Pestaña Seguridad → Anti-Tracking
| Toggle | Qué bloquea | Impacto |
|--------|-------------|---------|
| Cookies Tracking | 3rd party cookie domains | Alto |
| Redirect Tracking | Click tracking (t.co, bit.ly, etc.) | Medio |
| Tracking Pixels | 1x1 img beacons | Alto |
| Fingerprinting | **JS Injection completo** | Crítico |
| Analytics Scripts | GA, GTM, Mixpanel, Hotjar, Amplitude | Alto |
| Social Widgets | FB Like, Tweet, LinkedIn, ShareThis | Medio |
| URL Trackers | UTM, fbclid, gclid limpieza URL | Alto |
| Supercookies | localStorage keys tracking | Medio |

### Pestaña Seguridad → Cookies
| Toggle | Comportamiento |
|--------|----------------|
| Cookies 3rd Party | `setAcceptThirdPartyCookies(webView, true/false)` |
| Persistir Cookies | `CookiePersister` cada 30s + shutdown |
| Sesión Nueva | Borra TODO al `onCreate()` |
| IndexedDB | `window.indexedDB = undefined` si false |
| WebSQL | `window.openDatabase = undefined` (legacy) |

---

## 6. Qué NO Bloquea (Limitaciones Conocidas)

| Categoría | Por qué | Mitigación |
|-----------|---------|------------|
| **First-party analytics** | Mismo dominio que la web | Configurar `customAllowLists` |
| **Server-side tracking** | Ocurre en backend, no cliente | No mitigable desde cliente |
| **Fingerprinting avanzado (TLS, timing)** | Requiere control de red/OS | Usar VPN/Tor externo |
| **CSS exfiltration** | `background: url(/leak?data=...)` | CSP en servidor web |
| **Service Worker tracking** | SW puede trackear offline | `blockSupercookies` limpia caches |
| **Web App Manifest tracking** | `scope`, `start_url` params | Revisar manifest manualmente |

---

## 7. Testing de Seguridad

### Verificar AdBlocker
```bash
# En dispositivo con app generada
adb logcat -s AdBlocker:D
# Debe mostrar: "Bloqueado: https://pagead2.googlesyndication.com/..."
```

### Verificar PrivacyGuard
```javascript
// En chrome://inspect Console
console.log('Canvas noise:', document.createElement('canvas').toDataURL().slice(-10));
console.log('Navigator hw:', navigator.hardwareConcurrency);
console.log('RTCPeerConnection:', window.RTCPeerConnection);
```

### Verificar Cookie SameSite
```javascript
// En Console
document.cookie.split('; ').forEach(c => console.log(c));
```

### Verificar URL Cleaning
```kotlin
// Test unitario
val dirty = "https://site.com/page?utm_source=fb&fbclid=123&real=value"
val clean = privacyGuard.cleanTrackingParams(dirty)
// Debe ser: "https://site.com/page?real=value"
```

---

## 8. Cumplimiento Normativo

| Regulación | Soporte | Nota |
|------------|---------|------|
| **GDPR (UE)** | Parcial | Cookie consent UI no incluida; "Sesión Nueva" = derecho al olvido básico |
| **CCPA (CA)** | Parcial | "Do Not Sell" → `DNT: 1`, `Sec-GPC: 1` headers |
| **LGPD (BR)** | Parcial | Similar a GDPR |
| **ePrivacy** | Parcial | Cookies 3rd party off by default |
| **COPPA (US)** | No | No hay verificación de edad |

**Para cumplimiento total:** Añade pantalla de consentimiento en tu web (OneTrust, Cookiebot, custom) que llame a `RhoAias.enableThirdPartyCookies(true)` tras consentimiento.

---

## 9. Referencias y Listas Utilizadas

- **EasyList:** https://easylist.to/
- **EasyPrivacy:** https://easylist.to/easylist/easyprivacy.txt
- **uBlock Origin filters:** https://github.com/uBlockOrigin/uAssets
- **Privacy Badger:** https://privacybadger.org/
- **Canvas Fingerprinting:** https://browserleaks.com/canvas
- **AudioContext Fingerprinting:** https://github.com/fingerprintjs/fingerprintjs
- **WebRTC Leak:** https://browserleaks.com/webrtc
- **Battery API:** https://developer.mozilla.org/en-US/docs/Web/API/Battery_Status_API