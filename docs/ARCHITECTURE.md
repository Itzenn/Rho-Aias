# Arquitectura Técnica — Rho Aias

## Visión General

Rho Aias sigue una arquitectura **Template-Based Code Generation** donde el Studio (app generadora) procesa un template Android preconstruido, inyecta configuración serializada y compila el resultado vía Gradle.

```
┌─────────────────────────────────────────────────────────────────┐
│                        RHO AIAS STUDIO                          │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────────────────┐ │
│  │    UI       │  │  ViewModel  │  │      Domain             │ │
│  │ (Compose)   │◄─┤ (StateFlow) │◄─┤ AppConfig + Build Logic │ │
│  └─────────────┘  └─────────────┘  └───────────┬─────────────┘ │
│                                                 │               │
│                    ┌────────────────────────────┘               │
│                    ▼                                            │
│  ┌─────────────────────────────────────────────────────────┐   │
│  │              TEMPLATE PROCESSOR                          │   │
│  │  1. Copia webview-template/                              │   │
│  │  2. Procesa *.template (placeholders ${...})             │   │
│  │  3. Genera assets/config.json (AppConfig serializado)    │   │
│  │  4. Inyecta assets offline (ZIP → assets/offline/)       │   │
│  │  5. Refactoriza package name (com.rhoaias.webview → X)   │   │
│  └────────────────────────────┬──────────────────────────────┘   │
│                               │                                  │
│                    ┌──────────┴──────────┐                      │
│                    ▼                     ▼                      │
│  ┌──────────────────────┐    ┌──────────────────────┐          │
│  │   GRADLE BUILD       │    │   APK OUTPUT         │          │
│  │  ./gradlew assemble  │───►│  app/build/outputs/  │          │
│  │  - minifyEnabled     │    │  apk/release/*.apk   │          │
│  │  - shrinkResources   │    │                      │          │
│  │  - abiFilters        │    │                      │          │
│  └──────────────────────┘    └──────────────────────┘          │
└─────────────────────────────────────────────────────────────────┘
```

---

## Componentes Principales

### 1. Studio App (`studio-app/`)
- **UI:** Jetpack Compose Material3, 7 tabs reactivos
- **Estado:** `StudioViewModel` + `MutableStateFlow<AppConfig>`
- **Persistencia:** Room DB (`AppConfigDao`) para guardar configs
- **Build:** `TemplateProcessor` + `ApkBuilder` (coroutines IO)

### 2. WebView Template (`webview-template/`)
Proyecto Android completo que se compila como APK final.

#### Core Runtime (`WebViewEngine.kt`)
```
WebViewEngine
├── configureWebSettings()      # WebSettings completo
├── configureWebViewClient()    # Navegación, AdBlock, CORS, SSL
├── configureWebChromeClient()  # UI, Permisos, Fullscreen, Consola
├── configureDownloadListener() # Descargas
├── injectJavaScriptInterfaces()# RhoAias JS Bridge
├── loadStartUrl()              # Online vs Offline vs Hybrid
└── destroy()                   # Cleanup
```

#### Seguridad (`security/`)
| Clase | Responsabilidad |
|-------|-----------------|
| `AdBlocker` | Listas EasyList → Regex + CSS hiding injection |
| `PrivacyGuard` | Trackers, Fingerprinting JS injection, URL cleaning |
| `CookieManager` | SameSite, 3rd-party, Persistencia |
| `CorsBypass` | Headers CORS para assets locales + anti-fingerprint |

#### Almacenamiento (`storage/`)
| Clase | Responsabilidad |
|-------|-----------------|
| `CookiePersister` | SharedPreferences sync para cookies |
| `WebStorageManager` | localStorage, sessionStorage, IndexedDB, WebSQL |

#### UI (`ui/`)
| Clase | Responsabilidad |
|-------|-----------------|
| `ToolbarController` | Toolbar Material3 con progreso, título, URL, favicon |
| `FullscreenManager` | Video fullscreen + inmersivo |
| `ContextMenuHandler` | Long-press: FULL/SIMPLE/IOS_STYLE/NONE |

#### Permisos (`permissions/`)
| Clase | Responsabilidad |
|-------|-----------------|
| `PermissionHandler` | Runtime requests + rationale + settings redirect |

---

## Flujo de Datos en Build Time

```
AppConfig (Kotlin Data Class)
       │
       ▼
kotlinx.serialization JSON
       │
       ▼
assets/config.json (en template)
       │
       ▼
TemplateProcessor.replacePlaceholders()
       │
       ├── AndroidManifest.xml.template → AndroidManifest.xml
       ├── build.gradle.kts.template → build.gradle.kts
       ├── BuildConfig.kt (constantes inyectadas)
       └── Package refactor (directorio + imports)
       │
       ▼
Gradle Compilation (R8 + ProGuard)
       │
       ▼
APK Firmado
```

### Placeholders en Templates

```xml
<!-- AndroidManifest.xml.template -->
package="${applicationId}"
android:versionCode="${versionCode}"
android:versionName="${versionName}"
${optionalPermissions}
${hardwareFeatures}
${deepLinkFilters}
${mediaSessionService}
```

```kotlin
// BuildConfig.kt (generado)
const val APPLICATION_ID: String = "${applicationId}"
const val BUILD_MODE: String = "${buildMode.name}"
const val START_URL: String = "${startUrl}"
```

---

## Flujo de Datos en Runtime (APK Generado)

```
MainActivity.onCreate()
       │
       ▼
loadSettings() → assets/config.json → WebViewSettings (Parcelable)
       │
       ▼
WebViewEngine.initialize()
       │
       ├── configureWebSettings()        → WebSettings
       ├── configureWebViewClient()      → AdBlock, Privacy, CORS
       ├── configureWebChromeClient()    → Permisos, Fullscreen, Console
       ├── configureDownloadListener()   → DownloadManager
       ├── injectJavaScriptInterfaces()  → RhoAias JS Bridge
       └── loadStartUrl()                → Online/Offline/Hybrid
       │
       ▼
User Interaction → WebView → Callbacks → Toolbar/Menu/Storage
```

---

## Decisiones de Diseño Clave

| Decisión | Justificación |
|----------|---------------|
| **Template-based vs Code-gen puro** | Template permite editar XML/Gradle visualmente; code-gen solo para inyección de valores |
| **Parcelable + Serializable en WebViewSettings** | Parcelable para Intent/Bundle; Serializable para Room/JSON |
| **R8 full mode + shrinkResources** | Reduce 60-80% tamaño DEX + resources |
| **minSdk 21 + androidx.webkit** | WebView actualizable vía Play Store; APIs modernas en Android 5+ |
| **abiFilters configurables** | arm64+v7a = 99.5% dispositivos; x86 solo para emulador |
| **AdBlocker regex-based** | Sin dependencias nativas; actualizable via JSON remoto |
| **PrivacyGuard JS injection** | Ejecuta en contexto WebView; acceso a APIs DOM completas |
| **CookiePersister en SharedPreferences** | Simple, sin Room en runtime; survive app restarts |

---

## Extensibilidad

### Añadir nueva configuración
1. Añadir campo en `AppConfig` / sub-modelo
2. Añadir `@Serializable` + `@Parcelable` si necesario
3. Añadir UI en `StudioScreen.kt` (tab correspondiente)
4. Añadir placeholder en `TemplateProcessor.replacePlaceholders()`
5. Usar en `WebViewEngine` / componente correspondiente

### Añadir nuevo modo de build
1. Extender `BuildMode` enum
2. Lógica en `TemplateProcessor.injectOfflineAssets()`
3. Lógica en `WebViewEngine.loadStartUrl()`
4. UI en `GeneralTab`

### Añadir regla de bloqueo custom
```kotlin
// En SecurityConfig
customBlockLists = listOf("||midominio.com/ads^")
```
Se procesa en `AdBlocker.parseRule()` → Regex → `shouldBlock()`

---

## Testing Strategy

| Nivel | Herramienta | Qué testea |
|-------|-------------|------------|
| Unit | JUnit + MockK | `TemplateProcessor`, `AdBlocker`, `PrivacyGuard` |
| Instrumented | Espresso + Compose Test | `StudioScreen` tabs, inputs |
| Integration | Gradle Test Fixtures | Build completo template → APK |
| Manual | Device Farm | APK generado en API 21-34 |

---

## Performance Baselines

| Métrica | Target | Actual (Online) |
|---------|--------|-----------------|
| APK Size | < 5 MB | ~3.2 MB |
| Cold Start | < 800 ms | ~650 ms |
| WebView Init | < 300 ms | ~220 ms |
| Memory (idle) | < 50 MB | ~38 MB |
| Build Time | < 3 min | ~2.5 min (CI) |

---

## Seguridad del Proceso de Build

- **Keystore:** Variables de entorno (`KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, etc.) — nunca en repo
- **Gradle Wrapper:** Verificado via checksum en CI
- **Dependencies:** `dependencyVerification` (TODO) para supply chain
- **ProGuard:** `-keep` mínimo; `-dontobfuscate` solo para debug