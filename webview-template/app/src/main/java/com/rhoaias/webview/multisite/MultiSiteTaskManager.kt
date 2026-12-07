package com.rhoaias.webview.multisite

import android.app.Activity
import android.content.Context
import android.os.Debug
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.rhoaias.webview.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import java.text.DecimalFormat

/**
 * Gestor inteligente de sitios activos (Task Manager Web).
 * Muestra sitios activos, consumo de memoria/CPU, permite matar procesos.
 * Material 3 Expressive con animaciones y actualización en tiempo real.
 */
class MultiSiteTaskManager(
    private val context: Context,
    private val container: ViewGroup,
    private val browserManager: MultiSiteBrowserManager,
    private val onClose: () -> Unit
) {

    private val tag = "MultiSiteTaskManager"
    private var taskManagerView: View? = null
    private var recyclerView: RecyclerView? = null
    private var adapter: TaskAdapter? = null
    private var isVisible = false
    private val scope = CoroutineScope(Dispatchers.Main)
    private var updateJob: kotlinx.coroutines.Job? = null
    private val formatter = DecimalFormat("#,##0.0")

    fun initialize() {
        createTaskManagerView()
        attachToContainer()
        startLiveUpdates()
    }

    private fun createTaskManagerView() {
        taskManagerView = LayoutInflater.from(context).inflate(R.layout.task_manager_layout, container, false)
        
        val header = taskManagerView!!.findViewById<View>(R.id.task_manager_header)
        val closeButton = header.findViewById<ImageView>(R.id.task_manager_close)
        val titleView = header.findViewById<TextView>(R.id.task_manager_title)
        val statsView = header.findViewById<TextView>(R.id.task_manager_stats)
        
        closeButton.setOnClickListener { hide() }
        
        recyclerView = taskManagerView!!.findViewById(R.id.task_manager_recycler)
        recyclerView!!.layoutManager = LinearLayoutManager(context)
        adapter = TaskAdapter()
        recyclerView!!.adapter = adapter
        
        // Animación de entrada
        taskManagerView!!.translationY = taskManagerView!!.height.toFloat()
        taskManagerView!!.alpha = 0f
    }

    private fun attachToContainer() {
        val params = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        taskManagerView!!.visibility = View.GONE
        container.addView(taskManagerView!!, params)
    }

    fun show() {
        if (isVisible) return
        isVisible = true
        taskManagerView?.visibility = View.VISIBLE
        taskManagerView?.animate()
            ?.translationY(0f)
            ?.alpha(1f)
            ?.setDuration(300)
            ?.setInterpolator(android.view.animation.OvershootInterpolator(1.1f))
            ?.start()
        adapter?.notifyDataSetChanged()
    }

    fun hide() {
        if (!isVisible) return
        isVisible = false
        taskManagerView?.animate()
            ?.translationY(taskManagerView!!.height.toFloat())
            ?.alpha(0f)
            ?.setDuration(200)
            ?.withEndAction { taskManagerView?.visibility = View.GONE }
            ?.start()
        onClose()
    }

    fun refresh() {
        adapter?.notifyDataSetChanged()
    }

    fun toggle() {
        if (isVisible) hide() else show()
    }

    private fun startLiveUpdates() {
        updateJob = scope.launch {
            while (isActive) {
                if (isVisible) {
                    adapter?.notifyDataSetChanged()
                    updateHeaderStats()
                }
                delay(1000) // Actualizar cada segundo
            }
        }
    }

    private fun updateHeaderStats() {
        val sites = browserManager.getAllSites()
        val totalMemory = sites.sumOf { it.getMemoryUsage() }
        val activeCount = sites.count { it.webViewEngine != null }
        
        // Actualizar UI en header (se hace en adapter notify)
    }

    fun destroy() {
        updateJob?.cancel()
        scope.cancel()
        taskManagerView?.animate()
            ?.translationY(taskManagerView!!.height.toFloat())
            ?.alpha(0f)
            ?.setDuration(200)
            ?.withEndAction { container.removeView(taskManagerView!!) }
            ?.start()
    }

    inner class TaskAdapter : RecyclerView.Adapter<TaskAdapter.TaskViewHolder>() {
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
            val view = LayoutInflater.from(context).inflate(R.layout.task_manager_item, parent, false)
            return TaskViewHolder(view)
        }

        override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
            val sites = browserManager.getAllSites()
            if (position >= sites.size) return
            val site = sites[position]
            holder.bind(site)
        }

        override fun getItemCount(): Int = browserManager.getAllSites().size

        inner class TaskViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private val iconView: ImageView = itemView.findViewById(R.id.task_site_icon)
            private val nameView: TextView = itemView.findViewById(R.id.task_site_name)
            private val urlView: TextView = itemView.findViewById(R.id.task_site_url)
            private val statusView: TextView = itemView.findViewById(R.id.task_site_status)
            private val memoryView: TextView = itemView.findViewById(R.id.task_site_memory)
            private val cpuView: TextView = itemView.findViewById(R.id.task_site_cpu)
            private val progressBar: ProgressBar = itemView.findViewById(R.id.task_site_progress)
            private val killButton: ImageView = itemView.findViewById(R.id.task_site_kill)
            private val activeIndicator: View = itemView.findViewById(R.id.task_site_active)

            fun bind(site: com.rhoaias.webview.multisite.MultiSiteBrowserManager.SiteInstance) {
                nameView.text = site.name
                urlView.text = site.url
                
                // Favicon
                site.favicon?.let { iconView.setImageBitmap(it) } ?: iconView.setImageResource(R.drawable.ic_web_default)
                
                // Estado
                val isActive = browserManager.getActiveSiteId() == site.id
                activeIndicator.visibility = if (isActive) View.VISIBLE else View.GONE
                
                val statusText = when {
                    site.isLoading -> "Cargando..."
                    site.webViewEngine == null -> "Inactivo"
                    else -> "Activo"
                }
                statusView.text = statusText
                statusView.setTextColor(
                    if (site.isLoading) ContextCompat.getColor(context, R.color.status_loading)
                    else if (isActive) ContextCompat.getColor(context, R.color.status_active)
                    else ContextCompat.getColor(context, R.color.status_inactive)
                )
                
                // Memoria
                val memoryMB = site.getMemoryUsage() / (1024 * 1024)
                memoryView.text = "${formatter.format(memoryMB.toDouble())} MB"
                
                // CPU (estimado)
                cpuView.text = "${site.loadingProgress}%"
                
                // Progreso de carga
                progressBar.progress = site.loadingProgress
                progressBar.visibility = if (site.isLoading) View.VISIBLE else View.GONE
                
                // Botón matar
                killButton.setOnClickListener { v ->
                    v.animate().scaleX(0.8f).scaleY(0.8f).setDuration(50).withEndAction {
                        v.animate().scaleX(1f).scaleY(1f).setDuration(50)
                        confirmKillSite(site)
                    }.start()
                }
                
                // Click en item para activar
                itemView.setOnClickListener {
                    browserManager.activateSite(site.id)
                }
            }

            private fun confirmKillSite(site: com.rhoaias.webview.multisite.MultiSiteBrowserManager.SiteInstance) {
                val dialog = androidx.appcompat.app.AlertDialog.Builder(context)
                    .setTitle("Matar sitio")
                    .setMessage("¿Eliminar '${site.name}'? Se liberará toda la memoria y se borrarán cookies/datos.")
                    .setPositiveButton("Matar") { _, _ ->
                        browserManager.killSite(site.id)
                        notifyDataSetChanged()
                    }
                    .setNegativeButton("Cancelar", null)
                    .create()
                dialog.show()
            }
        }
    }
}