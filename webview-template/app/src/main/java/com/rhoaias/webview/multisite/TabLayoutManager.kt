package com.rhoaias.webview.multisite

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import com.rhoaias.webview.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Gestor de pestañas estilo Chrome con scroll horizontal, botones de cerrar y menú overflow.
 * Material 3 Expressive con animaciones suaves.
 */
class TabLayoutManager(
    private val context: Context,
    private val container: ViewGroup,
    private val config: com.rhoaias.webview.config.MultiSiteNavigationConfig,
    private val onTabSelected: (String) -> Unit,
    private val onTabClosed: (String) -> Unit,
    private val onOverflowMenu: (View) -> Unit,
    private val onAddTab: () -> Unit,
    private val getSites: () -> List<com.rhoaias.webview.multisite.MultiSiteBrowserManager.SiteInstance>,
    private val getActiveSiteId: () -> String?
) {

    private val tag = "TabLayoutManager"
    private var tabLayout: TabLayout? = null
    private var horizontalScrollView: HorizontalScrollView? = null
    private var addTabButton: ImageView? = null
    private var overflowButton: ImageView? = null
    private var isAnimating = false
    // Evita bucles: reconstruir pestañas dispara onTabSelected → activateSite → updateTabs
    private var isUpdating = false

    fun initialize(position: com.rhoaias.webview.config.NavigationPosition) {
        createTabLayout()
        setupTabLayout(position)
        attachToContainer(position)
    }

    private fun createTabLayout() {
        tabLayout = TabLayout(context).apply {
            id = View.generateViewId()
            tabGravity = TabLayout.GRAVITY_FILL
            tabMode = TabLayout.MODE_SCROLLABLE
            setInlineLabel(true)
            setSelectedTabIndicatorColor(Color.TRANSPARENT) // Custom indicator
            setTabTextColors(
                ContextCompat.getColor(context, R.color.tab_text_inactive),
                ContextCompat.getColor(context, R.color.tab_text_active)
            )
        }
    }

    private fun createCustomTabView(site: com.rhoaias.webview.multisite.MultiSiteBrowserManager.SiteInstance, tab: TabLayout.Tab): View {
        val view = LayoutInflater.from(context).inflate(R.layout.tab_item, null)
        
        val iconView = view.findViewById<ImageView>(R.id.tab_icon)
        val titleView = view.findViewById<TextView>(R.id.tab_title)
        val closeButton = view.findViewById<ImageView>(R.id.tab_close)
        val loadingIndicator = view.findViewById<View>(R.id.tab_loading)
        val pinnedIndicator = view.findViewById<View>(R.id.tab_pinned)
        
        titleView.text = site.name
        titleView.maxLines = 1
        titleView.ellipsize = android.text.TextUtils.TruncateAt.END
        
        // Icono del sitio (favicon o default)
        site.favicon?.let { iconView.setImageBitmap(it) } ?: iconView.setImageResource(R.drawable.ic_web_default)
        
        // Estado pinned
        pinnedIndicator.visibility = if (site.isPinned) View.VISIBLE else View.GONE
        
        // Loading indicator
        loadingIndicator.visibility = if (site.isLoading) View.VISIBLE else View.GONE
        if (site.isLoading) {
            animateLoading(loadingIndicator)
        }
        
        // Botón cerrar
        closeButton.setOnClickListener { v ->
            v.animate().scaleX(0.8f).scaleY(0.8f).setDuration(50).withEndAction {
                v.animate().scaleX(1f).scaleY(1f).setDuration(50)
                onTabClosed(site.id)
            }.start()
        }
        
        // Click en pestaña
        view.setOnClickListener { onTabSelected(site.id) }
        
        return view
    }

    private fun animateLoading(view: View) {
        val animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 800
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener { animation ->
                view.alpha = animation.animatedValue as Float
            }
        }
        animator.start()
        view.tag = animator
    }

    private fun setupTabLayout(position: com.rhoaias.webview.config.NavigationPosition) {
        tabLayout?.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                if (isUpdating) return
                val site = getSites().getOrNull(tab.position)
                site?.let { onTabSelected(it.id) }
            }
            override fun onTabUnselected(tab: TabLayout.Tab) {}
            override fun onTabReselected(tab: TabLayout.Tab) {}
        })
    }

    private fun attachToContainer(position: com.rhoaias.webview.config.NavigationPosition) {
        val density = context.resources.displayMetrics.density
        val heightPx = (config.tabHeight * density).toInt()
        val pad = (12 * density).toInt()

        val wrapperParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            heightPx
        )
        wrapperParams.gravity = if (position == com.rhoaias.webview.config.NavigationPosition.TOP) Gravity.TOP else Gravity.BOTTOM

        val wrapper = FrameLayout(context)
        wrapper.layoutParams = wrapperParams

        // Pestañas entre el botón de menú (izquierda) y el de agregar (derecha)
        val tabParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, heightPx)
        tabParams.marginStart = heightPx
        tabParams.marginEnd = heightPx
        wrapper.addView(tabLayout!!, tabParams)

        // Botón agregar pestaña
        val addButton = ImageView(context).apply {
            setImageResource(R.drawable.ic_add)
            setColorFilter(ContextCompat.getColor(context, R.color.tab_icon))
            setPadding(pad, pad, pad, pad)
            setOnClickListener { onAddTab() }
            contentDescription = "Nueva pestaña"
            setBackgroundResource(R.drawable.ripple_background)
        }
        addTabButton = addButton
        val addParams = FrameLayout.LayoutParams(heightPx, heightPx)
        addParams.gravity = Gravity.END or Gravity.CENTER_VERTICAL
        wrapper.addView(addButton, addParams)

        // Botón menú overflow
        val menuButton = ImageView(context).apply {
            setImageResource(R.drawable.ic_more_vert)
            setColorFilter(ContextCompat.getColor(context, R.color.tab_icon))
            setPadding(pad, pad, pad, pad)
            setOnClickListener { onOverflowMenu(it) }
            contentDescription = "Menú"
            setBackgroundResource(R.drawable.ripple_background)
        }
        overflowButton = menuButton
        val menuParams = FrameLayout.LayoutParams(heightPx, heightPx)
        menuParams.gravity = Gravity.START or Gravity.CENTER_VERTICAL
        wrapper.addView(menuButton, menuParams)

        container.addView(wrapper)
    }

    fun updateTabs() {
        val layout = tabLayout ?: return
        isUpdating = true
        layout.removeAllTabs()
        getSites().forEach { site ->
            val tab = layout.newTab()
            tab.customView = createCustomTabView(site, tab)
            layout.addTab(tab, false)
        }
        
        // Seleccionar pestaña activa
        getActiveSiteId()?.let { activeId ->
            getSites().indexOfFirst { it.id == activeId }.let { index ->
                if (index >= 0) {
                    tabLayout?.getTabAt(index)?.select()
                    scrollToTab(index)
                }
            }
        }
        isUpdating = false
    }

    private fun scrollToTab(index: Int) {
        tabLayout?.post {
            val tabView = tabLayout?.getTabAt(index)?.view
            tabView?.let { view ->
                (tabLayout?.parent as? HorizontalScrollView)?.smoothScrollTo(
                    view.left - (container.width / 2) + (view.width / 2), 0
                )
            }
        }
    }

    fun setLoading(siteId: String, loading: Boolean) {
        getSites().indexOfFirst { it.id == siteId }.let { index ->
            if (index >= 0) {
                val tab = tabLayout?.getTabAt(index)
                tab?.view?.findViewById<View>(R.id.tab_loading)?.apply {
                    visibility = if (loading) View.VISIBLE else View.GONE
                    if (loading) animateLoading(this) else tag?.let { (it as? android.animation.ValueAnimator)?.cancel() }
                }
            }
        }
    }

    fun setProgress(siteId: String, progress: Int) {
        // Actualizar indicador de progreso en la pestaña
    }

    fun setTitle(siteId: String, title: String) {
        getSites().indexOfFirst { it.id == siteId }.let { index ->
            if (index >= 0) {
                tabLayout?.getTabAt(index)?.view?.findViewById<TextView>(R.id.tab_title)?.text = title
            }
        }
    }

    fun setFavicon(siteId: String, bitmap: android.graphics.Bitmap) {
        getSites().indexOfFirst { it.id == siteId }.let { index ->
            if (index >= 0) {
                tabLayout?.getTabAt(index)?.view?.findViewById<ImageView>(R.id.tab_icon)?.setImageBitmap(bitmap)
            }
        }
    }

    fun destroy() {
        tabLayout?.tag?.let { (it as? android.animation.ValueAnimator)?.cancel() }
        tabLayout?.removeAllTabs()
    }
}