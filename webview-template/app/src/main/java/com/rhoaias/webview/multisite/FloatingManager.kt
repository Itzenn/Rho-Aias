package com.rhoaias.webview.multisite

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.rhoaias.webview.R
import androidx.core.view.ViewCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Gestor de navegación flotante (píldora + modal).
 * Material 3 Expressive con animaciones bouncy y modal bottom sheet.
 */
class FloatingManager(
    private val context: Context,
    private val container: ViewGroup,
    private val config: com.rhoaias.webview.config.MultiSiteNavigationConfig,
    private val onSiteSelected: (String) -> Unit,
    private val onSiteClosed: (String) -> Unit,
    private val onAddSite: () -> Unit,
    private val getSites: () -> List<com.rhoaias.webview.multisite.MultiSiteBrowserManager.SiteInstance>,
    private val getActiveSiteId: () -> String?
) {

    private val tag = "FloatingManager"
    private var floatingPill: View? = null
    private var modalBottomSheet: View? = null
    var isModalOpen = false
        private set
    private var isAnimating = false

    fun initialize(position: com.rhoaias.webview.config.FloatingPosition) {
        createFloatingPill(position)
        createModalBottomSheet()
        attachToContainer(position)
    }

    private fun createFloatingPill(position: com.rhoaias.webview.config.FloatingPosition) {
        floatingPill = LayoutInflater.from(context).inflate(R.layout.floating_pill, container, false)
        
        val pillContainer = floatingPill!!.findViewById<FrameLayout>(R.id.pill_container)
        val siteIcon = floatingPill!!.findViewById<ImageView>(R.id.pill_site_icon)
        val siteTitle = floatingPill!!.findViewById<TextView>(R.id.pill_site_title)
        val expandButton = floatingPill!!.findViewById<ImageView>(R.id.pill_expand)
        val addButton = floatingPill!!.findViewById<ImageView>(R.id.pill_add)
        
        // Configurar forma de píldora con elevation
        val shape = GradientDrawable().apply {
            cornerRadius = config.floatingPillCornerRadius.toFloat()
            setColor(ContextCompat.getColor(context, R.color.floating_pill_background))
        }
        pillContainer.background = shape
        ViewCompat.setElevation(pillContainer, config.floatingPillElevation)
        
        // Click en píldora para abrir modal
        pillContainer.setOnClickListener { openModal() }
        
        // Botón expandir
        expandButton.setOnClickListener { openModal() }
        
        // Botón agregar
        addButton.setOnClickListener { onAddSite() }
        
        // Posición
        val params = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = if (position == com.rhoaias.webview.config.FloatingPosition.TOP) Gravity.TOP else Gravity.BOTTOM
            setMargins(16, 16, 16, 16)
        }
        floatingPill!!.layoutParams = params
        
        // Animación de entrada
        animatePillEntrance()
    }

    private fun createModalBottomSheet() {
        modalBottomSheet = LayoutInflater.from(context).inflate(R.layout.floating_modal, container, false)
        
        val sheetContainer = modalBottomSheet!!.findViewById<FrameLayout>(R.id.modal_container)
        val handle = modalBottomSheet!!.findViewById<View>(R.id.modal_handle)
        val recyclerView = modalBottomSheet!!.findViewById<RecyclerView>(R.id.modal_recycler)
        val addButton = modalBottomSheet!!.findViewById<ImageView>(R.id.modal_add_button)
        val closeButton = modalBottomSheet!!.findViewById<ImageView>(R.id.modal_close_button)
        
        // Configurar forma redondeada superior
        val shape = GradientDrawable().apply {
            cornerRadius = 28f
            setColor(ContextCompat.getColor(context, R.color.modal_background))
            setStroke(1, ContextCompat.getColor(context, R.color.modal_border))
        }
        sheetContainer.background = shape
        
        // RecyclerView
        recyclerView.layoutManager = LinearLayoutManager(context)
        val adapter = ModalSitesAdapter()
        recyclerView.adapter = adapter
        
        // Manejar drag del handle
        handle.setOnTouchListener { v, event ->
            // BottomSheetBehavior maneja esto automáticamente
            false
        }
        
        // Botones
        addButton.setOnClickListener { onAddSite() }
        closeButton.setOnClickListener { closeModal() }
        
        // Inicialmente oculto (debajo de pantalla)
        modalBottomSheet!!.translationY = sheetContainer.height.toFloat() + 100
        modalBottomSheet!!.visibility = View.GONE
    }

    private fun attachToContainer(position: com.rhoaias.webview.config.FloatingPosition) {
        container.addView(floatingPill!!)
        container.addView(modalBottomSheet!!)
    }

    private fun animatePillEntrance() {
        floatingPill?.apply {
            alpha = 0f
            scaleX = 0.8f
            scaleY = 0.8f
            animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(400)
                .setInterpolator(OvershootInterpolator(1.2f))
                .start()
        }
    }

    fun openModal() {
        if (isModalOpen || isAnimating) return
        isAnimating = true
        isModalOpen = true
        
        modalBottomSheet?.visibility = View.VISIBLE
        val sheetContainer = modalBottomSheet!!.findViewById<FrameLayout>(R.id.modal_container)
        
        sheetContainer.animate()
            .translationY(0f)
            .setDuration(400)
            .setInterpolator(OvershootInterpolator(1.1f))
            .setListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    isAnimating = false
                }
            })
            .start()
        
        // Fondo dim
        container.animate().alpha(0.7f).setDuration(200).start()
    }

    fun closeModal() {
        if (!isModalOpen || isAnimating) return
        isAnimating = true
        
        val sheetContainer = modalBottomSheet!!.findViewById<FrameLayout>(R.id.modal_container)
        
        sheetContainer.animate()
            .translationY(sheetContainer.height.toFloat() + 100)
            .setDuration(300)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .setListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    modalBottomSheet?.visibility = View.GONE
                    isModalOpen = false
                    isAnimating = false
                    container.animate().alpha(1f).setDuration(200).start()
                }
            })
            .start()
    }

    fun toggleModal() {
        if (isModalOpen) closeModal() else openModal()
    }

    fun updateSites() {
        // Actualizar píldora con sitio activo
        getActiveSiteId()?.let { activeId ->
            getSites().firstOrNull { it.id == activeId }?.let { site ->
                val siteIcon = floatingPill!!.findViewById<ImageView>(R.id.pill_site_icon)
                val siteTitle = floatingPill!!.findViewById<TextView>(R.id.pill_site_title)
                
                site.favicon?.let { siteIcon.setImageBitmap(it) } ?: siteIcon.setImageResource(R.drawable.ic_web_default)
                siteTitle.text = site.name
            }
        }
        
        // Actualizar modal
        (modalBottomSheet?.findViewById<RecyclerView>(R.id.modal_recycler)?.adapter as? ModalSitesAdapter)?.notifyDataSetChanged()
    }

    inner class ModalSitesAdapter : RecyclerView.Adapter<ModalSitesAdapter.SiteViewHolder>() {
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SiteViewHolder {
            val view = LayoutInflater.from(context).inflate(R.layout.modal_site_item, parent, false)
            return SiteViewHolder(view)
        }

        override fun onBindViewHolder(holder: SiteViewHolder, position: Int) {
            val sites = getSites()
            if (position >= sites.size) return
            val site = sites[position]
            val isActive = site.id == getActiveSiteId()
            holder.bind(site, isActive)
        }

        override fun getItemCount(): Int = getSites().size

        inner class SiteViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private val iconView: ImageView = itemView.findViewById(R.id.site_icon)
            private val titleView: TextView = itemView.findViewById(R.id.site_title)
            private val urlView: TextView = itemView.findViewById(R.id.site_url)
            private val closeButton: ImageView = itemView.findViewById(R.id.site_close)
            private val activeIndicator: View = itemView.findViewById(R.id.site_active_indicator)

            fun bind(site: com.rhoaias.webview.multisite.MultiSiteBrowserManager.SiteInstance, isActive: Boolean) {
                titleView.text = site.name
                urlView.text = site.url
                site.favicon?.let { iconView.setImageBitmap(it) } ?: iconView.setImageResource(R.drawable.ic_web_default)
                
                activeIndicator.visibility = if (isActive) View.VISIBLE else View.GONE
                
                itemView.setOnClickListener {
                    onSiteSelected(site.id)
                    closeModal()
                }
                
                closeButton.setOnClickListener { v ->
                    v.animate().scaleX(0.8f).scaleY(0.8f).setDuration(50).withEndAction {
                        v.animate().scaleX(1f).scaleY(1f).setDuration(50)
                        onSiteClosed(site.id)
                    }.start()
                }
                
                itemView.setBackgroundColor(
                    if (isActive) ContextCompat.getColor(context, R.color.modal_item_active)
                    else Color.TRANSPARENT
                )
            }
        }
    }

    fun destroy() {
        floatingPill?.animate()?.alpha(0f)?.scaleX(0.8f)?.scaleY(0.8f)?.setDuration(200)?.withEndAction {
            container.removeView(floatingPill!!)
        }?.start()
        closeModal()
    }
}