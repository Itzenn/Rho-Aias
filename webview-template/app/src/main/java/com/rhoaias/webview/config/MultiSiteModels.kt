package com.rhoaias.webview.config

import kotlinx.serialization.Serializable

/**
 * Modelos del modo Multi-Site (espejo de los de Rho Aias Studio,
 * para que el config.json generado por el Studio se lea igual aquí).
 */
@Serializable
data class MultiSiteConfig(
    val sites: List<SiteEntry> = emptyList(),
    val navigationStyle: NavigationStyle = NavigationStyle.TABS,
    val navigationPosition: NavigationPosition = NavigationPosition.TOP,
    val sidebarDirection: SidebarDirection = SidebarDirection.LEFT,
    val floatingPosition: FloatingPosition = FloatingPosition.BOTTOM,
    val allowAddSitesAtRuntime: Boolean = true,
    val allowRemoveSites: Boolean = true,
    val maxConcurrentSites: Int = 10,
    val pauseInactiveSites: Boolean = true,
    val isolateProcesses: Boolean = true,
    val markdownImportEnabled: Boolean = true,
)

@Serializable
data class SiteEntry(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String,
    val url: String,
    val iconUrl: String = "",
    val isPinned: Boolean = false,
    val addedAt: Long = System.currentTimeMillis(),
)

@Serializable
enum class NavigationStyle { TABS, SIDEBAR, FLOATING }

@Serializable
enum class NavigationPosition { TOP, BOTTOM }

@Serializable
enum class SidebarDirection { LEFT, RIGHT }

@Serializable
enum class FloatingPosition { TOP, BOTTOM }

@Serializable
data class UiConfig(
    val multiSiteNavigation: MultiSiteNavigationConfig = MultiSiteNavigationConfig(),
    val useDynamicColor: Boolean = true,
    val enableHapticFeedback: Boolean = true,
    val enableShimmerLoading: Boolean = true,
    val enableSmoothTransitions: Boolean = true,
)

@Serializable
data class MultiSiteNavigationConfig(
    val style: NavigationStyle = NavigationStyle.TABS,
    val position: NavigationPosition = NavigationPosition.TOP,
    val sidebarDirection: SidebarDirection = SidebarDirection.LEFT,
    val floatingPosition: FloatingPosition = FloatingPosition.BOTTOM,
    val tabHeight: Int = 48,
    val tabIconSize: Int = 20,
    val showCloseButtons: Boolean = true,
    val showOverflowMenu: Boolean = true,
    val floatingPillCornerRadius: Int = 24,
    val floatingPillElevation: Float = 8f,
    val sidebarWidth: Int = 280,
    val sidebarElevation: Float = 16f,
    val animateTabSwitch: Boolean = true,
    val animateDrawer: Boolean = true,
    val animateModal: Boolean = true,
    val transitionDurationMs: Int = 300,
)
