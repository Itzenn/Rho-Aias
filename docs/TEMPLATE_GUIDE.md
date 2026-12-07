# Guía del Template WebView — Personalización Avanzada

El `webview-template/` es un proyecto Android completo que se copia, procesa y compila para generar cada APK. Esta guía explica cómo modificarlo.

---

## Estructura del Template

```
webview-template/
├── app/
│   ├── src/main/
│   │   ├── java/com/rhoaias/webview/
│   │   │   ├── MainActivity.kt           # Entry point
│   │   │   ├── WebViewEngine.kt          # Corazón del runtime
│   │   │   ├── config/                   # WebViewSettings, BuildConfig
│   │   │   ├── security/                 # AdBlocker, PrivacyGuard, CookieManager, CorsBypass
│   │   │   ├── storage/                  # CookiePersister, WebStorageManager
│   │   │   ├── permissions/              # PermissionHandler
│   │   │   └── ui/                       # ToolbarController, FullscreenManager, ContextMenuHandler
│   │   ├── res/
│   │   │   ├── layout/activity_main.xml
│   │   │   ├── values/themes.xml, colors.xml, strings.xml
│   │   │   ├── values-night/themes.xml
│   │   │   ├── menu/toolbar_menu.xml
│   │   │   └── xml/file_paths.xml
│   │   ├── AndroidManifest.xml.template  # ← Procesado con placeholders
│   │   └── assets/                       # ← config.json generado + offline/
│   ├── build.gradle.kts.template         # ← Procesado
│   └── proguard-rules.pro
├── settings.gradle.kts
└── gradle.properties (opcional, generado)
```

---

## Placeholders Disponibles

### AndroidManifest.xml.template
```xml
package="${applicationId}"
android:versionCode="${versionCode}"
android:versionName="${versionName}"
android:label="@string/app_name"  <!-- ← usa string resource -->
${optionalPermissions}            <!-- ← permisos condicionales -->
${hardwareFeatures}               <!-- ← uses-feature -->
${deepLinkFilters}                <!-- ← intent-filters para deep links -->
${mediaSessionService}            <!-- ← service para background audio -->
${applicationClass}               <!-- ← nombre de clase Application -->
```

### build.gradle.kts.template
```kotlin
namespace = "${applicationId}"
defaultConfig {
    applicationId = "${applicationId}"
    minSdk = ${minSdk}
    targetSdk = ${targetSdk}
    versionCode = ${versionCode}
    versionName = "${versionName}"
}
```

### BuildConfig.kt (generado completo)
```kotlin
const val APPLICATION_ID: String = "${applicationId}"
const val APP_NAME: String = "${appName}"
const val VERSION_CODE: Int = ${versionCode}
const val VERSION_NAME: String = "${versionName}"
const val BUILD_MODE: String = "${buildMode.name}"
const val MIN_SDK: Int = ${minSdk}
const val TARGET_SDK: Int = ${targetSdk}
const val START_URL: String = "${startUrl}"
const val BUILD_TIMESTAMP: Long = ${System.currentTimeMillis()}
```

---

## Cómo Añadir Nueva Configuración

### 1. Añadir al Modelo (AppConfig)
```kotlin
// studio-app/.../domain/model/AppConfig.kt
@Serializable
data class WebViewSettingsConfig(
    // ... existentes
    val miNuevaOpcion: Boolean = false,  // Default sensato
)
```

### 2. Añadir UI en Studio
```kotlin
// studio-app/.../ui/screens/StudioScreen.kt → WebViewTab
ToggleRow(
    "Mi Nueva Opción",
    "Descripción para el usuario",
    ws.miNuevaOpcion
) { onChange(config.copy(webViewSettings = ws.copy(miNuevaOpcion = it))) }
```

### 3. Añadir Placeholder en TemplateProcessor
```kotlin
// studio-app/.../domain/build/TemplateProcessor.kt
private fun replacePlaceholders(content: String, config: AppConfig): String {
    return content
        // ... existentes
        .replace("\${miNuevaOpcion}", config.webViewSettings.miNuevaOpcion.toString())
}
```

### 4. Usar en WebViewEngine
```kotlin
// webview-template/.../WebViewEngine.kt
private fun configureWebSettings() {
    val ws = webView.settings.apply {
        // ... existentes
        if (settings.miNuevaOpcion) {
            // Tu lógica aquí
        }
    }
}
```

---

## Personalizaciones Comunes

### Cambiar Tema por Defecto
```xml
<!-- webview-template/app/src/main/res/values/themes.xml -->
<style name="Theme.WebViewApp" parent="Theme.Material3.DayNight.NoActionBar">
    <item name="colorPrimary">#TU_COLOR</item>
    <item name="colorPrimaryVariant">#TU_COLOR_OSCURO</item>
</style>
```

### Añadir Iconos Personalizados
```bash
# Reemplazar en webview-template/app/src/main/res/
mipmap-hdpi/ic_launcher.png        (72x72)
mipmap-mdpi/ic_launcher.png        (48x48)
mipmap-xhdpi/ic_launcher.png       (96x96)
mipmap-xxhdpi/ic_launcher.png      (144x144)
mipmap-xxxhdpi/ic_launcher.png     (192x192)
# + round versions
```

### Añadir Splash Screen (API 31+)
```xml
<!-- AndroidManifest.xml.template -->
<activity
    ...
    android:theme="@style/Theme.WebViewApp.Splash">
    ...
</activity>

<!-- themes.xml -->
<style name="Theme.WebViewApp.Splash" parent="Theme.WebViewApp">
    <item name="windowSplashScreenBackground">@color/white</item>
    <item name="windowSplashScreenAnimatedIcon">@drawable/ic_splash</item>
    <item name="postSplashScreenTheme">@style/Theme.WebViewApp</item>
</style>
```

### Inyectar CSS/JS Global (Siempre)
```kotlin
// WebViewEngine.kt → configureWebViewClient() → onPageFinished
override fun onPageFinished(view: WebView?, url: String?) {
    // ... existing
    
    // TU CSS GLOBAL
    view?.evaluateJavascript("""
        (function() {
            var style = document.createElement('style');
            style.textContent = \`
                /* Tu CSS aquí */
                ::-webkit-scrollbar { width: 8px; }
                ::-webkit-scrollbar-thumb { background: #888; border-radius: 4px; }
            \`;
            document.head.appendChild(style);
        })();
    """.trimIndent(), null)
}
```

### Añadir JavaScript Bridge Personalizado
```kotlin
// WebViewEngine.kt → injectJavaScriptInterfaces()
private fun injectJavaScriptInterfaces() {
    // ... existing
    webView.addJavascriptInterface(MyCustomBridge(activity), "MiBridge")
}

// Nueva clase
class MyCustomBridge(private val context: Context) {
    @JavascriptInterface
    fun miFuncionNativa(param: String): String {
        // Lógica nativa
        return "Resultado desde Kotlin: $param"
    }
}
```

### Uso en Web
```javascript
// En tu web
MiBridge.miFuncionNativa("hola").then(result => {
    console.log(result); // "Resultado desde Kotlin: hola"
});
```

---

## Añadir Permisos Custom

### 1. Modelo
```kotlin
// AppConfig.kt → PermissionConfig
data class PermissionConfig(
    // ... existentes
    val miPermisoCustom: Boolean = false,
)
```

### 2. TemplateProcessor
```kotlin
// generateOptionalPermissions()
if (p.miPermisoCustom) perms.add("    <uses-permission android:name=\"android.permission.MI_PERMISO_CUSTOM\" />")
```

### 3. Runtime Request (MainActivity)
```kotlin
// requestRuntimePermissions()
val permissionMap = mapOf(
    // ... existentes
    "android.permission.MI_PERMISO_CUSTOM" to settings.miPermisoCustom,
)
```

---

## Modificar ProGuard Rules

```proguard
# webview-template/app/proguard-rules.pro

# Mantener TU clase bridge
-keep class com.tuapp.MiCustomBridge { *; }

# Mantener TU modelo de datos
-keep class com.tuapp.model.** { *; }

# Si usas librería externa
-keep class com.libreria.externa.** { *; }
-dontwarn com.libreria.externa.**
```

---

## Testing del Template

### Compilar Template Solo
```bash
cd /tmp/Rho-Aias
./gradlew :webview-template:assembleDebug
# APK en webview-template/app/build/outputs/apk/debug/
```

### Test Rápido en Dispositivo
```bash
adb install -r webview-template/app/build/outputs/apk/debug/app-debug.apk
adb logcat -s WebViewEngine:D AdBlocker:D PrivacyGuard:D
```

### Verificar Placeholders Procesados
```bash
# En el proyecto generado (build_output/)
grep -r "APPLICATION_ID" app/src/main/java/com/tuapp/
# Debe mostrar tu package real, no ${applicationId}
```

---

## CI/CD para Template Changes

```yaml
# .github/workflows/template-test.yml
name: Test Template
on:
  push:
    paths:
      - 'webview-template/**'
jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with: { java-version: '17', distribution: 'temurin' }
      - name: Build Template
        run: ./gradlew :webview-template:assembleDebug --no-daemon
      - name: Upload Test APK
        uses: actions/upload-artifact@v4
        with:
          name: template-debug
          path: webview-template/app/build/outputs/apk/debug/*.apk
```

---

## Checklist Antes de Commit Template

- [ ] `./gradlew :webview-template:assembleRelease` compila sin warnings
- [ ] `proguard-rules.pro` actualizado para nuevas clases
- [ ] `AndroidManifest.xml.template` tiene todos los placeholders necesarios
- [ ] `build.gradle.kts.template` usa variables correctas
- [ ] Strings en `strings.xml` (no hardcoded en layout)
- [ ] Temas day/night en `values/` y `values-night/`
- [ ] Iconos en todos los `mipmap-*`
- [ ] `file_paths.xml` cubre todos los paths necesarios
- [ ] Documentado en `TEMPLATE_GUIDE.md` (este archivo)