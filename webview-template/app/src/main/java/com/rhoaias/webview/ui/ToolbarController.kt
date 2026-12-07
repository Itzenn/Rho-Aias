package com.rhoaias.webview.ui

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import android.view.MenuItem
import android.view.View
import android.widget.FrameLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.widget.Toolbar
import com.rhoaias.webview.config.WebViewSettings

/**
 * Controlador de la barra de herramientas (toolbar) superior.
 * Maneja título, URL, botones de navegación, progreso y menú.
 */
class ToolbarController(
    private val activity: Activity,
    val toolbar: Toolbar,
    private val config: WebViewSettings.ToolbarConfig
) {

    private val tag = "ToolbarController"
    private var progressBar: ProgressBar? = null
    private var urlTextView: TextView? = null
    private var titleTextView: TextView? = null

    init {
        setupToolbar()
    }

    private fun setupToolbar() {
        toolbar.apply {
            setBackgroundColor(Color.parseColor(config.backgroundColor))
            setTitleTextColor(Color.parseColor(config.textColor))
            setSubtitleTextColor(Color.parseColor(config.textColor))
            navigationIcon?.setTint(Color.parseColor(config.iconColor))
            
            // Configurar elevación
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                elevation = config.elevation
            }
        }

        // Agregar ProgressBar integrado
        progressBar = ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                4
            ).apply { gravity = android.view.Gravity.BOTTOM }
            max = 100
            progress = 0
            visibility = View.GONE
            progressTintList = android.content.res.ColorStateList.valueOf(Color.parseColor(config.iconColor))
        }
        toolbar.addView(progressBar!!)

        // Configurar menú overflow
        toolbar.setOnMenuItemClickListener { item ->
            activity.onOptionsItemSelected(item)
            true
        }
    }

    fun updateProgress(progress: Int) {
        progressBar?.apply {
            visibility = if (progress < 100) View.VISIBLE else View.GONE
            this.progress = progress
        }
    }

    fun onPageStarted(url: String?) {
        updateProgress(0)
        url?.let { updateUrl(it) }
    }

    fun onPageFinished(url: String?) {
        updateProgress(100)
        // Ocultar progress bar con delay
        progressBar?.postDelayed({ progressBar?.visibility = View.GONE }, 500)
    }

    fun onReceivedError(error: String) {
        progressBar?.visibility = View.GONE
        // Mostrar error en subtitle
        toolbar.subtitle = "Error: $error"
    }

    fun updateTitle(title: String) {
        if (config.showTitle && title.isNotBlank()) {
            toolbar.title = title
        }
    }

    fun updateUrl(url: String?) {
        if (config.showUrl && url != null) {
            // Mostrar URL en subtitle o en TextView dedicado
            toolbar.subtitle = url
        }
    }

    fun updateFavicon(icon: Bitmap?) {
        // Favicon se muestra en el menú o como icono de toolbar
        // icon?.let { /* usar como navigation icon */ }
    }

    fun onLoadFinished() {
        // Called when progress reaches 100
    }

    fun setNavigationOnClickListener(listener: View.OnClickListener) {
        toolbar.setNavigationOnClickListener(listener)
    }
}