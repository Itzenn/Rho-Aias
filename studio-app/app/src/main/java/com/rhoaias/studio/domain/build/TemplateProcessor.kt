package com.rhoaias.studio.domain.build

import com.rhoaias.studio.domain.model.AppConfig
import com.rhoaias.studio.domain.model.BuildMode
import com.rhoaias.studio.domain.model.MultiSiteConfig
import com.rhoaias.studio.domain.model.NavigationStyle
import com.rhoaias.studio.domain.model.NavigationPosition
import com.rhoaias.studio.domain.model.OnlineSubMode
import com.rhoaias.studio.domain.model.SidebarDirection
import com.rhoaias.studio.domain.model.FloatingPosition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Procesador de templates - Inyecta configuración en el template del WebView
 * y genera el proyecto Android listo para compilar.
 */
class TemplateProcessor {

    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    /**
     * Procesa el template completo y genera el proyecto en outputDir.
     */
    suspend fun processTemplate(
        config: AppConfig,
        templateDir: File,
        outputDir: File,
        assetsZip: File? = null,
        markdownSitesFile: File? = null
    ): ProcessResult = withContext(Dispatchers.IO) {
        try {
            // 1. Limpiar y crear directorio de salida
            if (outputDir.exists()) {
                deleteRecursively(outputDir)
            }
            outputDir.mkdirs()

            // 2. Procesar sitios desde Markdown si se proporciona
            val finalConfig = if (markdownSitesFile != null && markdownSitesFile.exists()) {
                parseMarkdownSites(markdownSitesFile, config)
            } else config

            // 3. Copiar template completo
            copyDirectory(templateDir, outputDir)

            // 4. Procesar archivos de template (.template)
            processTemplateFiles(outputDir, finalConfig)

            // 5. Generar config.json en assets
            generateConfigJson(outputDir, finalConfig)

            // 6. Generar sitios multi-site JSON
            if (finalConfig.buildMode == BuildMode.ONLINE && finalConfig.onlineSubMode == OnlineSubMode.MULTI_SITE) {
                generateMultiSiteJson(outputDir, finalConfig)
            }

            // 7. Inyectar assets offline/híbrido
            if (finalConfig.buildMode != BuildMode.ONLINE) {
                injectOfflineAssets(outputDir, finalConfig, assetsZip)
            }

            // 8. Renombrar package en archivos Kotlin/Java
            refactorPackageName(outputDir, finalConfig.packageName)

            ProcessResult(success = true, outputDir = outputDir)
        } catch (e: Exception) {
            ProcessResult(success = false, error = e.message ?: "Error desconocido: ${e::class.java.simpleName}")
        }
    }

    private fun processTemplateFiles(dir: File, config: AppConfig) {
        dir.walkTopDown().filter { it.extension == "template" }.forEach { templateFile ->
            val content = templateFile.readText(StandardCharsets.UTF_8)
            val processed = replacePlaceholders(content, config)
            val targetFile = File(templateFile.parentFile, templateFile.nameWithoutExtension)
            targetFile.writeText(processed, StandardCharsets.UTF_8)
            templateFile.delete()
        }
    }

    private fun replacePlaceholders(content: String, config: AppConfig): String {
        val multiSite = config.multiSiteConfig
        val ui = config.uiConfig
        val multiNav = ui.multiSiteNavigation

        return content
            .replace("\${applicationId}", config.packageName)
            .replace("\${appName}", config.name)
            .replace("\${versionCode}", config.versionCode.toString())
            .replace("\${versionName}", config.versionName)
            .replace("\${minSdk}", config.minSdk.toString())
            .replace("\${targetSdk}", config.targetSdk.toString())
            .replace("\${startUrl}", config.startUrl)
            .replace("\${allowBackup}", config.uiConfig.allowBackup.toString())
            .replace("\${usesCleartextTraffic}", config.uiConfig.usesCleartextTraffic.toString())
            .replace("\${launchMode}", config.uiConfig.launchMode.name)
            .replace("\${softInputMode}", config.uiConfig.softInputMode.name)
            .replace("\${resizeableActivity}", config.uiConfig.resizeableActivity.toString())
            .replace("\${optionalPermissions}", generateOptionalPermissions(config))
            .replace("\${hardwareFeatures}", generateHardwareFeatures(config))
            .replace("\${deepLinkFilters}", generateDeepLinkFilters(config))
            .replace("\${mediaSessionService}", generateMediaSessionService(config))
            .replace("\${applicationClass}", "${config.packageName}.RhoAiasApplication")
            .replace("\${buildMode}", config.buildMode.name)
            .replace("\${onlineSubMode}", config.onlineSubMode.name)
            .replace("\${navigationStyle}", multiSite.navigationStyle.name)
            .replace("\${navigationPosition}", multiSite.navigationPosition.name)
            .replace("\${sidebarDirection}", multiSite.sidebarDirection.name)
            .replace("\${floatingPosition}", multiSite.floatingPosition.name)
            .replace("\${allowAddSitesAtRuntime}", multiSite.allowAddSitesAtRuntime.toString())
            .replace("\${allowRemoveSites}", multiSite.allowRemoveSites.toString())
            .replace("\${maxConcurrentSites}", multiSite.maxConcurrentSites.toString())
            .replace("\${pauseInactiveSites}", multiSite.pauseInactiveSites.toString())
            .replace("\${isolateProcesses}", multiSite.isolateProcesses.toString())
            .replace("\${useDynamicColor}", ui.useDynamicColor.toString())
            .replace("\${enableHapticFeedback}", ui.enableHapticFeedback.toString())
            .replace("\${enableShimmerLoading}", ui.enableShimmerLoading.toString())
            .replace("\${enableSmoothTransitions}", ui.enableSmoothTransitions.toString())
            .replace("\${tabHeight}", multiNav.tabHeight.toString())
            .replace("\${tabIconSize}", multiNav.tabIconSize.toString())
            .replace("\${showCloseButtons}", multiNav.showCloseButtons.toString())
            .replace("\${showOverflowMenu}", multiNav.showOverflowMenu.toString())
            .replace("\${floatingPillCornerRadius}", multiNav.floatingPillCornerRadius.toString())
            .replace("\${floatingPillElevation}", multiNav.floatingPillElevation.toString())
            .replace("\${sidebarWidth}", multiNav.sidebarWidth.toString())
            .replace("\${sidebarElevation}", multiNav.sidebarElevation.toString())
            .replace("\${animateTabSwitch}", multiNav.animateTabSwitch.toString())
            .replace("\${animateDrawer}", multiNav.animateDrawer.toString())
            .replace("\${animateModal}", multiNav.animateModal.toString())
            .replace("\${transitionDurationMs}", multiNav.transitionDurationMs.toString())
    }

    private fun generateOptionalPermissions(config: AppConfig): String {
        val perms = mutableListOf<String>()
        val p = config.permissions
        
        if (p.storageRead) perms.add("    <uses-permission android:name=\"android.permission.READ_EXTERNAL_STORAGE\" />")
        if (p.storageWrite) perms.add("    <uses-permission android:name=\"android.permission.WRITE_EXTERNAL_STORAGE\" android:maxSdkVersion=\"28\" />")
        if (p.camera) perms.add("    <uses-permission android:name=\"android.permission.CAMERA\" />")
        if (p.microphone) perms.add("    <uses-permission android:name=\"android.permission.RECORD_AUDIO\" />")
        if (p.location) {
            perms.add("    <uses-permission android:name=\"android.permission.ACCESS_FINE_LOCATION\" />")
            perms.add("    <uses-permission android:name=\"android.permission.ACCESS_COARSE_LOCATION\" />")
        }
        if (p.bluetoothConnect) perms.add("    <uses-permission android:name=\"android.permission.BLUETOOTH_CONNECT\" />")
        if (p.bluetoothScan) perms.add("    <uses-permission android:name=\"android.permission.BLUETOOTH_SCAN\" />")
        if (p.wifiState) perms.add("    <uses-permission android:name=\"android.permission.ACCESS_WIFI_STATE\" />")
        if (p.wakeLock) perms.add("    <uses-permission android:name=\"android.permission.WAKE_LOCK\" />")
        if (p.systemAlertWindow) perms.add("    <uses-permission android:name=\"android.permission.SYSTEM_ALERT_WINDOW\" />")
        if (p.notifications) perms.add("    <uses-permission android:name=\"android.permission.POST_NOTIFICATIONS\" />")
        if (p.vibrate) perms.add("    <uses-permission android:name=\"android.permission.VIBRATE\" />")
        if (p.installPackages) perms.add("    <uses-permission android:name=\"android.permission.REQUEST_INSTALL_PACKAGES\" />")
        
        return perms.joinToString("\n")
    }

    private fun generateHardwareFeatures(config: AppConfig): String {
        val features = mutableListOf<String>()
        val p = config.permissions
        
        if (p.camera) features.add("    <uses-feature android:name=\"android.hardware.camera\" android:required=\"false\" />")
        if (p.microphone) features.add("    <uses-feature android:name=\"android.hardware.microphone\" android:required=\"false\" />")
        if (p.location) features.add("    <uses-feature android:name=\"android.hardware.location.gps\" android:required=\"false\" />")
        if (p.bluetoothConnect || p.bluetoothScan) features.add("    <uses-feature android:name=\"android.hardware.bluetooth\" android:required=\"false\" />")
        
        return features.joinToString("\n")
    }

    private fun generateDeepLinkFilters(config: AppConfig): String {
        return ""
    }

    private fun generateMediaSessionService(config: AppConfig): String {
        if (config.mediaConfig.backgroundPlayback) {
            return """
                <service
                    android:name=".media.MediaPlaybackService"
                    android:exported="false"
                    android:foregroundServiceType="mediaPlayback" />
            """.trimIndent()
        }
        return ""
    }

    private fun generateConfigJson(outputDir: File, config: AppConfig) {
        val assetsDir = File(outputDir, "app/src/main/assets")
        assetsDir.mkdirs()
        val configFile = File(assetsDir, "config.json")
        configFile.writeText(json.encodeToString(config), StandardCharsets.UTF_8)
    }

    private fun generateMultiSiteJson(outputDir: File, config: AppConfig) {
        val assetsDir = File(outputDir, "app/src/main/assets")
        assetsDir.mkdirs()
        
        val multiSiteJson = json.encodeToString(config.multiSiteConfig)
        val sitesFile = File(assetsDir, "multisite_config.json")
        sitesFile.writeText(multiSiteJson, StandardCharsets.UTF_8)
        
        // También generar sites.json simple para el runtime
        val sitesJson = json.encodeToString(config.multiSiteConfig.sites)
        val sitesListFile = File(assetsDir, "sites.json")
        sitesListFile.writeText(sitesJson, StandardCharsets.UTF_8)
    }

    private fun parseMarkdownSites(markdownFile: File, config: AppConfig): AppConfig {
        val content = markdownFile.readText(StandardCharsets.UTF_8)
        val lines = content.lines()
        val sites = mutableListOf<com.rhoaias.studio.domain.model.SiteEntry>()
        
        for (line in lines) {
            val trimmed = line.trim()
            // Solo aceptar líneas que sean URLs crudas https://
            if (trimmed.startsWith("https://") && trimmed.length > 8) {
                // Validar que sea una URL válida básica
                val url = trimmed.takeIf { it.contains(".") && !it.contains(" ") } ?: continue
                val name = extractDomainName(url)
                sites.add(com.rhoaias.studio.domain.model.SiteEntry(
                    name = name,
                    url = url
                ))
            }
        }
        
        if (sites.isEmpty()) {
            throw IllegalArgumentException("El archivo Markdown no contiene URLs https:// válidas")
        }
        
        return config.copy(
            multiSiteConfig = config.multiSiteConfig.copy(sites = sites)
        )
    }

    private fun extractDomainName(url: String): String {
        return try {
            val uri = java.net.URI(url)
            uri.host?.removePrefix("www.") ?: "Sitio"
        } catch (e: Exception) {
            "Sitio"
        }
    }

    private fun injectOfflineAssets(outputDir: File, config: AppConfig, assetsZip: File?) {
        val assetsDir = File(outputDir, "app/src/main/assets/offline")
        assetsDir.mkdirs()
        
        if (config.buildMode == BuildMode.OFFLINE || config.buildMode == BuildMode.HYBRID) {
            if (assetsZip != null && assetsZip.exists()) {
                extractZip(assetsZip, assetsDir)
            } else if (config.offlineAssetsPath.isNotBlank()) {
                val sourceDir = File(config.offlineAssetsPath)
                if (sourceDir.exists()) {
                    copyDirectory(sourceDir, assetsDir)
                }
            }
            
            val indexFile = File(assetsDir, "index.html")
            if (!indexFile.exists()) {
                indexFile.writeText(generateOfflineIndexHtml(config), StandardCharsets.UTF_8)
            }
        }
    }

    private fun generateOfflineIndexHtml(config: AppConfig): String {
        return """
            <!DOCTYPE html>
            <html lang="es">
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>${config.name}</title>
                <style>
                    body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; margin: 0; padding: 2rem; background: #f5f5f5; }
                    .container { max-width: 800px; margin: 0 auto; background: white; padding: 2rem; border-radius: 8px; box-shadow: 0 2px 10px rgba(0,0,0,0.1); }
                    h1 { color: #1a1a1a; }
                    .status { padding: 1rem; background: #e8f5e9; border-radius: 4px; color: #2e7d32; }
                    .btn { display: inline-block; padding: 0.75rem 1.5rem; background: #1976d2; color: white; text-decoration: none; border-radius: 4px; margin-top: 1rem; }
                </style>
            </head>
            <body>
                <div class="container">
                    <h1>${config.name}</h1>
                    <div class="status">
                        <strong>Modo Offline Activo</strong><br>
                        Esta app funciona sin conexión. Los recursos están embebidos.
                    </div>
                    <p>Tu contenido web va aquí. Reemplaza este archivo con tu build de producción.</p>
                    <a href="${config.startUrl}" class="btn">Ir a versión online</a>
                </div>
            </body>
            </html>
        """.trimIndent()
    }

    private fun refactorPackageName(outputDir: File, newPackage: String) {
        val kotlinDir = File(outputDir, "app/src/main/java")
        if (!kotlinDir.exists()) return
        
        val oldPackage = "com.rhoaias.webview"
        val oldPath = oldPackage.replace(".", "/")
        val newPath = newPackage.replace(".", "/")
        
        val oldPackageDir = File(kotlinDir, oldPath)
        val newPackageDir = File(kotlinDir, newPath)
        
        if (oldPackageDir.exists()) {
            newPackageDir.mkdirs()
            
            oldPackageDir.walkTopDown().filter { it.isFile }.forEach { file ->
                val relativePath = file.path.substringAfter(oldPackageDir.path + "/")
                val targetFile = File(newPackageDir, relativePath)
                targetFile.parentFile.mkdirs()
                
                val content = file.readText(StandardCharsets.UTF_8)
                val newContent = content.replace("package $oldPackage", "package $newPackage")
                    .replace("import $oldPackage.", "import $newPackage.")
                targetFile.writeText(newContent, StandardCharsets.UTF_8)
            }
            
            deleteRecursively(oldPackageDir)
        }
    }

    private fun extractZip(zipFile: File, destDir: File) {
        ZipInputStream(FileInputStream(zipFile)).use { zis ->
            var entry: ZipEntry? = zis.nextEntry
            while (entry != null) {
                val entryFile = File(destDir, entry.name)
                if (entry.isDirectory) {
                    entryFile.mkdirs()
                } else {
                    entryFile.parentFile.mkdirs()
                    FileOutputStream(entryFile).use { fos ->
                        fos.write(zis.readAllBytes())
                    }
                }
                entry = zis.nextEntry
            }
        }
    }

    private fun copyDirectory(source: File, target: File) {
        if (source.isDirectory) {
            target.mkdirs()
            source.listFiles()?.forEach { child ->
                copyDirectory(child, File(target, child.name))
            }
        } else {
            target.parentFile.mkdirs()
            source.copyTo(target)
        }
    }

    private fun deleteRecursively(file: File) {
        if (file.isDirectory) {
            file.listFiles()?.forEach { deleteRecursively(it) }
        }
        file.delete()
    }

    data class ProcessResult(
        val success: Boolean,
        val outputDir: File? = null,
        val error: String? = null
    )
}