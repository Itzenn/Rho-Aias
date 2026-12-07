package com.rhoaias.studio.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.FilledTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.icons.Icons
import androidx.compose.material3.icons.filled.ArrowBack
import androidx.compose.material3.icons.filled.ArrowForward
import androidx.compose.material3.icons.filled.Build
import androidx.compose.material3.icons.filled.Check
import androidx.compose.material3.icons.filled.Close
import androidx.compose.material3.icons.filled.Delete
import androidx.compose.material3.icons.filled.Edit
import androidx.compose.material3.icons.filled.Folder
import androidx.compose.material3.icons.filled.Home
import androidx.compose.material3.icons.filled.Info
import androidx.compose.material3.icons.filled.Lock
import androidx.compose.material3.icons.filled.Menu
import androidx.compose.material3.icons.filled.Palette
import androidx.compose.material3.icons.filled.Save
import androidx.compose.material3.icons.filled.Security
import androidx.compose.material3.icons.filled.Settings
import androidx.compose.material3.icons.filled.Share
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.numeric
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rhoaias.studio.domain.model.AppConfig
import com.rhoaias.studio.domain.model.BuildMode
import com.rhoaias.studio.domain.model.ContextMenuStyle
import com.rhoaias.studio.domain.model.LaunchMode
import com.rhoaias.studio.domain.model.PermissionConfig
import com.rhoaias.studio.domain.model.SecurityConfig
import com.rhoaias.studio.domain.model.SigningConfig
import com.rhoaias.studio.domain.model.SoftInputMode
import com.rhoaias.studio.domain.model.UiConfig
import com.rhoaias.studio.domain.model.WebViewSettingsConfig
import com.rhoaias.studio.ui.theme.StudioTheme

@Composable
fun StudioScreen(
    config: AppConfig,
    onConfigChange: (AppConfig) -> Unit,
    onBuildClick: () -> Unit,
    onImportAssets: () -> Unit,
    isBuilding: Boolean,
    buildProgress: Int,
    buildStatus: String
) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("General", "Permisos", "WebView", "Seguridad", "UI/UX", "Media", "Firmado")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Rho Aias Studio", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = StudioTheme.colorScheme.primaryContainer),
                actions = {
                    IconButton(onClick = onBuildClick) {
                        Icon(Icons.Default.Build, contentDescription = "Compilar APK")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            // Tabs
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                onTabSelected = { selectedTab = it },
                indicatorColor = StudioTheme.colorScheme.primary,
                dividerColor = StudioTheme.colorScheme.outlineVariant
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title, fontSize = 12.sp) }
                    )
                }
            }

            androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(16.dp))

            // Contenido de cada tab
            when (selectedTab) {
                0 -> GeneralTab(config, onConfigChange)
                1 -> PermissionsTab(config, onConfigChange)
                2 -> WebViewTab(config, onConfigChange)
                3 -> SecurityTab(config, onConfigChange)
                4 -> UiTab(config, onConfigChange)
                5 -> MediaTab(config, onConfigChange)
                6 -> SigningTab(config, onConfigChange)
            }

            // Barra de progreso de build
            if (isBuilding) {
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(16.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = androidx.compose.material3.CardDefaults.cardColors(
                        containerColor = StudioTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Compilando APK...", fontWeight = FontWeight.Bold)
                            Text("$buildProgress%")
                        }
                        androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(8.dp))
                        androidx.compose.material3.LinearProgressIndicator(progress = buildProgress / 100f)
                        androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(8.dp))
                        Text(buildStatus, style = androidx.compose.material3.Typography.bodySmall)
                    }
                }
            }
        }
    }
}

// ============================================================
// TAB: GENERAL
// ============================================================
@Composable
fun GeneralTab(config: AppConfig, onChange: (AppConfig) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(1) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Identidad de la App", style = androidx.compose.material3.Typography.titleLarge)
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(16.dp))
                    
                    FilledTextField(
                        value = config.name,
                        onValueChange = { onChange(config.copy(name = it)) },
                        label = { Text("Nombre de la App") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(8.dp))
                    
                    FilledTextField(
                        value = config.packageName,
                        onValueChange = { onChange(config.copy(packageName = it)) },
                        label = { Text("Package Name (ID único)") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Text)
                    )
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(8.dp))
                    
                    Row(modifier = Modifier.fillMaxWidth()) {
                        FilledTextField(
                            value = config.versionCode.toString(),
                            onValueChange = { onChange(config.copy(versionCode = it.toIntOrNull() ?: 1)) },
                            label = { Text("Version Code") },
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                        )
                        FilledTextField(
                            value = config.versionName,
                            onValueChange = { onChange(config.copy(versionName = it)) },
                            label = { Text("Version Name") },
                            modifier = Modifier.weight(1f).padding(start = 8.dp)
                        )
                    }
                }
            }
        }
        
        items(1) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Modo de Compilación", style = androidx.compose.material3.Typography.titleLarge)
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(16.dp))
                    
                    Text("Define cómo carga la app el contenido web", style = androidx.compose.material3.Typography.bodyMedium)
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(8.dp))
                    
                    ExposedDropdownMenuBox(
                        expanded = { /* TODO */ },
                        onExpandedChange = { /* TODO */ },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Simplificado - usar RadioButtons
                        androidx.compose.foundation.layout.Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BuildMode.values().forEach { mode ->
                                androidx.compose.material3.RadioButton(
                                    selected = config.buildMode == mode,
                                    onClick = { onChange(config.copy(buildMode = mode)) },
                                    modifier = Modifier.fillMaxWidth().fillMaxWidth()
                                ) {
                                    androidx.compose.foundation.layout.Row(
                                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        androidx.compose.foundation.layout.Column {
                                            Text(mode.name, style = androidx.compose.material3.Typography.titleMedium)
                                            Text(
                                                when (mode) {
                                                    BuildMode.ONLINE -> "Carga solo desde URL remota. Requiere internet. APK más pequeño (~3-5 MB)"
                                                    BuildMode.OFFLINE -> "Recursos embebidos en el APK. Funciona sin internet. APK mediano (~8-20 MB)"
                                                    BuildMode.HYBRID -> "UI base local + APIs remotas. Equilibrio tamaño/funcionalidad (~5-15 MB)"
                                                },
                                                style = androidx.compose.material3.Typography.bodySmall,
                                                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        
        items(1) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("URL de Inicio", style = androidx.compose.material3.Typography.titleLarge)
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(16.dp))
                    
                    FilledTextField(
                        value = config.startUrl,
                        onValueChange = { onChange(config.copy(startUrl = it)) },
                        label = { Text("URL (http/https)") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Uri)
                    )
                }
            }
        }
        
        items(1) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("SDK Versions", style = androidx.compose.material3.Typography.titleLarge)
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(16.dp))
                    
                    Row(modifier = Modifier.fillMaxWidth()) {
                        FilledTextField(
                            value = config.minSdk.toString(),
                            onValueChange = { onChange(config.copy(minSdk = it.toIntOrNull() ?: 21)) },
                            label = { Text("minSdk") },
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                        )
                        FilledTextField(
                            value = config.targetSdk.toString(),
                            onValueChange = { onChange(config.copy(targetSdk = it.toIntOrNull() ?: 34)) },
                            label = { Text("targetSdk") },
                            modifier = Modifier.weight(1f).padding(start = 8.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                        )
                    }
                }
            }
        }
        
        items(1) {
            if (config.buildMode != BuildMode.ONLINE) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Assets Offline", style = androidx.compose.material3.Typography.titleLarge)
                        androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(16.dp))
                        Text("Sube un .ZIP con tu build web (index.html, assets, etc.)", style = androidx.compose.material3.Typography.bodyMedium)
                        androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(8.dp))
                        androidx.compose.material3.OutlinedButton(
                            onClick = { /* onImportAssets() */ },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            androidx.compose.foundation.layout.Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.Folder, contentDescription = "")
                                androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(8.dp))
                                Text("Seleccionar ZIP de Assets")
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================
// TAB: PERMISOS
// ============================================================
@Composable
fun PermissionsTab(config: AppConfig, onChange: (AppConfig) -> Unit) {
    val perms = config.permissions
    
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(1) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Permisos Básicos", style = androidx.compose.material3.Typography.titleLarge)
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(16.dp))
                    
                    PermissionRow("Internet", "Requerido para cargar contenido web", perms.internet) { onChange(config.copy(permissions = perms.copy(internet = it))) }
                    PermissionRow("Estado de Red", "Detectar conectividad", perms.networkState) { onChange(config.copy(permissions = perms.copy(networkState = it))) }
                }
            }
        }
        
        items(1) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Almacenamiento", style = androidx.compose.material3.Typography.titleLarge)
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(16.dp))
                    
                    PermissionRow("Leer Almacenamiento", "Acceso a archivos del usuario", perms.storageRead) { onChange(config.copy(permissions = perms.copy(storageRead = it))) }
                    PermissionRow("Escribir Almacenamiento", "Guardar descargas, capturas", perms.storageWrite) { onChange(config.copy(permissions = perms.copy(storageWrite = it))) }
                }
            }
        }
        
        items(1) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Hardware", style = androidx.compose.material3.Typography.titleLarge)
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(16.dp))
                    
                    PermissionRow("Cámara", "Videollamadas, escaneo QR", perms.camera) { onChange(config.copy(permissions = perms.copy(camera = it))) }
                    PermissionRow("Micrófono", "Llamadas de voz, grabaciones", perms.microphone) { onChange(config.copy(permissions = perms.copy(microphone = it))) }
                    PermissionRow("Ubicación", "GPS, servicios de localización", perms.location) { onChange(config.copy(permissions = perms.copy(location = it))) }
                    PermissionRow("Bluetooth Connect", "Conectar dispositivos BT", perms.bluetoothConnect) { onChange(config.copy(permissions = perms.copy(bluetoothConnect = it))) }
                    PermissionRow("Bluetooth Scan", "Escanear dispositivos BT", perms.bluetoothScan) { onChange(config.copy(permissions = perms.copy(bluetoothScan = it))) }
                    PermissionRow("Estado Wi-Fi", "Detectar redes Wi-Fi", perms.wifiState) { onChange(config.copy(permissions = perms.copy(wifiState = it))) }
                }
            }
        }
        
        items(1) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Sistema / UI", style = androidx.compose.material3.Typography.titleLarge)
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(16.dp))
                    
                    PermissionRow("Mantener Pantalla", "WAKE_LOCK - evita suspensión", perms.wakeLock) { onChange(config.copy(permissions = perms.copy(wakeLock = it))) }
                    PermissionRow("Ventana Flotante", "SYSTEM_ALERT_WINDOW - overlay", perms.systemAlertWindow) { onChange(config.copy(permissions = perms.copy(systemAlertWindow = it))) }
                    PermissionRow("Notificaciones", "POST_NOTIFICATIONS", perms.notifications) { onChange(config.copy(permissions = perms.copy(notifications = it))) }
                    PermissionRow("Vibración", "Feedback háptico", perms.vibrate) { onChange(config.copy(permissions = perms.copy(vibrate = it))) }
                    PermissionRow("Instalar Paquetes", "REQUEST_INSTALL_PACKAGES", perms.installPackages) { onChange(config.copy(permissions = perms.copy(installPackages = it))) }
                }
            }
        }
    }
}

@Composable
fun PermissionRow(title: String, description: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(title, style = androidx.compose.material3.Typography.titleMedium)
            Text(description, style = androidx.compose.material3.Typography.bodySmall, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

// ============================================================
// TAB: WEBVIEW
// ============================================================
@Composable
fun WebViewTab(config: AppConfig, onChange: (AppConfig) -> Unit) {
    val ws = config.webViewSettings
    
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(1) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Configuración Básica", style = androidx.compose.material3.Typography.titleLarge)
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(16.dp))
                    
                    ToggleRow("JavaScript", "Habilitar JS (recomendado)", ws.javaScriptEnabled) { onChange(config.copy(webViewSettings = ws.copy(javaScriptEnabled = it))) }
                    ToggleRow("DOM Storage", "localStorage / sessionStorage", ws.domStorageEnabled) { onChange(config.copy(webViewSettings = ws.copy(domStorageEnabled = it))) }
                    ToggleRow("Database API", "Web SQL / IndexedDB", ws.databaseEnabled) { onChange(config.copy(webViewSettings = ws.copy(databaseEnabled = it))) }
                    ToggleRow("App Cache", "Cache de aplicación HTML5", ws.appCacheEnabled) { onChange(config.copy(webViewSettings = ws.copy(appCacheEnabled = it))) }
                    ToggleRow("Contenido Mixto", "Permitir HTTP en HTTPS", ws.allowMixedContent) { onChange(config.copy(webViewSettings = ws.copy(allowMixedContent = it))) }
                    ToggleRow("Cargar Imágenes", "Carga automática de imágenes", ws.loadsImagesAutomatically) { onChange(config.copy(webViewSettings = ws.copy(loadsImagesAutomatically = it))) }
                    ToggleRow("Zoom", "Controles de zoom", ws.supportZoom) { onChange(config.copy(webViewSettings = ws.copy(supportZoom = it))) }
                    ToggleRow("Safe Browsing", "Protección Google Safe Browsing", ws.safeBrowsingEnabled) { onChange(config.copy(webViewSettings = ws.copy(safeBrowsingEnabled = it))) }
                }
            }
        }
        
        items(1) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Avanzado", style = androidx.compose.material3.Typography.titleLarge)
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(16.dp))
                    
                    ToggleRow("User Agent Desktop", "Forzar modo escritorio", ws.forceDesktopMode) { onChange(config.copy(webViewSettings = ws.copy(forceDesktopMode = it))) }
                    ToggleRow("Modo Oscuro Forzado", "Algoritmo automático en sitios claros", ws.forceDarkMode) { onChange(config.copy(webViewSettings = ws.copy(forceDarkMode = it))) }
                    ToggleRow("Ignorar Errores SSL", "Útil para desarrollo", ws.ignoreSslErrors) { onChange(config.copy(webViewSettings = ws.copy(ignoreSslErrors = it))) }
                    ToggleRow("Auto-recuperar Crash", "Recargar si WebView muere", ws.autoRecoverCrash) { onChange(config.copy(webViewSettings = ws.copy(autoRecoverCrash = it))) }
                    ToggleRow("Bloquear Enlaces Externos", "Mantener navegación dentro", ws.blockExternalLinks) { onChange(config.copy(webViewSettings = ws.copy(blockExternalLinks = it))) }
                    
                    FilledTextField(
                        value = ws.customUserAgent,
                        onValueChange = { onChange(config.copy(webViewSettings = ws.copy(customUserAgent = it))) },
                        label = { Text("User Agent Personalizado (vacío = automático)") },
                        modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
                    )
                    
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(8.dp))
                    
                    androidx.compose.material3.Slider(
                        value = ws.textZoomPercent.toFloat(),
                        onValueChange = { onChange(config.copy(webViewSettings = ws.copy(textZoomPercent = it.roundToInt()))) },
                        valueRange = 50f..200f,
                        steps = 15
                    ) {
                        Text("Zoom de Texto: ${ws.textZoomPercent}%")
                    }
                }
            }
        }
    }
}

@Composable
fun ToggleRow(title: String, description: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(title, style = androidx.compose.material3.Typography.titleMedium)
            Text(description, style = androidx.compose.material3.Typography.bodySmall, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

// ============================================================
// TAB: SEGURIDAD
// ============================================================
@Composable
fun SecurityTab(config: AppConfig, onChange: (AppConfig) -> Unit) {
    val sec = config.securityConfig
    
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(1) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Ad-Blocker", style = androidx.compose.material3.Typography.titleLarge)
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(16.dp))
                    
                    ToggleRow("Habilitar Ad-Blocker", "Bloqueo de anuncios y trackers", sec.enableAdBlocker) { onChange(config.copy(securityConfig = sec.copy(enableAdBlocker = it))) }
                    ToggleRow("Privacy Guard", "Anti-tracking, anti-fingerprinting", sec.enablePrivacyGuard) { onChange(config.copy(securityConfig = sec.copy(enablePrivacyGuard = it))) }
                    
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(8.dp))
                    Text("Tipos de bloqueo", style = androidx.compose.material3.Typography.titleMedium)
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(8.dp))
                    
                    ToggleRow("Banners", "Anuncios tipo banner", sec.blockBanners) { onChange(config.copy(securityConfig = sec.copy(blockBanners = it))) }
                    ToggleRow("Pop-ups", "Ventanas emergentes", sec.blockPopups) { onChange(config.copy(securityConfig = sec.copy(blockPopups = it))) }
                    ToggleRow("Pop-unders", "Ventanas detrás", sec.blockPopunders) { onChange(config.copy(securityConfig = sec.copy(blockPopunders = it))) }
                    ToggleRow("Anuncios Nativos", "Contenido patrocinado integrado", sec.blockNativeAds) { onChange(config.copy(securityConfig = sec.copy(blockNativeAds = it))) }
                    ToggleRow("Video Ads", "Pre-roll, mid-roll, out-stream", sec.blockVideoAds) { onChange(config.copy(securityConfig = sec.copy(blockVideoAds = it))) }
                }
            }
        }
        
        items(1) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Anti-Tracking", style = androidx.compose.material3.Typography.titleLarge)
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(16.dp))
                    
                    ToggleRow("Cookies Tracking", "Cookies de terceros rastreadoras", sec.blockTrackingCookies) { onChange(config.copy(securityConfig = sec.copy(blockTrackingCookies = it))) }
                    ToggleRow("Redirección Tracking", "Links con redirección de tracking", sec.blockRedirectTracking) { onChange(config.copy(securityConfig = sec.copy(blockRedirectTracking = it))) }
                    ToggleRow("Píxeles Seguimiento", "Tracking pixels 1x1", sec.blockTrackingPixels) { onChange(config.copy(securityConfig = sec.copy(blockTrackingPixels = it))) }
                    ToggleRow("Fingerprinting", "Canvas, AudioContext, Battery, WebRTC", sec.blockFingerprinting) { onChange(config.copy(securityConfig = sec.copy(blockFingerprinting = it))) }
                    ToggleRow("Scripts Analítica", "GA, Mixpanel, Hotjar, etc.", sec.blockAnalyticsScripts) { onChange(config.copy(securityConfig = sec.copy(blockAnalyticsScripts = it))) }
                    ToggleRow("Widgets Sociales", "Botones Like/Share/Facebook/Twitter", sec.blockSocialWidgets) { onChange(config.copy(securityConfig = sec.copy(blockSocialWidgets = it))) }
                    ToggleRow("URL Trackers", "UTM, fbclid, gclid, etc.", sec.blockUrlTrackers) { onChange(config.copy(securityConfig = sec.copy(blockUrlTrackers = it))) }
                    ToggleRow("Supercookies", "LocalStorage tracking persistente", sec.blockSupercookies) { onChange(config.copy(securityConfig = sec.copy(blockSupercookies = it))) }
                    ToggleRow("Bloquear LocalStorage", "Deshabilitar localStorage completamente", sec.blockLocalStorage) { onChange(config.copy(securityConfig = sec.copy(blockLocalStorage = it))) }
                }
            }
        }
        
        items(1) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Cookies", style = androidx.compose.material3.Typography.titleLarge)
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(16.dp))
                    
                    ToggleRow("Cookies 3rd Party", "Permitir cookies de terceros", config.webViewSettings.allowThirdPartyCookies) { 
                        onChange(config.copy(webViewSettings = config.webViewSettings.copy(allowThirdPartyCookies = it))) 
                    }
                    ToggleRow("Persistir Cookies", "Guardar en disco entre sesiones", config.webViewSettings.persistCookies) { 
                        onChange(config.copy(webViewSettings = config.webViewSettings.copy(persistCookies = it))) 
                    }
                    ToggleRow("Sesión Nueva (Limpiar)", "Borrar cookies al iniciar app", config.webViewSettings.clearCookiesOnNewSession) { 
                        onChange(config.copy(webViewSettings = config.webViewSettings.copy(clearCookiesOnNewSession = it))) 
                    }
                    ToggleRow("IndexedDB", "Base de datos cliente avanzada", config.webViewSettings.enableIndexedDB) { 
                        onChange(config.copy(webViewSettings = config.webViewSettings.copy(enableIndexedDB = it))) 
                    }
                }
            }
        }
    }
}

// ============================================================
// TAB: UI/UX
// ============================================================
@Composable
fun UiTab(config: AppConfig, onChange: (AppConfig) -> Unit) {
    val ui = config.uiConfig
    val ws = config.webViewSettings
    
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(1) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Toolbar", style = androidx.compose.material3.Typography.titleLarge)
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(16.dp))
                    
                    ToggleRow("Visible", "Mostrar barra superior", ui.toolbar.visible) { onChange(config.copy(uiConfig = ui.copy(toolbar = ui.toolbar.copy(visible = it)))) }
                    ToggleRow("Título", "Mostrar título de la página", ui.toolbar.showTitle) { onChange(config.copy(uiConfig = ui.copy(toolbar = ui.toolbar.copy(showTitle = it)))) }
                    ToggleRow("URL", "Mostrar URL actual", ui.toolbar.showUrl) { onChange(config.copy(uiConfig = ui.copy(toolbar = ui.toolbar.copy(showUrl = it)))) }
                    ToggleRow("Botón Atrás", "Navegar atrás", ui.toolbar.showBackButton) { onChange(config.copy(uiConfig = ui.copy(toolbar = ui.toolbar.copy(showBackButton = it)))) }
                    ToggleRow("Botón Adelante", "Navegar adelante", ui.toolbar.showForwardButton) { onChange(config.copy(uiConfig = ui.copy(toolbar = ui.toolbar.copy(showForwardButton = it)))) }
                    ToggleRow("Botón Recargar", "Recargar página", ui.toolbar.showReloadButton) { onChange(config.copy(uiConfig = ui.copy(toolbar = ui.toolbar.copy(showReloadButton = it)))) }
                    ToggleRow("Botón Menú", "Menú overflow", ui.toolbar.showMenuButton) { onChange(config.copy(uiConfig = ui.copy(toolbar = ui.toolbar.copy(showMenuButton = it)))) }
                }
            }
        }
        
        items(1) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Interacción", style = androidx.compose.material3.Typography.titleLarge)
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(16.dp))
                    
                    ToggleRow("Selección Texto", "Permitir seleccionar/copiar texto", ui.allowTextSelection) { onChange(config.copy(uiConfig = ui.copy(allowTextSelection = it))) }
                    ToggleRow("Copiar/Pegar", "Portapapeles en WebView", ui.allowCopyPaste) { onChange(config.copy(uiConfig = ui.copy(allowCopyPaste = it))) }
                    ToggleRow("Menú Contextual", "Click largo en elementos", ui.allowContextMenu) { onChange(config.copy(uiConfig = ui.copy(allowContextMenu = it))) }
                    
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(8.dp))
                    Text("Estilo Menú Contextual", style = androidx.compose.material3.Typography.titleMedium)
                    // Radio buttons para ContextMenuStyle
                }
            }
        }
        
        items(1) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Navegación e Historial", style = androidx.compose.material3.Typography.titleLarge)
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(16.dp))
                    
                    ToggleRow("Guardar Scroll", "Recordar posición en página", ui.saveScrollPosition) { onChange(config.copy(uiConfig = ui.copy(saveScrollPosition = it))) }
                    ToggleRow("Restaurar Scroll", "Volver a posición guardada", ui.restoreScrollPosition) { onChange(config.copy(uiConfig = ui.copy(restoreScrollPosition = it))) }
                    ToggleRow("Preservar Historial", "No recargar al ir atrás", ui.preserveHistoryState) { onChange(config.copy(uiConfig = ui.copy(preserveHistoryState = it))) }
                }
            }
        }
        
        items(1) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Comportamiento", style = androidx.compose.material3.Typography.titleLarge)
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(16.dp))
                    
                    // Soft Input Mode
                    Text("Teclado: ${ui.softInputMode.name}", style = androidx.compose.material3.Typography.bodyMedium)
                    
                    // Launch Mode
                    Text("Launch Mode: ${ui.launchMode.name}", style = androidx.compose.material3.Typography.bodyMedium)
                }
            }
        }
    }
}

// ============================================================
// TAB: MEDIA
// ============================================================
@Composable
fun MediaTab(config: AppConfig, onChange: (AppConfig) -> Unit) {
    val media = config.mediaConfig
    
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(1) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Reproducción", style = androidx.compose.material3.Typography.titleLarge)
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(16.dp))
                    
                    ToggleRow("Auto-play", "Reproducir video/audio automáticamente", media.autoPlay) { onChange(config.copy(mediaConfig = media.copy(autoPlay = it))) }
                    ToggleRow("Background Playback", "Continuar audio al minimizar", media.backgroundPlayback) { onChange(config.copy(mediaConfig = media.copy(backgroundPlayback = it))) }
                    ToggleRow("Controles Pantalla Bloqueo", "MediaSession en lock screen", media.lockScreenControls) { onChange(config.copy(mediaConfig = media.copy(lockScreenControls = it))) }
                    ToggleRow("Android Auto", "Integración con Android Auto", media.androidAuto) { onChange(config.copy(mediaConfig = media.copy(androidAuto = it))) }
                }
            }
        }
        
        items(1) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Arquitecturas (ABI)", style = androidx.compose.material3.Typography.titleLarge)
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(16.dp))
                    
                    ToggleRow("arm64-v8a (64-bit)", "Dispositivos modernos", config.uiConfig.abiFilters.contains("arm64-v8a")) { selected ->
                        val filters = config.uiConfig.abiFilters.toMutableList()
                        if (selected) filters.add("arm64-v8a") else filters.remove("arm64-v8a")
                        onChange(config.copy(uiConfig = config.uiConfig.copy(abiFilters = filters)))
                    }
                    ToggleRow("armeabi-v7a (32-bit)", "Compatibilidad antigua", config.uiConfig.abiFilters.contains("armeabi-v7a")) { selected ->
                        val filters = config.uiConfig.abiFilters.toMutableList()
                        if (selected) filters.add("armeabi-v7a") else filters.remove("armeabi-v7a")
                        onChange(config.copy(uiConfig = config.uiConfig.copy(abiFilters = filters)))
                    }
                    ToggleRow("x86", "Emuladores Intel", config.uiConfig.abiFilters.contains("x86")) { selected ->
                        val filters = config.uiConfig.abiFilters.toMutableList()
                        if (selected) filters.add("x86") else filters.remove("x86")
                        onChange(config.copy(uiConfig = config.uiConfig.copy(abiFilters = filters)))
                    }
                    ToggleRow("x86_64", "Emuladores Intel 64-bit", config.uiConfig.abiFilters.contains("x86_64")) { selected ->
                        val filters = config.uiConfig.abiFilters.toMutableList()
                        if (selected) filters.add("x86_64") else filters.remove("x86_64")
                        onChange(config.copy(uiConfig = config.uiConfig.copy(abiFilters = filters)))
                    }
                    
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(8.dp))
                    Text("Más arquitecturas = APK más grande. Solo arm64-v8a + armeabi-v7a cubre 99%+ dispositivos.", style = androidx.compose.material3.Typography.bodySmall, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

// ============================================================
// TAB: FIRMADO
// ============================================================
@Composable
fun SigningTab(config: AppConfig, onChange: (AppConfig) -> Unit) {
    val sign = config.signingConfig
    
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(1) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Firmado de Release", style = androidx.compose.material3.Typography.titleLarge)
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(16.dp))
                    
                    ToggleRow("Habilitar Firmado", "Firmar APK release automáticamente", sign.enabled) { onChange(config.copy(signingConfig = sign.copy(enabled = it))) }
                    
                    if (sign.enabled) {
                        androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(16.dp))
                        FilledTextField(value = sign.storeFile, onValueChange = { onChange(config.copy(signingConfig = sign.copy(storeFile = it))) }, label = { Text("Keystore Path") }, modifier = Modifier.fillMaxWidth())
                        androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(8.dp))
                        FilledTextField(value = sign.storePassword, onValueChange = { onChange(config.copy(signingConfig = sign.copy(storePassword = it))) }, label = { Text("Store Password") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(8.dp))
                        FilledTextField(value = sign.keyAlias, onValueChange = { onChange(config.copy(signingConfig = sign.copy(keyAlias = it))) }, label = { Text("Key Alias") }, modifier = Modifier.fillMaxWidth())
                        androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(8.dp))
                        FilledTextField(value = sign.keyPassword, onValueChange = { onChange(config.copy(signingConfig = sign.copy(keyPassword = it))) }, label = { Text("Key Password") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    }
                }
            }
        }
        
        items(1) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Información", style = androidx.compose.material3.Typography.titleLarge)
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(16.dp))
                    Text("""
                        • El firmado es obligatorio para publicar en Play Store
                        • Guarda tu keystore en lugar seguro
                        • Para debug se usa debug.keystore automático
                        • Las contraseñas NO se guardan en el repo
                        • Usa variables de entorno en CI/CD
                    """.trimIndent(), style = androidx.compose.material3.Typography.bodyMedium)
                }
            }
        }
    }
}