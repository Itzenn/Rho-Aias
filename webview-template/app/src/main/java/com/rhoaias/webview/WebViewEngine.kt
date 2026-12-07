package com.rhoaias.webview

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.os.Build
import android.os.Environment
import android.os.Message
import android.provider.MediaStore
import android.util.Log
import android.view.KeyEvent
import android.view.View
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.GeolocationPermissions
import android.webkit.JavascriptInterface
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature
import com.rhoaias.webview.config.BuildConfig
import com.rhoaias.webview.config.WebViewSettings
import com.rhoaias.webview.security.AdBlocker
import com.rhoaias.webview.security.CookieManager as CustomCookieManager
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
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Motor principal del WebView - Corazón de la app generada.
 * Configura WebView con todas las características de seguridad, privacidad,
 * ad-blocking, permisos y UI según la configuración inyectada en build time.
 */
class WebViewEngine(
    private val activity: Activity,
    private val webView: WebView,
    private val settings: WebViewSettings,
    private val toolbarController: ToolbarController?,
    private val fullscreenManager: FullscreenManager?,
    private val contextMenuHandler: ContextMenuHandler?
) {

    private val tag = "WebViewEngine"
    private val adBlocker = AdBlocker()
    private val privacyGuard = PrivacyGuard()
    private val corsBypass = CorsBypass()
    private val cookieManager = CustomCookieManager(activity)
    private val cookiePersister = CookiePersister(activity)
    private val webStorageManager = WebStorageManager(activity)
    private val fileCallback = FileCallbackHandler(activity)
    private val jsInterface = WebAppInterface(activity, webView)
    private var currentUrl = settings.startUrl
    private val isLoading = AtomicBoolean(false)
    private val scope = CoroutineScope(Dispatchers.Main.immediate)

    @SuppressLint("SetJavaScriptEnabled", "AddJavascriptInterface")
    fun initialize() {
        configureWebSettings()
        configureWebViewClient()
        configureWebChromeClient()
        configureDownloadListener()
        injectJavaScriptInterfaces()
        loadStartUrl()
        setupCookiePersistence()
    }

    // ============================================================
    // CONFIGURACIÓN DE WEBSETTINGS
    // ============================================================
    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebSettings() {
        val ws = webView.settings.apply {
            // JavaScript y DOM
            javaScriptEnabled = settings.javaScriptEnabled
            domStorageEnabled = settings.domStorageEnabled
            databaseEnabled = settings.databaseEnabled
            setAppCacheEnabled(settings.appCacheEnabled)
            setAppCachePath(activity.cacheDir.absolutePath)
            setAppCacheMaxSize(1024 * 1024 * 50) // 50MB

            // Configuración de carga
            mixedContentMode = if (settings.allowMixedContent) {
                WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            } else {
                WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            }
            loadsImagesAutomatically = settings.loadsImagesAutomatically
            blockNetworkImage = settings.blockNetworkImages
            blockNetworkLoads = false

            // User Agent
            if (settings.customUserAgent.isNotBlank()) {
                userAgentString = settings.customUserAgent
            } else if (settings.forceDesktopMode) {
                userAgentString = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
            }

            // Viewport y zoom
            useWideViewPort = true
            loadWithOverviewMode = true
            supportZoom = settings.supportZoom
            builtInZoomControls = settings.builtInZoomControls
            displayZoomControls = false

            // Texto y selección
            setTextZoom(settings.textZoomPercent)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                // Selección de texto
            }

            // Cache
            cacheMode = if (settings.useCache) WebSettings.LOAD_DEFAULT else WebSettings.LOAD_NO_CACHE

            // Almacenamiento web
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                setMixedContentMode(mixedContentMode)
            }

            // Media playback
            mediaPlaybackRequiresUserGesture = settings.mediaPlaybackRequiresUserGesture

            // Configuraciones modernas (API 21+)
            if (WebViewFeature.isFeatureSupported(WebViewFeature.FORCE_DARK)) {
                WebSettingsCompat.setForceDark(ws, if (settings.forceDarkMode) {
                    WebSettingsCompat.FORCE_DARK_ON
                } else {
                    WebSettingsCompat.FORCE_DARK_OFF
                })
            }

            if (WebViewFeature.isFeatureSupported(WebViewFeature.SAFE_BROWSING)) {
                WebSettingsCompat.setSafeBrowsingEnabled(ws, settings.safeBrowsingEnabled)
            }

            // Scroll position restoration
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ws.isScrollBarFadingEnabled = true
            }

            // Form data
            saveFormData = settings.saveFormData
            savePassword = settings.savePasswords
        }
    }

    // ============================================================
    // WEBCHROMECLIENT - UI, Permisos, Consola, Fullscreen
    // ============================================================
    private fun configureWebChromeClient() {
        webView.webChromeClient = object : WebChromeClient() {

            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                toolbarController?.updateProgress(newProgress)
                if (newProgress == 100) {
                    toolbarController?.onLoadFinished()
                }
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                toolbarController?.updateTitle(title ?: "")
            }

            override fun onReceivedIcon(view: WebView?, icon: Bitmap?) {
                toolbarController?.updateFavicon(icon)
            }

            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>?>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                return fileCallback.handleFileChooser(filePathCallback, fileChooserParams)
            }

            // Geolocation permissions
            override fun onGeolocationPermissionsShowPrompt(
                origin: String?,
                callback: GeolocationPermissions.Callback?
            ) {
                val allowed = settings.allowGeolocation && privacyGuard.isOriginAllowed(origin ?: "")
                callback?.invoke(origin ?: "", allowed, false)
            }

            // Permissions API (camera, microphone, etc.)
            @RequiresApi(Build.VERSION_CODES.LOLLIPOP)
            override fun onPermissionRequest(request: PermissionRequest?) {
                val resources = request?.resources ?: return
                val origin = request?.origin?.toString() ?: ""
                val allowedResources = resources.filter { res ->
                    when (res) {
                        PermissionRequest.RESOURCE_VIDEO_CAPTURE -> settings.allowCamera && privacyGuard.isOriginAllowed(origin)
                        PermissionRequest.RESOURCE_AUDIO_CAPTURE -> settings.allowMicrophone && privacyGuard.isOriginAllowed(origin)
                        PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID -> settings.allowProtectedMedia
                        else -> false
                    }
                }
                if (allowedResources.isNotEmpty()) {
                    request?.grant(allowedResources.toTypedArray())
                } else {
                    request?.deny()
                }
            }

            // JavaScript dialogs
            override fun onJsAlert(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
                if (settings.blockJsDialogs) {
                    result?.cancel()
                    return true
                }
                return super.onJsAlert(view, url, message, result)
            }

            override fun onJsConfirm(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
                if (settings.blockJsDialogs) {
                    result?.cancel()
                    return true
                }
                return super.onJsConfirm(view, url, message, result)
            }

            override fun onJsPrompt(view: WebView?, url: String?, message: String?, defaultValue: String?, result: JsPromptResult?): Boolean {
                if (settings.blockJsDialogs) {
                    result?.cancel()
                    return true
                }
                return super.onJsPrompt(view, url, message, defaultValue, result)
            }

            // Console messages
            override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                if (BuildConfig.DEBUG) {
                    Log.d(tag, "Console[${consoleMessage?.messageLevel()}] ${consoleMessage?.message()} (${consoleMessage?.sourceId()}:${consoleMessage?.lineNumber()})")
                }
                return super.onConsoleMessage(consoleMessage)
            }

            // Fullscreen video
            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                fullscreenManager?.enterFullscreen(view, callback)
            }

            override fun onHideCustomView() {
                fullscreenManager?.exitFullscreen()
            }

            // Context menu (long press)
            override fun onLongPressHitTestResult(hitTestResult: android.webkit.WebView.HitTestResult?) {
                hitTestResult?.let { result ->
                    contextMenuHandler?.showContextMenu(activity, webView, result)
                }
            }
        }
    }

    // ============================================================
    // WEBVIEWCLIENT - Navegación, Seguridad, Ad-Block, CORS
    // ============================================================
    private fun configureWebViewClient() {
        webView.webViewClient = object : WebViewClient() {

            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val url = request?.url.toString() ?: return false
                currentUrl = url

                // Manejar esquemas especiales
                return when {
                    url.startsWith("tel:") -> openExternal(url)
                    url.startsWith("mailto:") -> openExternal(url)
                    url.startsWith("intent:") -> openExternal(url)
                    url.startsWith("market:") -> openExternal(url)
                    settings.blockExternalLinks && !isSameOrigin(url) -> {
                        showToast("Enlaces externos bloqueados")
                        true
                    }
                    else -> false // Cargar dentro del WebView
                }
            }

            override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                val url = request?.url.toString() ?: return null

                // Ad-blocking y privacy guard
                if (adBlocker.shouldBlock(url) || privacyGuard.shouldBlockRequest(url)) {
                    return WebResourceResponse("text/plain", "utf-8", java.io.ByteArrayInputStream(byteArrayOf()))
                }

                // CORS Bypass para recursos locales (modo offline/híbrido)
                if (corsBypass.shouldBypass(url, settings.buildMode)) {
                    return corsBypass.createBypassResponse(url)
                }

                return null // Carga normal
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                isLoading.set(true)
                currentUrl = url ?: currentUrl
                toolbarController?.onPageStarted(url)
                cookieManager.onPageStarted(url)
                scope.launch { cookiePersister.saveCookiesForUrl(currentUrl) }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                isLoading.set(false)
                currentUrl = url ?: currentUrl
                toolbarController?.onPageFinished(url)
                cookieManager.onPageFinished(url)

                // Inyectar CSS/JS personalizado post-carga
                injectPostLoadScripts()

                // Guardar posición de scroll si está habilitado
                if (settings.saveScrollPosition) {
                    saveScrollPosition()
                }

                // Restaurar scroll si hay posición guardada
                if (settings.restoreScrollPosition) {
                    restoreScrollPosition()
                }

                scope.launch { cookiePersister.saveCookiesForUrl(currentUrl) }
            }

            override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                toolbarController?.onReceivedError(error?.description.toString())
                if (settings.showErrorPages && !isLoading.get()) {
                    loadErrorPage(error?.description.toString())
                }
            }

            override fun onReceivedSslError(view: WebView?, handler: android.webkit.SslErrorHandler?, error: SslError?) {
                if (settings.ignoreSslErrors) {
                    handler?.proceed()
                } else {
                    handler?.cancel()
                    showToast("Error SSL: ${error?.primaryError}")
                }
            }

            override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                Log.e(tag, "Render process gone: ${detail?.toString()}")
                if (settings.autoRecoverCrash) {
                    webView.reload()
                    return true
                }
                return false
            }

            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                super.doUpdateVisitedHistory(view, url, isReload)
                currentUrl = url ?: currentUrl
                toolbarController?.updateUrl(url)
            }
        }
    }

    // ============================================================
    // DESCARGAS
    // ============================================================
    private fun configureDownloadListener() {
        webView.downloadListener = DownloadListener { url, userAgent, contentDisposition, mimetype, contentLength ->
            if (settings.allowDownloads) {
                startDownload(url, userAgent, contentDisposition, mimetype)
            } else {
                showToast("Descargas deshabilitadas")
            }
        }
    }

    // ============================================================
    // JAVASCRIPT INTERFACES
    // ============================================================
    private fun injectJavaScriptInterfaces() {
        if (settings.enableJavaScriptInterface) {
            webView.addJavascriptInterface(jsInterface, "RhoAias")
        }
    }

    // ============================================================
    // POST-LOAD SCRIPTS (CSS/JS personalizado)
    // ============================================================
    private fun injectPostLoadScripts() {
        // Forzar modo oscuro en sitios que no lo soportan
        if (settings.forceDarkMode && settings.autoDarkModeAlgorithm) {
            webView.evaluateJavascript("""
                (function() {
                    var style = document.createElement('style');
                    style.id = 'rho-aias-dark-mode';
                    style.textContent = '
                        html { filter: invert(1) hue-rotate(180deg); }
                        img, video, iframe, canvas, svg { filter: invert(1) hue-rotate(180deg); }
                        [style*="background"] { filter: invert(1) hue-rotate(180deg) !important; }
                    ';
                    document.head.appendChild(style);
                })();
            """.trimIndent(), null)
        }

        // Bloquear selección de texto si está configurado
        if (settings.blockTextSelection) {
            webView.evaluateJavascript("""
                document.body.style.userSelect = 'none';
                document.body.style.webkitUserSelect = 'none';
                document.body.onselectstart = function() { return false; };
            """.trimIndent(), null)
        }

        // Bloquear copiar/pegar
        if (settings.blockCopyPaste) {
            webView.evaluateJavascript("""
                document.addEventListener('copy', function(e) { e.preventDefault(); }, true);
                document.addEventListener('cut', function(e) { e.preventDefault(); }, true);
                document.addEventListener('paste', function(e) { e.preventDefault(); }, true);
            """.trimIndent(), null)
        }

        // Bloquear clic derecho / context menu
        if (settings.blockContextMenu) {
            webView.evaluateJavascript("""
                document.addEventListener('contextmenu', function(e) { e.preventDefault(); }, true);
            """.trimIndent(), null)
        }
    }

    // ============================================================
    // PERSISTENCIA DE COOKIES Y STORAGE
    // ============================================================
    private fun setupCookiePersistence() {
        if (settings.persistCookies) {
            cookiePersister.restoreCookies()
            // Guardar periódicamente
            scope.launch {
                while (true) {
                    kotlinx.coroutines.delay(30_000) // 30 seg
                    cookiePersister.saveAllCookies()
                }
            }
        }

        if (settings.enableIndexedDB || settings.enableWebSQL) {
            webStorageManager.initialize()
        }
    }

    private fun saveScrollPosition() {
        webView.evaluateJavascript("JSON.stringify({x: window.scrollX, y: window.scrollY})") { result ->
            try {
                val prefs = activity.getSharedPreferences("scroll_pos", Context.MODE_PRIVATE)
                prefs.edit().putString(currentUrl, result).apply()
            } catch (e: Exception) {
                Log.w(tag, "Error saving scroll position", e)
            }
        }
    }

    private fun restoreScrollPosition() {
        val prefs = activity.getSharedPreferences("scroll_pos", Context.MODE_PRIVATE)
        val saved = prefs.getString(currentUrl, null)
        saved?.let { json ->
            webView.evaluateJavascript("""
                try {
                    var pos = $json;
                    window.scrollTo(pos.x, pos.y);
                } catch(e) {}
            """.trimIndent(), null)
        }
    }

    // ============================================================
    // CARGA INICIAL Y ERRORES
    // ============================================================
    private fun loadStartUrl() {
        if (settings.buildMode == WebViewSettings.BuildMode.OFFLINE) {
            // En modo offline, cargar desde assets
            val offlineUrl = "file:///android_asset/offline/index.html"
            if (File(activity.assets?.open("offline/index.html")?.close() ?: return).exists()) {
                webView.loadUrl(offlineUrl)
            } else {
                loadErrorPage("Modo offline pero no hay assets embebidos")
            }
        } else {
            webView.loadUrl(currentUrl)
        }
    }

    private fun loadErrorPage(error: String) {
        val html = """
            <!DOCTYPE html>
            <html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
            <title>Error</title>
            <style>
                body{font-family:sans-serif;display:flex;align-items:center;justify-content:center;height:100vh;margin:0;background:#f5f5f5;color:#333}
                .card{background:white;padding:2rem;border-radius:8px;box-shadow:0 2px 10px rgba(0,0,0,.1);text-align:center;max-width:90%}
                h1{color:#d32f2f;margin-top:0}
                button{background:#1976d2;color:white;border:none;padding:.75rem 1.5rem;border-radius:4px;font-size:1rem;cursor:pointer}
            </style></head>
            <body><div class="card">
            <h1>Error de Carga</h1>
            <p>$error</p>
            <button onclick="window.location.reload()">Reintentar</button>
            </div></body></html>
        """.trimIndent()
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }

    // ============================================================
    // MÉTODOS PÚBLICOS PARA TOOLBAR/ACTIVITY
    // ============================================================
    fun goBack(): Boolean {
        if (webView.canGoBack()) {
            webView.goBack()
            return true
        }
        return false
    }

    fun goForward() {
        if (webView.canGoForward()) webView.goForward()
    }

    fun reload() {
        webView.reload()
    }

    fun stopLoading() {
        webView.stopLoading()
    }

    fun getCurrentUrl(): String = currentUrl

    fun getTitle(): String = webView.title ?: ""

    fun getFavicon(): Bitmap? {
        // WebView no expone favicon directamente, usar WebChromeClient callback
        return null
    }

    fun clearHistory() {
        webView.clearHistory()
    }

    fun clearCache() {
        webView.clearCache(true)
        cookieManager.removeAllCookies(null)
        webStorageManager.clearAll()
    }

    fun clearSession() {
        clearCache()
        cookiePersister.clearAll()
    }

    fun onBackPressed(): Boolean {
        if (fullscreenManager?.isFullscreen == true) {
            fullscreenManager.exitFullscreen()
            return true
        }
        if (contextMenuHandler?.isMenuShowing == true) {
            contextMenuHandler.hideMenu()
            return true
        }
        return goBack()
    }

    fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            return onBackPressed()
        }
        return false
    }

    fun destroy() {
        scope.cancel()
        cookiePersister.saveAllCookies()
        webView.destroy()
    }

    // ============================================================
    // HELPERS
    // ============================================================
    private fun isSameOrigin(url: String): Boolean {
        try {
            val uri = Uri.parse(url)
            val currentUri = Uri.parse(currentUrl)
            return uri.scheme == currentUri.scheme && uri.host == currentUri.host
        } catch (e: Exception) {
            return false
        }
    }

    private fun openExternal(url: String): Boolean {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            activity.startActivity(intent)
            return true
        } catch (e: Exception) {
            Log.w(tag, "No se pudo abrir $url", e)
            return false
        }
    }

    private fun startDownload(url: String, userAgent: String?, contentDisposition: String?, mimetype: String?) {
        try {
            val request = android.app.DownloadManager.Request(Uri.parse(url))
            request.addRequestHeader("User-Agent", userAgent ?: webView.settings.userAgentString)
            request.setMimeType(mimetype)
            contentDisposition?.let { request.addRequestHeader("Content-Disposition", it) }
            request.setTitle(Uri.parse(url).lastPathSegment ?: "Descarga")
            request.setDescription("Descargando desde $currentUrl")
            request.setNotificationVisibility(android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, Uri.parse(url).lastPathSegment ?: "file")
            val dm = activity.getSystemService(Context.DOWNLOAD_SERVICE) as android.app.DownloadManager
            dm.enqueue(request)
            showToast("Descarga iniciada")
        } catch (e: Exception) {
            Log.e(tag, "Error en descarga", e)
            showToast("Error al descargar")
        }
    }

    private fun showToast(msg: String) {
        activity.runOnUiThread { Toast.makeText(activity, msg, Toast.LENGTH_SHORT).show() }
    }
}

// ============================================================
// CALLBACKS DE ARCHIVOS (Cámara, Galería, Documentos)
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
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, params?.mode == FileChooserParams.MODE_OPEN_MULTIPLE)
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

// ============================================================
// JAVASCRIPT INTERFACE (Exponer APIs nativas a la web)
// ============================================================
class WebAppInterface(private val context: Context, private val webView: WebView) {
    @JavascriptInterface
    fun showToast(message: String) {
        android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
    }

    @JavascriptInterface
    fun getAppVersion(): String = BuildConfig.VERSION_NAME

    @JavascriptInterface
    fun getBuildMode(): String = BuildConfig.BUILD_MODE

    @JavascriptInterface
    fun copyToClipboard(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.primaryClip = ClipData.newPlainText("RhoAias", text)
    }

    @JavascriptInterface
    fun shareUrl(url: String, title: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, url)
            putExtra(Intent.EXTRA_SUBJECT, title)
        }
        context.startActivity(Intent.createChooser(intent, "Compartir"))
    }

    @JavascriptInterface
    fun vibrate(pattern: String) {
        // Implementar vibración si se tiene permiso
    }

    @JavascriptInterface
    fun keepScreenOn(enabled: Boolean) {
        // Manejar WAKE_LOCK
    }
}