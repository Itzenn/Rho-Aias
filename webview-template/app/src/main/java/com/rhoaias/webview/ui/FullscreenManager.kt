package com.rhoaias.webview.ui

import android.app.Activity
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.widget.FrameLayout

/**
 * Maneja el modo pantalla completa para videos y contenido inmersivo.
 */
class FullscreenManager(
    private val activity: Activity,
    private val webView: WebView,
    private val toolbarController: ToolbarController?
) {

    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null
    private var originalSystemUiVisibility = 0
    var isFullscreen = false
        private set

    fun enterFullscreen(view: View?, callback: WebChromeClient.CustomViewCallback?) {
        if (view == null) return
        
        customView = view
        customViewCallback = callback
        isFullscreen = true
        
        // Ocultar toolbar y barras del sistema
        toolbarController?.toolbar?.visibility = View.GONE
        hideSystemUI()
        
        // Agregar vista personalizada al decor view
        val decorView = activity.window.decorView as FrameLayout
        decorView.addView(view, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ))
    }

    fun exitFullscreen() {
        if (!isFullscreen) return
        
        isFullscreen = false
        
        // Restaurar toolbar
        toolbarController?.toolbar?.visibility = View.VISIBLE
        showSystemUI()
        
        // Remover vista personalizada
        customView?.let { view ->
            val decorView = activity.window.decorView as FrameLayout
            decorView.removeView(view)
            customViewCallback?.onCustomViewHidden()
        }
        
        customView = null
        customViewCallback = null
    }

    fun toggleFullscreen() {
        if (isFullscreen) {
            exitFullscreen()
        } else {
            // Entrar en fullscreen inmersivo (sin video custom view)
            enterImmersiveFullscreen()
        }
    }

    private fun enterImmersiveFullscreen() {
        isFullscreen = true
        toolbarController?.toolbar?.visibility = View.GONE
        hideSystemUI()
    }

    private fun hideSystemUI() {
        val decorView = activity.window.decorView
        originalSystemUiVisibility = decorView.systemUiVisibility
        
        decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            or View.SYSTEM_UI_FLAG_FULLSCREEN
            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION)
    }

    private fun showSystemUI() {
        val decorView = activity.window.decorView
        decorView.systemUiVisibility = originalSystemUiVisibility
    }
}