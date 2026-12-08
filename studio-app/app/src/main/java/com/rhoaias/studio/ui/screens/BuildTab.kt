package com.rhoaias.studio.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rhoaias.studio.domain.model.AppConfig
import com.rhoaias.studio.domain.model.BuildMode
import com.rhoaias.studio.domain.model.OnlineSubMode
import com.rhoaias.studio.domain.termux.TermuxBridge
import com.rhoaias.studio.domain.termux.TermuxScripts
import com.rhoaias.studio.ui.viewmodel.StudioViewModel

/**
 * Pestaña final: compilar el APK dentro del teléfono con Termux + Gradle.
 * Guía paso a paso y terminal integrada con la salida en vivo.
 */
@Composable
fun BuildTab(vm: StudioViewModel, config: AppConfig) {
    val state by vm.termux.collectAsState()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    var repo by rememberSaveable { mutableStateOf(TermuxScripts.DEFAULT_REPO) }
    var command by rememberSaveable { mutableStateOf("") }
    var showTerminalOnly by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        vm.refreshTermux()
        if (!granted) {
            // Si Android ya no muestra el diálogo, abrir los ajustes de la app
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        if (!showTerminalOnly) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()),
            ) {
                SummaryCard(config)

                PublishCard(vm, config, ready = state.installed && state.permissionGranted, running = state.running)

                StepCard(1, "Termux instalado", state.installed,
                    "Instálalo desde F-Droid o GitHub. La versión de Play Store está desactualizada y no sirve.") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = { TermuxBridge.openUrl(context, TermuxBridge.FDROID_URL) }) { Text("F-Droid") }
                        OutlinedButton(onClick = { TermuxBridge.openUrl(context, TermuxBridge.GITHUB_URL) }) { Text("GitHub") }
                        TextButton(onClick = { vm.refreshTermux() }) { Text("Revisar") }
                    }
                }

                StepCard(2, "Permitir que el Estudio controle Termux", state.connected,
                    "Abre Termux una vez, pega este comando y pulsa Enter. Es lo único que se hace fuera del Estudio.") {
                    CommandBox(TermuxBridge.ALLOW_EXTERNAL_CMD) {
                        clipboard.setText(AnnotatedString(TermuxBridge.ALLOW_EXTERNAL_CMD))
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = {
                            clipboard.setText(AnnotatedString(TermuxBridge.ALLOW_EXTERNAL_CMD))
                            TermuxBridge.openTermux(context)
                        }, enabled = state.installed) { Text("Copiar y abrir Termux") }
                    }
                }

                StepCard(3, "Permiso para ejecutar comandos", state.permissionGranted,
                    "Android pide permiso para que el Estudio mande comandos a Termux.") {
                    Button(
                        onClick = { permissionLauncher.launch(TermuxBridge.PERMISSION) },
                        enabled = state.installed && !state.permissionGranted,
                    ) { Text(if (state.permissionGranted) "Concedido" else "Conceder permiso") }
                }

                val ready = state.installed && state.permissionGranted
                StepCard(4, "Comprobar conexión y entorno", state.connected,
                    "Ejecuta una prueba en Termux y muestra qué herramientas faltan.") {
                    Button(onClick = { vm.testConnection() }, enabled = ready && !state.running) { Text("Probar") }
                }

                StepCard(5, "Instalar herramientas (una sola vez)", null,
                    "Java 17, git, aapt2 y el Android SDK 34. Ocupa cerca de 1 GB y tarda varios minutos. Usa Wi-Fi.") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = { vm.installPackages() }, enabled = ready && !state.running) { Text("5a. Paquetes") }
                        FilledTonalButton(onClick = { vm.installSdk() }, enabled = ready && !state.running) { Text("5b. Android SDK") }
                    }
                    Spacer(Modifier.height(6.dp))
                    Button(onClick = { vm.setupAll(repo) }, enabled = ready && !state.running) { Text("Preparar todo (5a + 5b + 6)") }
                }

                StepCard(6, "Descargar el proyecto Rho-Aias", null,
                    "Clona (o actualiza) la plantilla del WebView en Termux.") {
                    OutlinedTextField(
                        value = repo, onValueChange = { repo = it.trim() }, singleLine = true,
                        label = { Text("Repositorio git") }, modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(6.dp))
                    FilledTonalButton(onClick = { vm.cloneProject(repo) }, enabled = ready && !state.running) { Text("Descargar / actualizar") }
                }

                StepCard(7, "Compilar e instalar", if (state.lastApk.isNotBlank()) true else null,
                    "La primera compilación descarga Gradle y dependencias; puede tardar 10–20 min. Las siguientes son más rápidas.") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            vm.buildApk(release = true)
                        }, enabled = ready && !state.running) { Text("Compilar release") }
                        OutlinedButton(onClick = { vm.buildApk(release = false) }, enabled = ready && !state.running) { Text("Debug") }
                    }
                    if (state.lastApk.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text("APK: ${state.lastApk}", style = MaterialTheme.typography.bodySmall)
                        Button(onClick = { vm.installLastApk() }, enabled = !state.running) { Text("Instalar APK") }
                    }
                }
            }
        }

        // ---------------- Terminal ----------------
        TerminalPanel(
            lines = state.log,
            running = state.running,
            currentTask = state.currentTask,
            error = state.error,
            expanded = showTerminalOnly,
            onToggleExpand = { showTerminalOnly = !showTerminalOnly },
            onCopy = { clipboard.setText(AnnotatedString(state.log.joinToString("\n"))) },
            onClear = { vm.clearLog() },
            onStop = { vm.cancel() },
            onDismissError = { vm.dismissError() },
            modifier = if (showTerminalOnly) Modifier.weight(1f) else Modifier.heightIn(min = 160.dp, max = 260.dp),
        )
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = command, onValueChange = { command = it }, singleLine = true,
                label = { Text("Comando en Termux") },
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { vm.runCustom(command); command = "" }),
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { vm.runCustom(command); command = "" },
                enabled = state.installed && state.permissionGranted && !state.running && command.isNotBlank(),
            ) { Text("Ejecutar") }
        }
    }
}

@Composable
private fun SummaryCard(c: AppConfig) {
    val mode = when (c.buildMode) {
        BuildMode.ONLINE -> if (c.onlineSubMode == OnlineSubMode.MULTI_SITE) "Online multisitio (${c.multiSiteConfig.sites.size} sitios)" else "Online: ${c.startUrl}"
        BuildMode.OFFLINE -> "Offline"
        BuildMode.HYBRID -> "Híbrido"
    }
    Card(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(c.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("${c.packageName} · v${c.versionName} (${c.versionCode})")
            Text(mode, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun StepCard(number: Int, title: String, done: Boolean?, description: String, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val (icon, tint) = when (done) {
                    true -> Icons.Filled.CheckCircle to MaterialTheme.colorScheme.primary
                    false -> Icons.Filled.RadioButtonUnchecked to MaterialTheme.colorScheme.outline
                    null -> Icons.Filled.RadioButtonUnchecked to MaterialTheme.colorScheme.outlineVariant
                }
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text("$number. $title", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 6.dp))
            content()
        }
    }
}

@Composable
private fun CommandBox(text: String, onCopy: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp)
            .background(Color(0xFF1E1E1E), RoundedCornerShape(8.dp)).padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text, color = Color(0xFFB5F5B5), fontFamily = FontFamily.Monospace, fontSize = 11.sp,
            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()), softWrap = false,
        )
        androidx.compose.material3.IconButton(onClick = onCopy) {
            Icon(Icons.Filled.ContentCopy, contentDescription = "Copiar", tint = Color.White)
        }
    }
}

@Composable
private fun TerminalPanel(
    lines: List<String>,
    running: Boolean,
    currentTask: String,
    error: String,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onCopy: () -> Unit,
    onClear: () -> Unit,
    onStop: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(lines.size) {
        if (lines.isNotEmpty()) listState.animateScrollToItem(lines.lastIndex)
    }
    Column(modifier.fillMaxWidth().background(Color(0xFF121212), RoundedCornerShape(12.dp)).padding(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (running) {
                CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = Color(0xFF8AB4F8))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                if (running) currentTask else "Terminal",
                color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f),
            )
            if (running) TextButton(onClick = onStop) { Text("Detener", color = Color(0xFFFF8A80)) }
            TextButton(onClick = onCopy) { Text("Copiar", color = Color(0xFF8AB4F8)) }
            TextButton(onClick = onClear) { Text("Limpiar", color = Color(0xFF8AB4F8)) }
            TextButton(onClick = onToggleExpand) { Text(if (expanded) "Pasos" else "Ampliar", color = Color(0xFF8AB4F8)) }
        }
        if (running) LinearProgressIndicator(Modifier.fillMaxWidth().height(2.dp))
        if (error.isNotBlank()) {
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Error, contentDescription = null, tint = Color(0xFFFF8A80), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(error, color = Color(0xFFFF8A80), fontSize = 12.sp, modifier = Modifier.weight(1f))
                TextButton(onClick = onDismissError) { Text("OK", color = Color(0xFFFF8A80)) }
            }
        }
        LazyColumn(state = listState, modifier = Modifier.fillMaxWidth().weight(1f, fill = false)) {
            items(lines) { line ->
                Text(
                    line,
                    color = when {
                        line.startsWith("✘") || line.contains("error", ignoreCase = true) && !line.contains("0 errors") -> Color(0xFFFF8A80)
                        line.startsWith("✔") || line.contains("BUILD SUCCESSFUL") -> Color(0xFFA5D6A7)
                        line.startsWith("$ ") || line.startsWith("==") -> Color(0xFF8AB4F8)
                        else -> Color(0xFFE0E0E0)
                    },
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                )
            }
        }
        if (lines.isEmpty() && error.isBlank()) {
            Text("La salida de Termux aparecerá aquí.", color = Color(0xFF9E9E9E), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
        }
    }
}


/** Actualizar una app ya creada: sube la versión, compila release y guarda el historial. */
@Composable
private fun PublishCard(vm: StudioViewModel, config: AppConfig, ready: Boolean, running: Boolean) {
    val status = statusOf(config)
    val sig = config.signingConfig
    SectionCard("Publicar actualización") {
        Text(
            when (status) {
                ProjectStatus.NEW -> "Esta app todavía no se ha compilado. Completa los pasos de abajo y compila la primera versión."
                ProjectStatus.PENDING -> "Hay cambios guardados que aún no están en el APK."
                ProjectStatus.OK -> "El último APK ya tiene todos los cambios."
                ProjectStatus.FAILED -> "La última compilación falló. Revisa la terminal y vuelve a intentarlo."
            },
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            if (sig.enabled) "Firma: clave propia (${sig.storeFile})" else "Firma: clave de depuración de Termux. Sirve para actualizar en este teléfono; crea una clave propia en Firmado para no depender de ella.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        val parts = config.versionName.split(".")
        val nextName = parts.lastOrNull()?.toIntOrNull()?.let { (parts.dropLast(1) + (it + 1).toString()).joinToString(".") } ?: "${config.versionName}.1"
        Button(onClick = { vm.publishUpdate() }, enabled = ready && !running) {
            Text("Publicar v$nextName (${config.versionCode + 1})")
        }
        if (config.builds.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text("Historial", style = MaterialTheme.typography.labelLarge)
            config.builds.takeLast(6).reversed().forEach { b ->
                Text(
                    (if (b.success) "✔ " else "✘ ") + "v${b.versionName} (${b.versionCode}) · " +
                        (if (b.release) "release" else "debug") + " · " + formatDate(b.at),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (b.success) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                )
            }
            config.builds.lastOrNull { it.success && it.apkPath.isNotBlank() }?.let { last ->
                TextButton(onClick = { vm.installApk(last.apkPath) }, enabled = ready && !running) {
                    Text("Instalar última versión compilada")
                }
            }
        }
    }
}
