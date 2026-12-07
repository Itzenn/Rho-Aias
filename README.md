# Rho Aias Studio — WebView App Builder

> **Genera APKs WebView optimizados en 3 modos: Online, Offline e Híbrido.**
> Basado en la ingeniería inversa de apps ultra-ligeras (~2.8 MB) que usan WebView nativo sin frameworks pesados.

---

## 🎯 ¿Qué es Rho Aias?

**Rho Aias** es un "Estudio de Aplicaciones" (Builder) que permite crear apps Android que empaquetan sitios web. A diferencia de Capacitor, Cordova, Ionic o Flutter Web, **no empaqueta runtimes pesados** — usa el `WebView` del sistema Android (actualizable vía Play Store) y solo incluye el código nativo mínimo necesario.

### Tamaños típicos de APK generados:

| Modo | Tamaño estimado | Caso de uso |
|------|-----------------|-------------|
| **Online** | 3–5 MB | Web 100% remota, requiere internet |
| **Híbrido** | 5–15 MB | UI base local + APIs remotas |
| **Offline** | 8–25 MB | Funciona 100% sin conexión |

> **Referencia real:** Analizamos `Miruro-successful.apk` (2.8 MB) — un wrapper WebView puro para `miruro.cx` con ofuscación agresiva, solo AndroidX esencial y `minSdk 21`.

---

## 🏗️ Arquitectura del Proyecto

```
Rho-Aias/
├── studio-app/                 # La APP "Studio" (generadora de APKs)
│   └── app/                    # Compose UI + Lógica de build
│       ├── domain/
│       │   ├── model/          # AppConfig (configuración completa)
│       │   └── build/          # TemplateProcessor + ApkBuilder
│       ├── data/local/         # Room DB (AppConfigDao)
│       └── ui/                 # StudioScreen (6 tabs), ViewModel
│
├── webview-template/           # Template del APK generado
│   └── app/
│       ├── security/           # AdBlocker, PrivacyGuard, CookieManager, CorsBypass
│       ├── storage/            # CookiePersister, WebStorageManager
│       ├── permissions/        # PermissionHandler
│       ├── ui/                 # ToolbarController, FullscreenManager, ContextMenuHandler
│       ├── config/             # WebViewSettings (Parcelable + Serializable)
│       └── MainActivity + WebViewEngine (corazón del runtime)
│
├── docs/                       # Documentación técnica
└── .github/workflows/          # CI/CD para builds automáticos
```

---

## ⚡ Inicio Rápido

### Requisitos
- **Android Studio** Koala+ (AGP 8.5, Kotlin 2.0)
- **JDK 17**
- **Gradle 8.5+** (incluido via wrapper)

### Compilar el Studio (la app generadora)
```bash
cd Rho-Aias
./gradlew :studio-app:assembleDebug
```
Genera `studio-app/build/outputs/apk/debug/studio-app-debug.apk` — instálalo en tu dispositivo para usar la interfaz gráfica.

### Compilar el Template (verificación)
```bash
./gradlew :webview-template:assembleRelease
```
Genera el APK base (~3-5 MB) para probar el runtime.

---

## 🖥️ Usando el Studio (Interfaz Gráfica)

1. **Instala** el APK del Studio en tu Android
2. **Abre la app** → verás 7 pestañas:

| Pestaña | Qué configuras |
|---------|----------------|
| **General** | Nombre, Package ID, Version, Modo (Online/Offline/Híbrido), URL, minSdk/targetSdk |
| **Permisos** | 15 permisos granulares (Cámara, Micrófono, Ubicación, Bluetooth, Wi-Fi, Overlay, Notificaciones, etc.) |
| **WebView** | JS, DOM Storage, IndexedDB, Zoom, User Agent, Modo Oscuro, SSL, Cache, etc. |
| **Seguridad** | Ad-Blocker (banners, popups, video), Privacy Guard (fingerprinting, tracking, UTM), Cookies |
| **UI/UX** | Toolbar (botones, colores), Menú contextual, Scroll, Historial, Teclado, Launch Mode |
| **Media** | Auto-play, Background playback, Lock screen controls, Android Auto, ABIs (arm64/v7a/x86) |
| **Firmado** | Keystore, passwords, alias para release |

3. **Opcional (Offline/Híbrido):** Toca "Seleccionar ZIP de Assets" para subir tu `dist/` web (index.html + assets)
4. **Pulsa "Compilar APK"** → espera 2-5 min → APK listo en `Downloads/RhoAias/`

---

## 🔧 Modos de Compilación — Detalle Técnico

### Modo ONLINE (Wrapper puro)
```kotlin
buildMode = BuildMode.ONLINE
startUrl = "https://miweb.com"
```
- `WebView.loadUrl(startUrl)` directo
- **Sin assets/** en el APK
- `AndroidManifest.xml` minimalista
- Ideal para: PWAs, webs ya hosteadas, dashboards

### Modo OFFLINE (Totalmente embebido)
```kotlin
buildMode = BuildMode.OFFLINE
offlineAssetsPath = "dist/" // Tu build de Vite/Webpack/Next export
```
- Assets copiados a `app/src/main/assets/offline/`
- `WebView.loadUrl("file:///android_asset/offline/index.html")`
- **Service Worker recomendado** en tu web para cache dinámico
- Ideal para: Docs, catálogos, apps internas sin internet

### Modo HÍBRIDO (Lo mejor de ambos)
```kotlin
buildMode = BuildMode.HYBRID
startUrl = "https://api.miweb.com" // APIs
offlineAssetsPath = "dist/"        // UI base
```
- UI/Shell carga desde `assets/offline/` (rápido, offline-first)
- `fetch()` / `XMLHttpRequest` van a APIs remotas
- `WebViewSettings.allowMixedContent = true` para HTTPS→HTTP si necesario
- Ideal para: Apps con login, datos dinámicos, pero UI pesada local

---

## 🛡️ Seguridad y Privacidad — Motor Completo

### AdBlocker (`AdBlocker.kt`)
- Listas estilo **EasyList/EasyPrivacy** embebidas + personalizadas
- Convierte reglas `||dominio^`, `##selector`, `@@excepción` → Regex Java
- Inyecta CSS `display:none!important` para element hiding
- Soporta actualización remota de listas

### PrivacyGuard (`PrivacyGuard.kt`)
- **Bloqueo de trackers:** 80+ dominios (GA, FB Pixel, Hotjar, Mixpanel, etc.)
- **Anti-fingerprinting JS inyectado:**
  - Canvas `toDataURL` → ruido aleatorio
  - `getClientRects` → redondeo coordenadas
  - `navigator.hardwareConcurrency/deviceMemory` → spoof a valores comunes
  - `AudioContext` → ruido en FFT
  - `RTCPeerConnection` → `undefined` (evita WebRTC IP leak)
  - Battery API → mock `level: 1`
- **Limpieza URL:** Elimina `utm_*`, `fbclid`, `gclid`, `ref`, etc. automáticamente
- **Headers privacidad:** `DNT: 1`, `Sec-GPC: 1`

### CookieManager (`CookieManager.kt`)
- `SameSite` configurable (Lax/Strict/None)
- Third-party cookies **deshabilitadas por defecto**
- Persistencia opcional en `SharedPreferences` (`CookiePersister`)
- "Sesión Nueva" → borra todo al iniciar

### CorsBypass (`CorsBypass.kt`)
- Modo Offline/Híbrido: intercepta `file:///android_asset/*` → inyecta headers `Access-Control-Allow-*`
- Headers anti-fingerprinting realistas (`Sec-CH-UA`, `Sec-Fetch-*`, etc.)

---

## 📦 Estructura del APK Generado (Qué hay dentro)

```
app-release.apk (~3-5 MB Online)
├── classes.dex           ~1.5 MB (minified + shrunk)
├── lib/
│   ├── arm64-v8a/        ~50 KB (solo libscreennative.so si usas)
│   └── armeabi-v7a/      ~50 KB
├── assets/
│   └── config.json       Config serializada (WebViewSettings)
├── res/
│   ├── values/           Strings, colores, temas
│   └── xml/              file_paths, network_security_config
├── resources.arsc        ~200 KB (ofuscado: nombres cortos a/b/c)
└── META-INF/             Firmas + AndroidX versions
```

**Optimizaciones automáticas:**
- `minifyEnabled true` + `shrinkResources true` + R8 full mode
- `abiFilters` solo las seleccionadas (arm64+v7a = 99.5% dispositivos)
- `resourceConfigurations` solo idiomas necesarios
- ProGuard agresivo (ver `proguard-rules.pro`)

---

## 🔨 Personalización Avanzada

### Añadir lista custom de bloqueo
```kotlin
// En AppConfig → SecurityConfig
customBlockLists = listOf(
    "||midominio.com/ads^",
    "##.mi-banner-anuncio"
)
customAllowLists = listOf(
    "@@||misitio.com^"
)
```

### User Agent personalizado
```kotlin
webViewSettings.customUserAgent = "MiApp/1.0 (Android; WebView)"
```

### Deep Links / App Links
```kotlin
deepLinks = listOf(
    DeepLinkConfig(scheme = "https", host = "miweb.com", autoVerify = true),
    DeepLinkConfig(scheme = "miapp", host = "abrir"),
)
```

### Inyectar CSS/JS post-carga
En `WebViewEngine.injectPostLoadScripts()` añade tu código.

---

## 🚀 CI/CD con GitHub Actions

```yaml
# .github/workflows/build.yml
name: Build APKs
on:
  workflow_dispatch:
    inputs:
      config_json:
        description: 'AppConfig JSON'
        required: true
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with: { java-version: '17', distribution: 'temurin' }
      - name: Build
        run: |
          echo "${{ github.event.inputs.config_json }}" > config.json
          ./gradlew :studio-app:assembleRelease \
            -PconfigFile=config.json
      - name: Upload APK
        uses: actions/upload-artifact@v4
        with:
          name: generated-apk
          path: studio-app/app/build/outputs/apk/release/*.apk
```

---

## 📚 Documentación Técnica Adicional

| Archivo | Contenido |
|---------|-----------|
| `docs/ARCHITECTURE.md` | Diagramas de arquitectura, flujo de datos |
| `docs/BUILD_MODES.md` | Comparativa detallada Online/Offline/Híbrido |
| `docs/SECURITY_MODEL.md` | Modelo de amenazas, qué bloquea/qué no |
| `docs/TEMPLATE_GUIDE.md` | Cómo modificar el webview-template |

---

## ❓ Preguntas Frecuentes

**¿Por qué no usar Capacitor/Ionic?**
- Capacitor añade ~15 MB base + plugins + polyfills + Node runtime
- Rho Aias: **3-5 MB** usando `androidx.webkit` (WebView actualizable)
- Sin Node, sin npm, sin bundlers en runtime

**¿Funciona en Android 5.0 (API 21)?**
Sí, `minSdk 21`. `androidx.webkit` backportea APIs modernas. WebView se actualiza vía Play Store.

**¿Puedo usar `localStorage` / `IndexedDB`?**
Sí, habilitado por defecto. Configurable en pestaña Seguridad.

**¿Cómo depuro el WebView generado?**
`chrome://inspect` en desktop → detecta el WebView de tu app en debug.

**¿Soporta notificaciones push (FCM)?**
El template incluye `POST_NOTIFICATIONS` permission. Para FCM añade `FirebaseMessagingService` al template.

---

## 📄 Licencia

MIT License — Úsalo libremente, comercia tus APKs generados sin restricciones.

---

## 🤝 Contribuir

1. Fork → rama `feature/nueva-funcionalidad`
2. Añade tests en `studio-app/src/test` y `webview-template/src/test`
3. PR con descripción clara

---

**¿Preguntas?** Abre un Issue en GitHub o revisa `docs/`.

---

*Generado con ❤️ por el equipo Rho Aias. "Escudo ligero para tus apps web."*