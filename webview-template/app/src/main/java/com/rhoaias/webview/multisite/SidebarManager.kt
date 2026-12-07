package com.rhoaias.webview.multisite

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.util.AttributeSet
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.rhoaias.webview.R
import androidx.core.view.ViewCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Gestor de barra lateral (Drawer) para navegación multi-sitio.
 * Material 3 Expressive con animaciones suaves y configuración izquierda/derecha.
 */
class SidebarManager(
    private val context: Context,
    private val drawerLayout: DrawerLayout,
    private val config: com.rhoaias.webview.config.MultiSiteNavigationConfig,
    private val onSiteSelected: (String) -> Unit,
    private val onSiteClosed: (String) -> Unit,
    private val onAddSite: () -> Unit,
    private val getSites: () -> List<com.rhoaias.webview.multisite.MultiSiteBrowserManager.SiteInstance>,
    private val getActiveSiteId: () -> String?
) {

    private val tag = "SidebarManager"
    private var sidebarView: View? = null
    private var recyclerView: RecyclerView? = null
    private var adapter: SitesAdapter? = null
    private var hamburgerButton: ImageView? = null
    private var isOpen = false

    fun initialize(direction: com.rhoaias.webview.config.SidebarDirection, position: com.rhoaias.webview.config.NavigationPosition) {
        createSidebar(direction)
        setupHamburgerButton(position)
        attachToDrawer(direction)
    }

    private fun createSidebar(direction: com.rhoaias.webview.config.SidebarDirection) {
        val gravity = if (direction == com.rhoaias.webview.config.SidebarDirection.LEFT) Gravity.START else Gravity.END
        
        sidebarView = LayoutInflater.from(context).inflate(R.layout.sidebar_layout, drawerLayout, false)
        val params = DrawerLayout.LayoutParams(
            config.sidebarWidth,
            ViewGroup.LayoutParams.MATCH_PARENT
        ).apply { this.gravity = gravity }
        sidebarView!!.layoutParams = params
        
        // Configurar RecyclerView
        recyclerView = sidebarView!!.findViewById(R.id.sidebar_recycler)
        recyclerView!!.layoutManager = LinearLayoutManager(context)
        adapter = SitesAdapter()
        recyclerView!!.adapter = adapter
        
        // Header con botón agregar
        val header = sidebarView!!.findViewById<View>(R.id.sidebar_header)
        val addButton = header.findViewById<ImageView>(R.id.sidebar_add_button)
        addButton.setOnClickListener { onAddSite() }
        
        // Fondo con elevation
        sidebarView!!.setBackgroundColor(ContextCompat.getColor(context, R.color.sidebar_background))
        ViewCompat.setElevation(sidebarView!!, config.sidebarElevation)
    }

    private fun setupHamburgerButton(position: com.rhoaias.webview.config.NavigationPosition) {
        hamburgerButton = ImageView(context).apply {
            setImageResource(R.drawable.ic_menu)
            setColorFilter(ContextCompat.getColor(context, R.color.sidebar_icon))
            setPadding(16, 16, 16, 16)
            setOnClickListener { toggleSidebar() }
            contentDescription = "Menú de sitios"
            setBackgroundResource(R.drawable.ripple_background)
        }
        
        // Se añade a la toolbar principal externamente
    }

    private fun attachToDrawer(direction: com.rhoaias.webview.config.SidebarDirection) {
        sidebarView?.let { drawerLayout.addView(it) }
        
        drawerLayout.addDrawerListener(object : DrawerLayout.SimpleDrawerListener() {
            override fun onDrawerOpened(drawerView: View) {
                isOpen = true
                hamburgerButton?.animate()?.rotation(90f)?.setDuration(config.transitionDurationMs.toLong())?.start()
                adapter?.notifyDataSetChanged()
            }
            
            override fun onDrawerClosed(drawerView: View) {
                isOpen = false
                hamburgerButton?.animate()?.rotation(0f)?.setDuration(config.transitionDurationMs.toLong())?.start()
            }
        })
    }

    fun toggleSidebar() {
        val gravity = if (sidebarView?.layoutParams is DrawerLayout.LayoutParams) {
            (sidebarView!!.layoutParams as DrawerLayout.LayoutParams).gravity
        } else Gravity.START
        
        if (isOpen) {
            drawerLayout.closeDrawer(gravity)
        } else {
            drawerLayout.openDrawer(gravity)
        }
    }

    fun updateSites() {
        adapter?.notifyDataSetChanged()
    }

    fun setActiveSite(siteId: String) {
        adapter?.setActiveSite(siteId)
    }

    inner class SitesAdapter : RecyclerView.Adapter<SitesAdapter.SiteViewHolder>() {
        private var activeSiteId: String? = null

        fun setActiveSite(siteId: String) {
            val prev = activeSiteId
            activeSiteId = siteId
            if (prev != null) notifyItemChanged(getSites().indexOfFirst { it.id == prev })
            notifyItemChanged(getSites().indexOfFirst { it.id == siteId })
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SiteViewHolder {
            val view = LayoutInflater.from(context).inflate(R.layout.sidebar_site_item, parent, false)
            return SiteViewHolder(view)
        }

        override fun onBindViewHolder(holder: SiteViewHolder, position: Int) {
            val sites = getSites()
            if (position >= sites.size) return
            val site = sites[position]
            holder.bind(site, site.id == activeSiteId)
        }

        override fun getItemCount(): Int = getSites().size

        inner class SiteViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private val iconView: ImageView = itemView.findViewById(R.id.site_icon)
            private val titleView: TextView = itemView.findViewById(R.id.site_title)
            private val urlView: TextView = itemView.findViewById(R.id.site_url)
            private val closeButton: ImageView = itemView.findViewById(R.id.site_close)
            private val pinnedIndicator: View = itemView.findViewById(R.id.site_pinned)
            private val activeIndicator: View = itemView.findViewById(R.id.site_active_indicator)
            private val loadingIndicator: View = itemView.findViewById(R.id.site_loading)

            fun bind(site: com.rhoaias.webview.multisite.MultiSiteBrowserManager.SiteInstance, isActive: Boolean) {
                titleView.text = site.name
                urlView.text = site.url
                
                // Favicon
                site.favicon?.let { iconView.setImageBitmap(it) } ?: iconView.setImageResource(R.drawable.ic_web_default)
                
                // Estados
                activeIndicator.visibility = if (isActive) View.VISIBLE else View.GONE
                pinnedIndicator.visibility = if (site.isPinned) View.VISIBLE else View.GONE
                loadingIndicator.visibility = if (site.isLoading) View.VISIBLE else View.GONE
                
                // Click para seleccionar
                itemView.setOnClickListener { onSiteSelected(site.id) }
                
                // Botón cerrar
                closeButton.setOnClickListener { v ->
                    v.animate().scaleX(0.8f).scaleY(0.8f).setDuration(50).withEndAction {
                        v.animate().scaleX(1f).scaleY(1f).setDuration(50)
                        onSiteClosed(site.id)
                    }.start()
                }
                
                // Fondo activo
                itemView.setBackgroundColor(
                    if (isActive) ContextCompat.getColor(context, R.color.sidebar_item_active)
                    else Color.TRANSPARENT
                )
            }
        }
    }

    fun destroy() {
        sidebarView?.let { drawerLayout.removeView(it) }
        sidebarView = null
    }
}