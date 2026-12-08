package com.rhoaias.studio.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rhoaias.studio.data.HomeSort
import com.rhoaias.studio.data.ProjectRepository
import com.rhoaias.studio.data.StudioPrefs
import com.rhoaias.studio.data.ThemeMode
import com.rhoaias.studio.domain.model.BuildRecord
import com.rhoaias.studio.domain.model.OnlineSubMode
import com.rhoaias.studio.domain.model.AppConfig
import com.rhoaias.studio.domain.model.SiteEntry
import com.rhoaias.studio.domain.sites.MarkdownSites
import com.rhoaias.studio.domain.termux.ConfigExporter
import com.rhoaias.studio.domain.termux.LogServer
import com.rhoaias.studio.domain.termux.TermuxBridge
import com.rhoaias.studio.domain.termux.TermuxScripts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado de la pestaña de compilación con Termux. */
data class TermuxState(
    val installed: Boolean = false,
    val permissionGranted: Boolean = false,
    val connected: Boolean = false,
    val running: Boolean = false,
    val currentTask: String = "",
    val lastExitCode: Int? = null,
    val lastApk: String = "",
    val log: List<String> = emptyList(),
    val error: String = "",
)

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = ProjectRepository(application)
    private val prefs = StudioPrefs(application)

    private val _projects = MutableStateFlow(repo.loadAll())
    val projects: StateFlow<List<AppConfig>> = _projects.asStateFlow()

    /** Proyecto abierto en el editor; null = pantalla de inicio. */
    private val _currentId = MutableStateFlow<Long?>(null)
    val currentId: StateFlow<Long?> = _currentId.asStateFlow()

    private val _config = MutableStateFlow(AppConfig())
    val config: StateFlow<AppConfig> = _config.asStateFlow()

    private val _themeMode = MutableStateFlow(prefs.themeMode)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()
    private val _dynamicColor = MutableStateFlow(prefs.dynamicColor)
    val dynamicColor: StateFlow<Boolean> = _dynamicColor.asStateFlow()
    private val _sort = MutableStateFlow(prefs.sort)
    val sort: StateFlow<HomeSort> = _sort.asStateFlow()

    /** Compilación en curso: a qué proyecto se le anota el resultado. */
    @Volatile private var pendingBuild: Pair<Long, BuildRecord>? = null

    private val _termux = MutableStateFlow(TermuxState())
    val termux: StateFlow<TermuxState> = _termux.asStateFlow()

    private var connectionProbe: Job? = null

    private val logServer = LogServer(
        scope = viewModelScope,
        onLine = { line -> appendLog(line) },
        onExit = { code -> onTaskFinished(code) },
        onConnect = { connectedThisRun = true },
    )

    @Volatile private var connectedThisRun = false

    init {
        try { logServer.start() } catch (e: Exception) {
            _termux.update { it.copy(error = "No se pudo abrir el canal de registro: ${e.message}") }
        }
        refreshTermux()
    }

    // ---------------- Configuración ----------------

    fun updateConfig(newConfig: AppConfig) {
        val c = newConfig.copy(updatedAt = System.currentTimeMillis())
        _config.value = c
        persist(c)
    }

    /** Guarda sin tocar la fecha de edición (fijar, historial...). */
    private fun persist(c: AppConfig) {
        if (_currentId.value == c.id) _config.value = c
        _projects.update { list -> list.filterNot { it.id == c.id } + c }
        viewModelScope.launch(Dispatchers.IO) { repo.save(c) }
    }

    // ---------------- Inicio: proyectos ----------------

    fun setThemeMode(m: ThemeMode) { prefs.themeMode = m; _themeMode.value = m }
    fun setDynamicColor(v: Boolean) { prefs.dynamicColor = v; _dynamicColor.value = v }
    fun setSort(v: HomeSort) { prefs.sort = v; _sort.value = v }

    fun openProject(id: Long) {
        val p = _projects.value.firstOrNull { it.id == id } ?: return
        _config.value = p
        _currentId.value = id
    }

    fun closeProject() { _currentId.value = null }

    fun createProject(name: String, url: String, multiSite: Boolean, color: Long, emoji: String): Long {
        val id = System.currentTimeMillis()
        val clean = name.trim().ifBlank { "Mi app" }
        val c = AppConfig(
            id = id,
            name = clean,
            packageName = suggestPackage(clean),
            startUrl = url.trim().ifBlank { "https://example.com" },
            onlineSubMode = if (multiSite) OnlineSubMode.MULTI_SITE else OnlineSubMode.SINGLE_SITE,
            color = color,
            emoji = emoji.trim().take(2),
            createdAt = id,
            updatedAt = id,
        )
        persist(c)
        if (multiSite && MarkdownSites.isValidHttps(c.startUrl)) {
            _config.value = c; _currentId.value = id
            addSite(c.startUrl)
        }
        openProject(id)
        return id
    }

    fun suggestPackage(name: String): String {
        val slug = java.text.Normalizer.normalize(name.lowercase(), java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "").replace(Regex("[^a-z0-9]"), "")
            .let { if (it.isEmpty() || it[0].isDigit()) "app$it" else it }.take(30)
        var pkg = "com.rhoaias.$slug"
        var n = 2
        while (_projects.value.any { it.packageName == pkg }) pkg = "com.rhoaias.$slug${n++}"
        return pkg
    }

    fun duplicateProject(id: Long) {
        val p = _projects.value.firstOrNull { it.id == id } ?: return
        val now = System.currentTimeMillis()
        persist(
            p.copy(
                id = now, name = "${p.name} (copia)", packageName = suggestPackage("${p.name}copia"),
                versionCode = 1, versionName = "1.0.0", builds = emptyList(), pinned = false,
                signingConfig = p.signingConfig.copy(enabled = false, storeFile = "", storePassword = "", keyPassword = ""),
                createdAt = now, updatedAt = now,
            )
        )
    }

    fun deleteProject(id: Long) {
        _projects.update { list -> list.filterNot { it.id == id } }
        if (_currentId.value == id) _currentId.value = null
        viewModelScope.launch(Dispatchers.IO) { repo.delete(id) }
    }

    fun togglePin(id: Long) {
        val p = _projects.value.firstOrNull { it.id == id } ?: return
        persist(p.copy(pinned = !p.pinned))
    }

    /** Copia de seguridad del proyecto (sin contraseñas de firma). */
    fun exportProject(id: Long): String? {
        val p = _projects.value.firstOrNull { it.id == id } ?: return null
        return repo.encode(p.copy(signingConfig = p.signingConfig.copy(storePassword = "", keyPassword = "")))
    }

    fun importProject(text: String): Boolean = try {
        val p = repo.decode(text)
        val id = if (_projects.value.any { it.id == p.id } || p.id == 0L) System.currentTimeMillis() else p.id
        persist(p.copy(id = id))
        true
    } catch (_: Exception) { false }

    /** Sube la versión (código +1 y último número del nombre +1) y compila el release. */
    fun publishUpdate() {
        val c = _config.value
        val parts = c.versionName.split(".").toMutableList()
        val last = parts.lastOrNull()?.toIntOrNull()
        val newName = if (last != null) { parts[parts.lastIndex] = (last + 1).toString(); parts.joinToString(".") } else "${c.versionName}.1"
        updateConfig(c.copy(versionCode = c.versionCode + 1, versionName = newName))
        buildApk(release = true)
    }

    /** Crea en Termux una clave de firma propia para este proyecto y la activa. */
    fun createKeystore() {
        val c = _config.value
        val path = "~/rho-aias-claves/${c.packageName}.jks"
        val old = c.signingConfig
        val pass = if (old.storeFile == path && old.storePassword.isNotBlank()) old.storePassword
            else java.util.UUID.randomUUID().toString().replace("-", "").take(20)
        val alias = "rhoaias"
        val dname = "CN=" + c.name.filter { it.isLetterOrDigit() || it == ' ' }.ifBlank { "RhoAias" }
        updateConfig(c.copy(signingConfig = c.signingConfig.copy(enabled = true, storeFile = path, storePassword = pass, keyAlias = alias, keyPassword = pass)))
        run("Crear clave de firma", TermuxScripts.createKeystore(c.packageName, pass, alias, dname))
    }

    fun addSite(url: String): Boolean {
        val clean = url.trim()
        if (!MarkdownSites.isValidHttps(clean)) return false
        val c = _config.value
        if (c.multiSiteConfig.sites.any { it.url == clean }) return true
        val sites = c.multiSiteConfig.sites + SiteEntry(name = MarkdownSites.nameFor(clean), url = clean)
        updateConfig(c.copy(multiSiteConfig = c.multiSiteConfig.copy(sites = sites)))
        return true
    }

    fun removeSite(id: String) {
        val c = _config.value
        updateConfig(c.copy(multiSiteConfig = c.multiSiteConfig.copy(sites = c.multiSiteConfig.sites.filterNot { it.id == id })))
    }

    fun importMarkdown(text: String): MarkdownSites.Result {
        val result = MarkdownSites.parse(text)
        val c = _config.value
        val existing = c.multiSiteConfig.sites
        val merged = existing + result.accepted.filter { n -> existing.none { it.url == n.url } }
        updateConfig(c.copy(multiSiteConfig = c.multiSiteConfig.copy(sites = merged)))
        return result
    }

    // ---------------- Termux ----------------

    fun refreshTermux() {
        val app = getApplication<Application>()
        _termux.update {
            it.copy(
                installed = TermuxBridge.isInstalled(app),
                permissionGranted = TermuxBridge.hasPermission(app),
            )
        }
    }

    private fun appendLog(line: String) {
        _termux.update { s ->
            val clean = line.replace(Regex("\u001B\\[[;\\d]*[A-Za-z]"), "").replace("\r", "")
            if (clean.startsWith("APK_LISTO=")) {
                s.copy(lastApk = clean.removePrefix("APK_LISTO="), connected = true)
            } else {
                s.copy(log = (s.log + clean).takeLast(3000), connected = true)
            }
        }
    }

    private fun onTaskFinished(code: Int) {
        connectionProbe?.cancel()
        pendingBuild?.let { (pid, rec) ->
            pendingBuild = null
            val p = _projects.value.firstOrNull { it.id == pid }
            if (p != null) {
                val r = rec.copy(success = code == 0, apkPath = if (code == 0) _termux.value.lastApk else "")
                persist(p.copy(builds = (p.builds + r).takeLast(30)))
            }
        }
        _termux.update {
            it.copy(
                running = false,
                lastExitCode = code,
                connected = true,
                log = (it.log + if (code == 0) "✔ ${it.currentTask}: terminado" else "✘ ${it.currentTask}: falló (código $code)").takeLast(3000),
            )
        }
    }

    private fun run(label: String, script: String): Boolean {
        refreshTermux()
        val s = _termux.value
        if (!s.installed) { _termux.update { it.copy(error = "Termux no está instalado.") }; return false }
        if (!s.permissionGranted) { _termux.update { it.copy(error = "Falta el permiso para ejecutar comandos en Termux.") }; return false }
        if (s.running) { _termux.update { it.copy(error = "Ya hay una tarea en curso. Detenla o espera a que termine.") }; return false }
        val port = logServer.port
        if (port == 0) { _termux.update { it.copy(error = "Canal de registro no disponible.") }; return false }
        _termux.update {
            it.copy(running = true, currentTask = label, lastExitCode = null, error = "", log = (it.log + "\$ $label").takeLast(3000))
        }
        connectedThisRun = false
        try {
            TermuxBridge.runScript(getApplication(), TermuxScripts.wrap(script, port), "Rho-Aias: $label")
        } catch (e: Exception) {
            pendingBuild = null
            _termux.update { it.copy(running = false, error = "Termux rechazó el comando: ${e.message}") }
            return false
        }
        // Si en 20 s Termux ni siquiera se conectó, lo más probable es que falte allow-external-apps.
        // Si ya se conectó, la tarea sigue viva aunque tarde en imprimir (descargas largas).
        connectionProbe?.cancel()
        connectionProbe = viewModelScope.launch {
            delay(20_000)
            val now = _termux.value
            if (now.running && !connectedThisRun) {
                pendingBuild = null
                _termux.update {
                    it.copy(
                        running = false,
                        connected = false,
                        error = "Termux no respondió. Revisa el paso 2 (permitir apps externas) y que Termux se haya abierto al menos una vez.",
                    )
                }
            }
        }
        return true
    }

    fun testConnection() = run("Comprobar entorno", TermuxScripts.check)
    fun installPackages() = run("Instalar paquetes", TermuxScripts.installPackages)
    fun installSdk() = run("Instalar Android SDK", TermuxScripts.installSdk)
    fun cloneProject(repo: String) = run("Descargar proyecto", TermuxScripts.cloneProject(repo.ifBlank { TermuxScripts.DEFAULT_REPO }))

    /** Pasos 5a + 5b + 6 en una sola tarea. */
    fun setupAll(repo: String) = run(
        "Preparar todo",
        listOf(
            TermuxScripts.installPackages,
            TermuxScripts.installSdk,
            TermuxScripts.cloneProject(repo.ifBlank { TermuxScripts.DEFAULT_REPO }),
        ).joinToString("\n") { "(\n$it\n) || exit ${'$'}?" },
    )

    fun buildApk(release: Boolean) {
        val c = _config.value
        if (_termux.value.running) { _termux.update { it.copy(error = "Ya hay una tarea en curso. Detenla o espera a que termine.") }; return }
        _termux.update { it.copy(lastApk = "") }
        val rec = BuildRecord(versionCode = c.versionCode, versionName = c.versionName, release = release)
        pendingBuild = c.id to rec
        val started = run(
            if (release) "Compilar APK (release)" else "Compilar APK (debug)",
            TermuxScripts.build(c, ConfigExporter.toTemplateJson(c), ConfigExporter.permissionsXml(c), release),
        )
        if (!started) pendingBuild = null
    }

    fun installApk(path: String) {
        if (path.isNotBlank()) run("Instalar APK", TermuxScripts.install(path))
    }

    fun installLastApk() {
        val apk = _termux.value.lastApk
        if (apk.isNotBlank()) run("Instalar APK", TermuxScripts.install(apk))
    }

    fun runCustom(command: String) {
        if (command.isNotBlank()) run(command.take(60), command)
    }

    fun cancel() {
        pendingBuild = null
        logServer.cancelCurrent()
        connectionProbe?.cancel()
        _termux.update { it.copy(running = false, log = (it.log + "■ Detenido por el usuario").takeLast(3000)) }
    }

    fun clearLog() = _termux.update { it.copy(log = emptyList(), error = "") }
    fun dismissError() = _termux.update { it.copy(error = "") }

    override fun onCleared() {
        logServer.stop()
        super.onCleared()
    }
}
