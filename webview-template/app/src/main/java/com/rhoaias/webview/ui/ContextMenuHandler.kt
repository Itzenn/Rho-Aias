package com.rhoaias.webview.ui

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import android.view.ContextMenu
import android.view.MenuItem
import android.view.View
import android.webkit.WebView
import android.widget.PopupMenu
import android.widget.Toast
import com.rhoaias.webview.config.WebViewSettings

/**
 * Maneja el menú contextual (long press) en el WebView.
 * Soporta estilos: FULL, SIMPLE, IOS_STYLE, NONE
 */
class ContextMenuHandler(
    private val context: Context,
    private val webView: WebView,
    private val style: WebViewSettings.ContextMenuStyle
) {

    private var hitTestResult: android.webkit.WebView.HitTestResult? = null
    var isMenuShowing = false
        private set

    fun showContextMenu(activity: Activity, webView: WebView, hitTestResult: android.webkit.WebView.HitTestResult) {
        this.hitTestResult = hitTestResult
        isMenuShowing = true
        
        when (style) {
            WebViewSettings.ContextMenuStyle.FULL -> showFullMenu(activity)
            WebViewSettings.ContextMenuStyle.SIMPLE -> showSimpleMenu(activity)
            WebViewSettings.ContextMenuStyle.IOS_STYLE -> showIosStyleMenu(activity)
            WebViewSettings.ContextMenuStyle.NONE -> {}
        }
    }

    private fun showFullMenu(activity: Activity) {
        val popup = PopupMenu(context, webView)
        val menu = popup.menu
        
        hitTestResult?.let { result ->
            val type = result.type
            val extra = result.extra
            
            // Opciones comunes
            menu.add("Copiar enlace").setOnMenuItemClickListener { copyToClipboard(extra); true }
            menu.add("Abrir en navegador").setOnMenuItemClickListener { openInBrowser(extra); true }
            menu.add("Compartir enlace").setOnMenuItemClickListener { shareLink(extra); true }
            
            // Según tipo de elemento
            when (type) {
                android.webkit.WebView.HitTestResult.IMAGE_TYPE,
                android.webkit.WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE -> {
                    menu.add("Guardar imagen").setOnMenuItemClickListener { downloadImage(extra); true }
                    menu.add("Copiar imagen").setOnMenuItemClickListener { copyImage(extra); true }
                    menu.add("Buscar imagen en Google").setOnMenuItemClickListener { searchImage(extra); true }
                }
                android.webkit.WebView.HitTestResult.PHONE_TYPE -> {
                    menu.add("Llamar").setOnMenuItemClickListener { callPhone(extra); true }
                    menu.add("Agregar a contactos").setOnMenuItemClickListener { addContact(extra); true }
                }
                android.webkit.WebView.HitTestResult.EMAIL_TYPE -> {
                    menu.add("Enviar email").setOnMenuItemClickListener { sendEmail(extra); true }
                }
                android.webkit.WebView.HitTestResult.GEO_TYPE -> {
                    menu.add("Abrir en mapas").setOnMenuItemClickListener { openInMaps(extra); true }
                }
            }
            
            menu.add("Inspeccionar elemento").setOnMenuItemClickListener { inspectElement(); true }
        }
        
        popup.setOnDismissListener { isMenuShowing = false }
        popup.show()
    }

    private fun showSimpleMenu(activity: Activity) {
        val popup = PopupMenu(context, webView)
        val menu = popup.menu
        
        hitTestResult?.let { result ->
            menu.add("Copiar").setOnMenuItemClickListener {
                copyToClipboard(result.extra)
                true
            }
            menu.add("Abrir").setOnMenuItemClickListener {
                openInBrowser(result.extra)
                true
            }
        }
        
        popup.setOnDismissListener { isMenuShowing = false }
        popup.show()
    }

    private fun showIosStyleMenu(activity: Activity) {
        // Estilo burbuja iOS - requiere layout personalizado
        // Por ahora usa menú simple
        showSimpleMenu(activity)
    }

    fun hideMenu() {
        isMenuShowing = false
    }

    fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        // Para futuras extensiones (ej. guardar imagen)
    }

    // ============================================================
    // ACCIONES DEL MENÚ
    // ============================================================
    private fun copyToClipboard(text: String?) {
        text?.let {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("WebView", it))
            Toast.makeText(context, "Copiado: $it", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openInBrowser(url: String?) {
        url?.let {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(it))
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    private fun shareLink(url: String?) {
        url?.let {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, it)
            }
            context.startActivity(Intent.createChooser(intent, "Compartir"))
        }
    }

    private fun downloadImage(url: String?) {
        url?.let {
            val request = android.app.DownloadManager.Request(Uri.parse(it))
            request.setTitle("Imagen")
            request.setDescription("Descargando desde WebView")
            request.setNotificationVisibility(android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            request.setDestinationInExternalPublicDir(Environment.DIRECTORY_PICTURES, "webview_${System.currentTimeMillis()}.jpg")
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as android.app.DownloadManager
            dm.enqueue(request)
            Toast.makeText(context, "Descarga iniciada", Toast.LENGTH_SHORT).show()
        }
    }

    private fun copyImage(url: String?) {
        // Copiar URL de imagen al portapapeles
        copyToClipboard(url)
    }

    private fun searchImage(url: String?) {
        url?.let {
            val searchUrl = "https://www.google.com/searchbyimage?image_url=${Uri.encode(it)}"
            openInBrowser(searchUrl)
        }
    }

    private fun callPhone(phone: String?) {
        phone?.let {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$it"))
            context.startActivity(intent)
        }
    }

    private fun addContact(phone: String?) {
        phone?.let {
            val intent = Intent(Intent.ACTION_INSERT, Uri.parse("content://contacts/people"))
            intent.putExtra(android.provider.ContactsContract.Intents.Insert.PHONE, it)
            context.startActivity(intent)
        }
    }

    private fun sendEmail(email: String?) {
        email?.let {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$it"))
            context.startActivity(intent)
        }
    }

    private fun openInMaps(geo: String?) {
        geo?.let {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(it)}"))
            context.startActivity(intent)
        }
    }

    private fun inspectElement() {
        // Abrir consola de depuración o mostrar info del elemento
        Toast.makeText(context, "Inspección no disponible en release", Toast.LENGTH_SHORT).show()
    }
}