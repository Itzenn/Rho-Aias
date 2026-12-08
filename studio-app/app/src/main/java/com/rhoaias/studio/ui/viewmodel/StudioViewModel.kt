package com.rhoaias.studio.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rhoaias.studio.data.ConfigStore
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

    private val store = ConfigStore(application)

    private val _config = MutableStateFlow(store.load())
    val config: StateFlow<AppConfig> = _config.asStateFlow()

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
        viewModelScope.launch(Dispatchers.IO) { store.save(c) }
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
        _termux.update {
            it.copy(
                running = false,
                lastExitCode = code,
                connected = true,
                log = (it.log + if (code == 0) "✔ ${it.currentTask}: terminado" else "✘ ${it.currentTask}: falló (código $code)").takeLast(3000),
            )
        }
    }

    private fun run(label: String, script: String) {
        refreshTermux()
        val s = _termux.value
        if (!s.installed) { _termux.update { it.copy(error = "Termux no está instalado.") }; return }
        if (!s.permissionGranted) { _termux.update { it.copy(error = "Falta el permiso para ejecutar comandos en Termux.") }; return }
        if (s.running) { _termux.update { it.copy(error = "Ya hay una tarea en curso. Detenla o espera a que termine.") }; return }
        val port = logServer.port
        if (port == 0) { _termux.update { it.copy(error = "Canal de registro no disponible.") }; return }
        _termux.update {
            it.copy(running = true, currentTask = label, lastExitCode = null, error = "", log = (it.log + "\$ $label").takeLast(3000))
        }
        connectedThisRun = false
        try {
            TermuxBridge.runScript(getApplication(), TermuxScripts.wrap(script, port), "Rho-Aias: $label")
        } catch (e: Exception) {
            _termux.update { it.copy(running = false, error = "Termux rechazó el comando: ${e.message}") }
            return
        }
        // Si en 20 s Termux ni siquiera se conectó, lo más probable es que falte allow-external-apps.
        // Si ya se conectó, la tarea sigue viva aunque tarde en imprimir (descargas largas).
        connectionProbe?.cancel()
        connectionProbe = viewModelScope.launch {
            delay(20_000)
            val now = _termux.value
            if (now.running && !connectedThisRun) {
                _termux.update {
                    it.copy(
                        running = false,
                        connected = false,
                        error = "Termux no respondió. Revisa el paso 2 (permitir apps externas) y que Termux se haya abierto al menos una vez.",
                    )
                }
            }
        }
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
        run(
            if (release) "Compilar APK (release)" else "Compilar APK (debug)",
            TermuxScripts.build(c, ConfigExporter.toTemplateJson(c), ConfigExporter.permissionsXml(c), release),
        )
    }

    fun installLastApk() {
        val apk = _termux.value.lastApk
        if (apk.isNotBlank()) run("Instalar APK", TermuxScripts.install(apk))
    }

    fun runCustom(command: String) {
        if (command.isNotBlank()) run(command.take(60), command)
    }

    fun cancel() {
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
