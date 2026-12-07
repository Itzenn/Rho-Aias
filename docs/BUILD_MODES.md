# Modos de Compilación — Guía Detallada

Rho Aias soporta **tres modos de compilación** mutuamente excluyentes. Cada modo genera un APK con arquitectura y comportamiento distinto.

---

## Tabla Comparativa Rápida

| Característica | ONLINE | HÍBRIDO | OFFLINE |
|----------------|--------|---------|---------|
| **Tamaño APK** | 3–5 MB | 5–15 MB | 8–25 MB |
| **Internet requerida** | Siempre | Solo APIs | Nunca |
| **Assets en APK** | No | UI base (shell) | Todo (web completa) |
| **Carga inicial** | Red | Local (instantáneo) | Local (instantáneo) |
| **Navegación** | WebView normal | Local + fetch remoto | WebView file:// |
| **Actualizaciones** | Server-side | Shell: rebuild; API: server | Rebuild completo |
| **Service Worker** | Opcional | Recomendado | Obligatorio |
| **Caso de uso ideal** | PWA, Dashboard, Web ya hosteada | App con login + UI pesada | Docs, Catálogos, Offline-first |

---

## Modo ONLINE — Wrapper WebView Puro

### Configuración
```kotlin
AppConfig(
    buildMode = BuildMode.ONLINE,
    startUrl = "https://miapp.com",
    webViewSettings = WebViewSettingsConfig(
        useCache = true,
        allowMixedContent = false,
        // ...
    )
)
```

### Comportamiento
1. `MainActivity` → `WebViewEngine.loadStartUrl()` → `webView.loadUrl(startUrl)`
2. **Ningún asset** en `assets/offline/`
3. `AndroidManifest.xml` sin `<uses-permission android:name="android.permission.INTERNET">` (ya incluido por defecto)
4. `WebViewClient.shouldOverrideUrlLoading()` maneja todos los enlaces

### Ventajas
- **APK mínimo** (~3 MB)
- **Siempre actualizado** — cambia el servidor, la app refleja cambios
- **Sin rebuild** para cambios de contenido

### Limitaciones
- **Requiere internet** siempre
- **Primera carga lenta** (descarga HTML/CSS/JS)
- **No funciona en avión/metro/sin cobertura**

### Optimizaciones recomendadas
```kotlin
webViewSettings = WebViewSettingsConfig(
    useCache = true,                    // Cache HTTP agresivo
    appCacheEnabled = true,             // HTML5 AppCache
    loadsImagesAutomatically = true,    // Imágenes auto
    blockNetworkImages = false,         // No bloquear
    allowMixedContent = false,          // Solo HTTPS
    safeBrowsingEnabled = true,         // Google Safe Browsing
)
```

### Service Worker (Opcional pero recomendado)
En tu web, registra un SW para cache offline básico:
```js
// sw.js
self.addEventListener('install', e => {
  e.waitUntil(caches.open('v1').then(c => c.addAll([
    '/', '/index.html', '/styles.css', '/app.js'
  ])));
});
self.addEventListener('fetch', e => {
  e.respondWith(caches.match(e.request).then(r => r || fetch(e.request)));
});
```

---

## Modo OFFLINE — Web Completa Embebida

### Configuración
```kotlin
AppConfig(
    buildMode = BuildMode.OFFLINE,
    startUrl = "https://miapp.com", // Fallback si falla local
    offlineAssetsPath = "dist/",     // Tu build: Vite/Webpack/Next export
    webViewSettings = WebViewSettingsConfig(
        useCache = false,             // No cache HTTP
        allowMixedContent = true,     // file:// permite todo
        // ...
    )
)
```

### Preparar Assets (ZIP)
Tu build web debe generar un ZIP con esta estructura:
```
dist.zip
├── index.html          # Entry point (REQUERIDO)
├── assets/
│   ├── index-abc123.js
│   ├── index-def456.css
│   └── vendor-789xyz.js
├── images/
│   ├── logo.png
│   └── bg.jpg
├── fonts/
│   └── inter.woff2
└── manifest.json       # PWA manifest (opcional)
```

### Comportamiento
1. `TemplateProcessor` extrae ZIP → `app/src/main/assets/offline/`
2. `WebViewEngine.loadStartUrl()` detecta `OFFLINE` → `file:///android_asset/offline/index.html`
3. `WebViewClient.shouldInterceptRequest()` + `CorsBypass` inyecta headers CORS para assets locales
4. **Ninguna request de red** para recursos estáticos

### Ventajas
- **100% offline** — funciona en avión, búnker, espacio
- **Carga instantánea** — assets en flash storage
- **Sin dependencia de servidor** — app autónoma

### Limitaciones
- **APK más grande** (assets embebidos)
- **Actualizaciones = Rebuild** + reinstalar
- **Datos dinámicos requieren API** (usa `fetch` a URL remota → modo híbrido real)

### Optimizaciones de Build Web
```js
// vite.config.js / webpack.config.js
export default {
  build: {
    minify: 'terser',
    terserOptions: {
      compress: { drop_console: true, drop_debugger: true },
      mangle: true,
    },
    cssCodeSplit: false,           // Un solo CSS
    rollupOptions: {
      output: {
        manualChunks: undefined,   // Un solo JS
      },
    },
    assetsInlineLimit: 4096,       // Inline < 4KB (base64)
  },
}
```

### Service Worker OFFLINE (Obligatorio)
```js
// sw-offline.js — Precache TODO
self.addEventListener('install', e => {
  e.waitUntil(caches.open('offline-v1').then(c => c.addAll([
    '/', '/index.html',
    '/assets/index.js', '/assets/index.css',
    '/images/logo.png', '/fonts/inter.woff2'
  ])));
});
self.addEventListener('fetch', e => {
  e.respondWith(caches.match(e.request).then(r => r || Promise.reject('offline')));
});
```

---

## Modo HÍBRIDO — Lo Mejor de Ambos Mundos

### Configuración
```kotlin
AppConfig(
    buildMode = BuildMode.HYBRID,
    startUrl = "https://api.miapp.com",      // Backend APIs
    offlineAssetsPath = "dist/",             // UI Shell (HTML/CSS/JS base)
    webViewSettings = WebViewSettingsConfig(
        allowMixedContent = true,            // HTTPS APIs + file:// UI
        useCache = true,                     // Cache API responses
        // ...
    )
)
```

### Arquitectura
```
┌─────────────────────────────────────────────────────────────┐
│                      APK HÍBRIDO                             │
│  ┌─────────────────────────────────────────────────────┐   │
│  │                  ASSETS LOCAL (offline/)             │   │
│  │  index.html  →  Shell: Header, Nav, Layout, Router  │   │
│  │  app.js      →  Router, State, UI Components        │   │
│  │  styles.css  →  Design System, Theme                │   │
│  └─────────────────────────────────────────────────────┘   │
│                           │                                 │
│              fetch() / XMLHttpRequest                       │
│                           ▼                                 │
│  ┌─────────────────────────────────────────────────────┐   │
│  │                  API REMOTA (HTTPS)                  │   │
│  │  /api/user      →  Perfil, auth, preferencias       │   │
│  │  /api/data      →  Contenido dinámico, listings     │   │
│  │  /api/sync      →  Offline queue, background sync   │   │
│  └─────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────┘
```

### Flujo de Navegación
1. **App start** → Carga `file:///android_asset/offline/index.html` (instantáneo)
2. **Router local** maneja rutas `/home`, `/settings`, `/profile` → swap components sin red
3. **Datos** → `fetch('/api/data')` → `WebViewClient.shouldInterceptRequest()` pasa normal (CORS del servidor)
4. **Offline queue** → Si `navigator.onLine === false`, guarda en IndexedDB → sync al reconectar

### Ventajas
- **Time-to-interactive < 200ms** (shell local)
- **Datos frescos** (API remota)
- **Funciona offline parcial** (navegación + cache)
- **Updates de UI = Rebuild; Updates de datos = Server**

### Implementación Recomendada (Vite + React/Vue/Svelte)
```js
// src/main.tsx — Entry point híbrido
import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import { createPinia } from 'pinia'

// Detectar modo híbrido
const isHybrid = window.RhoAias?.getBuildMode() === 'HYBRID'

const app = createApp(App)
app.use(router)
app.use(createPinia())

// Interceptor para API calls
if (isHybrid) {
  const originalFetch = window.fetch
  window.fetch = async (url, opts) => {
    if (url.startsWith('/api/')) {
      url = `https://api.miapp.com${url}` // Proxy a backend real
    }
    return originalFetch(url, opts)
  }
}

app.mount('#app')
```

### Service Worker Híbrido (Stale-While-Revalidate)
```js
// sw-hybrid.js
const STATIC_CACHE = 'shell-v1'
const API_CACHE = 'api-v1'

self.addEventListener('install', e => {
  e.waitUntil(caches.open(STATIC_CACHE).then(c => c.addAll([
    '/', '/index.html', '/assets/app.js', '/assets/app.css'
  ])))
})

self.addEventListener('fetch', e => {
  const url = new URL(e.request.url)
  
  // API calls: network-first, fallback cache
  if (url.pathname.startsWith('/api/')) {
    e.respondWith(
      fetch(e.request).then(r => {
        const clone = r.clone()
        caches.open(API_CACHE).then(c => c.put(e.request, clone))
        return r
      }).catch(() => caches.match(e.request))
    )
    return
  }
  
  // Static: cache-first
  e.respondWith(
    caches.match(e.request).then(r => r || fetch(e.request))
  )
})
```

---

## Migración Entre Modos

| Desde → Hacia | Qué cambia |
|---------------|------------|
| ONLINE → HÍBRIDO | Añadir `offlineAssetsPath`, rebuild |
| HÍBRIDO → OFFLINE | Cambiar `buildMode`, quitar API calls o mockear |
| OFFLINE → ONLINE | Quitar assets, `startUrl` = URL prod |

**Tip:** Mantén tu web en un repo separado con branches `online`, `hybrid`, `offline` que compartan código base via monorepo o npm package.

---

## Debugging por Modo

```kotlin
// En WebViewEngine.kt — Logs por modo
when (settings.buildMode) {
    BuildMode.ONLINE -> Log.d(tag, "🌐 MODO ONLINE: ${settings.startUrl}")
    BuildMode.OFFLINE -> Log.d(tag, "💾 MODO OFFLINE: file:///android_asset/offline/")
    BuildMode.HYBRID -> Log.d(tag, "🔀 MODO HÍBRIDO: shell local + API ${settings.startUrl}")
}
```

### Chrome DevTools
```
chrome://inspect/#devices
→ Tu dispositivo → Tu app → inspect
→ Console / Network / Application tabs
```

### Logs Útiles
```bash
adb logcat -s WebViewEngine:D AdBlocker:D PrivacyGuard:D CorsBypass:D
```

---

## Checklist Pre-Release por Modo

### ONLINE ✅
- [ ] `startUrl` HTTPS con certificado válido
- [ ] `allowMixedContent = false`
- [ ] `safeBrowsingEnabled = true`
- [ ] Service Worker registrado en web
- [ ] PWA manifest con icons 192/512

### HÍBRIDO ✅
- [ ] Shell carga < 200ms (medir en `webViewEngine.onPageFinished`)
- [ ] API endpoints CORS configurados (`Access-Control-Allow-Origin: *` o tu dominio)
- [ ] Offline queue en IndexedDB funcionando
- [ ] Background sync registrado (`navigator.serviceWorker.ready.sync.register('sync-data')`)

### OFFLINE ✅
- [ ] ZIP assets < 20 MB (gzip ya aplicado en APK)
- [ ] `index.html` en raíz del ZIP
- [ ] Service Worker precachea TODO
- [ ] Fallback `startUrl` apunta a versión web online (opcional)
- [ ] Test en modo avión completo