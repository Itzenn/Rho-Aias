package com.rhoaias.webview

import android.annotation.SuppressLint
import android.app.Activity
import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.view.KeyEvent
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.webkit.ConsoleMessage
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.PopupMenu
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.snackbar.Snackbar
import androidx.appcompat.widget.Toolbar
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleObserver
import androidx.lifecycle.OnLifecycleEvent
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import com.rhoaias.webview.config.BuildConfig
import com.rhoaias.webview.config.NavigationStyle
import com.rhoaias.webview.config.WebViewSettings
import com.rhoaias.webview.multisite.FloatingManager
import com.rhoaias.webview.multisite.MultiSiteBrowserManager
import com.rhoaias.webview.multisite.MultiSiteTaskManager
import com.rhoaias.webview.multisite.SidebarManager
import com.rhoaias.webview.multisite.TabLayoutManager
import com.rhoaias.webview.security.AdBlocker
import com.rhoaias.webview.security.CookieManager
import com.rhoaias.webview.security.CorsBypass
import com.rhoaias.webview.security.PrivacyGuard
import com.rhoaias.webview.storage.CookiePersister
import com.rhoaias.webview.storage.WebStorageManager
import com.rhoaias.webview.ui.ContextMenuHandler
import com.rhoaias.webview.ui.FullscreenManager
import com.rhoaias.webview.ui.ToolbarController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File

/**
 * Activity principal de la app generada.
 * Soporta Single-Site y Multi-Site (Tabs, Sidebar, Floating) con Task Manager.
 */
class MainActivity : AppCompatActivity() {

    private val tag = "MainActivity"
    private lateinit var webView: WebView
    private lateinit var toolbar: Toolbar
    private lateinit var drawerLayout: DrawerLayout
    private lateinit var webviewsContainer: FrameLayout
    private lateinit var floatingPillContainer: FrameLayout
    private lateinit var floatingModalContainer: FrameLayout
    private lateinit var taskManagerContainer: FrameLayout
    private lateinit var tabsContainer: FrameLayout
    private lateinit var fabTaskManager: FloatingActionButton

    private lateinit var webViewEngine: WebViewEngine
    private lateinit var settings: WebViewSettings
    private lateinit var toolbarController: ToolbarController
    private lateinit var fullscreenManager: FullscreenManager
    private lateinit var contextMenuHandler: ContextMenuHandler

    // Multi-Site
    private var multiSiteManager: MultiSiteBrowserManager? = null
    private var tabLayoutManager: TabLayoutManager? = null
    private var sidebarManager: SidebarManager? = null
    private var floatingManager: FloatingManager? = null
    private var taskManager: MultiSiteTaskManager? = null

    private lateinit var cookieManager: CookieManager
    private lateinit var cookiePersister: CookiePersister
    private lateinit var webStorageManager: WebStorageManager
    private val fileCallback = FileCallbackHandler(this)
    private val REQUEST_PERMISSIONS = 1000
    private var permissionsToRequest = mutableListOf<String>()

    private var isMultiSiteMode = false
    private var currentMode: NavigationStyle = NavigationStyle.TABS

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Solo en builds debug: forzar un crash para probar la pantalla de error
        val debuggable = (applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (debuggable && intent?.getBooleanExtra("rhoaias_test_crash", false) == true) {
            throw IllegalStateException("Crash de prueba del capturador de errores")
        }
        setContentView(R.layout.activity_main)

        // Cargar configuración
        settings = loadSettings()

        // Detectar modo multi-site
        isMultiSiteMode = settings.buildMode == WebViewSettings.BuildMode.ONLINE &&
            settings.onlineSubMode == WebViewSettings.OnlineSubMode.MULTI_SITE
        currentMode = settings.multiSiteConfig.navigationStyle

        // Inicializar vistas
        initializeViews()

        // Configurar toolbar
        setSupportActionBar(toolbar)

        // Inicializar componentes UI base
        toolbarController = ToolbarController(this, toolbar, settings.toolbarConfig)
        fullscreenManager = FullscreenManager(this, webView, toolbarController)
        contextMenuHandler = ContextMenuHandler(this, webView, settings.contextMenuStyle)

        // Inicializar seguridad y storage
        cookieManager = CookieManager(this)
        cookiePersister = CookiePersister(this)
        webStorageManager = WebStorageManager(this)
        cookieManager.configure(settings)

        if (isMultiSiteMode) {
            initializeMultiSite()
        } else {
            initializeSingleSite()
        }

        // Solicitar permisos runtime
        requestRuntimePermissions()

        // Manejar intent de deep link
        handleIntent(intent)
    }

    private fun initializeViews() {
        webView = findViewById(R.id.webview)
        toolbar = findViewById(R.id.toolbar)
        drawerLayout = findViewById(R.id.drawer_layout)
        webviewsContainer = findViewById(R.id.webviews_container)
        floatingPillContainer = findViewById(R.id.floating_pill_container)
        floatingModalContainer = findViewById(R.id.floating_modal_container)
        taskManagerContainer = findViewById(R.id.task_manager_container)
        tabsContainer = findViewById(R.id.tabs_container)
        fabTaskManager = findViewById(R.id.fab_task_manager)

        fabTaskManager.setOnClickListener { toggleTaskManager() }
    }

    private fun initializeSingleSite() {
        // Configuración single-site tradicional
        webViewEngine = WebViewEngine(
            activity = this,
            webView = webView,
            settings = settings,
            toolbarController = toolbarController,
            fullscreenManager = fullscreenManager,
            contextMenuHandler = contextMenuHandler
        )
        webViewEngine.initialize()
        webView.visibility = View.VISIBLE
        webviewsContainer.visibility = View.GONE
        tabsContainer.visibility = View.GONE
        fabTaskManager.visibility = View.GONE
    }

    private fun initializeMultiSite() {
        val multiSiteConfig = settings.multiSiteConfig
        val uiConfig = settings.uiConfig
        val multiNavConfig = uiConfig.multiSiteNavigation

        webView.visibility = View.GONE
        webviewsContainer.visibility = View.VISIBLE
        tabsContainer.visibility = View.VISIBLE
        fabTaskManager.visibility = View.VISIBLE

        // Crear MultiSiteBrowserManager
        multiSiteManager = MultiSiteBrowserManager(
            activity = this,
            settings = settings,
            multiSiteConfig = multiSiteConfig,
            uiConfig = uiConfig,
            toolbarController = toolbarController,
            container = webviewsContainer,
            onSiteChanged = { siteId ->
                runOnUiThread { updateUIForSite(siteId) }
            },
            onSiteClosed = { siteId ->
                runOnUiThread { onSiteClosed(siteId) }
            },
            onActiveSitesChanged = { sites ->
                runOnUiThread { updateNavigationUI(sites) }
            }
        )

        // Cargar sitios predefinidos
        if (multiSiteConfig.sites.isNotEmpty()) {
            multiSiteManager?.loadPredefinedSites(multiSiteConfig.sites)
        }

        // Inicializar navegación según estilo
        when (currentMode) {
            NavigationStyle.TABS -> initializeTabs()
            NavigationStyle.SIDEBAR -> initializeSidebar()
            NavigationStyle.FLOATING -> initializeFloating()
        }

        // Task Manager
        taskManager = MultiSiteTaskManager(
            context = this,
            container = taskManagerContainer,
            browserManager = multiSiteManager!!,
            onClose = { fabTaskManager.show() }
        )
        taskManager?.initialize()

        fabTaskManager.setOnClickListener { toggleTaskManager() }
    }

    private fun initializeTabs() {
        tabLayoutManager = TabLayoutManager(
            context = this,
            container = tabsContainer,
            config = settings.uiConfig.multiSiteNavigation,
            onTabSelected = { siteId -> multiSiteManager?.activateSite(siteId) },
            onTabClosed = { siteId -> multiSiteManager?.closeSite(siteId) },
            onOverflowMenu = { view -> showOverflowMenu(view) },
            onAddTab = { showAddSiteDialog() },
            getSites = { multiSiteManager?.getAllSites() ?: emptyList() },
            getActiveSiteId = { multiSiteManager?.getActiveSiteId() }
        )
        tabLayoutManager?.initialize(settings.multiSiteConfig.navigationPosition)

        // Agregar hamburger para overflow menu en toolbar
        toolbar.setNavigationOnClickListener { showOverflowMenu(toolbar) }
    }

    private fun initializeSidebar() {
        sidebarManager = SidebarManager(
            context = this,
            drawerLayout = drawerLayout,
            config = settings.uiConfig.multiSiteNavigation,
            onSiteSelected = { siteId -> multiSiteManager?.activateSite(siteId) },
            onSiteClosed = { siteId -> multiSiteManager?.closeSite(siteId) },
            onAddSite = { showAddSiteDialog() },
            getSites = { multiSiteManager?.getAllSites() ?: emptyList() },
            getActiveSiteId = { multiSiteManager?.getActiveSiteId() }
        )
        sidebarManager?.initialize(settings.multiSiteConfig.sidebarDirection, settings.multiSiteConfig.navigationPosition)

        // Botón hamburger en toolbar
        toolbar.setNavigationIcon(R.drawable.ic_menu)
        toolbar.setNavigationOnClickListener { sidebarManager?.toggleSidebar() }
    }

    private fun initializeFloating() {
        floatingManager = FloatingManager(
            context = this,
            container = floatingPillContainer,
            config = settings.uiConfig.multiSiteNavigation,
            onSiteSelected = { siteId ->
                multiSiteManager?.activateSite(siteId)
                floatingManager?.closeModal()
            },
            onSiteClosed = { siteId -> multiSiteManager?.closeSite(siteId) },
            onAddSite = { showAddSiteDialog() },
            getSites = { multiSiteManager?.getAllSites() ?: emptyList() },
            getActiveSiteId = { multiSiteManager?.getActiveSiteId() }
        )
        floatingManager?.initialize(settings.multiSiteConfig.floatingPosition)
    }

    private fun updateUIForSite(siteId: String) {
        multiSiteManager?.getSite(siteId)?.let { site ->
            toolbarController.updateTitle(site.name)
            toolbarController.updateUrl(site.url)
            // Actualizar navegación
            tabLayoutManager?.updateTabs()
            sidebarManager?.updateSites()
            floatingManager?.updateSites()
            taskManager?.refresh()
        }
    }

    private fun onSiteClosed(siteId: String) {
        tabLayoutManager?.updateTabs()
        sidebarManager?.updateSites()
        floatingManager?.updateSites()
        taskManager?.refresh()
    }

    private fun updateNavigationUI(sites: List<MultiSiteBrowserManager.SiteInstance>) {
        tabLayoutManager?.updateTabs()
        sidebarManager?.updateSites()
        floatingManager?.updateSites()
    }

    private fun updateUIForCurrentSite() {
        multiSiteManager?.getActiveSite()?.let { site ->
            updateUIForSite(site.id)
        }
    }

    private fun showAddSiteDialog() {
        val dialog = androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Añadir sitio")
            .setView(R.layout.dialog_add_site)
            .setPositiveButton("Añadir") { dialog, _ ->
                val view = (dialog as androidx.appcompat.app.AlertDialog).findViewById<android.widget.EditText>(R.id.et_site_url)
                val url = view?.text?.toString()?.trim().orEmpty()
                if (url.startsWith("https://")) {
                    val name = extractDomainName(url)
                    multiSiteManager?.addSite(name, url)
                } else {
                    Toast.makeText(this, "La URL debe iniciar con https://", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancelar", null)
            .create()
        dialog.show()
    }

    private fun extractDomainName(url: String): String {
        return try {
            val uri = java.net.URI(url)
            uri.host?.removePrefix("www.") ?: "Sitio"
        } catch (e: Exception) {
            "Sitio"
        }
    }

    private fun showOverflowMenu(anchor: View) {
        val popup = PopupMenu(this, anchor)
        popup.menuInflater.inflate(R.menu.overflow_menu, popup.menu)
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.overflow_add_site -> { showAddSiteDialog(); true }
                R.id.overflow_task_manager -> { toggleTaskManager(); true }
                R.id.overflow_new_session -> { multiSiteManager?.getActiveSite()?.webViewEngine?.clearSession(); true }
                R.id.overflow_clear_cache -> { multiSiteManager?.getActiveSite()?.webViewEngine?.clearCache(); true }
                R.id.overflow_settings -> { openSettings(); true }
                else -> false
            }
        }
        popup.show()
    }

    private fun toggleTaskManager() {
        if (taskManager != null) {
            if (taskManagerContainer.visibility == View.VISIBLE) {
                taskManager?.hide()
            } else {
                fabTaskManager.hide()
                taskManager?.show()
            }
        }
    }

    private fun loadSettings(): WebViewSettings {
        return try {
            val inputStream = assets.open("config.json")
            val json = inputStream.readBytes().decodeToString()
            inputStream.close()
            kotlinx.serialization.json.Json {
                ignoreUnknownKeys = true
                coerceInputValues = true
                isLenient = true
            }.decodeFromString<WebViewSettings>(json)
        } catch (e: Exception) {
            Log.w(tag, "No se pudo cargar config.json, usando defaults", e)
            WebViewSettings(
                applicationId = BuildConfig.APPLICATION_ID,
                appName = BuildConfig.APP_NAME,
                versionCode = BuildConfig.VERSION_CODE,
                versionName = BuildConfig.VERSION_NAME,
                buildMode = WebViewSettings.BuildMode.valueOf(BuildConfig.BUILD_MODE),
                minSdk = BuildConfig.MIN_SDK,
                targetSdk = BuildConfig.TARGET_SDK,
                startUrl = BuildConfig.START_URL,
            )
        }
    }

    private fun requestRuntimePermissions() {
        permissionsToRequest.clear()

        val permissionMap = mapOf(
            "android.permission.CAMERA" to settings.allowCamera,
            "android.permission.RECORD_AUDIO" to settings.allowMicrophone,
            "android.permission.ACCESS_FINE_LOCATION" to settings.allowLocation,
            "android.permission.ACCESS_COARSE_LOCATION" to settings.allowLocation,
            "android.permission.BLUETOOTH_CONNECT" to settings.allowBluetooth,
            "android.permission.BLUETOOTH_SCAN" to settings.allowBluetooth,
            "android.permission.ACCESS_WIFI_STATE" to settings.allowWifiState,
            "android.permission.WAKE_LOCK" to settings.allowWakeLock,
        )

        for ((permission, needed) in permissionMap) {
            if (needed && ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(permission)
            }
        }

        if (permissionsToRequest.isNotEmpty()) {
            ActivityCompat.requestPermissions(
                this,
                permissionsToRequest.toTypedArray(),
                REQUEST_PERMISSIONS
            )
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_PERMISSIONS) {
            for (i in permissions.indices) {
                if (grantResults[i] == PackageManager.PERMISSION_GRANTED) {
                    Log.d(tag, "Permiso concedido: ${permissions[i]}")
                } else {
                    Log.w(tag, "Permiso denegado: ${permissions[i]}")
                    Snackbar.make(webView, "Permiso denegado: ${permissions[i]}", Snackbar.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun handleIntent(intent: Intent?) {
        intent?.data?.let { uri ->
            if (settings.buildMode == WebViewSettings.BuildMode.ONLINE || settings.buildMode == WebViewSettings.BuildMode.HYBRID) {
                if (isMultiSiteMode) {
                    multiSiteManager?.getActiveSite()?.webViewEngine?.loadUrl(uri.toString())
                } else {
                    webViewEngine.loadUrl(uri.toString())
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        if (isMultiSiteMode) {
            multiSiteManager?.getActiveSite()?.webViewEngine?.onResume()
        } else {
            webViewEngine.onResume()
        }
        lifecycleScope.launch { cookiePersister.restoreCookies() }
    }

    override fun onPause() {
        super.onPause()
        if (isMultiSiteMode) {
            multiSiteManager?.getActiveSite()?.webViewEngine?.onPause()
        } else {
            webViewEngine.onPause()
        }
        lifecycleScope.launch { cookiePersister.saveAllCookies() }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isMultiSiteMode) {
            multiSiteManager?.onDestroy()
            taskManager?.destroy()
            tabLayoutManager?.destroy()
            sidebarManager?.destroy()
            floatingManager?.destroy()
        } else {
            webView.removeAllViews()
            webViewEngine.destroy()
        }
    }

    override fun onBackPressed() {
        if (taskManagerContainer.visibility == View.VISIBLE) {
            taskManager?.hide()
        } else if (floatingManager?.isModalOpen == true) {
            floatingManager?.closeModal()
        } else if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawers()
        } else if (isMultiSiteMode) {
            multiSiteManager?.getActiveSite()?.webViewEngine?.onBackPressed()
        } else {
            if (!webViewEngine.onBackPressed()) {
                super.onBackPressed()
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (isMultiSiteMode) {
            return multiSiteManager?.getActiveSite()?.webViewEngine?.onKeyDown(keyCode, event) == true ||
                super.onKeyDown(keyCode, event)
        }
        return webViewEngine.onKeyDown(keyCode, event) || super.onKeyDown(keyCode, event)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        fileCallback.onActivityResult(requestCode, resultCode, data)
        contextMenuHandler.onActivityResult(requestCode, resultCode, data)
    }

    // ============================================================
    // MENÚ DE TOOLBAR (Overflow)
    // ============================================================
    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        if (settings.toolbarConfig.showMenuButton) {
            menuInflater.inflate(R.menu.toolbar_menu, menu)
            menu?.findItem(R.id.action_new_session)?.isVisible = settings.clearCookiesOnNewSession
        }
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        val engine = if (isMultiSiteMode) multiSiteManager?.getActiveSite()?.webViewEngine else webViewEngine
        return when (item.itemId) {
            R.id.action_reload -> { engine?.reload(); true }
            R.id.action_back -> { engine?.goBack(); true }
            R.id.action_forward -> { engine?.goForward(); true }
            R.id.action_new_session -> { engine?.clearSession(); Toast.makeText(this, "Nueva sesión", Toast.LENGTH_SHORT).show(); true }
            R.id.action_clear_cache -> { engine?.clearCache(); Toast.makeText(this, "Caché limpiado", Toast.LENGTH_SHORT).show(); true }
            R.id.action_copy_url -> { copyToClipboard(engine?.getCurrentUrl() ?: ""); true }
            R.id.action_share -> { shareUrl(engine?.getCurrentUrl() ?: "", engine?.getTitle() ?: ""); true }
            R.id.action_find -> { engine?.getWebView()?.findAllAsync(""); true }
            R.id.action_settings -> { openSettings(); true }
            R.id.action_desktop_mode -> { toggleDesktopMode(); true }
            R.id.action_fullscreen -> { fullscreenManager.toggleFullscreen(); true }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun copyToClipboard(text: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("URL", text))
        Toast.makeText(this, "URL copiada", Toast.LENGTH_SHORT).show()
    }

    private fun shareUrl(url: String, title: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, url)
            putExtra(Intent.EXTRA_SUBJECT, title)
        }
        startActivity(Intent.createChooser(intent, "Compartir"))
    }

    private fun toggleDesktopMode() {
        val engine = if (isMultiSiteMode) multiSiteManager?.getActiveSite()?.webViewEngine else webViewEngine
        val ws = if (isMultiSiteMode) multiSiteManager?.getActiveSite()?.webView?.settings else webView.settings
        ws?.let {
            val newUa = if (settings.forceDesktopMode) {
                android.webkit.WebSettings.getDefaultUserAgent(this)
            } else {
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
            }
            it.userAgentString = newUa
            engine?.reload()
            Toast.makeText(this, if (settings.forceDesktopMode) "Modo Móvil" else "Modo Escritorio", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openSettings() {
        Toast.makeText(this, "Configuración no disponible en esta versión", Toast.LENGTH_SHORT).show()
    }
}

// ============================================================
// FileCallbackHandler
// ============================================================
class FileCallbackHandler(private val activity: Activity) {
    private var fileCallback: ValueCallback<Array<Uri>?>? = null
    private var singleFileCallback: ValueCallback<Uri?>? = null
    private val REQUEST_FILE_PICKER = 1001
    private val REQUEST_CAMERA = 1002

    fun handleFileChooser(
        callback: ValueCallback<Array<Uri>?>?,
        params: android.webkit.WebChromeClient.FileChooserParams?
    ): Boolean {
        fileCallback = callback
        val intent = Intent(Intent.ACTION_GET_CONTENT)
        intent.addCategory(Intent.CATEGORY_OPENABLE)
        params?.acceptTypes?.let { intent.type = it[0] }
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, params?.mode == android.webkit.WebChromeClient.FileChooserParams.MODE_OPEN_MULTIPLE)
        try {
            activity.startActivityForResult(Intent.createChooser(intent, "Seleccionar archivo"), REQUEST_FILE_PICKER)
            return true
        } catch (e: Exception) {
            fileCallback?.onReceiveValue(null)
            fileCallback = null
            return false
        }
    }

    fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        when (requestCode) {
            REQUEST_FILE_PICKER -> {
                fileCallback?.let { callback ->
                    if (resultCode == Activity.RESULT_OK) {
                        val results = if (data?.clipData != null) {
                            (0 until data.clipData!!.itemCount).map { data.clipData!!.getItemAt(it).uri }
                        } else {
                            data?.data?.let { listOf(it) } ?: emptyList()
                        }
                        callback.onReceiveValue(results.toTypedArray())
                    } else {
                        callback.onReceiveValue(null)
                    }
                    fileCallback = null
                }
            }
            REQUEST_CAMERA -> {
                singleFileCallback?.let { callback ->
                    if (resultCode == Activity.RESULT_OK) {
                        callback.onReceiveValue(data?.data)
                    } else {
                        callback.onReceiveValue(null)
                    }
                    singleFileCallback = null
                }
            }
        }
    }
}