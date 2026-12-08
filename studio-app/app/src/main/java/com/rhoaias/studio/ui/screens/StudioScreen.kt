package com.rhoaias.studio.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rhoaias.studio.domain.model.AppConfig
import com.rhoaias.studio.domain.model.BuildMode
import com.rhoaias.studio.domain.model.ContextMenuStyle
import com.rhoaias.studio.domain.model.FloatingPosition
import com.rhoaias.studio.domain.model.NavigationPosition
import com.rhoaias.studio.domain.model.NavigationStyle
import com.rhoaias.studio.domain.model.OnlineSubMode
import com.rhoaias.studio.domain.model.SidebarDirection
import com.rhoaias.studio.domain.model.SoftInputMode
import com.rhoaias.studio.ui.viewmodel.StudioViewModel

private val TABS = listOf("General", "Sitios", "Permisos", "WebView", "Seguridad", "UI/UX", "Media", "Firmado", "Compilación")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioScreen(vm: StudioViewModel) {
    val config by vm.config.collectAsState()
    var tab by rememberSaveable { mutableIntStateOf(0) }

    var preview by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = { vm.closeProject() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Inicio") }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppAvatar(config, size = 32)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(config.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "v${config.versionName} (${config.versionCode}) · ${statusOf(config).label} · guardado automático",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { preview = true }) { Icon(Icons.Default.PlayArrow, "Vista previa") }
                    ThemeToggleButton(vm)
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            ScrollableTabRow(selectedTabIndex = tab, edgePadding = 8.dp) {
                TABS.forEachIndexed { i, title ->
                    Tab(selected = tab == i, onClick = { tab = i }, text = { Text(title) })
                }
            }
            if (tab == TABS.lastIndex) {
                BuildTab(vm, config)
            } else {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp)) {
                    val onChange: (AppConfig) -> Unit = { vm.updateConfig(it) }
                    when (tab) {
                        0 -> GeneralTab(config, onChange)
                        1 -> SitesTab(vm, config)
                        2 -> PermissionsTab(config, onChange)
                        3 -> WebViewTab(config, onChange)
                        4 -> SecurityTab(config, onChange)
                        5 -> UiTab(config, onChange)
                        6 -> MediaTab(config, onChange)
                        7 -> SigningTab(vm, config, onChange)
                    }
                    Spacer(Modifier.padding(24.dp))
                }
            }
        }
    }
    if (preview) PreviewDialog(config) { preview = false }
}

@Composable
private fun GeneralTab(c: AppConfig, onChange: (AppConfig) -> Unit) {
    SectionCard("En el inicio") {
        Text("Color", style = MaterialTheme.typography.labelMedium)
        Row(Modifier.padding(vertical = 6.dp)) {
            APP_COLORS.forEach { col ->
                OutlinedButton(
                    onClick = { onChange(c.copy(color = col)) },
                    modifier = Modifier.padding(end = 4.dp).width(36.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(containerColor = androidx.compose.ui.graphics.Color(col)),
                ) { if (col == c.color) Text("✓", color = androidx.compose.ui.graphics.Color.White) }
            }
        }
        TextRow("Emoji", c.emoji) { onChange(c.copy(emoji = it.take(2))) }
        TextRow("Notas", c.notes, supporting = "Ideas, pendientes, para quién es...") { onChange(c.copy(notes = it)) }
    }
    SectionCard("Identidad") {
        TextRow("Nombre de la app", c.name) { onChange(c.copy(name = it)) }
        TextRow("Nombre de paquete", c.packageName, supporting = "Ej.: com.abry.miapp") {
            onChange(c.copy(packageName = it.filter { ch -> ch.isLetterOrDigit() || ch == '.' || ch == '_' }))
        }
        IntRow("Versión (código)", c.versionCode) { onChange(c.copy(versionCode = it)) }
        TextRow("Versión (nombre)", c.versionName) { onChange(c.copy(versionName = it)) }
    }
    SectionCard("Modo de compilación") {
        ChoiceRow("Modo", BuildMode.entries.toList(), c.buildMode, {
            when (it) { BuildMode.ONLINE -> "Online"; BuildMode.OFFLINE -> "Offline"; BuildMode.HYBRID -> "Híbrido" }
        }) { onChange(c.copy(buildMode = it)) }
        if (c.buildMode == BuildMode.ONLINE) {
            ChoiceRow("Arquitectura de navegación", OnlineSubMode.entries.toList(), c.onlineSubMode, {
                if (it == OnlineSubMode.SINGLE_SITE) "Sitio único" else "Multisitio"
            }) { onChange(c.copy(onlineSubMode = it)) }
        }
        if (c.onlineSubMode == OnlineSubMode.SINGLE_SITE || c.buildMode != BuildMode.ONLINE) {
            TextRow("URL de inicio", c.startUrl, KeyboardType.Uri) { onChange(c.copy(startUrl = it.trim())) }
        } else {
            Text("Los sitios se configuran en la pestaña Sitios.", style = MaterialTheme.typography.bodySmall)
        }
    }
    SectionCard("SDK") {
        IntRow("minSdk", c.minSdk) { onChange(c.copy(minSdk = it)) }
        IntRow("targetSdk", c.targetSdk) { onChange(c.copy(targetSdk = it)) }
    }
}

@Composable
private fun SitesTab(vm: StudioViewModel, c: AppConfig) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var newUrl by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    val ms = c.multiSiteConfig
    val nav = c.uiConfig.multiSiteNavigation

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val text = try {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
            } catch (e: Exception) { "" }
            val r = vm.importMarkdown(text)
            message = buildString {
                append("Importados: ${r.accepted.size}. Rechazados: ${r.rejected.size}.")
                r.rejected.take(5).forEach { (line, raw) -> append("\nLínea $line: ${raw.take(60)}") }
                if (r.rejected.size > 5) append("\n…")
            }
        }
    }

    fun setNav(style: NavigationStyle? = null, pos: NavigationPosition? = null, dir: SidebarDirection? = null, fpos: FloatingPosition? = null) {
        val newMs = ms.copy(
            navigationStyle = style ?: ms.navigationStyle,
            navigationPosition = pos ?: ms.navigationPosition,
            sidebarDirection = dir ?: ms.sidebarDirection,
            floatingPosition = fpos ?: ms.floatingPosition,
        )
        val newNav = nav.copy(
            style = newMs.navigationStyle, position = newMs.navigationPosition,
            sidebarDirection = newMs.sidebarDirection, floatingPosition = newMs.floatingPosition,
        )
        vm.updateConfig(c.copy(multiSiteConfig = newMs, uiConfig = c.uiConfig.copy(multiSiteNavigation = newNav)))
    }

    if (c.onlineSubMode != OnlineSubMode.MULTI_SITE || c.buildMode != BuildMode.ONLINE) {
        SectionCard("Modo multisitio") {
            Text("Estos sitios se usan cuando el modo es Online → Multisitio.")
            Spacer(Modifier.padding(4.dp))
            Button(onClick = { vm.updateConfig(c.copy(buildMode = BuildMode.ONLINE, onlineSubMode = OnlineSubMode.MULTI_SITE)) }) {
                Text("Activar multisitio")
            }
        }
    }

    SectionCard("Estilo de navegación") {
        ChoiceRow("Estilo", NavigationStyle.entries.toList(), ms.navigationStyle, {
            when (it) { NavigationStyle.TABS -> "Pestañas"; NavigationStyle.SIDEBAR -> "Barra lateral"; NavigationStyle.FLOATING -> "Menú flotante" }
        }) { setNav(style = it) }
        when (ms.navigationStyle) {
            NavigationStyle.TABS -> ChoiceRow("Posición", NavigationPosition.entries.toList(), ms.navigationPosition,
                { if (it == NavigationPosition.TOP) "Arriba" else "Abajo" }) { setNav(pos = it) }
            NavigationStyle.SIDEBAR -> {
                ChoiceRow("Botón de menú", NavigationPosition.entries.toList(), ms.navigationPosition,
                    { if (it == NavigationPosition.TOP) "Arriba" else "Abajo" }) { setNav(pos = it) }
                ChoiceRow("Lado de la barra", SidebarDirection.entries.toList(), ms.sidebarDirection,
                    { if (it == SidebarDirection.LEFT) "Izquierda" else "Derecha" }) { setNav(dir = it) }
            }
            NavigationStyle.FLOATING -> ChoiceRow("Píldora flotante", FloatingPosition.entries.toList(), ms.floatingPosition,
                { if (it == FloatingPosition.TOP) "Arriba" else "Abajo" }) { setNav(fpos = it) }
        }
    }

    SectionCard("Sitios (${ms.sites.size})") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = newUrl, onValueChange = { newUrl = it }, singleLine = true,
                label = { Text("https://…") }, modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Button(onClick = {
                if (vm.addSite(newUrl)) { newUrl = ""; message = "" } else message = "Solo se aceptan URLs que empiecen por https://"
            }) { Text("Añadir") }
        }
        Spacer(Modifier.padding(4.dp))
        OutlinedButton(onClick = { picker.launch("*/*") }, modifier = Modifier.fillMaxWidth()) {
            Text("Importar lista .md")
        }
        Text(
            "El .md solo acepta líneas con una URL https:// directa (con o sin viñeta). Se rechaza http:// y texto mezclado.",
            style = MaterialTheme.typography.bodySmall,
        )
        if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.bodySmall)
        ms.sites.forEach { site ->
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(site.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(site.url, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    vm.removeSite(site.id)
                }) { Icon(Icons.Filled.Close, contentDescription = "Quitar") }
            }
        }
    }

    SectionCard("Gestor de sitios activos") {
        SwitchRow("Permitir añadir sitios desde la app", ms.allowAddSitesAtRuntime) { vm.updateConfig(c.copy(multiSiteConfig = ms.copy(allowAddSitesAtRuntime = it))) }
        SwitchRow("Permitir quitar sitios", ms.allowRemoveSites) { vm.updateConfig(c.copy(multiSiteConfig = ms.copy(allowRemoveSites = it))) }
        SwitchRow("Pausar sitios inactivos", ms.pauseInactiveSites, "Ahorra batería y RAM") { vm.updateConfig(c.copy(multiSiteConfig = ms.copy(pauseInactiveSites = it))) }
        SwitchRow("Aislar procesos", ms.isolateProcesses, "Si un sitio colapsa no tumba la app") { vm.updateConfig(c.copy(multiSiteConfig = ms.copy(isolateProcesses = it))) }
        IntRow("Máximo de sitios activos a la vez", ms.maxConcurrentSites) { vm.updateConfig(c.copy(multiSiteConfig = ms.copy(maxConcurrentSites = it))) }
    }
}

@Composable
private fun PermissionsTab(c: AppConfig, onChange: (AppConfig) -> Unit) {
    val p = c.permissions
    fun set(n: com.rhoaias.studio.domain.model.PermissionConfig) = onChange(c.copy(permissions = n))
    SectionCard("Almacenamiento") {
        SwitchRow("Leer almacenamiento", p.storageRead) { set(p.copy(storageRead = it)) }
        SwitchRow("Escribir almacenamiento", p.storageWrite) { set(p.copy(storageWrite = it)) }
    }
    SectionCard("Hardware") {
        SwitchRow("Cámara", p.camera) { set(p.copy(camera = it)) }
        SwitchRow("Micrófono", p.microphone) { set(p.copy(microphone = it)) }
        SwitchRow("Ubicación", p.location) { set(p.copy(location = it)) }
        SwitchRow("Vibración", p.vibrate) { set(p.copy(vibrate = it)) }
    }
    SectionCard("Conectividad") {
        SwitchRow("Bluetooth: conectar", p.bluetoothConnect) { set(p.copy(bluetoothConnect = it)) }
        SwitchRow("Bluetooth: buscar", p.bluetoothScan) { set(p.copy(bluetoothScan = it)) }
        SwitchRow("Estado Wi-Fi", p.wifiState) { set(p.copy(wifiState = it)) }
    }
    SectionCard("Sistema") {
        SwitchRow("Mantener pantalla encendida", p.wakeLock) { set(p.copy(wakeLock = it)) }
        SwitchRow("Superposición (ventana flotante)", p.systemAlertWindow) { set(p.copy(systemAlertWindow = it)) }
        SwitchRow("Notificaciones", p.notifications) { set(p.copy(notifications = it)) }
        SwitchRow("Instalar paquetes", p.installPackages) { set(p.copy(installPackages = it)) }
    }
}

@Composable
private fun WebViewTab(c: AppConfig, onChange: (AppConfig) -> Unit) {
    val w = c.webViewSettings
    fun set(n: com.rhoaias.studio.domain.model.WebViewSettingsConfig) = onChange(c.copy(webViewSettings = n))
    SectionCard("Identidad del navegador") {
        TextRow("User-Agent personalizado", w.customUserAgent, supporting = "Vacío = el del sistema") { set(w.copy(customUserAgent = it)) }
        SwitchRow("Forzar versión de escritorio", w.forceDesktopMode) { set(w.copy(forceDesktopMode = it)) }
        SwitchRow("Bloquear enlaces externos (target=_blank)", w.blockExternalLinks) { set(w.copy(blockExternalLinks = it)) }
    }
    SectionCard("Motor") {
        SwitchRow("JavaScript", w.javaScriptEnabled) { set(w.copy(javaScriptEnabled = it)) }
        SwitchRow("Interfaz JavaScript nativa", w.enableJavaScriptInterface) { set(w.copy(enableJavaScriptInterface = it)) }
        SwitchRow("Bloquear diálogos JS", w.blockJsDialogs) { set(w.copy(blockJsDialogs = it)) }
        SwitchRow("Contenido mixto", w.allowMixedContent) { set(w.copy(allowMixedContent = it)) }
        SwitchRow("Safe Browsing", w.safeBrowsingEnabled) { set(w.copy(safeBrowsingEnabled = it)) }
        SwitchRow("Ignorar errores SSL", w.ignoreSslErrors, "No recomendado") { set(w.copy(ignoreSslErrors = it)) }
        SwitchRow("Recuperarse si el WebView colapsa", w.autoRecoverCrash) { set(w.copy(autoRecoverCrash = it)) }
        SwitchRow("Mostrar páginas de error", w.showErrorPages) { set(w.copy(showErrorPages = it)) }
    }
    SectionCard("Almacenamiento web") {
        SwitchRow("DOM Storage (local/sessionStorage)", w.domStorageEnabled) { set(w.copy(domStorageEnabled = it)) }
        SwitchRow("IndexedDB", w.enableIndexedDB) { set(w.copy(enableIndexedDB = it)) }
        SwitchRow("Web SQL", w.enableWebSQL) { set(w.copy(enableWebSQL = it)) }
        SwitchRow("Base de datos", w.databaseEnabled) { set(w.copy(databaseEnabled = it)) }
        SwitchRow("Usar caché", w.useCache) { set(w.copy(useCache = it)) }
    }
    SectionCard("Cookies y sesión") {
        SwitchRow("Cookies de terceros", w.allowThirdPartyCookies, "Necesario para Cloudflare y algunos logins") { set(w.copy(allowThirdPartyCookies = it)) }
        SwitchRow("Guardar cookies en disco", w.persistCookies, "Mantiene la sesión iniciada") { set(w.copy(persistCookies = it)) }
        SwitchRow("Sesión nueva al abrir", w.clearCookiesOnNewSession, "Borra cookies al iniciar") { set(w.copy(clearCookiesOnNewSession = it)) }
        SwitchRow("Guardar formularios", w.saveFormData) { set(w.copy(saveFormData = it)) }
    }
    SectionCard("Vista") {
        SwitchRow("Zoom", w.supportZoom) { set(w.copy(supportZoom = it)) }
        SwitchRow("Controles de zoom", w.builtInZoomControls) { set(w.copy(builtInZoomControls = it)) }
        IntRow("Tamaño de texto (%)", w.textZoomPercent) { set(w.copy(textZoomPercent = it)) }
        SwitchRow("Modo oscuro forzado", w.forceDarkMode) { set(w.copy(forceDarkMode = it)) }
        SwitchRow("Oscurecer sitios no adaptados", w.autoDarkModeAlgorithm) { set(w.copy(autoDarkModeAlgorithm = it)) }
        SwitchRow("Cargar imágenes", w.loadsImagesAutomatically) { set(w.copy(loadsImagesAutomatically = it)) }
    }
    SectionCard("Sensores y medios") {
        SwitchRow("Geolocalización", w.allowGeolocation) { set(w.copy(allowGeolocation = it)) }
        SwitchRow("Medios protegidos (DRM)", w.allowProtectedMedia) { set(w.copy(allowProtectedMedia = it)) }
        SwitchRow("Medios requieren toque", w.mediaPlaybackRequiresUserGesture) { set(w.copy(mediaPlaybackRequiresUserGesture = it)) }
    }
}

@Composable
private fun SecurityTab(c: AppConfig, onChange: (AppConfig) -> Unit) {
    val s = c.securityConfig
    fun set(n: com.rhoaias.studio.domain.model.SecurityConfig) = onChange(c.copy(securityConfig = n))
    SectionCard("Ad-Blocker") {
        SwitchRow("Activar bloqueador", s.enableAdBlocker) { set(s.copy(enableAdBlocker = it)) }
        SwitchRow("Banners", s.blockBanners) { set(s.copy(blockBanners = it)) }
        SwitchRow("Pop-ups", s.blockPopups) { set(s.copy(blockPopups = it)) }
        SwitchRow("Pop-unders", s.blockPopunders) { set(s.copy(blockPopunders = it)) }
        SwitchRow("Anuncios nativos", s.blockNativeAds) { set(s.copy(blockNativeAds = it)) }
        SwitchRow("Anuncios de video", s.blockVideoAds) { set(s.copy(blockVideoAds = it)) }
    }
    SectionCard("Anti-rastreo") {
        SwitchRow("Protección de privacidad", s.enablePrivacyGuard) { set(s.copy(enablePrivacyGuard = it)) }
        SwitchRow("Cookies de rastreo", s.blockTrackingCookies) { set(s.copy(blockTrackingCookies = it)) }
        SwitchRow("Píxeles de seguimiento", s.blockTrackingPixels) { set(s.copy(blockTrackingPixels = it)) }
        SwitchRow("Fingerprinting", s.blockFingerprinting) { set(s.copy(blockFingerprinting = it)) }
        SwitchRow("Analítica y mapas de calor", s.blockAnalyticsScripts) { set(s.copy(blockAnalyticsScripts = it)) }
        SwitchRow("Widgets sociales", s.blockSocialWidgets) { set(s.copy(blockSocialWidgets = it)) }
        SwitchRow("Parámetros de URL (UTM, fbclid)", s.blockUrlTrackers) { set(s.copy(blockUrlTrackers = it)) }
        SwitchRow("Redirecciones de rastreo", s.blockRedirectTracking) { set(s.copy(blockRedirectTracking = it)) }
    }
    SectionCard("Almacenamiento") {
        SwitchRow("Supercookies", s.blockSupercookies) { set(s.copy(blockSupercookies = it)) }
        SwitchRow("Bloquear Local Storage", s.blockLocalStorage) { set(s.copy(blockLocalStorage = it)) }
    }
}

@Composable
private fun UiTab(c: AppConfig, onChange: (AppConfig) -> Unit) {
    val u = c.uiConfig
    val t = u.toolbar
    fun set(n: com.rhoaias.studio.domain.model.UiConfig) = onChange(c.copy(uiConfig = n))
    SectionCard("Barra de herramientas") {
        SwitchRow("Mostrar barra", t.visible) { set(u.copy(toolbar = t.copy(visible = it))) }
        SwitchRow("Título", t.showTitle) { set(u.copy(toolbar = t.copy(showTitle = it))) }
        SwitchRow("URL", t.showUrl) { set(u.copy(toolbar = t.copy(showUrl = it))) }
        SwitchRow("Atrás", t.showBackButton) { set(u.copy(toolbar = t.copy(showBackButton = it))) }
        SwitchRow("Adelante", t.showForwardButton) { set(u.copy(toolbar = t.copy(showForwardButton = it))) }
        SwitchRow("Recargar", t.showReloadButton) { set(u.copy(toolbar = t.copy(showReloadButton = it))) }
        SwitchRow("Consola", t.showConsoleButton) { set(u.copy(toolbar = t.copy(showConsoleButton = it))) }
        SwitchRow("Buscar", t.showSearchButton) { set(u.copy(toolbar = t.copy(showSearchButton = it))) }
        TextRow("Color de fondo", t.backgroundColor) { set(u.copy(toolbar = t.copy(backgroundColor = it))) }
        TextRow("Color de texto", t.textColor) { set(u.copy(toolbar = t.copy(textColor = it))) }
    }
    SectionCard("Interacción") {
        SwitchRow("Pantalla completa", u.fullscreenEnabled) { set(u.copy(fullscreenEnabled = it)) }
        ChoiceRow("Menú de pulsación larga", ContextMenuStyle.entries.toList(), u.contextMenuStyle, {
            when (it) { ContextMenuStyle.FULL -> "Completo"; ContextMenuStyle.SIMPLE -> "Simple"; ContextMenuStyle.IOS_STYLE -> "Estilo iOS"; ContextMenuStyle.NONE -> "Ninguno" }
        }) { set(u.copy(contextMenuStyle = it)) }
        SwitchRow("Seleccionar texto", u.allowTextSelection) { set(u.copy(allowTextSelection = it)) }
        SwitchRow("Copiar y pegar", u.allowCopyPaste) { set(u.copy(allowCopyPaste = it)) }
        ChoiceRow("Teclado", listOf(SoftInputMode.ADJUST_RESIZE, SoftInputMode.ADJUST_PAN), u.softInputMode, {
            if (it == SoftInputMode.ADJUST_RESIZE) "Redimensiona" else "Se superpone"
        }) { set(u.copy(softInputMode = it)) }
        SwitchRow("Recordar posición de scroll", u.saveScrollPosition) { set(u.copy(saveScrollPosition = it, restoreScrollPosition = it)) }
        SwitchRow("Preservar historial al retroceder", u.preserveHistoryState) { set(u.copy(preserveHistoryState = it)) }
    }
    SectionCard("Material 3") {
        SwitchRow("Color dinámico", u.useDynamicColor) { set(u.copy(useDynamicColor = it)) }
        SwitchRow("Vibración háptica", u.enableHapticFeedback) { set(u.copy(enableHapticFeedback = it)) }
        SwitchRow("Animaciones de carga", u.enableShimmerLoading) { set(u.copy(enableShimmerLoading = it)) }
        SwitchRow("Transiciones suaves", u.enableSmoothTransitions) { set(u.copy(enableSmoothTransitions = it)) }
        SwitchRow("Permitir tráfico http (sin cifrar)", u.usesCleartextTraffic) { set(u.copy(usesCleartextTraffic = it)) }
    }
}

@Composable
private fun MediaTab(c: AppConfig, onChange: (AppConfig) -> Unit) {
    val m = c.mediaConfig
    fun set(n: com.rhoaias.studio.domain.model.MediaConfig) = onChange(c.copy(mediaConfig = n))
    SectionCard("Reproducción") {
        SwitchRow("Autoplay", m.autoPlay) { set(m.copy(autoPlay = it)) }
        SwitchRow("Reproducción en segundo plano", m.backgroundPlayback) { set(m.copy(backgroundPlayback = it)) }
        SwitchRow("Controles en pantalla de bloqueo", m.lockScreenControls) { set(m.copy(lockScreenControls = it)) }
        SwitchRow("Android Auto", m.androidAuto) { set(m.copy(androidAuto = it)) }
    }
}

@Composable
private fun SigningTab(vm: StudioViewModel, c: AppConfig, onChange: (AppConfig) -> Unit) {
    val s = c.signingConfig
    fun set(n: com.rhoaias.studio.domain.model.SigningConfig) = onChange(c.copy(signingConfig = n))
    SectionCard("Firma") {
        Text(
            "Sin keystore propio, el APK se firma con la clave de depuración de Termux: sirve para instalarlo, no para Play Store.",
            style = MaterialTheme.typography.bodySmall,
        )
        Text(
            "Para actualizar una app ya instalada, cada versión debe ir firmada con la MISMA clave. Lo más fácil: crea una clave propia para esta app una sola vez.",
            style = MaterialTheme.typography.bodySmall,
        )
        Spacer(Modifier.padding(4.dp))
        Button(onClick = { vm.createKeystore() }) { Text(if (s.enabled && s.storeFile.contains("rho-aias-claves")) "Revisar clave de esta app" else "Crear clave propia (en Termux)") }
        Spacer(Modifier.padding(4.dp))
        SwitchRow("Usar keystore propio", s.enabled) { set(s.copy(enabled = it)) }
        if (s.enabled) {
            TextRow("Ruta del keystore (en Termux)", s.storeFile, supporting = "Ej.: ~/claves/mi.jks") { set(s.copy(storeFile = it)) }
            TextRow("Contraseña del keystore", s.storePassword, secret = true) { set(s.copy(storePassword = it)) }
            TextRow("Alias", s.keyAlias) { set(s.copy(keyAlias = it)) }
            TextRow("Contraseña de la clave", s.keyPassword, secret = true) { set(s.copy(keyPassword = it)) }
        }
    }
}
