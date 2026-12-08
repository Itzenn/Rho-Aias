package com.rhoaias.studio.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import com.rhoaias.studio.data.HomeSort
import com.rhoaias.studio.data.ThemeMode
import com.rhoaias.studio.domain.model.AppConfig
import com.rhoaias.studio.domain.model.OnlineSubMode
import com.rhoaias.studio.ui.viewmodel.StudioViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val APP_COLORS = listOf(
    0xFF6750A4, 0xFF006A6A, 0xFF1565C0, 0xFF2E7D32, 0xFFC62828, 0xFFEF6C00, 0xFF6D4C41, 0xFF37474F,
)

enum class ProjectStatus(val label: String) { NEW("Sin compilar"), PENDING("Cambios sin compilar"), OK("Al día"), FAILED("Última compilación falló") }

fun statusOf(c: AppConfig): ProjectStatus {
    val last = c.builds.lastOrNull() ?: return ProjectStatus.NEW
    if (!last.success) return ProjectStatus.FAILED
    return if (c.updatedAt > last.at) ProjectStatus.PENDING else ProjectStatus.OK
}

fun formatDate(ms: Long): String = SimpleDateFormat("d MMM yyyy, HH:mm", Locale("es")).format(Date(ms))

@Composable
fun ThemeToggleButton(vm: StudioViewModel) {
    val mode by vm.themeMode.collectAsState()
    val next = when (mode) { ThemeMode.SYSTEM -> ThemeMode.LIGHT; ThemeMode.LIGHT -> ThemeMode.DARK; ThemeMode.DARK -> ThemeMode.SYSTEM }
    IconButton(onClick = { vm.setThemeMode(next) }) {
        Icon(
            when (mode) { ThemeMode.SYSTEM -> Icons.Default.SettingsBrightness; ThemeMode.LIGHT -> Icons.Default.LightMode; ThemeMode.DARK -> Icons.Default.DarkMode },
            contentDescription = when (mode) { ThemeMode.SYSTEM -> "Tema del sistema"; ThemeMode.LIGHT -> "Tema claro"; ThemeMode.DARK -> "Tema oscuro" },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: StudioViewModel) {
    val projects by vm.projects.collectAsState()
    val sort by vm.sort.collectAsState()
    val dynamic by vm.dynamicColor.collectAsState()
    val mode by vm.themeMode.collectAsState()
    val termux by vm.termux.collectAsState()
    val context = LocalContext.current

    var query by rememberSaveable { mutableStateOf("") }
    var showNew by rememberSaveable { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<AppConfig?>(null) }
    var preview by remember { mutableStateOf<AppConfig?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() }.getOrNull()
            message = if (text != null && vm.importProject(text)) "Proyecto importado ✔" else "Ese archivo no es un proyecto válido del Estudio."
        }
    }

    val shown = projects
        .filter { query.isBlank() || it.name.contains(query, true) || it.packageName.contains(query, true) }
        .let { list ->
            when (sort) {
                HomeSort.RECENT -> list.sortedByDescending { it.updatedAt }
                HomeSort.NAME -> list.sortedBy { it.name.lowercase() }
                HomeSort.CREATED -> list.sortedByDescending { it.createdAt }
            }
        }
        .sortedByDescending { it.pinned }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Rho-Aias Studio", fontWeight = FontWeight.Bold)
                        Text("Tus apps", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                actions = {
                    ThemeToggleButton(vm)
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "Más") }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(
                                text = { Text("Importar proyecto (.json)") },
                                leadingIcon = { Icon(Icons.Default.FileDownload, null) },
                                onClick = { menu = false; importer.launch(arrayOf("*/*")) },
                            )
                            HorizontalDivider()
                            Text("Tema", Modifier.padding(horizontal = 16.dp, vertical = 4.dp), style = MaterialTheme.typography.labelMedium)
                            listOf(ThemeMode.SYSTEM to "Sistema", ThemeMode.LIGHT to "Claro", ThemeMode.DARK to "Oscuro").forEach { (m, label) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    trailingIcon = { if (mode == m) Icon(Icons.Default.Check, null) },
                                    onClick = { vm.setThemeMode(m) },
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Colores del fondo de pantalla") },
                                trailingIcon = { Switch(checked = dynamic, onCheckedChange = { vm.setDynamicColor(it) }) },
                                onClick = { vm.setDynamicColor(!dynamic) },
                            )
                            HorizontalDivider()
                            Text("Ordenar", Modifier.padding(horizontal = 16.dp, vertical = 4.dp), style = MaterialTheme.typography.labelMedium)
                            listOf(HomeSort.RECENT to "Editadas recientemente", HomeSort.NAME to "Nombre", HomeSort.CREATED to "Fecha de creación").forEach { (s, label) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    trailingIcon = { if (sort == s) Icon(Icons.Default.Check, null) },
                                    onClick = { vm.setSort(s); menu = false },
                                )
                            }
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showNew = true },
                icon = { Icon(Icons.Default.Add, null) },
                text = { Text("Nueva app") },
            )
        },
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(170.dp),
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 96.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                OverviewCard(projects, termux.installed, termux.permissionGranted)
            }
            if (projects.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Default.Search, null) },
                        placeholder = { Text("Buscar por nombre o paquete") },
                    )
                }
            }
            if (projects.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyHome { showNew = true }
                }
            }
            items(shown, key = { it.id }) { p ->
                ProjectCard(
                    p = p,
                    onOpen = { vm.openProject(p.id) },
                    onPreview = { preview = p },
                    onPin = { vm.togglePin(p.id) },
                    onDuplicate = { vm.duplicateProject(p.id); message = "Copia creada. Tiene otro paquete, así que se instala aparte." },
                    onExport = {
                        vm.exportProject(p.id)?.let { json ->
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "${p.name}.rhoaias.json")
                                putExtra(Intent.EXTRA_TEXT, json)
                            }
                            context.startActivity(Intent.createChooser(send, "Exportar ${p.name}"))
                        }
                    },
                    onDelete = { toDelete = p },
                )
            }
        }
    }

    if (showNew) NewAppDialog(vm, onDismiss = { showNew = false })
    preview?.let { PreviewDialog(it) { preview = null } }
    toDelete?.let { p ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("¿Eliminar ${p.name}?") },
            text = { Text("Se borra el proyecto del Estudio. Los APK ya compilados y la clave de firma en Termux no se tocan.") },
            confirmButton = { TextButton(onClick = { vm.deleteProject(p.id); toDelete = null }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Cancelar") } },
        )
    }
    message?.let { m ->
        AlertDialog(
            onDismissRequest = { message = null },
            text = { Text(m) },
            confirmButton = { TextButton(onClick = { message = null }) { Text("OK") } },
        )
    }
}

@Composable
private fun OverviewCard(projects: List<AppConfig>, termuxInstalled: Boolean, permission: Boolean) {
    val compiled = projects.count { p -> p.builds.any { it.success } }
    val pending = projects.count { statusOf(it) == ProjectStatus.PENDING }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Stat("${projects.size}", "apps")
                Stat("$compiled", "compiladas")
                Stat("$pending", "con cambios")
            }
            Spacer(Modifier.height(10.dp))
            val (text, ok) = when {
                !termuxInstalled -> "Termux no está instalado: puedes diseñar apps, pero para compilar hace falta Termux." to false
                !permission -> "Termux instalado. Falta darle permiso al Estudio (pestaña Compilación de cualquier app)." to false
                else -> "Termux listo para compilar." to true
            }
            AssistChip(onClick = {}, label = { Text(text) }, leadingIcon = { Text(if (ok) "✔" else "!") })
        }
    }
}

@Composable
private fun Stat(value: String, label: String) {
    Column {
        Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

@Composable
private fun EmptyHome(onCreate: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("🏠", style = MaterialTheme.typography.displayMedium)
        Spacer(Modifier.height(8.dp))
        Text("Aún no hay apps", style = MaterialTheme.typography.titleLarge)
        Text("Crea la primera: ponle nombre y un sitio, y luego ajústala por pestañas.", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(12.dp))
        TextButton(onClick = onCreate) { Text("Crear app") }
    }
}

@Composable
fun AppAvatar(p: AppConfig, size: Int = 48) {
    Box(
        Modifier.size(size.dp).clip(RoundedCornerShape((size / 3.5).dp)).background(Color(p.color)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            p.emoji.ifBlank { p.name.trim().take(1).uppercase().ifBlank { "?" } },
            color = Color.White,
            style = if (size >= 48) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun ProjectCard(
    p: AppConfig,
    onOpen: () -> Unit,
    onPreview: () -> Unit,
    onPin: () -> Unit,
    onDuplicate: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    val status = statusOf(p)
    ElevatedCard(Modifier.fillMaxWidth().clickable(onClick = onOpen)) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                AppAvatar(p)
                Spacer(Modifier.weight(1f))
                if (p.pinned) Icon(Icons.Default.PushPin, "Fijada", Modifier.size(18.dp).padding(top = 4.dp), tint = MaterialTheme.colorScheme.primary)
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "Opciones") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("Editar") }, leadingIcon = { Icon(Icons.Default.Edit, null) }, onClick = { menu = false; onOpen() })
                        DropdownMenuItem(text = { Text("Vista previa") }, leadingIcon = { Icon(Icons.Default.PlayArrow, null) }, onClick = { menu = false; onPreview() })
                        DropdownMenuItem(text = { Text(if (p.pinned) "Desfijar" else "Fijar arriba") }, leadingIcon = { Icon(Icons.Default.PushPin, null) }, onClick = { menu = false; onPin() })
                        DropdownMenuItem(text = { Text("Duplicar") }, leadingIcon = { Icon(Icons.Default.ContentCopy, null) }, onClick = { menu = false; onDuplicate() })
                        DropdownMenuItem(text = { Text("Exportar copia") }, leadingIcon = { Icon(Icons.Default.Share, null) }, onClick = { menu = false; onExport() })
                        DropdownMenuItem(text = { Text("Eliminar") }, leadingIcon = { Icon(Icons.Default.Delete, null) }, onClick = { menu = false; onDelete() })
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(p.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(p.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            val sites = p.multiSiteConfig.sites.size
            Text(
                "v${p.versionName} (${p.versionCode}) · " + if (p.onlineSubMode == OnlineSubMode.MULTI_SITE) "$sites sitios" else "Sitio único",
                style = MaterialTheme.typography.labelMedium,
            )
            Spacer(Modifier.height(6.dp))
            val color = when (status) {
                ProjectStatus.OK -> MaterialTheme.colorScheme.primary
                ProjectStatus.FAILED -> MaterialTheme.colorScheme.error
                ProjectStatus.PENDING -> MaterialTheme.colorScheme.tertiary
                ProjectStatus.NEW -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(color))
                Spacer(Modifier.width(6.dp))
                Text(status.label, style = MaterialTheme.typography.labelSmall, color = color)
            }
            Text("Editada ${formatDate(p.updatedAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun NewAppDialog(vm: StudioViewModel, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var url by rememberSaveable { mutableStateOf("https://") }
    var multi by rememberSaveable { mutableStateOf(false) }
    var emoji by rememberSaveable { mutableStateOf("") }
    var color by rememberSaveable { mutableLongStateOf(APP_COLORS.first()) }
    val urlOk = url.startsWith("https://") && url.length > 10
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva app") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (name.isNotBlank()) Text("Paquete: ${vm.suggestPackage(name)}", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !multi, onClick = { multi = false }, label = { Text("Sitio único") })
                    FilterChip(selected = multi, onClick = { multi = true }, label = { Text("Multisitio") })
                }
                OutlinedTextField(
                    value = url, onValueChange = { url = it.trim() },
                    label = { Text(if (multi) "Primer sitio (puedes importar .md después)" else "URL del sitio") },
                    singleLine = true, isError = url.length > 8 && !urlOk,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Color e ícono", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    APP_COLORS.forEach { c ->
                        Box(
                            Modifier.size(28.dp).clip(CircleShape).background(Color(c)).clickable { color = c },
                            contentAlignment = Alignment.Center,
                        ) { if (c == color) Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(16.dp)) }
                    }
                }
                OutlinedTextField(value = emoji, onValueChange = { emoji = it.take(2) }, label = { Text("Emoji (opcional)") }, singleLine = true, modifier = Modifier.width(160.dp))
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && (urlOk || (multi && url == "https://")),
                onClick = { vm.createProject(name, if (urlOk) url else "", multi, color, emoji); onDismiss() },
            ) { Text("Crear y abrir") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
