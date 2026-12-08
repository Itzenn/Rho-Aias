package com.rhoaias.studio.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.rhoaias.studio.domain.model.AppConfig
import com.rhoaias.studio.domain.model.OnlineSubMode

/** URLs que mostraría la app: el sitio único o la lista de multisitio. */
fun previewUrls(c: AppConfig): List<Pair<String, String>> {
    val sites = c.multiSiteConfig.sites
    return if (c.onlineSubMode == OnlineSubMode.MULTI_SITE && sites.isNotEmpty()) sites.map { it.name to it.url }
    else listOf(c.name to c.startUrl)
}

/** Vista previa rápida (sin compilar) de los sitios de una app. */
@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreviewDialog(config: AppConfig, onDismiss: () -> Unit) {
    val urls = remember(config) { previewUrls(config) }
    var selected by remember { mutableIntStateOf(0) }
    var progress by remember { mutableIntStateOf(0) }
    var webView by remember { mutableStateOf<WebView?>(null) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize()) {
                TopAppBar(
                    title = { Text("Vista previa · ${config.name}", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    navigationIcon = { IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, "Cerrar") } },
                    actions = { IconButton(onClick = { webView?.reload() }) { Icon(Icons.Default.Refresh, "Recargar") } },
                )
                if (urls.size > 1) {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp)) {
                        urls.forEachIndexed { i, (name, url) ->
                            FilterChip(
                                selected = i == selected,
                                onClick = { selected = i; webView?.loadUrl(url) },
                                label = { Text(name, maxLines = 1) },
                                modifier = Modifier.padding(end = 6.dp),
                            )
                        }
                    }
                }
                if (progress in 1..99) LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth())
                AndroidView(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = config.webViewSettings.javaScriptEnabled
                            settings.domStorageEnabled = true
                            webViewClient = WebViewClient()
                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) { progress = newProgress }
                            }
                            loadUrl(urls.getOrNull(selected)?.second ?: "about:blank")
                            webView = this
                        }
                    },
                    onRelease = { it.destroy() },
                )
                Text(
                    "Vista previa aproximada: la app compilada aplica además permisos, estilos y navegación.",
                    modifier = Modifier.padding(8.dp),
                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}
