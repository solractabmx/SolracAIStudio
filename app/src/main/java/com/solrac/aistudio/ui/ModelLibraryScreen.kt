package com.solrac.aistudio.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.solrac.aistudio.ai.CompatibilityAnalyzer
import com.solrac.aistudio.ai.CompatibilityLevel
import com.solrac.aistudio.ai.DeviceProfile
import com.solrac.aistudio.ai.DeviceProfileReader
import com.solrac.aistudio.ai.ModelCatalog
import com.solrac.aistudio.ai.ModelDownloadManager
import com.solrac.aistudio.ai.ModelInfo
import java.util.Locale

@Composable
fun ModelLibraryScreen() {
    val context = LocalContext.current
    val manager = remember(context) { ModelDownloadManager(context.applicationContext) }
    var installed by remember { mutableStateOf(manager.installedModels()) }
    var pendingDelete by remember { mutableStateOf<ModelInfo?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }
    val device = remember(context, refreshKey) { DeviceProfileReader.read(context) }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Text("Biblioteca de modelos", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Consulta las fichas, revisa tu dispositivo y administra los archivos locales.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        DeviceProfileCard(device) { refreshKey++ }
        Text(
            "${installed.size} modelo(s) detectado(s) en este dispositivo",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)
        )
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(ModelCatalog.models, key = { it.id }) { model ->
                val isInstalled = model.id in installed
                val compatibility = CompatibilityAnalyzer.analyze(model.id, device)
                Card {
                    Column(
                        Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(model.name, style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f))
                            AssistChip(onClick = {}, label = {
                                Text(if (isInstalled) "Instalado" else compatibility.level.label)
                            })
                        }
                        Text(
                            "${model.category.label} · ${model.format}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(model.description)
                        Text("Ventaja: ${model.strength}", style = MaterialTheme.typography.bodySmall)
                        Text("Limitación: ${model.limitation}", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(compatibility.explanation, style = MaterialTheme.typography.bodySmall)
                        if (isInstalled) {
                            Text("Archivo local: ${formatBytes(manager.modelSizeBytes(model.id))}",
                                style = MaterialTheme.typography.labelMedium)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                IconButton(onClick = { pendingDelete = model }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Eliminar modelo")
                                }
                            }
                        } else {
                            Text(
                                "Descarga deshabilitada: falta verificar fuente, licencia, formato y hash.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { model ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Eliminar archivo local") },
            text = { Text("¿Quieres eliminar el archivo local asociado a ${model.name}? Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = {
                    manager.delete(model.id)
                    installed = manager.installedModels()
                    pendingDelete = null
                }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun DeviceProfileCard(device: DeviceProfile, onRefresh: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Hardware detectado", style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f))
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Default.Refresh, contentDescription = "Actualizar datos")
                }
            }
            Text("${device.manufacturer} · ${device.deviceName}", style = MaterialTheme.typography.bodyMedium)
            Text("Android ${device.androidVersion} (API ${device.apiLevel})")
            Text("RAM total: ${formatGb(device.totalRamGb)} · Disponible: ${formatGb(device.availableRamGb)}")
            Text("Almacenamiento libre: ${formatGb(device.freeStorageGb)}")
            Text("Núcleos CPU: ${device.cpuCores} · OpenGL ES: ${device.openGlVersion}")
            Text("ABI: ${device.supportedAbis.joinToString().ifBlank { "No detectada" }}")
            FilledTonalButton(onClick = onRefresh, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Refresh, contentDescription = null)
                Spacer(Modifier.size(6.dp))
                Text("Volver a analizar")
            }
            Text(
                "Las recomendaciones son aproximadas; no prueban que un modelo pueda ejecutarse.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatGb(value: Double): String =
    String.format(Locale.getDefault(), "%.1f GB", value)

private fun formatBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.getDefault(), "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.getDefault(), "%.1f MB", mb)
    return String.format(Locale.getDefault(), "%.2f GB", mb / 1024.0)
}
